package com.example.system

import android.app.PendingIntent
import android.app.Service
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.FocusLockApp
import com.example.MainActivity
import com.example.R
import com.example.data.TimeWindowEvaluator
import com.example.ui.shield.BlockShieldActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class AppMonitorService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var monitorJob: Job? = null
    private var lastShieldedPackage: String? = null
    private var lastShieldTimestamp: Long = 0L

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        NotificationHelper.createChannels(this)
        startForegroundSafely()
        if (monitorJob?.isActive != true) {
            monitorJob = scope.launch { monitorLoop() }
        }
        return START_STICKY
    }

    private fun startForegroundSafely() {
        val openPi = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(this, NotificationHelper.CHANNEL_MONITOR)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("FocusLock Protection Active")
            .setContentText("Monitoring scheduled app windows and focus mode")
            .setOngoing(true)
            .setContentIntent(openPi)
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NotificationHelper.MONITOR_NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NotificationHelper.MONITOR_NOTIFICATION_ID, notification)
        }
    }

    private suspend fun monitorLoop() {
        val app = applicationContext as? FocusLockApp ?: return
        while (scope.isActive) {
            delay(1_500L)
            try {
                app.repository.preferences.checkAndReleaseExpiredStrictMode()
                if (!NotificationHelper.hasUsageStatsAccess(this)) continue

                val prefs = app.repository.preferences.getSettingsOnce()
                val now = System.currentTimeMillis()
                val strictActive = prefs.isStrictActive(now)
                val timerBlocking = prefs.isTimerBlockingActive(now)
                val rules = app.repository.getAllRulesOnce()

                val hasActiveMonitoringNeed = strictActive || timerBlocking || rules.any { it.blockApp }
                if (!hasActiveMonitoringNeed) {
                    stopSelf()
                    return
                }

                val fgPackage = detectForegroundPackage(now) ?: continue
                if (fgPackage == packageName) continue

                val rule = rules.firstOrNull { it.packageName == fgPackage } ?: continue
                val shouldBlock = TimeWindowEvaluator.shouldBlockApp(
                    rule = rule,
                    nowMillis = now,
                    strictModeActive = strictActive,
                    protectionPausedUntilMillis = prefs.protectionPausedUntilMillis,
                    focusTimerBlockingActive = timerBlocking
                )

                if (shouldBlock && (fgPackage != lastShieldedPackage || now - lastShieldTimestamp > 2_500L)) {
                    lastShieldedPackage = fgPackage
                    lastShieldTimestamp = now
                    val (statusText, _) = TimeWindowEvaluator.describeStatus(
                        rule = rule,
                        nowMillis = now,
                        strictModeActive = strictActive,
                        protectionPausedUntilMillis = prefs.protectionPausedUntilMillis,
                        focusTimerBlockingActive = timerBlocking
                    )
                    BlockShieldActivity.launch(
                        context = this,
                        packageName = rule.packageName,
                        appName = rule.appName,
                        reason = statusText,
                        isStrictLocked = strictActive,
                        isPreview = false
                    )
                }
            } catch (_: Exception) {
                // Keep monitoring loop resilient
            }
        }
    }

    private fun detectForegroundPackage(nowMillis: Long): String? {
        val usm = getSystemService(UsageStatsManager::class.java) ?: return null
        val events = usm.queryEvents(nowMillis - 10_000L, nowMillis)
        val event = UsageEvents.Event()
        var latestPackage: String? = null
        var latestTime = 0L
        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            @Suppress("DEPRECATION")
            val isForeground = event.eventType == UsageEvents.Event.ACTIVITY_RESUMED ||
                event.eventType == UsageEvents.Event.MOVE_TO_FOREGROUND
            if (isForeground && event.timeStamp >= latestTime) {
                latestTime = event.timeStamp
                latestPackage = event.packageName
            }
        }
        return latestPackage
    }

    override fun onDestroy() {
        super.onDestroy()
        scope.cancel()
    }

    companion object {
        fun syncState(context: Context) {
            if (!NotificationHelper.hasUsageStatsAccess(context)) return
            val app = context.applicationContext as? FocusLockApp ?: return
            CoroutineScope(Dispatchers.IO).launch {
                val prefs = app.repository.preferences.getSettingsOnce()
                val now = System.currentTimeMillis()
                val needed = prefs.isStrictActive(now) ||
                    prefs.isTimerBlockingActive(now) ||
                    app.repository.getAllRulesOnce().any { it.blockApp }
                val intent = Intent(context, AppMonitorService::class.java)
                try {
                    if (needed) {
                        ContextCompat.startForegroundService(context, intent)
                    } else {
                        context.stopService(intent)
                    }
                } catch (_: Exception) {
                    // Android 12+ background FGS restrictions handled gracefully
                }
            }
        }
    }
}
