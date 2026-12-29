package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "tasks")
data class TaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val notes: String = "",
    val priority: Int = TaskPriority.MEDIUM.level,
    val category: String = "Study",
    val scheduledAtMillis: Long = System.currentTimeMillis(),
    val hasReminder: Boolean = true,
    val isCompleted: Boolean = false,
    val frequency: Int = TaskFrequency.ONCE.code,
    val dayOfMonth: Int = 1,
    val lastCompletedPeriod: String = "",
    val totalCompletions: Int = 0,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "app_rules")
data class AppRuleEntity(
    @PrimaryKey val packageName: String,
    val appName: String,
    val blockApp: Boolean = false,
    val blockNotifications: Boolean = false,
    val ruleMode: Int = AppRuleMode.ALWAYS_ALLOW.code,
    val startMinutes: Int = 22 * 60, // Default 10:00 PM
    val endMinutes: Int = 2 * 60,    // Default 2:00 AM (overnight example!)
    val daysMask: Int = DayBits.ALL,
    val lockedInStrictMode: Boolean = true,
    val bypassUntilMillis: Long = 0L,
    val silencedCount: Int = 0
)

@Entity(tableName = "alarms")
data class AlarmEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val hour: Int = 6,
    val minute: Int = 30,
    val label: String = "Study Alarm",
    val enabled: Boolean = true,
    val daysMask: Int = DayBits.ALL,
    val vibrate: Boolean = true,
    val autoStartFocusMinutes: Int = 0,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "silenced_notifications")
data class SilencedNotificationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val packageName: String,
    val appName: String,
    val title: String,
    val text: String,
    val timestampMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "focus_sessions")
data class FocusSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val taskTitle: String,
    val durationMinutes: Int,
    val mode: String,
    val startedAtMillis: Long = System.currentTimeMillis(),
    val completed: Boolean = true
)
