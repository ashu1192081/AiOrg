package com.example.data

import java.util.Calendar
import java.util.Locale

enum class TaskPriority(val level: Int, val label: String) {
    HIGH(0, "High"),
    MEDIUM(1, "Medium"),
    LOW(2, "Low");

    companion object {
        fun fromLevel(level: Int): TaskPriority = entries.firstOrNull { it.level == level } ?: MEDIUM
    }
}

enum class TaskFrequency(val code: Int, val label: String, val badge: String) {
    ONCE(0, "One-Time", "Once"),
    DAILY(1, "Daily", "Daily"),
    MONTHLY(2, "Monthly", "Monthly");

    companion object {
        fun fromCode(code: Int): TaskFrequency = entries.firstOrNull { it.code == code } ?: ONCE
    }
}

object TaskPeriodHelper {
    fun currentPeriodKey(frequency: TaskFrequency, nowMillis: Long = System.currentTimeMillis()): String {
        val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val year = cal.get(Calendar.YEAR)
        val month = cal.get(Calendar.MONTH) + 1
        val day = cal.get(Calendar.DAY_OF_MONTH)
        return when (frequency) {
            TaskFrequency.ONCE -> "once"
            TaskFrequency.DAILY -> String.format(Locale.US, "%04d-%02d-%02d", year, month, day)
            TaskFrequency.MONTHLY -> String.format(Locale.US, "%04d-%02d", year, month)
        }
    }

    fun isCompletedForCurrentPeriod(task: TaskEntity, nowMillis: Long = System.currentTimeMillis()): Boolean {
        val freq = TaskFrequency.fromCode(task.frequency)
        return when (freq) {
            TaskFrequency.ONCE -> task.isCompleted
            TaskFrequency.DAILY, TaskFrequency.MONTHLY -> {
                task.lastCompletedPeriod == currentPeriodKey(freq, nowMillis)
            }
        }
    }

