package com.example.data

import android.content.Context
import kotlinx.coroutines.flow.Flow
import java.util.Calendar

class FocusRepository(
    context: Context,
    private val database: AppDatabase,
    val preferences: PreferencesManager,
    val installedAppsProvider: InstalledAppsProvider
) {
    private val appContext = context.applicationContext
    private val taskDao = database.taskDao()
    private val appRuleDao = database.appRuleDao()
    private val alarmDao = database.alarmDao()
    private val silencedDao = database.silencedNotificationDao()
    private val sessionDao = database.focusSessionDao()

    val allTasks: Flow<List<TaskEntity>> = taskDao.observeAllTasks()
    val allRules: Flow<List<AppRuleEntity>> = appRuleDao.observeAllRules()
    val allAlarms: Flow<List<AlarmEntity>> = alarmDao.observeAllAlarms()
    val recentSilenced: Flow<List<SilencedNotificationEntity>> = silencedDao.observeRecent()
    val recentSessions: Flow<List<FocusSessionEntity>> = sessionDao.observeRecentSessions()
    val settings: Flow<FocusSettings> = preferences.settingsFlow

    fun observeTodaySilencedCount(): Flow<Int> = silencedDao.observeCountSince(startOfTodayMillis())

    fun observeTodayFocusMinutes(): Flow<Int> = sessionDao.observeTotalMinutesSince(startOfTodayMillis())

    suspend fun insertTask(task: TaskEntity): Long = taskDao.insertTask(task)
    suspend fun updateTask(task: TaskEntity) = taskDao.updateTask(task)
    suspend fun deleteTask(task: TaskEntity) = taskDao.deleteTask(task)
    suspend fun getTaskById(id: Long): TaskEntity? = taskDao.getTaskById(id)
    suspend fun setTaskCompleted(id: Long, completed: Boolean) = taskDao.setTaskCompleted(id, completed)
    suspend fun getUpcomingReminders(): List<TaskEntity> = taskDao.getUpcomingReminders(System.currentTimeMillis())

    suspend fun upsertRule(rule: AppRuleEntity) = appRuleDao.upsertRule(rule)
    suspend fun getAllRulesOnce(): List<AppRuleEntity> = appRuleDao.getAllRulesOnce()
    suspend fun getRule(packageName: String): AppRuleEntity? = appRuleDao.getRule(packageName)
    suspend fun setBypassUntil(packageName: String, untilMillis: Long) =
        appRuleDao.setBypassUntil(packageName, untilMillis)
    suspend fun deleteRule(packageName: String) = appRuleDao.deleteRule(packageName)

    suspend fun logSilencedNotification(packageName: String, title: String, text: String) {
        val label = installedAppsProvider.getAppLabel(packageName)
        silencedDao.insert(
            SilencedNotificationEntity(
                packageName = packageName,
                appName = label,
                title = title,
                text = text,
                timestampMillis = System.currentTimeMillis()
            )
        )
        appRuleDao.incrementSilencedCount(packageName)
    }

    suspend fun clearSilencedLog() = silencedDao.clearAll()

    suspend fun insertAlarm(alarm: AlarmEntity): Long = alarmDao.insertAlarm(alarm)
    suspend fun updateAlarm(alarm: AlarmEntity) = alarmDao.updateAlarm(alarm)
    suspend fun deleteAlarm(alarm: AlarmEntity) = alarmDao.deleteAlarm(alarm)
    suspend fun getEnabledAlarms(): List<AlarmEntity> = alarmDao.getEnabledAlarms()
    suspend fun getAlarmById(id: Long): AlarmEntity? = alarmDao.getAlarmById(id)

    suspend fun recordFocusSession(taskTitle: String, durationMinutes: Int, mode: FocusModeType) {
        sessionDao.insertSession(
            FocusSessionEntity(
                taskTitle = taskTitle.ifBlank { "Focus Session" },
                durationMinutes = durationMinutes.coerceAtLeast(1),
                mode = mode.code,
                startedAtMillis = System.currentTimeMillis(),
                completed = true
            )
        )
    }

    private fun startOfTodayMillis(): Long {
        val cal = Calendar.getInstance()
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }
}
