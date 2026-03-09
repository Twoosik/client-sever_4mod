package com.example.a4_prac1_2

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

private const val FOREGROUND_TIMER_CHANNEL_ID = "foreground_timer_channel"
private const val FOREGROUND_TIMER_CHANNEL_NAME = "Foreground timer"
private const val FOREGROUND_TIMER_NOTIFICATION_ID = 501

object ForegroundTimerState {
    private val _seconds = MutableStateFlow(0)
    val seconds = _seconds.asStateFlow()

    fun setSeconds(value: Int) {
        _seconds.value = value
    }

    fun reset() {
        _seconds.value = 0
    }
}

class ForegroundTimerService : Service() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var timerJob: Job? = null
    private var seconds = 0

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startForeground(
            FOREGROUND_TIMER_NOTIFICATION_ID,
            buildNotification(seconds)
        )

        if (timerJob?.isActive != true) {
            timerJob = serviceScope.launch {
                while (true) {
                    delay(1000)
                    seconds++
                    ForegroundTimerState.setSeconds(seconds)
                    val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                    manager.notify(FOREGROUND_TIMER_NOTIFICATION_ID, buildNotification(seconds))
                }
            }
        }

        return START_STICKY
    }

    override fun onDestroy() {
        timerJob?.cancel()
        ForegroundTimerState.reset()
        super.onDestroy()
    }

    private fun buildNotification(seconds: Int) = NotificationCompat.Builder(this, FOREGROUND_TIMER_CHANNEL_ID)
        .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
        .setContentTitle("Счётчик времени")
        .setContentText("Прошло $seconds секунд")
        .setOngoing(true)
        .build()

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                FOREGROUND_TIMER_CHANNEL_ID,
                FOREGROUND_TIMER_CHANNEL_NAME,
                NotificationManager.IMPORTANCE_LOW
            )
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }
}

@Composable
fun Task5Screen() {
    val context = LocalContext.current
    val seconds by ForegroundTimerState.seconds.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Задание 5. Foreground service",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )

        Text(
            text = seconds.toString(),
            style = MaterialTheme.typography.displayLarge
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally)
        ) {
            Button(onClick = {
                val intent = Intent(context, ForegroundTimerService::class.java)
                androidx.core.content.ContextCompat.startForegroundService(context, intent)
            }) {
                Text("Старт")
            }

            Button(onClick = {
                val intent = Intent(context, ForegroundTimerService::class.java)
                context.stopService(intent)
            }) {
                Text("Стоп")
            }
        }
    }
}
