package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PauseCircle
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.ThemeOption
import com.example.data.TimeWindowEvaluator
import com.example.system.NotificationHelper
import com.example.ui.MainUiState
import com.example.ui.components.PasswordVerifyDialog
import com.example.ui.components.SetPasswordDialog
import com.example.ui.components.StatusPill
import com.example.ui.theme.FocusTheme
import com.example.ui.theme.JetBrainsMonoFontFamily

@Composable
fun ModesScreen(
    state: MainUiState,
    onStartStrictMode: (durationMinutes: Int, blockAllNotifications: Boolean) -> Unit,
    onSetStrictBlockAllNotifs: (Boolean) -> Unit,
    onSavePassword: (String) -> Unit,
    onRemovePassword: () -> Unit,
    onVerifyPassword: (String) -> Boolean,
    onSetBypassMinutes: (Int) -> Unit,
    onPauseProtection: (Int) -> Unit,
    onResumeProtection: () -> Unit,
    onSetTheme: (ThemeOption) -> Unit,
    onSetClapSoundEnabled: (Boolean) -> Unit,
    onRequestPostNotifications: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val focusColors = FocusTheme.colors
    var selectedStrictMinutes by remember { mutableIntStateOf(60) }
    var blockAllNotifDuringStrict by remember { mutableStateOf(state.settings.strictBlockAllNotifications) }
    var showStrictConfirm by remember { mutableStateOf(false) }
    var showCustomStrictDialog by remember { mutableStateOf(false) }
    var showSetPassword by remember { mutableStateOf(false) }
    var pendingPasswordAction by remember { mutableStateOf<Pair<String, () -> Unit>?>(null) }

    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_strict_shield_1798546526145)
    } else null

    fun requestProtectedAction(title: String, action: () -> Unit) {
        if (state.settings.hasPassword) {
            pendingPasswordAction = title to action
        } else {
            action()
        }
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Column {
                    Text(
                        text = "Modes & Security",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Switch between flexible Normal Mode and locked Strict Mode.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Active Mode Hero Card
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            width = 1.dp,
                            color = if (state.strictActive) focusColors.strict.copy(alpha = 0.5f)
                            else MaterialTheme.colorScheme.outlineVariant,
                            shape = RoundedCornerShape(24.dp)
                        ),
                    shape = RoundedCornerShape(24.dp),
                    color = if (state.strictActive) focusColors.strictContainer else MaterialTheme.colorScheme.surface,
                    tonalElevation = 2.dp
                ) {
                    Row(
                        modifier = Modifier.padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (state.strictActive) {
                            AsyncImage(
                                model = R.drawable.img_strict_shield_1798546526145,
                                contentDescription = stringResource(R.string.cd_strict_shield),
                                placeholder = previewPainter,
                                error = previewPainter,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(72.dp)
                                    .aspectRatio(1f)
                                    .clip(RoundedCornerShape(18.dp))
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Filled.Shield,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(32.dp)
                                )
                            }
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            StatusPill(
                                text = when {
                                    state.strictActive -> "STRICT MODE ACTIVE"
                                    state.protectionPaused -> "NORMAL • PAUSED"
                                    else -> "NORMAL MODE ACTIVE"
                                },
                                containerColor = when {
                                    state.strictActive -> focusColors.strict
                                    state.protectionPaused -> focusColors.warningContainer
                                    else -> MaterialTheme.colorScheme.primaryContainer
                                },
                                contentColor = when {
                                    state.strictActive -> Color.White
                                    state.protectionPaused -> focusColors.warning
                                    else -> MaterialTheme.colorScheme.primary
                                }
                            )
                            Text(
                                text = if (state.strictActive) {
                                    TimeWindowEvaluator.formatDurationMillis(state.strictRemainingMillis)
                                } else if (state.protectionPaused) {
                                    "Resumes in ${TimeWindowEvaluator.formatDurationMillis(state.pausedRemainingMillis)}"
                                } else {
                                    "Password bypass enabled"
                                },
                                style = if (state.strictActive) {
                                    MaterialTheme.typography.headlineLarge
                                } else {
                                    MaterialTheme.typography.titleLarge
                                },
                                fontFamily = if (state.strictActive || state.protectionPaused) JetBrainsMonoFontFamily else null,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (state.strictActive) {
                                    "Cannot bypass, edit rules, or turn off blocking until timer finishes."
                                } else {
                                    "You can unlock blocked apps anytime using your password."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Comparison Row
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ModeCompareCard(
                        title = "Normal Mode",
                        subtitle = "Easy password unlock & temporary bypass when needed.",
                        accent = focusColors.warning,
                        active = !state.strictActive,
                        icon = Icons.Filled.Key,
                        modifier = Modifier.weight(1f)
                    )
                    ModeCompareCard(
                        title = "Strict Mode",
                        subtitle = "Zero bypass for deep study. Unlocks only when timer ends.",
                        accent = focusColors.strict,
                        active = state.strictActive,
                        icon = Icons.Filled.Lock,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Strict Mode Launcher Card
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 1.dp
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Lock, contentDescription = null, tint = focusColors.strict)
                            Spacer(Modifier.width(8.dp))
                            Text("Strict Study Lock", style = MaterialTheme.typography.titleLarge)
                        }
                        Text(
                            text = "Lock down all distracting apps & mute notifications. No cap, zero early exit until the clock hits 0.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(30 to "30m", 60 to "1h", 120 to "2h", 240 to "4h").forEach { (mins, label) ->
                                FilterChip(
                                    selected = selectedStrictMinutes == mins,
                                    enabled = !state.strictActive,
                                    onClick = { selectedStrictMinutes = mins },
                                    label = { Text(label, fontFamily = JetBrainsMonoFontFamily) },
                                    modifier = Modifier.testTag("strict_duration_${mins}")
                                )
                            }
                            FilterChip(
                                selected = selectedStrictMinutes !in listOf(30, 60, 120, 240),
                                enabled = !state.strictActive,
                                onClick = { showCustomStrictDialog = true },
                                label = { Text("Custom") }
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Silence all notifications", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "Mute incoming app alerts during Strict Mode",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = if (state.strictActive) state.settings.strictBlockAllNotifications else blockAllNotifDuringStrict,
                                enabled = !state.strictActive,
                                onCheckedChange = {
                                    blockAllNotifDuringStrict = it
                                    onSetStrictBlockAllNotifs(it)
                                }
                            )
                        }

                        Button(
                            onClick = { showStrictConfirm = true },
                            enabled = !state.strictActive,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("activate_strict_mode_button"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = focusColors.strict,
                                disabledContainerColor = focusColors.strictContainer
                            )
                        ) {
                            Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                if (state.strictActive) "Strict Mode Locked (${TimeWindowEvaluator.formatDurationMillis(state.strictRemainingMillis)})"
                                else "Activate Strict Mode (${formatMinutesReadable(selectedStrictMinutes)})",
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // Normal Mode Password & Bypass Card
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 1.dp
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Key, contentDescription = null, tint = focusColors.warning)
                            Spacer(Modifier.width(8.dp))
                            Text("Normal Mode Password", style = MaterialTheme.typography.titleLarge)
                        }

                        Text(
                            text = if (state.settings.hasPassword) {
                                "Password is set (stored securely hashed). Required to bypass or disable rules in Normal Mode."
                            } else {
                                "No password set yet. Add a password so you can intentionally unlock apps in Normal Mode."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = { showSetPassword = true },
                                enabled = !state.strictActive,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("manage_password_button"),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Text(if (state.settings.hasPassword) "Change Password" else "Set Password")
                            }
                            if (state.settings.hasPassword && !state.strictActive) {
                                OutlinedButton(
                                    onClick = {
                                        requestProtectedAction("Remove Password") { onRemovePassword() }
                                    },
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Text("Remove")
                                }
                            }
                        }

                        Text("Temporary Unlock Duration", style = MaterialTheme.typography.labelLarge)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(5, 15, 30, 60).forEach { mins ->
                                FilterChip(
                                    selected = state.settings.bypassMinutesDefault == mins,
                                    enabled = !state.strictActive,
                                    onClick = { onSetBypassMinutes(mins) },
                                    label = { Text("${mins}m", fontFamily = JetBrainsMonoFontFamily) }
                                )
                            }
                        }

                        if (!state.strictActive) {
                            if (state.protectionPaused) {
                                Button(
                                    onClick = onResumeProtection,
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = focusColors.allowed)
                                ) {
                                    Icon(Icons.Filled.PlayArrow, contentDescription = null)
                                    Spacer(Modifier.width(6.dp))
                                    Text("Resume Protection Now")
                                }
                            } else {
                                OutlinedButton(
                                    onClick = {
                                        requestProtectedAction("Pause Protection") {
                                            onPauseProtection(state.settings.bypassMinutesDefault)
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Icon(Icons.Filled.PauseCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Pause Protection (${state.settings.bypassMinutesDefault}m)")
                                }
                            }
                        }
                    }
                }
            }

            // Permissions Section
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 1.dp
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("System Protection Permissions", style = MaterialTheme.typography.titleLarge)
                        PermissionRow(
                            icon = Icons.Filled.Shield,
                            title = "Usage Access",
                            subtitle = "Detects when blocked apps open outside allowed hours",
                            granted = state.permissions.usageAccess,
                            onAction = {
                                context.startActivity(NotificationHelper.usageAccessSettingsIntent(context))
                            }
                        )
                        PermissionRow(
                            icon = Icons.Filled.NotificationsOff,
                            title = "Notification Access",
                            subtitle = "Silences and logs blocked app notifications",
                            granted = state.permissions.notificationListener,
                            onAction = {
                                context.startActivity(NotificationHelper.notificationListenerSettingsIntent())
                            }
                        )
                        PermissionRow(
                            icon = Icons.Filled.Alarm,
                            title = "Exact Alarms",
                            subtitle = "Fires study alarms, reminders & timers on time",
                            granted = state.permissions.exactAlarms,
                            onAction = {
                                context.startActivity(NotificationHelper.exactAlarmSettingsIntent(context))
                            }
                        )
                        PermissionRow(
                            icon = Icons.Filled.Notifications,
                            title = "Post Notifications",
                            subtitle = "Shows task reminders, timers, and alarm controls",
                            granted = state.permissions.postNotifications,
                            onAction = onRequestPostNotifications
                        )
                    }
                }
            }

            // Appearance & Feedback Card
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 1.dp
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Palette, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(8.dp))
                            Text("Appearance & Feedback", style = MaterialTheme.typography.titleLarge)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ThemeOption.entries.forEach { option ->
                                FilterChip(
                                    selected = state.settings.themeOption == option,
                                    onClick = { onSetTheme(option) },
                                    label = { Text(option.label) },
                                    modifier = Modifier.testTag("theme_option_${option.code}")
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Clapping Sound on Task Done", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "Play applause sound in background when you tick a task",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = state.settings.clapSoundEnabled,
                                onCheckedChange = onSetClapSoundEnabled,
                                modifier = Modifier.testTag("clap_sound_switch")
                            )
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(76.dp)) }
        }
    }

    if (showStrictConfirm) {
        AlertDialog(
            onDismissRequest = { showStrictConfirm = false },
            icon = { Icon(Icons.Filled.Warning, contentDescription = null, tint = focusColors.strict) },
            title = { Text("Start Strict Mode?") },
            text = {
                Text(
                    "For the next ${formatMinutesReadable(selectedStrictMinutes)}, you will NOT be able to bypass blocked apps with a password, turn off notification blocking, or switch back to Normal Mode.",
                    textAlign = TextAlign.Start
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showStrictConfirm = false
                        onStartStrictMode(selectedStrictMinutes, blockAllNotifDuringStrict)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = focusColors.strict),
                    modifier = Modifier.testTag("confirm_strict_mode_button")
                ) {
                    Text("Lock Now")
                }
            },
            dismissButton = {
                TextButton(onClick = { showStrictConfirm = false }) { Text("Cancel") }
            }
        )
    }

    if (showCustomStrictDialog) {
        var input by remember { mutableStateOf("90") }
        AlertDialog(
            onDismissRequest = { showCustomStrictDialog = false },
            title = { Text("Custom Strict Duration") },
            text = {
                OutlinedTextField(
                    value = input,
                    onValueChange = { if (it.all(Char::isDigit)) input = it.take(4) },
                    label = { Text("Minutes (5–1440)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    selectedStrictMinutes = input.toIntOrNull()?.coerceIn(5, 1440) ?: 60
                    showCustomStrictDialog = false
                }) { Text("Apply") }
            },
            dismissButton = {
                TextButton(onClick = { showCustomStrictDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showSetPassword) {
        SetPasswordDialog(
            hasExisting = state.settings.hasPassword,
            verifyExisting = onVerifyPassword,
            onSave = onSavePassword,
            onDismiss = { showSetPassword = false }
        )
    }

    pendingPasswordAction?.let { (title, action) ->
        PasswordVerifyDialog(
            title = title,
            message = "Enter your Normal Mode password to continue.",
            onVerify = onVerifyPassword,
            onSuccess = {
                pendingPasswordAction = null
                action()
            },
            onDismiss = { pendingPasswordAction = null }
        )
    }
}

@Composable
private fun ModeCompareCard(
    title: String,
    subtitle: String,
    accent: Color,
    active: Boolean,
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.border(
            width = if (active) 1.5.dp else 0.dp,
            color = if (active) accent else Color.Transparent,
            shape = RoundedCornerShape(18.dp)
        ),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
            }
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun PermissionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    granted: Boolean,
    onAction: () -> Unit
) {
    val focusColors = FocusTheme.colors
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                if (granted) Icons.Filled.CheckCircle else icon,
                contentDescription = null,
                tint = if (granted) focusColors.allowed else focusColors.warning,
                modifier = Modifier.size(22.dp)
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(
                    subtitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (!granted) {
                TextButton(onClick = onAction) { Text("Allow") }
            } else {
                Text(
                    "Active",
                    style = MaterialTheme.typography.labelLarge,
                    color = focusColors.allowed,
                    modifier = Modifier.padding(end = 6.dp)
                )
            }
        }
    }
}

private fun formatMinutesReadable(minutes: Int): String {
    return when {
        minutes >= 60 && minutes % 60 == 0 -> "${minutes / 60}h"
        minutes >= 60 -> "${minutes / 60}h ${minutes % 60}m"
        else -> "${minutes}m"
    }
}
