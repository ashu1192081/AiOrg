package com.example.system

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.FocusLockApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val app = context.applicationContext as? FocusLockApp ?: return
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                app.repository.getEnabledAlarms().forEach { alarm ->
                    AlarmScheduler.scheduleAlarm(context, alarm)
                }
                app.repository.getUpcomingReminders().forEach { task ->
                    AlarmScheduler.scheduleTaskReminder(context, task)
                }
                AppMonitorService.syncState(context)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
