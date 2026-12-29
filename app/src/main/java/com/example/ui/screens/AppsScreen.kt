package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AppRuleEntity
import com.example.data.AppRuleMode
import com.example.data.DayBits
import com.example.data.InstalledAppInfo
import com.example.data.SilencedNotificationEntity
import com.example.data.TimeWindowEvaluator
import com.example.ui.MainUiState
import com.example.ui.components.AppIconBadge
import com.example.ui.components.DayOfWeekSelector
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.FocusTimePickerDialog
import com.example.ui.components.PasswordVerifyDialog
import com.example.ui.components.StatusPill
import com.example.ui.components.StrictLockBanner
import com.example.ui.shield.BlockShieldActivity
import com.example.ui.theme.FocusTheme
import com.example.ui.theme.JetBrainsMonoFontFamily
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class AppFilter(val label: String) {
    ALL("All"),
    BLOCKED("Blocked"),
    SCHEDULED("Time Window"),
    MUTED("Muted")
}

@Composable
fun AppsScreen(
    state: MainUiState,
    onSaveRule: (AppRuleEntity) -> Unit,
    onToggleAppBlock: (InstalledAppInfo, AppRuleEntity?, Boolean) -> Unit,
    onToggleNotifBlock: (InstalledAppInfo, AppRuleEntity?, Boolean) -> Unit,
    onBypassApp: (String) -> Unit,
    onVerifyPassword: (String) -> Boolean,
    onClearSilencedLog: () -> Unit,
    onOpenPermissions: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var subTab by remember { mutableIntStateOf(0) } // 0 = Apps, 1 = Silenced Log
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(AppFilter.ALL) }
    var editingPair by remember { mutableStateOf<Pair<InstalledAppInfo, AppRuleEntity?>?>(null) }
    var pendingPasswordAction by remember { mutableStateOf<Pair<String, () -> Unit>?>(null) }

    val rulesByPkg = remember(state.rules) { state.rules.associateBy { it.packageName } }

    val displayedApps = remember(state.installedApps, rulesByPkg, query, filter) {
        state.installedApps.filter { app ->
            val rule = rulesByPkg[app.packageName]
            val matchesQuery = query.isBlank() ||
                app.appName.contains(query, ignoreCase = true) ||
                app.packageName.contains(query, ignoreCase = true)
            val matchesFilter = when (filter) {
                AppFilter.ALL -> true
                AppFilter.BLOCKED -> rule?.blockApp == true
                AppFilter.SCHEDULED -> rule != null &&
                    (rule.ruleMode == AppRuleMode.ALLOW_WINDOW.code || rule.ruleMode == AppRuleMode.BLOCK_WINDOW.code)
                AppFilter.MUTED -> rule?.blockNotifications == true
            }
            matchesQuery && matchesFilter
        }.sortedByDescending { rulesByPkg[it.packageName]?.let { r -> r.blockApp || r.blockNotifications } == true }
    }

    fun requestProtectedChange(title: String, action: () -> Unit) {
        if (state.settings.hasPassword && !state.strictActive) {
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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Apps & Notifications",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        SegmentedButton(
                            selected = subTab == 0,
                            onClick = { subTab = 0 },
                            shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                            modifier = Modifier.testTag("apps_subtab_rules")
                        ) {
                            Text("App Rules (${state.installedApps.size})")
                        }
                        SegmentedButton(
                            selected = subTab == 1,
                            onClick = { subTab = 1 },
                            shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                            modifier = Modifier.testTag("apps_subtab_log")
                        ) {
                            Text("Silenced (${state.silencedNotifications.size})")
                        }
                    }
                }
            }

            if (state.strictActive) {
                item {
                    StrictLockBanner(
                        remainingText = TimeWindowEvaluator.formatDurationMillis(state.strictRemainingMillis)
                    )
                }
            }

            if (!state.permissions.usageAccess || !state.permissions.notificationListener) {
                item {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onOpenPermissions() },
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Filled.Lock,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "System access needed for live blocking",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    text = buildString {
                                        if (!state.permissions.usageAccess) append("Usage Access")
                                        if (!state.permissions.usageAccess && !state.permissions.notificationListener) append(" & ")
                                        if (!state.permissions.notificationListener) append("Notification Access")
                                        append(" missing.")
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                            TextButton(onClick = onOpenPermissions) { Text("Grant") }
                        }
                    }
                }
            }

            if (subTab == 0) {
                item {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = { Text("Search installed apps...") },
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                        trailingIcon = if (query.isNotEmpty()) {
                            {
                                IconButton(onClick = { query = "" }) {
                                    Icon(Icons.Filled.Clear, contentDescription = "Clear search")
                                }
                            }
                        } else null,
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("apps_search_input")
                    )
                }

                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AppFilter.entries.forEach { f ->
                            FilterChip(
                                selected = filter == f,
                                onClick = { filter = f },
                                label = { Text(f.label) },
                                modifier = Modifier.testTag("app_filter_${f.name.lowercase()}")
                            )
                        }
                    }
                }

                if (state.appsLoading) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(36.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator()
                        }
                    }
                } else if (displayedApps.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = {
                                Icon(
                                    Icons.Filled.Apps,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            },
                            title = "No apps found",
                            subtitle = "Try clearing your search or switching the filter chip above."
                        )
                    }
                } else {
                    items(displayedApps, key = { it.packageName }) { appInfo ->
                        val rule = rulesByPkg[appInfo.packageName]
                        AppRuleRow(
                            appInfo = appInfo,
                            rule = rule,
                            state = state,
                            onEdit = { editingPair = appInfo to rule },
                            onToggleBlock = { enabled ->
                                if (!enabled && rule?.blockApp == true) {
                                    requestProtectedChange("Disable ${appInfo.appName} Block") {
                                        onToggleAppBlock(appInfo, rule, false)
                                    }
                                } else {
                                    onToggleAppBlock(appInfo, rule, enabled)
                                }
                            },
                            onToggleNotif = { enabled ->
                                if (!enabled && rule?.blockNotifications == true) {
                                    requestProtectedChange("Unmute ${appInfo.appName}") {
                                        onToggleNotifBlock(appInfo, rule, false)
                                    }
                                } else {
                                    onToggleNotifBlock(appInfo, rule, enabled)
                                }
                            }
                        )
                    }
                }
            } else {
                if (state.silencedNotifications.isNotEmpty()) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Recent blocked alerts",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            TextButton(
                                onClick = onClearSilencedLog,
                                modifier = Modifier.testTag("clear_silenced_log")
                            ) {
                                Icon(Icons.Filled.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Clear")
                            }
                        }
                    }
                }

                if (state.silencedNotifications.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = {
                                Icon(
                                    Icons.Filled.NotificationsOff,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            },
                            title = "No silenced notifications yet",
                            subtitle = "Enable Notification Access and mute distracting apps to catch alerts quietly here."
                        )
                    }
                } else {
                    items(state.silencedNotifications, key = { it.id }) { entry ->
                        SilencedNotificationCard(entry)
                    }
                }
            }

            item { Spacer(Modifier.height(76.dp)) }
        }
    }

    editingPair?.let { (appInfo, existingRule) ->
        AppRuleEditorSheet(
            appInfo = appInfo,
            initial = existingRule,
            strictActive = state.strictActive,
            hasPassword = state.settings.hasPassword,
            bypassMinutes = state.settings.bypassMinutesDefault,
            onSave = { updated ->
                val weakening = existingRule != null && (
                    (!updated.blockApp && existingRule.blockApp) ||
                        (!updated.blockNotifications && existingRule.blockNotifications) ||
                        (updated.ruleMode == AppRuleMode.ALWAYS_ALLOW.code && existingRule.ruleMode != AppRuleMode.ALWAYS_ALLOW.code)
                    )
                if (weakening && !state.strictActive && state.settings.hasPassword) {
                    editingPair = null
                    requestProtectedChange("Save ${appInfo.appName} Rule") {
                        onSaveRule(updated)
                    }
                } else {
                    onSaveRule(updated)
                    editingPair = null
                }
            },
            onBypass = {
                editingPair = null
                requestProtectedChange("Unlock ${appInfo.appName}") {
                    onBypassApp(appInfo.packageName)
                }
            },
            onPreviewShield = { reason ->
                BlockShieldActivity.launch(
                    context = context,
                    packageName = appInfo.packageName,
                    appName = appInfo.appName,
                    reason = reason,
                    isStrictLocked = state.strictActive,
                    isPreview = true
                )
            },
            onDismiss = { editingPair = null }
        )
    }

    pendingPasswordAction?.let { (title, action) ->
        PasswordVerifyDialog(
            title = title,
            message = "Enter your Normal Mode password to make this change.",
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
private fun AppRuleRow(
    appInfo: InstalledAppInfo,
    rule: AppRuleEntity?,
    state: MainUiState,
    onEdit: () -> Unit,
    onToggleBlock: (Boolean) -> Unit,
    onToggleNotif: (Boolean) -> Unit
) {
    val focusColors = FocusTheme.colors
    val statusPair = remember(rule, state.nowMillis / 30_000L, state.strictActive, state.settings.protectionPausedUntilMillis) {
        if (rule == null) {
            "Not restricted" to false
        } else {
            TimeWindowEvaluator.describeStatus(
                rule = rule,
                nowMillis = state.nowMillis,
                strictModeActive = state.strictActive,
                protectionPausedUntilMillis = state.settings.protectionPausedUntilMillis,
                focusTimerBlockingActive = state.settings.isTimerBlockingActive(state.nowMillis)
            )
        }
    }
    val isBlockedNow = statusPair.second
    val isAppBlockedFlag = rule?.blockApp == true
    val isNotifBlockedFlag = rule?.blockNotifications == true

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable { onEdit() }
            .testTag("app_rule_card_${appInfo.packageName}"),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = if (isAppBlockedFlag || isNotifBlockedFlag) 2.dp else 1.dp
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AppIconBadge(appName = appInfo.appName, icon = appInfo.icon)
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = appInfo.appName,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = statusPair.first,
                        style = MaterialTheme.typography.bodyMedium,
                        color = when {
                            isBlockedNow -> focusColors.strict
                            isNotifBlockedFlag -> focusColors.warning
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (state.strictActive && (isAppBlockedFlag || isNotifBlockedFlag)) {
                    Icon(
                        Icons.Filled.Lock,
                        contentDescription = "Locked by Strict Mode",
                        tint = focusColors.strict,
                        modifier = Modifier.size(18.dp)
                    )
                } else {
                    IconButton(onClick = onEdit) {
                        Icon(
                            Icons.Filled.Schedule,
                            contentDescription = "Configure time window",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                QuickTogglePill(
                    label = if (isAppBlockedFlag) "App Blocked" else "Block App",
                    icon = Icons.Filled.Block,
                    active = isAppBlockedFlag,
                    activeBg = focusColors.strictContainer,
                    activeFg = focusColors.strict,
                    locked = state.strictActive && isAppBlockedFlag,
                    onClick = { onToggleBlock(!isAppBlockedFlag) },
                    modifier = Modifier.weight(1f)
                )
                QuickTogglePill(
                    label = if (isNotifBlockedFlag) "Alerts Muted" else "Mute Alerts",
                    icon = Icons.Filled.NotificationsOff,
                    active = isNotifBlockedFlag,
                    activeBg = focusColors.warningContainer,
                    activeFg = focusColors.warning,
                    locked = state.strictActive && isNotifBlockedFlag,
                    onClick = { onToggleNotif(!isNotifBlockedFlag) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun QuickTogglePill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    active: Boolean,
    activeBg: androidx.compose.ui.graphics.Color,
    activeFg: androidx.compose.ui.graphics.Color,
    locked: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bg = if (active) activeBg else MaterialTheme.colorScheme.surfaceVariant
    val fg = if (active) activeFg else MaterialTheme.colorScheme.onSurfaceVariant
    Surface(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(enabled = !locked) { onClick() },
        shape = RoundedCornerShape(12.dp),
        color = bg
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AppRuleEditorSheet(
    appInfo: InstalledAppInfo,
    initial: AppRuleEntity?,
    strictActive: Boolean,
    hasPassword: Boolean,
    bypassMinutes: Int,
    onSave: (AppRuleEntity) -> Unit,
    onBypass: () -> Unit,
    onPreviewShield: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val focusColors = FocusTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var blockApp by remember { mutableStateOf(initial?.blockApp ?: true) }
    var blockNotif by remember { mutableStateOf(initial?.blockNotifications ?: false) }
    var ruleMode by remember {
        mutableStateOf(
            AppRuleMode.fromCode(initial?.ruleMode ?: AppRuleMode.ALLOW_WINDOW.code)
        )
    }
    var startMinutes by remember { mutableIntStateOf(initial?.startMinutes ?: (22 * 60)) } // 10:00 PM
    var endMinutes by remember { mutableIntStateOf(initial?.endMinutes ?: (2 * 60)) }      // 2:00 AM
    var daysMask by remember { mutableIntStateOf(initial?.daysMask ?: DayBits.ALL) }
    var lockedInStrict by remember { mutableStateOf(initial?.lockedInStrictMode ?: true) }

    var showStartPicker by remember { mutableStateOf(false) }
    var showEndPicker by remember { mutableStateOf(false) }

    val usesWindow = ruleMode == AppRuleMode.ALLOW_WINDOW || ruleMode == AppRuleMode.BLOCK_WINDOW
    val rangeLabel = TimeWindowEvaluator.formatWindowRange(startMinutes, endMinutes)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AppIconBadge(appName = appInfo.appName, icon = appInfo.icon, size = 48.dp)
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(appInfo.appName, style = MaterialTheme.typography.headlineMedium)
                    Text(
                        appInfo.packageName,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (strictActive && initial != null && (initial.blockApp || initial.blockNotifications)) {
                StatusPill(
                    text = "Strict Mode active — weakening disabled",
                    containerColor = focusColors.strictContainer,
                    contentColor = focusColors.strict
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Block App Opening", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Show focus shield when app is outside allowed hours",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = blockApp,
                    enabled = !(strictActive && initial?.blockApp == true),
                    onCheckedChange = { blockApp = it },
                    modifier = Modifier.testTag("rule_block_app_switch")
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Block Notifications", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Quietly suppress notifications from ${appInfo.appName}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = blockNotif,
                    enabled = !(strictActive && initial?.blockNotifications == true),
                    onCheckedChange = { blockNotif = it },
                    modifier = Modifier.testTag("rule_block_notif_switch")
                )
            }

            Text("Schedule Mode", style = MaterialTheme.typography.labelLarge)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ModeSelectChip(
                        label = "Allowed Window Only",
                        selected = ruleMode == AppRuleMode.ALLOW_WINDOW,
                        onClick = { ruleMode = AppRuleMode.ALLOW_WINDOW },
                        modifier = Modifier.weight(1f)
                    )
                    ModeSelectChip(
                        label = "Blocked Window Only",
                        selected = ruleMode == AppRuleMode.BLOCK_WINDOW,
                        onClick = { ruleMode = AppRuleMode.BLOCK_WINDOW },
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ModeSelectChip(
                        label = "Always Blocked",
                        selected = ruleMode == AppRuleMode.ALWAYS_BLOCK,
                        onClick = { ruleMode = AppRuleMode.ALWAYS_BLOCK },
                        modifier = Modifier.weight(1f)
                    )
                    ModeSelectChip(
                        label = "Always Allowed",
                        selected = ruleMode == AppRuleMode.ALWAYS_ALLOW,
                        onClick = { ruleMode = AppRuleMode.ALWAYS_ALLOW },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            if (usesWindow) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = if (ruleMode == AppRuleMode.ALLOW_WINDOW) {
                                "App stays OPEN only during: $rangeLabel"
                            } else {
                                "App stays BLOCKED during: $rangeLabel"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = { showStartPicker = true },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("rule_start_time_button"),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("FROM", style = MaterialTheme.typography.labelSmall)
                                    Text(
                                        TimeWindowEvaluator.formatMinutes(startMinutes),
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            OutlinedButton(
                                onClick = { showEndPicker = true },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("rule_end_time_button"),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("TO", style = MaterialTheme.typography.labelSmall)
                                    Text(
                                        TimeWindowEvaluator.formatMinutes(endMinutes),
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            PresetChip("10 PM – 2 AM") {
                                startMinutes = 22 * 60; endMinutes = 2 * 60
                            }
                            PresetChip("6 PM – 9 PM") {
                                startMinutes = 18 * 60; endMinutes = 21 * 60
                            }
                            PresetChip("9 AM – 5 PM") {
                                startMinutes = 9 * 60; endMinutes = 17 * 60
                            }
                            PresetChip("11 PM – 7 AM") {
                                startMinutes = 23 * 60; endMinutes = 7 * 60
                            }
                        }

                        Text("Active Days", style = MaterialTheme.typography.labelMedium)
                        DayOfWeekSelector(daysMask = daysMask, onDaysMaskChange = { daysMask = it })
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Lock in Strict Mode", style = MaterialTheme.typography.titleMedium)
                Switch(checked = lockedInStrict, onCheckedChange = { lockedInStrict = it })
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        val reason = when (ruleMode) {
                            AppRuleMode.ALLOW_WINDOW -> "Only open between $rangeLabel"
                            AppRuleMode.BLOCK_WINDOW -> "Blocked between $rangeLabel"
                            AppRuleMode.ALWAYS_BLOCK -> "Blocked to protect your focus"
                            AppRuleMode.ALWAYS_ALLOW -> "Focus shield preview"
                        }
                        onPreviewShield(reason)
                    },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Filled.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Preview Shield")
                }

                if (!strictActive && initial?.blockApp == true) {
                    OutlinedButton(
                        onClick = onBypass,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text(if (hasPassword) "Unlock ${bypassMinutes}m" else "Bypass ${bypassMinutes}m")
                    }
                }
            }

            Button(
                onClick = {
                    onSave(
                        AppRuleEntity(
                            packageName = appInfo.packageName,
                            appName = appInfo.appName,
                            blockApp = blockApp,
                            blockNotifications = blockNotif,
                            ruleMode = ruleMode.code,
                            startMinutes = startMinutes,
                            endMinutes = endMinutes,
                            daysMask = daysMask,
                            lockedInStrictMode = lockedInStrict,
                            bypassUntilMillis = initial?.bypassUntilMillis ?: 0L,
                            silencedCount = initial?.silencedCount ?: 0
                        )
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_app_rule_button"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("Save Rule", fontWeight = FontWeight.SemiBold)
            }
        }
    }

    if (showStartPicker) {
        FocusTimePickerDialog(
            title = "Start Time",
            initialHour = startMinutes / 60,
            initialMinute = startMinutes % 60,
            onConfirm = { h, m ->
                startMinutes = h * 60 + m
                showStartPicker = false
            },
            onDismiss = { showStartPicker = false }
        )
    }

    if (showEndPicker) {
        FocusTimePickerDialog(
            title = "End Time",
            initialHour = endMinutes / 60,
            initialMinute = endMinutes % 60,
            onConfirm = { h, m ->
                endMinutes = h * 60 + m
                showEndPicker = false
            },
            onDismiss = { showEndPicker = false }
        )
    }
}

@Composable
private fun ModeSelectChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable { onClick() },
        shape = RoundedCornerShape(12.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun PresetChip(label: String, onClick: () -> Unit) {
    Surface(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .height(36.dp)
            .clip(RoundedCornerShape(50))
            .clickable { onClick() },
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.surface
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 12.dp)
        ) {
            Text(
                text = label,
                fontFamily = JetBrainsMonoFontFamily,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun SilencedNotificationCard(entry: SilencedNotificationEntity) {
    val timeStr = remember(entry.timestampMillis) {
        SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(entry.timestampMillis))
    }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(FocusTheme.colors.warningContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Filled.NotificationsOff,
                    contentDescription = null,
                    tint = FocusTheme.colors.warning,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        entry.appName,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        timeStr,
                        fontFamily = JetBrainsMonoFontFamily,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    entry.title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (entry.text.isNotBlank()) {
                    Text(
                        entry.text,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
