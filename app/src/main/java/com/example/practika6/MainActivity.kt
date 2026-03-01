package com.example.practika6

import android.app.*
import android.content.*
import android.os.Build
import android.os.Bundle
import android.os.IBinder
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationCompat
import kotlinx.coroutines.*

const val TIMER_CHANNEL_ID = "one_time_timer_channel"
const val EXTRA_SECONDS_DELAY = "delay_seconds"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 1)
        }

        setContent {
            TimerInputScreen { seconds ->
                val intent = Intent(this, BackgroundTimerService::class.java).apply {
                    putExtra(EXTRA_SECONDS_DELAY, seconds)
                }
                startService(intent)
            }
        }
    }
}

class BackgroundTimerService : Service() {
    private val serviceScope = CoroutineScope(Dispatchers.Default + Job())

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val seconds = intent?.getIntExtra(EXTRA_SECONDS_DELAY, 0) ?: 0

        serviceScope.launch {
            delay(seconds * 1000L)

            showCompletionNotification()

            stopSelf()
        }

        return START_NOT_STICKY
    }

    private fun showCompletionNotification() {
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                TIMER_CHANNEL_ID, "Таймер завершен",
                NotificationManager.IMPORTANCE_HIGH
            )
            manager.createNotificationChannel(channel)
        }

        val notification = NotificationCompat.Builder(this, TIMER_CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("Таймер завершён!")
            .setContentText("Время вышло")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()

        manager.notify(2, notification)
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }
}

@Composable
fun TimerInputScreen(onStart: (Int) -> Unit) {
    var textState by remember { mutableStateOf("") }

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("Введите секунды", fontSize = 20.sp)

        OutlinedTextField(
            value = textState,
            onValueChange = { textState = it.filter { char -> char.isDigit() } },
            label = { Text("Секунды") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.padding(vertical = 16.dp)
        )

        Button(
            onClick = {
                val sec = textState.toIntOrNull() ?: 0
                if (sec > 0) onStart(sec)
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Запустить таймер")
        }
    }
}