    fun nextReminderMillis(task: TaskEntity, nowMillis: Long = System.currentTimeMillis()): Long? {
        if (!task.hasReminder) return null
        val freq = TaskFrequency.fromCode(task.frequency)
        val src = Calendar.getInstance().apply { timeInMillis = task.scheduledAtMillis }
        val hour = src.get(Calendar.HOUR_OF_DAY)
        val minute = src.get(Calendar.MINUTE)
        return when (freq) {
            TaskFrequency.ONCE -> if (task.scheduledAtMillis > nowMillis && !task.isCompleted) task.scheduledAtMillis else null
            TaskFrequency.DAILY -> {
                val cal = Calendar.getInstance().apply {
                    timeInMillis = nowMillis
                    set(Calendar.HOUR_OF_DAY, hour)
                    set(Calendar.MINUTE, minute)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                if (cal.timeInMillis <= nowMillis + 1_000L || isCompletedForCurrentPeriod(task, nowMillis)) {
                    cal.add(Calendar.DAY_OF_YEAR, 1)
                }
                cal.timeInMillis
            }
            TaskFrequency.MONTHLY -> {
                val cal = Calendar.getInstance().apply {
                    timeInMillis = nowMillis
                    set(Calendar.HOUR_OF_DAY, hour)
                    set(Calendar.MINUTE, minute)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                val maxDay = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
                cal.set(Calendar.DAY_OF_MONTH, task.dayOfMonth.coerceIn(1, maxDay))
                if (cal.timeInMillis <= nowMillis + 1_000L || isCompletedForCurrentPeriod(task, nowMillis)) {
                    cal.add(Calendar.MONTH, 1)
                    val nextMax = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
                    cal.set(Calendar.DAY_OF_MONTH, task.dayOfMonth.coerceIn(1, nextMax))
                }
                cal.timeInMillis
            }
        }
    }
}

enum class AppRuleMode(val code: Int, val label: String, val shortLabel: String) {
    ALWAYS_ALLOW(0, "Always Allowed", "Allowed"),
    ALWAYS_BLOCK(1, "Always Blocked", "Blocked"),
    ALLOW_WINDOW(2, "Allowed Window Only", "Window"),
    BLOCK_WINDOW(3, "Blocked Window Only", "Scheduled");

    companion object {
        fun fromCode(code: Int): AppRuleMode = entries.firstOrNull { it.code == code } ?: ALWAYS_ALLOW
    }
}

enum class FocusModeType(val code: String, val label: String) {
    NORMAL("normal", "Normal Mode"),
    STRICT("strict", "Strict Mode");

    companion object {
        fun fromCode(code: String?): FocusModeType = entries.firstOrNull { it.code == code } ?: NORMAL
    }
}

enum class ThemeOption(val code: String, val label: String) {
    SYSTEM("system", "System"),
    LIGHT("light", "Light"),
    DARK("dark", "Dark");

    companion object {
        fun fromCode(code: String?): ThemeOption = entries.firstOrNull { it.code == code } ?: SYSTEM
    }
}

enum class MainTab(val label: String) {
    TODAY("Today"),
    TASKS("Tasks"),
    APPS("Apps"),
    CLOCK("Clock"),
    MODES("Modes")
}

object DayBits {
    const val MON = 1 shl 0
    const val TUE = 1 shl 1
    const val WED = 1 shl 2
    const val THU = 1 shl 3
    const val FRI = 1 shl 4
    const val SAT = 1 shl 5
    const val SUN = 1 shl 6
    const val ALL = MON or TUE or WED or THU or FRI or SAT or SUN

    val labels = listOf("M", "T", "W", "T", "F", "S", "S")
    val fullLabels = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
    val bits = listOf(MON, TUE, WED, THU, FRI, SAT, SUN)

    fun isDayActive(daysMask: Int, calendarDayOfWeek: Int): Boolean {
        val index = when (calendarDayOfWeek) {
            Calendar.MONDAY -> 0
            Calendar.TUESDAY -> 1
            Calendar.WEDNESDAY -> 2
            Calendar.THURSDAY -> 3
            Calendar.FRIDAY -> 4
            Calendar.SATURDAY -> 5
            Calendar.SUNDAY -> 6
            else -> 0
        }
        return (daysMask and bits[index]) != 0
    }

    fun formatDays(daysMask: Int): String {
        if (daysMask == ALL || daysMask == 0) return "Every day"
        val weekdays = MON or TUE or WED or THU or FRI
        if (daysMask == weekdays) return "Weekdays"
        val weekend = SAT or SUN
        if (daysMask == weekend) return "Weekends"
        return bits.indices.filter { (daysMask and bits[it]) != 0 }
            .joinToString(", ") { fullLabels[it] }
    }
}

object TimeWindowEvaluator {

    fun formatMinutes(minutesOfDay: Int): String {
        val normalized = ((minutesOfDay % 1440) + 1440) % 1440
        val h = normalized / 60
        val m = normalized % 60
        val amPm = if (h >= 12) "PM" else "AM"
        val h12 = when {
            h == 0 -> 12
            h > 12 -> h - 12
            else -> h
        }
        return String.format(Locale.US, "%d:%02d %s", h12, m, amPm)
    }

    fun format24Hour(hour: Int, minute: Int): String {
        val amPm = if (hour >= 12) "PM" else "AM"
        val h12 = when {
            hour == 0 -> 12
            hour > 12 -> hour - 12
            else -> hour
        }
        return String.format(Locale.US, "%d:%02d %s", h12, minute, amPm)
    }

    fun formatWindowRange(startMinutes: Int, endMinutes: Int): String {
        return "${formatMinutes(startMinutes)} – ${formatMinutes(endMinutes)}"
    }

    /**
     * Checks if [currentMinutes] lies inside [startMinutes, endMinutes).
     * Properly handles overnight windows like 22:00 (1320) -> 02:00 (120).
     */
    fun isWithinWindow(currentMinutes: Int, startMinutes: Int, endMinutes: Int): Boolean {
        val start = ((startMinutes % 1440) + 1440) % 1440
        val end = ((endMinutes % 1440) + 1440) % 1440
        val now = ((currentMinutes % 1440) + 1440) % 1440
        return if (start == end) {
            true
        } else if (start < end) {
            now in start until end
        } else {
            now >= start || now < end
        }
    }

    fun shouldBlockApp(
        rule: AppRuleEntity,
        nowMillis: Long,
        strictModeActive: Boolean,
        protectionPausedUntilMillis: Long,
        focusTimerBlockingActive: Boolean
    ): Boolean {
        if (!rule.blockApp && !(focusTimerBlockingActive && rule.lockedInStrictMode)) {
            return false
        }
        if (strictModeActive && (rule.blockApp || rule.lockedInStrictMode)) {
            return true
        }
        if (protectionPausedUntilMillis > nowMillis) {
            return false
        }
        if (rule.bypassUntilMillis > nowMillis) {
            return false
        }
        if (focusTimerBlockingActive && rule.blockApp) {
            return true
        }
        val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val dayActive = DayBits.isDayActive(rule.daysMask, cal.get(Calendar.DAY_OF_WEEK))
        if (!dayActive) return false

        val nowMinutes = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
        return when (AppRuleMode.fromCode(rule.ruleMode)) {
            AppRuleMode.ALWAYS_ALLOW -> false
            AppRuleMode.ALWAYS_BLOCK -> rule.blockApp
            AppRuleMode.ALLOW_WINDOW -> !isWithinWindow(nowMinutes, rule.startMinutes, rule.endMinutes)
            AppRuleMode.BLOCK_WINDOW -> isWithinWindow(nowMinutes, rule.startMinutes, rule.endMinutes)
        }
    }

    fun shouldBlockNotification(
        rule: AppRuleEntity,
        nowMillis: Long,
        strictModeActive: Boolean,
        strictBlockAllNotifications: Boolean,
        protectionPausedUntilMillis: Long
    ): Boolean {
        if (strictModeActive && (strictBlockAllNotifications || rule.blockNotifications)) {
            return true
        }
        if (!rule.blockNotifications) return false
        if (protectionPausedUntilMillis > nowMillis) return false
        if (rule.bypassUntilMillis > nowMillis) return false

        val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val dayActive = DayBits.isDayActive(rule.daysMask, cal.get(Calendar.DAY_OF_WEEK))
        if (!dayActive) return false

        val nowMinutes = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
        return when (AppRuleMode.fromCode(rule.ruleMode)) {
            AppRuleMode.ALWAYS_ALLOW -> rule.blockNotifications
            AppRuleMode.ALWAYS_BLOCK -> true
            AppRuleMode.ALLOW_WINDOW -> !isWithinWindow(nowMinutes, rule.startMinutes, rule.endMinutes)
            AppRuleMode.BLOCK_WINDOW -> isWithinWindow(nowMinutes, rule.startMinutes, rule.endMinutes)
        }
    }

    fun describeStatus(
        rule: AppRuleEntity,
        nowMillis: Long,
        strictModeActive: Boolean,
        protectionPausedUntilMillis: Long,
        focusTimerBlockingActive: Boolean
    ): Pair<String, Boolean> {
        if (strictModeActive && (rule.blockApp || rule.lockedInStrictMode)) {
            return "Strict Locked" to true
        }
        if (protectionPausedUntilMillis > nowMillis && rule.blockApp) {
            return "Paused" to false
        }
        if (rule.bypassUntilMillis > nowMillis && rule.blockApp) {
            val mins = ((rule.bypassUntilMillis - nowMillis) / 60_000L).coerceAtLeast(1)
            return "Unlocked ${mins}m" to false
        }
        val mode = AppRuleMode.fromCode(rule.ruleMode)
        val blockedNow = shouldBlockApp(
            rule = rule,
            nowMillis = nowMillis,
            strictModeActive = strictModeActive,
            protectionPausedUntilMillis = protectionPausedUntilMillis,
            focusTimerBlockingActive = focusTimerBlockingActive
        )
        return when (mode) {
            AppRuleMode.ALWAYS_ALLOW -> (if (rule.blockNotifications) "Alerts Muted" else "Open") to false
            AppRuleMode.ALWAYS_BLOCK -> (if (blockedNow) "Blocked" else "Open") to blockedNow
            AppRuleMode.ALLOW_WINDOW -> {
                val range = formatWindowRange(rule.startMinutes, rule.endMinutes)
                (if (blockedNow) "Closed • Opens $range" else "Open • $range") to blockedNow
            }
            AppRuleMode.BLOCK_WINDOW -> {
                val range = formatWindowRange(rule.startMinutes, rule.endMinutes)
                (if (blockedNow) "Blocked • $range" else "Open • Blocks $range") to blockedNow
            }
        }
    }

    fun formatDurationMillis(millis: Long): String {
        val totalSeconds = (millis.coerceAtLeast(0L)) / 1000L
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        return if (hours > 0) {
            String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.US, "%02d:%02d", minutes, seconds)
        }
    }
}
