package com.example.system

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.RingtoneManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import com.example.FocusLockApp
import com.example.MainActivity
import com.example.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class AlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        NotificationHelper.createChannels(context)
        val nm = context.getSystemService(NotificationManager::class.java) ?: return

        when (intent.action) {
            AlarmScheduler.ACTION_STOP_ALARM -> {
                val notifId = intent.getIntExtra(AlarmScheduler.EXTRA_NOTIFICATION_ID, -1)
                if (notifId != -1) nm.cancel(notifId)
            }

            AlarmScheduler.ACTION_SNOOZE_ALARM -> {
                val notifId = intent.getIntExtra(AlarmScheduler.EXTRA_NOTIFICATION_ID, -1)
                if (notifId != -1) nm.cancel(notifId)
                val alarmId = intent.getLongExtra(AlarmScheduler.EXTRA_ALARM_ID, 0L)
                val label = intent.getStringExtra(AlarmScheduler.EXTRA_LABEL) ?: "Alarm"
                val vibrate = intent.getBooleanExtra(AlarmScheduler.EXTRA_VIBRATE, true)
                AlarmScheduler.scheduleSnooze(context, alarmId, label, vibrate, minutes = 5)
            }

            AlarmScheduler.ACTION_ALARM_TRIGGER -> {
                val alarmId = intent.getLongExtra(AlarmScheduler.EXTRA_ALARM_ID, 0L)
                val label = intent.getStringExtra(AlarmScheduler.EXTRA_LABEL) ?: "FocusLock Alarm"
                val vibrate = intent.getBooleanExtra(AlarmScheduler.EXTRA_VIBRATE, true)
                val autoFocusMinutes = intent.getIntExtra(AlarmScheduler.EXTRA_AUTO_FOCUS_MIN, 0)
                val notifId = (30_000 + (alarmId % 5_000)).toInt()

                if (vibrate) triggerVibration(context)
                showAlarmNotification(context, nm, notifId, alarmId, label, vibrate, isTimer = false)

                val pendingResult = goAsync()
                val app = context.applicationContext as? FocusLockApp
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        if (app != null && alarmId > 0) {
                            val alarm = app.repository.getAlarmById(alarmId)
                            if (alarm != null && alarm.enabled) {
                                AlarmScheduler.scheduleAlarm(context, alarm)
                            }
                            if (autoFocusMinutes > 0) {
                                val totalMillis = autoFocusMinutes * 60_000L
                                app.repository.preferences.updateTimerState(
                                    running = true,
                                    endMillis = System.currentTimeMillis() + totalMillis,
                                    totalMillis = totalMillis,
                                    pausedRemainingMillis = totalMillis,
                                    label = label,
                                    blockApps = true
                                )
                                AlarmScheduler.scheduleTimerComplete(
                                    context,
                                    System.currentTimeMillis() + totalMillis,
                                    label
                                )
                                AppMonitorService.syncState(context)
                            }
                        }
                    } finally {
                        pendingResult.finish()
                    }
                }
            }

            AlarmScheduler.ACTION_TIMER_COMPLETE -> {
                val label = intent.getStringExtra(AlarmScheduler.EXTRA_LABEL).orEmpty().ifBlank { "Focus Session" }
                triggerVibration(context)
                showAlarmNotification(
                    context = context,
                    nm = nm,
                    notifId = NotificationHelper.TIMER_DONE_NOTIFICATION_ID,
                    alarmId = 0L,
                    label = "$label Complete!",
                    vibrate = true,
                    isTimer = true
                )
            }

            AlarmScheduler.ACTION_TASK_REMINDER -> {
                val taskId = intent.getLongExtra(AlarmScheduler.EXTRA_TASK_ID, 0L)
                val label = intent.getStringExtra(AlarmScheduler.EXTRA_LABEL) ?: "Scheduled task due"
                val openPi = PendingIntent.getActivity(
                    context,
                    (40_000 + (taskId % 5_000)).toInt(),
                    Intent(context, MainActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    },
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                val notif = NotificationCompat.Builder(context, NotificationHelper.CHANNEL_REMINDERS)
                    .setSmallIcon(R.mipmap.ic_launcher)
                    .setContentTitle("Task Reminder")
                    .setContentText(label)
                    .setPriority(NotificationCompat.PRIORITY_HIGH)
                    .setCategory(NotificationCompat.CATEGORY_REMINDER)
                    .setAutoCancel(true)
                    .setContentIntent(openPi)
                    .build()
                safeNotify(context, nm, (40_000 + (taskId % 5_000)).toInt(), notif)

                val app = context.applicationContext as? FocusLockApp
                if (app != null && taskId > 0L) {
                    val pendingResult = goAsync()
                    CoroutineScope(Dispatchers.IO).launch {
                        try {
                            val task = app.repository.getTaskById(taskId)
                            if (task != null && task.hasReminder && task.frequency != com.example.data.TaskFrequency.ONCE.code) {
                                AlarmScheduler.scheduleTaskReminder(context, task)
                            }
                        } finally {
                            pendingResult.finish()
                        }
                    }
                }
            }
        }
    }

    private fun showAlarmNotification(
        context: Context,
        nm: NotificationManager,
        notifId: Int,
        alarmId: Long,
        label: String,
        vibrate: Boolean,
        isTimer: Boolean
    ) {
        val openPi = PendingIntent.getActivity(
            context,
            notifId,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val stopPi = PendingIntent.getBroadcast(
            context,
            notifId + 1,
            Intent(context, AlarmReceiver::class.java).apply {
                action = AlarmScheduler.ACTION_STOP_ALARM
                putExtra(AlarmScheduler.EXTRA_NOTIFICATION_ID, notifId)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)

        val builder = NotificationCompat.Builder(context, NotificationHelper.CHANNEL_ALARMS)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(if (isTimer) "Focus Timer Finished" else "FocusLock Alarm")
            .setContentText(label)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setSound(soundUri)
            .setAutoCancel(true)
            .setContentIntent(openPi)
            .addAction(0, context.getString(R.string.action_stop_alarm), stopPi)

        if (!isTimer) {
            val snoozePi = PendingIntent.getBroadcast(
                context,
                notifId + 2,
                Intent(context, AlarmReceiver::class.java).apply {
                    action = AlarmScheduler.ACTION_SNOOZE_ALARM
                    putExtra(AlarmScheduler.EXTRA_NOTIFICATION_ID, notifId)
                    putExtra(AlarmScheduler.EXTRA_ALARM_ID, alarmId)
                    putExtra(AlarmScheduler.EXTRA_LABEL, label)
                    putExtra(AlarmScheduler.EXTRA_VIBRATE, vibrate)
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            builder.addAction(0, context.getString(R.string.action_snooze), snoozePi)
        }
        safeNotify(context, nm, notifId, builder.build())
    }

    private fun safeNotify(
        context: Context,
        nm: NotificationManager,
        id: Int,
        notification: android.app.Notification
    ) {
        if (!NotificationHelper.hasPostNotificationsPermission(context)) return
        try {
            nm.notify(id, notification)
        } catch (_: SecurityException) {
            // Permission may have been revoked between check and notify
        }
    }

    private fun triggerVibration(context: Context) {
        try {
            val pattern = longArrayOf(0, 450, 200, 450, 200, 450)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = context.getSystemService(VibratorManager::class.java)
                vm?.defaultVibrator?.vibrate(VibrationEffect.createWaveform(pattern, -1))
            } else {
                @Suppress("DEPRECATION")
                val v = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    v?.vibrate(VibrationEffect.createWaveform(pattern, -1))
                } else {
                    @Suppress("DEPRECATION")
                    v?.vibrate(pattern, -1)
                }
            }
        } catch (_: Exception) {
            // Ignore vibrator unavailable on emulator/device
        }
    }
}
