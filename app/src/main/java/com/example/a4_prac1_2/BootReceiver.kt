package com.example.a4_prac1_2

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action == Intent.ACTION_BOOT_COMPLETED) {
            if (ReminderScheduler.isReminderEnabled(context)) {
                ReminderScheduler.enableReminder(context)
            }
        }
    }
}