package com.example.ui.shield

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.FocusLockApp
import com.example.R
import com.example.data.FocusSettings
import com.example.data.PasswordHasher
import com.example.data.TimeWindowEvaluator
import com.example.ui.components.LockInBackdrop
import com.example.ui.components.PasswordVerifyDialog
import com.example.ui.components.VibeCopy
import com.example.ui.theme.FocusTheme
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MyApplicationTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class BlockShieldActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val blockedPkg = intent.getStringExtra(EXTRA_PACKAGE_NAME).orEmpty()
        val appName = intent.getStringExtra(EXTRA_APP_NAME).orEmpty().ifBlank { "This app" }
        val reason = intent.getStringExtra(EXTRA_REASON).orEmpty().ifBlank { "Blocked by your focus schedule" }
        val isPreview = intent.getBooleanExtra(EXTRA_IS_PREVIEW, false)
        val app = application as FocusLockApp

        setContent {
            var settings by remember { mutableStateOf(FocusSettings()) }
            var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
            var showPasswordDialog by remember { mutableStateOf(false) }

            LaunchedEffect(Unit) {
                app.repository.settings.collect { settings = it }
            }
            LaunchedEffect(Unit) {
                while (true) {
                    nowMillis = System.currentTimeMillis()
                    delay(1_000L)
                }
            }

            val strictLocked = intent.getBooleanExtra(EXTRA_STRICT_LOCKED, false) || settings.isStrictActive(nowMillis)
            val strictRemaining = (settings.strictModeEndMillis - nowMillis).coerceAtLeast(0L)

            BackHandler {
                if (isPreview) finish() else goHomeScreen()
            }

            MyApplicationTheme(themeOption = settings.themeOption) {
                BlockShieldScreen(
                    appName = appName,
                    reason = reason,
                    strictLocked = strictLocked,
                    strictRemainingMillis = strictRemaining,
                    isPreview = isPreview,
                    hasPassword = settings.hasPassword,
                    bypassMinutes = settings.bypassMinutesDefault,
                    onGoHome = {
                        if (isPreview) finish() else goHomeScreen()
                    },
                    onRequestBypass = {
                        if (settings.hasPassword) {
                            showPasswordDialog = true
                        } else if (!isPreview && blockedPkg.isNotBlank()) {
                            grantTemporaryBypass(app, blockedPkg, settings.bypassMinutesDefault)
                        } else {
                            finish()
                        }
                    }
                )

                if (showPasswordDialog) {
                    PasswordVerifyDialog(
                        title = "Unlock $appName",
                        message = "Enter your Normal Mode password to unlock $appName for ${settings.bypassMinutesDefault} minutes.",
                        onVerify = { input ->
                            PasswordHasher.verify(input, settings.passwordHash, settings.passwordSalt)
                        },
                        onSuccess = {
                            showPasswordDialog = false
                            if (!isPreview && blockedPkg.isNotBlank()) {
                                grantTemporaryBypass(app, blockedPkg, settings.bypassMinutesDefault)
                            } else {
                                finish()
                            }
                        },
                        onDismiss = { showPasswordDialog = false }
                    )
                }
            }
        }
    }

    private fun grantTemporaryBypass(app: FocusLockApp, pkg: String, minutes: Int) {
        CoroutineScope(Dispatchers.IO).launch {
            app.repository.setBypassUntil(pkg, System.currentTimeMillis() + minutes * 60_000L)
        }
        finish()
    }

    private fun goHomeScreen() {
        val home = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_HOME)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        startActivity(home)
        finish()
    }

    companion object {
        private const val EXTRA_PACKAGE_NAME = "extra_pkg"
        private const val EXTRA_APP_NAME = "extra_app_name"
        private const val EXTRA_REASON = "extra_reason"
        private const val EXTRA_STRICT_LOCKED = "extra_strict_locked"
        private const val EXTRA_IS_PREVIEW = "extra_is_preview"

        fun launch(
            context: Context,
            packageName: String,
            appName: String,
            reason: String,
            isStrictLocked: Boolean,
            isPreview: Boolean
        ) {
            val intent = Intent(context, BlockShieldActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                putExtra(EXTRA_PACKAGE_NAME, packageName)
                putExtra(EXTRA_APP_NAME, appName)
                putExtra(EXTRA_REASON, reason)
                putExtra(EXTRA_STRICT_LOCKED, isStrictLocked)
                putExtra(EXTRA_IS_PREVIEW, isPreview)
            }
            context.startActivity(intent)
        }
    }
}

@Composable
private fun BlockShieldScreen(
    appName: String,
    reason: String,
    strictLocked: Boolean,
    strictRemainingMillis: Long,
    isPreview: Boolean,
    hasPassword: Boolean,
    bypassMinutes: Int,
    onGoHome: () -> Unit,
    onRequestBypass: () -> Unit
) {
    val imageRes = if (strictLocked) R.drawable.img_strict_shield_1798546526145 else R.drawable.img_lockin_mascot_1798546975304
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(imageRes)
    } else null
    val focusColors = FocusTheme.colors
    val roastLine = remember(appName) { VibeCopy.pickShieldRoast(appName) }

    LockInBackdrop {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 440.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            AsyncImage(
                model = imageRes,
                contentDescription = stringResource(R.string.cd_strict_shield),
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(185.dp)
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(36.dp))
            )

            Surface(
                shape = RoundedCornerShape(50),
                color = if (strictLocked) focusColors.strictContainer else MaterialTheme.colorScheme.primaryContainer
            ) {
                Text(
                    text = if (strictLocked) "STRICT MODE • NO CAP" else if (isPreview) "SHIELD PREVIEW" else "LOCKED IN ZONE",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (strictLocked) focusColors.strict else MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                )
            }

            Text(
                text = roastLine,
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center
            )

            Text(
                text = "$appName • $reason",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            if (strictLocked) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = focusColors.strictContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            Icons.Filled.Lock,
                            contentDescription = null,
                            tint = focusColors.strict
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = if (strictRemainingMillis > 0) {
                                TimeWindowEvaluator.formatDurationMillis(strictRemainingMillis)
                            } else {
                                "LOCKED"
                            },
                            fontFamily = JetBrainsMonoFontFamily,
                            style = MaterialTheme.typography.headlineLarge,
                            color = focusColors.strict
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "No password bypass available during Strict Mode. Stay focused on your study goal!",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            Button(
                onClick = onGoHome,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("shield_back_button"),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (strictLocked) focusColors.strict else MaterialTheme.colorScheme.primary
                )
            ) {
                Icon(Icons.Filled.Shield, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.size(8.dp))
                Text(if (isPreview) "Close Preview" else "Return to Focus")
            }

            if (!strictLocked) {
                OutlinedButton(
                    onClick = onRequestBypass,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("shield_bypass_button"),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text(
                        if (hasPassword) "Unlock ${bypassMinutes}m with Password"
                        else "Allow for $bypassMinutes min (Normal Mode)"
                    )
                }
            }
        }
    }
    }
}
