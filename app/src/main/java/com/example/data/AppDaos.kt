package com.example.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskDao {
    @Query("SELECT * FROM tasks ORDER BY isCompleted ASC, priority ASC, scheduledAtMillis ASC")
    fun observeAllTasks(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE hasReminder = 1 AND ((frequency = 0 AND isCompleted = 0 AND scheduledAtMillis > :nowMillis) OR frequency != 0)")
    suspend fun getUpcomingReminders(nowMillis: Long): List<TaskEntity>

    @Query("SELECT * FROM tasks WHERE id = :id")
    suspend fun getTaskById(id: Long): TaskEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTask(task: TaskEntity): Long

    @Update
    suspend fun updateTask(task: TaskEntity)

    @Delete
    suspend fun deleteTask(task: TaskEntity)

    @Query("UPDATE tasks SET isCompleted = :completed WHERE id = :id")
    suspend fun setTaskCompleted(id: Long, completed: Boolean)
}

@Dao
interface AppRuleDao {
    @Query("SELECT * FROM app_rules ORDER BY blockApp DESC, blockNotifications DESC, appName ASC")
    fun observeAllRules(): Flow<List<AppRuleEntity>>

    @Query("SELECT * FROM app_rules")
    suspend fun getAllRulesOnce(): List<AppRuleEntity>

    @Query("SELECT * FROM app_rules WHERE packageName = :packageName")
    suspend fun getRule(packageName: String): AppRuleEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRule(rule: AppRuleEntity)

    @Query("UPDATE app_rules SET bypassUntilMillis = :untilMillis WHERE packageName = :packageName")
    suspend fun setBypassUntil(packageName: String, untilMillis: Long)

    @Query("UPDATE app_rules SET silencedCount = silencedCount + 1 WHERE packageName = :packageName")
    suspend fun incrementSilencedCount(packageName: String)

    @Query("DELETE FROM app_rules WHERE packageName = :packageName")
    suspend fun deleteRule(packageName: String)
}

@Dao
interface AlarmDao {
    @Query("SELECT * FROM alarms ORDER BY hour ASC, minute ASC")
    fun observeAllAlarms(): Flow<List<AlarmEntity>>

    @Query("SELECT * FROM alarms WHERE enabled = 1")
    suspend fun getEnabledAlarms(): List<AlarmEntity>

    @Query("SELECT * FROM alarms WHERE id = :id")
    suspend fun getAlarmById(id: Long): AlarmEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAlarm(alarm: AlarmEntity): Long

    @Update
    suspend fun updateAlarm(alarm: AlarmEntity)

    @Delete
    suspend fun deleteAlarm(alarm: AlarmEntity)
}

@Dao
interface SilencedNotificationDao {
    @Query("SELECT * FROM silenced_notifications ORDER BY timestampMillis DESC LIMIT 100")
    fun observeRecent(): Flow<List<SilencedNotificationEntity>>

    @Query("SELECT COUNT(*) FROM silenced_notifications WHERE timestampMillis >= :sinceMillis")
    fun observeCountSince(sinceMillis: Long): Flow<Int>

    @Insert
    suspend fun insert(entry: SilencedNotificationEntity)

    @Query("DELETE FROM silenced_notifications")
    suspend fun clearAll()
}

@Dao
interface FocusSessionDao {
    @Query("SELECT * FROM focus_sessions ORDER BY startedAtMillis DESC LIMIT 50")
    fun observeRecentSessions(): Flow<List<FocusSessionEntity>>

    @Query("SELECT COALESCE(SUM(durationMinutes), 0) FROM focus_sessions WHERE completed = 1 AND startedAtMillis >= :sinceMillis")
    fun observeTotalMinutesSince(sinceMillis: Long): Flow<Int>

    @Insert
    suspend fun insertSession(session: FocusSessionEntity): Long
}
