package com.example.a4_prac1_2

import android.Manifest
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import java.util.Calendar

private const val REMINDER_PREFS = "reminder_prefs"
private const val KEY_ENABLED = "reminder_enabled"
private const val KEY_NEXT_TIME = "next_time_millis"
private const val REMINDER_REQUEST_CODE = 1100

object ReminderScheduler {

    fun enableReminder(context: Context): String {
        val triggerAtMillis = getNextReminderTimeMillis()
        scheduleExactReminder(context, triggerAtMillis)
        saveEnabled(context, true)
        saveNextTime(context, triggerAtMillis)
        return formatNextReminderText(triggerAtMillis)
    }

    fun disableReminder(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        alarmManager.cancel(createPendingIntent(context))
        saveEnabled(context, false)
        saveNextTime(context, 0L)
    }

    fun scheduleNextDay(context: Context) {
        val next = getTomorrow20Millis()
        scheduleExactReminder(context, next)
        saveEnabled(context, true)
        saveNextTime(context, next)
    }

    fun isReminderEnabled(context: Context): Boolean {
        return context.getSharedPreferences(REMINDER_PREFS, Context.MODE_PRIVATE)
            .getBoolean(KEY_ENABLED, false)
    }

    fun getSavedNextTime(context: Context): Long {
        return context.getSharedPreferences(REMINDER_PREFS, Context.MODE_PRIVATE)
            .getLong(KEY_NEXT_TIME, 0L)
    }

    fun canScheduleExactAlarms(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            return alarmManager.canScheduleExactAlarms()
        }
        return true
    }

    fun openExactAlarmSettings(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                data = Uri.parse("package:${context.packageName}")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    private fun scheduleExactReminder(context: Context, triggerAtMillis: Long) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pendingIntent = createPendingIntent(context)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            alarmManager.setExactAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                pendingIntent
            )
        } else {
            alarmManager.setExact(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                pendingIntent
            )
        }
    }

    private fun createPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java)
        return PendingIntent.getBroadcast(
            context,
            REMINDER_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun saveEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(REMINDER_PREFS, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_ENABLED, enabled)
            .apply()
    }

    private fun saveNextTime(context: Context, timeMillis: Long) {
        context.getSharedPreferences(REMINDER_PREFS, Context.MODE_PRIVATE)
            .edit()
            .putLong(KEY_NEXT_TIME, timeMillis)
            .apply()
    }

    private fun getNextReminderTimeMillis(): Long {
        val now = Calendar.getInstance()
        val target = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 20)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        if (target.before(now)) {
            target.add(Calendar.DAY_OF_YEAR, 1)
        }

        return target.timeInMillis
    }

    private fun getTomorrow20Millis(): Long {
        return Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, 1)
            set(Calendar.HOUR_OF_DAY, 20)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    fun formatNextReminderText(timeMillis: Long): String {
        if (timeMillis == 0L) return "Следующее напоминание: —"

        val now = Calendar.getInstance()
        val target = Calendar.getInstance().apply { timeInMillis = timeMillis }

        val isToday =
            now.get(Calendar.YEAR) == target.get(Calendar.YEAR) &&
                    now.get(Calendar.DAY_OF_YEAR) == target.get(Calendar.DAY_OF_YEAR)

        val prefix = if (isToday) "сегодня" else "завтра"
        return "Следующее напоминание: $prefix в 20:00"
    }
}

@Composable
fun Task11Screen() {
    val context = LocalContext.current

    var isEnabled by remember { mutableStateOf(ReminderScheduler.isReminderEnabled(context)) }
    var nextTimeMillis by remember { mutableStateOf(ReminderScheduler.getSavedNextTime(context)) }
    var statusText by remember {
        mutableStateOf(
            if (isEnabled) ReminderScheduler.formatNextReminderText(nextTimeMillis)
            else "Следующее напоминание: —"
        )
    }
    var infoText by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        isEnabled = ReminderScheduler.isReminderEnabled(context)
        nextTimeMillis = ReminderScheduler.getSavedNextTime(context)
        statusText = if (isEnabled) {
            ReminderScheduler.formatNextReminderText(nextTimeMillis)
        } else {
            "Следующее напоминание: —"
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (!granted) {
            infoText = "Разрешение на уведомления не выдано"
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Напоминание о таблетке",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )

        Text(
            text = statusText,
            style = MaterialTheme.typography.titleMedium
        )


        Row(
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(16.dp)
                    .background(
                        color = if (isEnabled) Color(0xFF4CAF50) else Color.Gray,
                        shape = CircleShape
                    )
            )
            Spacer(modifier = Modifier.size(8.dp))
            Text(
                text = if (isEnabled) "Включено" else "Выключено",
                style = MaterialTheme.typography.titleMedium
            )
        }

        Button(
            onClick = {
                infoText = ""

                if (!isEnabled) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        val granted = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.POST_NOTIFICATIONS
                        ) == PackageManager.PERMISSION_GRANTED

                        if (!granted) {
                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    }

                    if (!ReminderScheduler.canScheduleExactAlarms(context)) {
                        infoText = "Нужно разрешение на точные будильники"
                        ReminderScheduler.openExactAlarmSettings(context)
                        return@Button
                    }

                    statusText = ReminderScheduler.enableReminder(context)
                    isEnabled = true
                    nextTimeMillis = ReminderScheduler.getSavedNextTime(context)
                } else {
                    ReminderScheduler.disableReminder(context)
                    isEnabled = false
                    nextTimeMillis = 0L
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (isEnabled) "Выключить напоминание" else "Включить напоминание")
        }

        if (infoText.isNotBlank()) {
            Text(
                text = infoText,
                style = MaterialTheme.typography.bodyLarge
            )
        }
    }
}