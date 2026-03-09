package com.example.a4_prac1_2

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.Binder
import android.os.IBinder
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import android.app.Service
import kotlin.random.Random
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class RandomNumberService : Service() {

    private val binder = LocalBinder()
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @Volatile
    private var latestNumber: Int = 0

    inner class LocalBinder : Binder() {
        fun getService(): RandomNumberService = this@RandomNumberService
    }

    override fun onCreate() {
        super.onCreate()

        serviceScope.launch {
            while (true) {
                latestNumber = Random.nextInt(0, 101)
                delay(1000)
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder {
        return binder
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }

    fun getLatestNumber(): Int = latestNumber
}

@Composable
fun Task7Screen() {
    val context = LocalContext.current

    var isBound by remember { mutableStateOf(false) }
    var currentNumber by remember { mutableIntStateOf(0) }
    var boundService by remember { mutableStateOf<RandomNumberService?>(null) }

    val serviceConnection = remember {
        object : ServiceConnection {
            override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
                val binder = service as RandomNumberService.LocalBinder
                boundService = binder.getService()
                isBound = true
            }

            override fun onServiceDisconnected(name: ComponentName?) {
                boundService = null
                isBound = false
            }
        }
    }

    LaunchedEffect(isBound, boundService) {
        while (isBound && boundService != null) {
            currentNumber = boundService?.getLatestNumber() ?: 0
            delay(1000)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            if (isBound) {
                context.unbindService(serviceConnection)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Задание 7. Bind service",
            style = MaterialTheme.typography.headlineSmall
        )

        Text(
            text = currentNumber.toString(),
            style = MaterialTheme.typography.displayLarge
        )

        Button(
            onClick = {
                if (!isBound) {
                    val intent = Intent(context, RandomNumberService::class.java)
                    context.bindService(intent, serviceConnection, Context.BIND_AUTO_CREATE)
                }
            }
        ) {
            Text("Подключиться")
        }

        Button(
            onClick = {
                if (isBound) {
                    context.unbindService(serviceConnection)
                    isBound = false
                    boundService = null
                }
            }
        ) {
            Text("Отключиться")
        }
    }
}