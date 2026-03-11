package com.example.a4_prac1_2

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.compose.ui.platform.LocalLifecycleOwner
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun Task14Screen() {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val sensorManager = remember {
        context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    }

    val rotationSensor = remember {
        sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
    }

    var azimuth by rememberSaveable { mutableFloatStateOf(0f) }
    var sensorError by rememberSaveable { mutableStateOf<String?>(null) }

    val animatedRotation by animateFloatAsState(
        targetValue = -azimuth,
        animationSpec = tween(durationMillis = 250),
        label = "compass_rotation"
    )

    val listener = remember(rotationSensor) {
        val rotationMatrix = FloatArray(9)
        val orientationAngles = FloatArray(3)

        object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent?) {
                if (event?.sensor?.type != Sensor.TYPE_ROTATION_VECTOR) return

                SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
                SensorManager.getOrientation(rotationMatrix, orientationAngles)

                var degrees = Math.toDegrees(orientationAngles[0].toDouble()).toFloat()
                if (degrees < 0f) degrees += 360f
                azimuth = degrees
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
    }

    DisposableEffect(lifecycleOwner, rotationSensor) {
        if (rotationSensor == null) {
            sensorError = "Устройство не поддерживает датчик ориентации"
            onDispose { }
        } else {
            sensorError = null

            val observer = LifecycleEventObserver { _, event ->
                when (event) {
                    Lifecycle.Event.ON_RESUME -> {
                        sensorManager.registerListener(
                            listener,
                            rotationSensor,
                            SensorManager.SENSOR_DELAY_UI
                        )
                    }

                    Lifecycle.Event.ON_PAUSE -> {
                        sensorManager.unregisterListener(listener)
                    }

                    else -> Unit
                }
            }

            lifecycleOwner.lifecycle.addObserver(observer)

            onDispose {
                sensorManager.unregisterListener(listener)
                lifecycleOwner.lifecycle.removeObserver(observer)
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF101114))
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        if (sensorError != null) {
            Text(
                text = sensorError!!,
                color = Color.Red,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
        } else {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceEvenly
            ) {
                Text(
                    text = "Компас",
                    color = Color.White,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "N",
                        color = Color.White,
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.Bold
                    )

                    CompassFace(
                        rotationDegrees = animatedRotation,
                        modifier = Modifier
                            .fillMaxWidth(0.78f)
                            .aspectRatio(1f)
                    )
                }

                Text(
                    text = "Азимут: ${azimuth.roundToInt()}°",
                    color = Color.White,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun CompassFace(
    rotationDegrees: Float,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .background(Color(0xFF1B1D22), CircleShape)
            .padding(18.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .rotate(rotationDegrees)
        ) {
            val w = size.width
            val h = size.height
            val center = Offset(w / 2f, h / 2f)
            val radius = size.minDimension / 2f

            drawCircle(
                color = Color(0xFF2B2E35),
                radius = radius,
                center = center,
                style = Stroke(width = radius * 0.05f)
            )

            val tickOuter = radius * 0.92f
            val tickInner = radius * 0.82f

            for (i in 0 until 36) {
                val angle = Math.toRadians((i * 10).toDouble() - 90.0)
                val outer = Offset(
                    center.x + tickOuter * cos(angle).toFloat(),
                    center.y + tickOuter * sin(angle).toFloat()
                )
                val inner = Offset(
                    center.x + tickInner * cos(angle).toFloat(),
                    center.y + tickInner * sin(angle).toFloat()
                )

                drawLine(
                    color = if (i % 9 == 0) Color.White else Color(0xFF7A7F89),
                    start = inner,
                    end = outer,
                    strokeWidth = if (i % 9 == 0) radius * 0.018f else radius * 0.01f,
                    cap = StrokeCap.Round
                )
            }

            val northPath = Path().apply {
                moveTo(center.x, center.y - radius * 0.78f)
                lineTo(center.x - radius * 0.09f, center.y + radius * 0.08f)
                lineTo(center.x + radius * 0.09f, center.y + radius * 0.08f)
                close()
            }

            val southPath = Path().apply {
                moveTo(center.x, center.y + radius * 0.78f)
                lineTo(center.x - radius * 0.09f, center.y - radius * 0.08f)
                lineTo(center.x + radius * 0.09f, center.y - radius * 0.08f)
                close()
            }

            drawPath(path = northPath, color = Color(0xFFE53935))
            drawPath(path = southPath, color = Color(0xFF6E737D))

            drawCircle(
                color = Color.White,
                radius = radius * 0.045f,
                center = center
            )
        }
    }
}