package com.example.system

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.data.AlarmEntity
import com.example.data.DayBits
import com.example.data.TaskEntity
import java.util.Calendar

object AlarmScheduler {
    const val ACTION_ALARM_TRIGGER = "com.example.action.ALARM_TRIGGER"
    const val ACTION_TASK_REMINDER = "com.example.action.TASK_REMINDER"
    const val ACTION_TIMER_COMPLETE = "com.example.action.TIMER_COMPLETE"
    const val ACTION_STOP_ALARM = "com.example.action.STOP_ALARM"
    const val ACTION_SNOOZE_ALARM = "com.example.action.SNOOZE_ALARM"

    const val EXTRA_ALARM_ID = "extra_alarm_id"
    const val EXTRA_LABEL = "extra_label"
    const val EXTRA_VIBRATE = "extra_vibrate"
    const val EXTRA_AUTO_FOCUS_MIN = "extra_auto_focus_min"
    const val EXTRA_TASK_ID = "extra_task_id"
    const val EXTRA_NOTIFICATION_ID = "extra_notification_id"

    private const val TIMER_REQ_CODE = 990001

    fun scheduleAlarm(context: Context, alarm: AlarmEntity) {
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        val pi = buildAlarmPendingIntent(context, alarm)
        if (!alarm.enabled) {
            am.cancel(pi)
            return
        }
        val triggerAt = computeNextAlarmTriggerMillis(alarm.hour, alarm.minute, alarm.daysMask)
        scheduleExactOrFallback(am, triggerAt, pi, alarmClock = true)
    }

    fun cancelAlarm(context: Context, alarm: AlarmEntity) {
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        am.cancel(buildAlarmPendingIntent(context, alarm))
    }

    fun scheduleSnooze(context: Context, alarmId: Long, label: String, vibrate: Boolean, minutes: Int = 5) {
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = ACTION_ALARM_TRIGGER
            putExtra(EXTRA_ALARM_ID, alarmId)
            putExtra(EXTRA_LABEL, "$label (Snoozed)")
            putExtra(EXTRA_VIBRATE, vibrate)
        }
        val reqCode = (100_000 + (alarmId % 50_000)).toInt()
        val pi = PendingIntent.getBroadcast(
            context,
            reqCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        scheduleExactOrFallback(am, System.currentTimeMillis() + minutes * 60_000L, pi, alarmClock = true)
    }

    fun scheduleTaskReminder(context: Context, task: TaskEntity) {
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        val pi = buildTaskPendingIntent(context, task)
        val nextMillis = com.example.data.TaskPeriodHelper.nextReminderMillis(task)
        if (nextMillis == null) {
            am.cancel(pi)
            return
        }
        scheduleExactOrFallback(am, nextMillis, pi, alarmClock = false)
    }

    fun cancelTaskReminder(context: Context, taskId: Long) {
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = ACTION_TASK_REMINDER
            putExtra(EXTRA_TASK_ID, taskId)
        }
        val reqCode = (200_000 + (taskId % 50_000)).toInt()
        val pi = PendingIntent.getBroadcast(
            context,
            reqCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        am.cancel(pi)
    }

    fun scheduleTimerComplete(context: Context, triggerAtMillis: Long, label: String) {
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        val pi = buildTimerPendingIntent(context, label)
        scheduleExactOrFallback(am, triggerAtMillis, pi, alarmClock = true)
    }

    fun cancelTimerComplete(context: Context) {
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        am.cancel(buildTimerPendingIntent(context, ""))
    }

    fun computeNextAlarmTriggerMillis(hour: Int, minute: Int, daysMask: Int): Long {
        val now = Calendar.getInstance()
        val candidate = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val effectiveMask = if (daysMask == 0) DayBits.ALL else daysMask
        for (offset in 0..7) {
            if (offset > 0) {
                candidate.add(Calendar.DAY_OF_YEAR, 1)
            }
            if (candidate.timeInMillis > now.timeInMillis + 1_000L &&
                DayBits.isDayActive(effectiveMask, candidate.get(Calendar.DAY_OF_WEEK))
            ) {
                return candidate.timeInMillis
            }
        }
        candidate.timeInMillis = now.timeInMillis + 24 * 60 * 60_000L
        return candidate.timeInMillis
    }

    private fun scheduleExactOrFallback(
        am: AlarmManager,
        triggerAtMillis: Long,
        pi: PendingIntent,
        alarmClock: Boolean
    ) {
        val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            am.canScheduleExactAlarms()
        } else {
            true
        }
        try {
            if (canExact && alarmClock) {
                val showInfo = AlarmManager.AlarmClockInfo(triggerAtMillis, pi)
                am.setAlarmClock(showInfo, pi)
            } else if (canExact) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
            } else {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
            }
        } catch (_: SecurityException) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
        }
    }

    private fun buildAlarmPendingIntent(context: Context, alarm: AlarmEntity): PendingIntent {
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = ACTION_ALARM_TRIGGER
            putExtra(EXTRA_ALARM_ID, alarm.id)
            putExtra(EXTRA_LABEL, alarm.label)
            putExtra(EXTRA_VIBRATE, alarm.vibrate)
            putExtra(EXTRA_AUTO_FOCUS_MIN, alarm.autoStartFocusMinutes)
        }
        val reqCode = (100_000 + (alarm.id % 50_000)).toInt()
        return PendingIntent.getBroadcast(
            context,
            reqCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun buildTaskPendingIntent(context: Context, task: TaskEntity): PendingIntent {
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = ACTION_TASK_REMINDER
            putExtra(EXTRA_TASK_ID, task.id)
            putExtra(EXTRA_LABEL, task.title)
        }
        val reqCode = (200_000 + (task.id % 50_000)).toInt()
        return PendingIntent.getBroadcast(
            context,
            reqCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun buildTimerPendingIntent(context: Context, label: String): PendingIntent {
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = ACTION_TIMER_COMPLETE
            putExtra(EXTRA_LABEL, label)
        }
        return PendingIntent.getBroadcast(
            context,
            TIMER_REQ_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
