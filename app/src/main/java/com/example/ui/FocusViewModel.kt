package com.example.ui

import android.app.Application
import android.widget.Toast
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.FocusLockApp
import com.example.data.AlarmEntity
import com.example.data.AppRuleEntity
import com.example.data.AppRuleMode
import com.example.data.FocusModeType
import com.example.data.FocusSessionEntity
import com.example.data.FocusSettings
import com.example.data.InstalledAppInfo
import com.example.data.PasswordHasher
import com.example.data.SilencedNotificationEntity
import com.example.data.TaskEntity
import com.example.data.TaskFrequency
import com.example.data.TaskPeriodHelper
import com.example.data.ThemeOption
import com.example.system.AlarmScheduler
import com.example.system.AppMonitorService
import com.example.system.ClapSoundPlayer
import com.example.system.NotificationHelper
import com.example.system.SystemPermissionsStatus
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class MainUiState(
    val settings: FocusSettings = FocusSettings(),
    val tasks: List<TaskEntity> = emptyList(),
    val rules: List<AppRuleEntity> = emptyList(),
    val installedApps: List<InstalledAppInfo> = emptyList(),
    val appsLoading: Boolean = true,
    val alarms: List<AlarmEntity> = emptyList(),
    val silencedNotifications: List<SilencedNotificationEntity> = emptyList(),
    val recentSessions: List<FocusSessionEntity> = emptyList(),
    val todaySilencedCount: Int = 0,
    val todayFocusMinutes: Int = 0,
    val permissions: SystemPermissionsStatus = SystemPermissionsStatus(),
    val nowMillis: Long = System.currentTimeMillis()
) {
    val strictActive: Boolean get() = settings.isStrictActive(nowMillis)
    val strictRemainingMillis: Long
        get() = (settings.strictModeEndMillis - nowMillis).coerceAtLeast(0L)
    val protectionPaused: Boolean get() = settings.protectionPausedUntilMillis > nowMillis
    val pausedRemainingMillis: Long
        get() = (settings.protectionPausedUntilMillis - nowMillis).coerceAtLeast(0L)
    val timerRemainingMillis: Long
        get() = if (settings.timerRunning) {
            (settings.timerEndMillis - nowMillis).coerceAtLeast(0L)
        } else {
            settings.timerPausedRemainingMillis.coerceAtLeast(0L)
        }
    val blockedAppsCount: Int get() = rules.count { it.blockApp }
    val mutedAppsCount: Int get() = rules.count { it.blockNotifications }
    val completedTasksCount: Int
        get() = tasks.count { TaskPeriodHelper.isCompletedForCurrentPeriod(it, nowMillis) }
    val pendingTasksCount: Int
        get() = tasks.count { !TaskPeriodHelper.isCompletedForCurrentPeriod(it, nowMillis) }
    val highPriorityPendingCount: Int
        get() = tasks.count { !TaskPeriodHelper.isCompletedForCurrentPeriod(it, nowMillis) && it.priority == 0 }
    val dailyTasksCount: Int get() = tasks.count { it.frequency == TaskFrequency.DAILY.code }
    val dailyCompletedCount: Int
        get() = tasks.count {
            it.frequency == TaskFrequency.DAILY.code && TaskPeriodHelper.isCompletedForCurrentPeriod(it, nowMillis)
        }
    val monthlyTasksCount: Int get() = tasks.count { it.frequency == TaskFrequency.MONTHLY.code }
    val monthlyCompletedCount: Int
        get() = tasks.count {
            it.frequency == TaskFrequency.MONTHLY.code && TaskPeriodHelper.isCompletedForCurrentPeriod(it, nowMillis)
        }
}

class FocusViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as FocusLockApp
    private val repo = app.repository

    private val _installedApps = MutableStateFlow<List<InstalledAppInfo>>(emptyList())
    private val _appsLoading = MutableStateFlow(true)
    private val _permissions = MutableStateFlow(NotificationHelper.getPermissionsStatus(application))
    private val _nowMillis = MutableStateFlow(System.currentTimeMillis())
    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()
    private val _celebrationMessage = MutableStateFlow<String?>(null)
    val celebrationMessage: StateFlow<String?> = _celebrationMessage.asStateFlow()

    private val coreDataFlow = combine(
        repo.settings,
        repo.allTasks,
        repo.allRules,
        repo.allAlarms,
        repo.recentSilenced
    ) { settings, tasks, rules, alarms, silenced ->
        CoreData(settings, tasks, rules, alarms, silenced)
    }

    private val statsFlow = combine(
        repo.recentSessions,
        repo.observeTodaySilencedCount(),
        repo.observeTodayFocusMinutes(),
        _installedApps,
        _appsLoading
    ) { sessions, silencedCount, focusMinutes, apps, loading ->
        StatsData(sessions, silencedCount, focusMinutes, apps, loading)
    }

    val uiState: StateFlow<MainUiState> = combine(
        coreDataFlow,
        statsFlow,
        _permissions,
        _nowMillis
    ) { core, stats, perms, now ->
        MainUiState(
            settings = core.settings,
            tasks = core.tasks,
            rules = core.rules,
            installedApps = stats.installedApps,
            appsLoading = stats.appsLoading,
            alarms = core.alarms,
            silencedNotifications = core.silenced,
            recentSessions = stats.sessions,
            todaySilencedCount = stats.todaySilencedCount,
            todayFocusMinutes = stats.todayFocusMinutes,
            permissions = perms,
            nowMillis = now
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MainUiState(permissions = NotificationHelper.getPermissionsStatus(application))
    )

    init {
        loadInstalledApps()
        startTicker()
    }

    private fun startTicker() {
        viewModelScope.launch {
            while (true) {
                val now = System.currentTimeMillis()
                _nowMillis.value = now
                val currentSettings = uiState.value.settings
                if (currentSettings.focusMode == FocusModeType.STRICT &&
                    currentSettings.strictModeEndMillis in 1..now
                ) {
                    repo.preferences.checkAndReleaseExpiredStrictMode()
                    AppMonitorService.syncState(app)
                    emitMessage("Strict Mode ended. Normal Mode restored.")
                }
                if (currentSettings.timerRunning && currentSettings.timerEndMillis in 1..now) {
                    completeTimerAutomatically(currentSettings)
                }
                delay(1_000L)
            }
        }
    }

    private suspend fun completeTimerAutomatically(settings: FocusSettings) {
        val durationMin = ((settings.timerTotalMillis) / 60_000L).toInt().coerceAtLeast(1)
        repo.recordFocusSession(
            taskTitle = settings.timerLabel,
            durationMinutes = durationMin,
            mode = if (settings.isStrictActive()) FocusModeType.STRICT else FocusModeType.NORMAL
        )
        repo.preferences.updateTimerState(
            running = false,
            endMillis = 0L,
            totalMillis = settings.timerTotalMillis,
            pausedRemainingMillis = settings.timerTotalMillis,
            label = settings.timerLabel,
            blockApps = settings.timerBlockApps
        )
        AppMonitorService.syncState(app)
        emitMessage("Focus timer complete! Logged ${durationMin}m.")
    }

    fun loadInstalledApps() {
        viewModelScope.launch {
            _appsLoading.value = true
            _installedApps.value = repo.installedAppsProvider.loadLaunchableApps()
            _appsLoading.value = false
        }
    }

    fun refreshPermissions() {
        _permissions.value = NotificationHelper.getPermissionsStatus(app)
        AppMonitorService.syncState(app)
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    fun clearCelebration() {
        _celebrationMessage.value = null
    }

    private fun emitMessage(message: String) {
        _snackbarMessage.value = message
    }

    // ---- Tasks ----
    fun saveTask(task: TaskEntity) {
        viewModelScope.launch {
            val id = if (task.id == 0L) {
                repo.insertTask(task)
            } else {
                repo.updateTask(task)
                task.id
            }
            val saved = task.copy(id = id)
            AlarmScheduler.scheduleTaskReminder(app, saved)
            emitMessage(if (task.id == 0L) "Task scheduled" else "Task updated")
        }
    }

    fun toggleTaskCompleted(task: TaskEntity) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val freq = TaskFrequency.fromCode(task.frequency)
            val alreadyDone = TaskPeriodHelper.isCompletedForCurrentPeriod(task, now)
            val newCompleted = !alreadyDone

            val updated = when (freq) {
                TaskFrequency.ONCE -> task.copy(
                    isCompleted = newCompleted,
                    lastCompletedPeriod = if (newCompleted) "once" else "",
                    totalCompletions = if (newCompleted) task.totalCompletions + 1 else (task.totalCompletions - 1).coerceAtLeast(0)
                )
                TaskFrequency.DAILY, TaskFrequency.MONTHLY -> task.copy(
                    isCompleted = false,
                    lastCompletedPeriod = if (newCompleted) TaskPeriodHelper.currentPeriodKey(freq, now) else "",
                    totalCompletions = if (newCompleted) task.totalCompletions + 1 else (task.totalCompletions - 1).coerceAtLeast(0)
                )
            }
            repo.updateTask(updated)
            AlarmScheduler.scheduleTaskReminder(app, updated)

            if (newCompleted) {
                val clapEnabled = uiState.value.settings.clapSoundEnabled
                if (clapEnabled) {
                    ClapSoundPlayer.playApplause(app, withHaptic = true)
                }
                _celebrationMessage.value = com.example.ui.components.VibeCopy.pickWinMessage(
                    frequency = freq,
                    count = updated.totalCompletions,
                    title = task.title
                )
            }
        }
    }

    fun setClapSoundEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repo.preferences.setClapSoundEnabled(enabled)
            if (enabled) {
                ClapSoundPlayer.playApplause(app, withHaptic = false)
            }
        }
    }

    fun deleteTask(task: TaskEntity) {
        viewModelScope.launch {
            AlarmScheduler.cancelTaskReminder(app, task.id)
            repo.deleteTask(task)
            emitMessage("Task removed")
        }
    }

    // ---- App Rules & Time Windows ----
    fun saveAppRule(rule: AppRuleEntity) {
        viewModelScope.launch {
            val existing = repo.getRule(rule.packageName)
            val strictActive = uiState.value.strictActive
            if (strictActive && existing != null && (existing.blockApp || existing.blockNotifications)) {
                val weakening = (!rule.blockApp && existing.blockApp) ||
                    (!rule.blockNotifications && existing.blockNotifications) ||
                    (rule.ruleMode == AppRuleMode.ALWAYS_ALLOW.code && existing.ruleMode != AppRuleMode.ALWAYS_ALLOW.code)
                if (weakening) {
                    emitMessage("Strict Mode active — rules cannot be loosened.")
                    return@launch
                }
            }
            repo.upsertRule(rule)
            AppMonitorService.syncState(app)
            emitMessage("Rule saved for ${rule.appName}")
        }
    }

    fun toggleAppBlockDirect(installed: InstalledAppInfo, currentRule: AppRuleEntity?, enable: Boolean) {
        viewModelScope.launch {
            if (!enable && uiState.value.strictActive) {
                emitMessage("Strict Mode active — app blocking is locked.")
                return@launch
            }
            val base = currentRule ?: AppRuleEntity(
                packageName = installed.packageName,
                appName = installed.appName,
                ruleMode = AppRuleMode.ALWAYS_BLOCK.code
            )
            val updated = base.copy(
                blockApp = enable,
                ruleMode = if (enable && base.ruleMode == AppRuleMode.ALWAYS_ALLOW.code) {
                    AppRuleMode.ALWAYS_BLOCK.code
                } else {
                    base.ruleMode
                },
                bypassUntilMillis = if (enable) 0L else base.bypassUntilMillis
            )
            repo.upsertRule(updated)
            AppMonitorService.syncState(app)
        }
    }

    fun toggleNotificationBlockDirect(installed: InstalledAppInfo, currentRule: AppRuleEntity?, enable: Boolean) {
        viewModelScope.launch {
            if (!enable && uiState.value.strictActive) {
                emitMessage("Strict Mode active — notification blocking is locked.")
                return@launch
            }
            val base = currentRule ?: AppRuleEntity(
                packageName = installed.packageName,
                appName = installed.appName
            )
            repo.upsertRule(base.copy(blockNotifications = enable))
            if (enable && !uiState.value.permissions.notificationListener) {
                emitMessage("Grant Notification Access to silence alerts.")
            }
        }
    }

    fun bypassAppTemporarily(packageName: String, minutes: Int? = null) {
        viewModelScope.launch {
            if (uiState.value.strictActive) {
                emitMessage("Bypass disabled during Strict Mode.")
                return@launch
            }
            val durationMin = minutes ?: uiState.value.settings.bypassMinutesDefault
            repo.setBypassUntil(packageName, System.currentTimeMillis() + durationMin * 60_000L)
            emitMessage("Unlocked for $durationMin min")
        }
    }

    fun clearSilencedLog() {
        viewModelScope.launch {
            repo.clearSilencedLog()
            emitMessage("Notification log cleared")
        }
    }

    // ---- Alarms ----
    fun saveAlarm(alarm: AlarmEntity) {
        viewModelScope.launch {
            val id = if (alarm.id == 0L) {
                repo.insertAlarm(alarm)
            } else {
                repo.updateAlarm(alarm)
                alarm.id
            }
            val saved = alarm.copy(id = id)
            AlarmScheduler.scheduleAlarm(app, saved)
            emitMessage(if (alarm.id == 0L) "Alarm set" else "Alarm updated")
        }
    }

    fun toggleAlarm(alarm: AlarmEntity) {
        viewModelScope.launch {
            val updated = alarm.copy(enabled = !alarm.enabled)
            repo.updateAlarm(updated)
            AlarmScheduler.scheduleAlarm(app, updated)
        }
    }

    fun deleteAlarm(alarm: AlarmEntity) {
        viewModelScope.launch {
            AlarmScheduler.cancelAlarm(app, alarm)
            repo.deleteAlarm(alarm)
            emitMessage("Alarm deleted")
        }
    }

    // ---- Focus Timer ----
    fun selectTimerPreset(minutes: Int, label: String? = null) {
        viewModelScope.launch {
            val s = uiState.value.settings
            if (s.timerRunning) return@launch
            val total = minutes.coerceIn(1, 240) * 60_000L
            repo.preferences.updateTimerState(
                running = false,
                endMillis = 0L,
                totalMillis = total,
                pausedRemainingMillis = total,
                label = label ?: s.timerLabel,
                blockApps = s.timerBlockApps
            )
        }
    }

    fun setTimerLabelAndFocus(label: String, minutes: Int = 25) {
        viewModelScope.launch {
            val total = minutes.coerceIn(1, 240) * 60_000L
            val s = uiState.value.settings
            repo.preferences.updateTimerState(
                running = false,
                endMillis = 0L,
                totalMillis = total,
                pausedRemainingMillis = total,
                label = label,
                blockApps = s.timerBlockApps
            )
        }
    }

    fun toggleTimerBlockApps(block: Boolean) {
        viewModelScope.launch {
            val s = uiState.value.settings
            if (!block && uiState.value.strictActive) {
                emitMessage("Strict Mode keeps apps locked.")
                return@launch
            }
            repo.preferences.updateTimerState(
                running = s.timerRunning,
                endMillis = s.timerEndMillis,
                totalMillis = s.timerTotalMillis,
                pausedRemainingMillis = s.timerPausedRemainingMillis,
                label = s.timerLabel,
                blockApps = block
            )
            AppMonitorService.syncState(app)
        }
    }

    fun startOrResumeTimer() {
        viewModelScope.launch {
            val s = uiState.value.settings
            val remaining = s.timerPausedRemainingMillis.takeIf { it > 0L } ?: s.timerTotalMillis
            val end = System.currentTimeMillis() + remaining
            repo.preferences.updateTimerState(
                running = true,
                endMillis = end,
                totalMillis = s.timerTotalMillis,
                pausedRemainingMillis = remaining,
                label = s.timerLabel,
                blockApps = s.timerBlockApps
            )
            AlarmScheduler.scheduleTimerComplete(app, end, s.timerLabel)
            AppMonitorService.syncState(app)
        }
    }

    fun pauseTimer() {
        viewModelScope.launch {
            val s = uiState.value.settings
            if (!s.timerRunning) return@launch
            if (uiState.value.strictActive && s.timerBlockApps) {
                emitMessage("Strict Mode is locked — timer stays active.")
                return@launch
            }
            val remaining = (s.timerEndMillis - System.currentTimeMillis()).coerceAtLeast(1_000L)
            repo.preferences.updateTimerState(
                running = false,
                endMillis = 0L,
                totalMillis = s.timerTotalMillis,
                pausedRemainingMillis = remaining,
                label = s.timerLabel,
                blockApps = s.timerBlockApps
            )
            AlarmScheduler.cancelTimerComplete(app)
            AppMonitorService.syncState(app)
        }
    }

    fun resetTimer() {
        viewModelScope.launch {
            val s = uiState.value.settings
            if (uiState.value.strictActive && s.timerRunning) {
                emitMessage("Cannot reset timer during Strict Mode.")
                return@launch
            }
            repo.preferences.updateTimerState(
                running = false,
                endMillis = 0L,
                totalMillis = s.timerTotalMillis,
                pausedRemainingMillis = s.timerTotalMillis,
                label = s.timerLabel,
                blockApps = s.timerBlockApps
            )
            AlarmScheduler.cancelTimerComplete(app)
            AppMonitorService.syncState(app)
        }
    }

    fun finishTimerEarly() {
        viewModelScope.launch {
            val s = uiState.value.settings
            if (uiState.value.strictActive) {
                emitMessage("Cannot end early during Strict Mode.")
                return@launch
            }
            val elapsedMillis = (s.timerTotalMillis - uiState.value.timerRemainingMillis).coerceAtLeast(60_000L)
            val elapsedMin = (elapsedMillis / 60_000L).toInt().coerceAtLeast(1)
            repo.recordFocusSession(s.timerLabel, elapsedMin, FocusModeType.NORMAL)
            repo.preferences.updateTimerState(
                running = false,
                endMillis = 0L,
                totalMillis = s.timerTotalMillis,
                pausedRemainingMillis = s.timerTotalMillis,
                label = s.timerLabel,
                blockApps = s.timerBlockApps
            )
            AlarmScheduler.cancelTimerComplete(app)
            AppMonitorService.syncState(app)
            emitMessage("Session saved (${elapsedMin}m)")
        }
    }

    // ---- Security / Normal & Strict Modes ----
    fun verifyPassword(input: String): Boolean {
        val s = uiState.value.settings
        if (!s.hasPassword) return true
        return PasswordHasher.verify(input, s.passwordHash, s.passwordSalt)
    }

    fun savePassword(newPassword: String) {
        viewModelScope.launch {
            if (newPassword.length < 4) {
                emitMessage("Password must be at least 4 characters.")
                return@launch
            }
            repo.preferences.setPassword(newPassword)
            emitMessage("Bypass password updated")
        }
    }

    fun removePassword() {
        viewModelScope.launch {
            if (uiState.value.strictActive) {
                emitMessage("Locked during Strict Mode.")
                return@launch
            }
            repo.preferences.clearPassword()
            emitMessage("Bypass password removed")
        }
    }

    fun setBypassMinutesDefault(minutes: Int) {
        viewModelScope.launch {
            repo.preferences.setBypassMinutesDefault(minutes)
        }
    }

    fun pauseProtection(minutes: Int) {
        viewModelScope.launch {
            if (uiState.value.strictActive) {
                emitMessage("Cannot pause protection in Strict Mode.")
                return@launch
            }
            repo.preferences.setProtectionPausedUntil(System.currentTimeMillis() + minutes * 60_000L)
            emitMessage("Protection paused for $minutes min")
        }
    }

    fun resumeProtectionNow() {
        viewModelScope.launch {
            repo.preferences.setProtectionPausedUntil(0L)
            AppMonitorService.syncState(app)
            emitMessage("Protection resumed")
        }
    }

    fun setStrictBlockAllNotifications(blockAll: Boolean) {
        viewModelScope.launch {
            if (uiState.value.strictActive && !blockAll) {
                emitMessage("Cannot change during active Strict Mode.")
                return@launch
            }
            repo.preferences.setStrictBlockAllNotifications(blockAll)
        }
    }

    fun startStrictMode(durationMinutes: Int, blockAllNotifications: Boolean) {
        viewModelScope.launch {
            val safeDuration = durationMinutes.coerceIn(5, 24 * 60)
            repo.preferences.startStrictMode(safeDuration * 60_000L, blockAllNotifications)
            AppMonitorService.syncState(app)
            val msg = if (safeDuration >= 60) {
                "Strict Mode locked for ${safeDuration / 60}h ${safeDuration % 60}m"
            } else {
                "Strict Mode locked for ${safeDuration}m"
            }
            Toast.makeText(app, msg, Toast.LENGTH_SHORT).show()
            emitMessage(msg)
        }
    }

    fun setThemeOption(theme: ThemeOption) {
        viewModelScope.launch {
            repo.preferences.setThemeOption(theme)
        }
    }

    private data class CoreData(
        val settings: FocusSettings,
        val tasks: List<TaskEntity>,
        val rules: List<AppRuleEntity>,
        val alarms: List<AlarmEntity>,
        val silenced: List<SilencedNotificationEntity>
    )

    private data class StatsData(
        val sessions: List<FocusSessionEntity>,
        val todaySilencedCount: Int,
        val todayFocusMinutes: Int,
        val installedApps: List<InstalledAppInfo>,
        val appsLoading: Boolean
    )
}
