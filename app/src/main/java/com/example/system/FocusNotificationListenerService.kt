package com.example.system

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.example.FocusLockApp
import com.example.data.TimeWindowEvaluator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class FocusNotificationListenerService : NotificationListenerService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        sbn ?: return
        val pkg = sbn.packageName ?: return
        if (pkg == packageName) return
        // Do not suppress ongoing system/call notifications like phone calls or alarms
        if (sbn.isOngoing) return

        val app = applicationContext as? FocusLockApp ?: return
        scope.launch {
            val prefs = app.repository.preferences.getSettingsOnce()
            val now = System.currentTimeMillis()
            val strictActive = prefs.isStrictActive(now)
            val rule = app.repository.getRule(pkg)

            val shouldSilence = when {
                strictActive && prefs.strictBlockAllNotifications -> true
                rule != null -> TimeWindowEvaluator.shouldBlockNotification(
                    rule = rule,
                    nowMillis = now,
                    strictModeActive = strictActive,
                    strictBlockAllNotifications = prefs.strictBlockAllNotifications,
                    protectionPausedUntilMillis = prefs.protectionPausedUntilMillis
                )
                else -> false
            }

            if (shouldSilence) {
                try {
                    cancelNotification(sbn.key)
                } catch (_: Exception) {
                    // Listener might have been disconnected
                }
                val extras = sbn.notification?.extras
                val title = extras?.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
                val text = extras?.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()
                app.repository.logSilencedNotification(
                    packageName = pkg,
                    title = title.ifBlank { "Silenced notification" },
                    text = text
                )
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        scope.cancel()
    }
}
