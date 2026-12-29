package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.AppRuleEntity
import com.example.data.AppRuleMode
import com.example.data.MainTab
import com.example.data.TaskEntity
import com.example.data.TaskFrequency
import com.example.data.TaskPeriodHelper
import com.example.data.TaskPriority
import com.example.data.TimeWindowEvaluator
import com.example.ui.MainUiState
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.FocusTheme
import com.example.ui.theme.JetBrainsMonoFontFamily
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun TodayScreen(
    state: MainUiState,
    onNavigateTab: (MainTab) -> Unit,
    onToggleTask: (TaskEntity) -> Unit,
    onFocusOnTask: (TaskEntity) -> Unit,
    onOpenNewTask: () -> Unit,
    onRequestPermissionsSheet: () -> Unit,
    modifier: Modifier = Modifier
) {
    val focusColors = FocusTheme.colors
    val dateLabel = remember(state.nowMillis / 60_000L) {
        SimpleDateFormat("EEE, d MMM", Locale.getDefault()).format(Date(state.nowMillis))
    }
    val priorityTasks = remember(state.tasks, state.nowMillis / 60_000L) {
        state.tasks.filter { !TaskPeriodHelper.isCompletedForCurrentPeriod(it, state.nowMillis) }.take(4)
    }
    val scheduledRules = remember(state.rules) {
        state.rules.filter {
            it.ruleMode == AppRuleMode.ALLOW_WINDOW.code || it.ruleMode == AppRuleMode.BLOCK_WINDOW.code
        }.take(3)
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
                val mascotPainter = if (LocalInspectionMode.current) {
                    painterResource(R.drawable.img_lockin_mascot_1798546975304)
                } else null
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        AsyncImage(
                            model = R.drawable.img_lockin_mascot_1798546975304,
                            contentDescription = "LockIn mascot",
                            placeholder = mascotPainter,
                            error = mascotPainter,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                        )
                        Column {
                            Text(
                                text = dateLabel.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "LockIn",
                                style = MaterialTheme.typography.headlineLarge,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }
                    }
                    StatusPill(
                        text = if (state.strictActive) "LOCKED IN" else if (state.protectionPaused) "PAUSED" else "NORMAL",
                        containerColor = when {
                            state.strictActive -> focusColors.strictContainer
                            state.protectionPaused -> focusColors.warningContainer
                            else -> MaterialTheme.colorScheme.primaryContainer
                        },
                        contentColor = when {
                            state.strictActive -> focusColors.strict
                            state.protectionPaused -> focusColors.warning
                            else -> MaterialTheme.colorScheme.primary
                        }
                    )
                }
            }

            item {
                HeroFocusCard(
                    state = state,
                    onPrimaryAction = {
                        if (state.strictActive) onNavigateTab(MainTab.MODES)
                        else onNavigateTab(MainTab.CLOCK)
                    },
                    onSecondaryAction = { onNavigateTab(MainTab.MODES) }
                )
            }

            if (!state.permissions.allGranted) {
                item {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onRequestPermissionsSheet() }
                            .testTag("today_permissions_banner"),
                        shape = RoundedCornerShape(16.dp),
                        color = focusColors.warningContainer
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Filled.Warning,
                                contentDescription = null,
                                tint = focusColors.warning,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Complete device protection setup",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Grant Usage & Notification access to actively block apps and alerts.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = "Open setup",
                                tint = focusColors.warning
                            )
                        }
                    }
                }
            }

            item {
                StatsGrid(
                    completedTasks = state.completedTasksCount,
                    pendingTasks = state.pendingTasksCount,
                    blockedApps = state.blockedAppsCount,
                    silencedAlerts = state.todaySilencedCount,
                    focusMinutes = state.todayFocusMinutes,
                    onTabClick = onNavigateTab
                )
            }

            if (state.dailyTasksCount > 0 || state.monthlyTasksCount > 0) {
                item {
                    RecurringProgressRow(
                        dailyDone = state.dailyCompletedCount,
                        dailyTotal = state.dailyTasksCount,
                        monthlyDone = state.monthlyCompletedCount,
                        monthlyTotal = state.monthlyTasksCount,
                        onClick = { onNavigateTab(MainTab.TASKS) }
                    )
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Priority Tasks",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    TextButton(
                        onClick = { onNavigateTab(MainTab.TASKS) },
                        modifier = Modifier.testTag("today_view_all_tasks")
                    ) {
                        Text("View All")
                    }
                }
            }

            if (priorityTasks.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = {
                            Icon(
                                Icons.Filled.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        },
                        title = "Zero tasks? Suspiciously chill.",
                        subtitle = "Add your Daily habits, Monthly goals, or study sprints to lock in.",
                        actionLabel = "Add Task",
                        onAction = onOpenNewTask
                    )
                }
            } else {
                items(priorityTasks, key = { it.id }) { task ->
                    CompactTaskRow(
                        task = task,
                        onToggle = { onToggleTask(task) },
                        onFocus = { onFocusOnTask(task) }
                    )
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Time-Window Rules",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    TextButton(
                        onClick = { onNavigateTab(MainTab.APPS) },
                        modifier = Modifier.testTag("today_manage_apps")
                    ) {
                        Text("Manage Apps")
                    }
                }
            }

            if (scheduledRules.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = {
                            Icon(
                                Icons.Filled.Schedule,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        },
                        title = "No custom time windows yet",
                        subtitle = "Set an app to stay open only during chosen hours (e.g. 10:00 PM – 2:00 AM).",
                        actionLabel = "Configure Apps",
                        onAction = { onNavigateTab(MainTab.APPS) }
                    )
                }
            } else {
                items(scheduledRules, key = { it.packageName }) { rule ->
                    WindowRulePreviewCard(
                        rule = rule,
                        state = state,
                        onClick = { onNavigateTab(MainTab.APPS) }
                    )
                }
            }

            item { Spacer(Modifier.height(76.dp)) }
        }
    }
}

@Composable
private fun HeroFocusCard(
    state: MainUiState,
    onPrimaryAction: () -> Unit,
    onSecondaryAction: () -> Unit
) {
    val focusColors = FocusTheme.colors
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_focus_hero_1798546525737)
    } else null

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(190.dp),
        shape = RoundedCornerShape(24.dp),
        tonalElevation = 4.dp
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            AsyncImage(
                model = R.drawable.img_focus_hero_1798546525737,
                contentDescription = stringResource(R.string.cd_focus_hero),
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(focusColors.heroScrimStart, focusColors.heroScrimEnd)
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            if (state.strictActive) Icons.Filled.Lock else Icons.Filled.Shield,
                            contentDescription = null,
                            tint = if (state.strictActive) focusColors.strict else focusColors.heroTextPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = when {
                                state.strictActive -> "STRICT STUDY LOCK ACTIVE"
                                state.settings.timerRunning -> "FOCUS TIMER RUNNING"
                                else -> "NORMAL PROTECTION MODE"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (state.strictActive) focusColors.strict else focusColors.heroTextSecondary
                        )
                    }
                    Text(
                        text = when {
                            state.strictActive -> TimeWindowEvaluator.formatDurationMillis(state.strictRemainingMillis)
                            state.settings.timerRunning -> TimeWindowEvaluator.formatDurationMillis(state.timerRemainingMillis)
                            else -> "Lock in mode."
                        },
                        style = if (state.strictActive || state.settings.timerRunning) {
                            MaterialTheme.typography.displayLarge.copy(fontSize = 36.sp)
                        } else {
                            MaterialTheme.typography.headlineLarge
                        },
                        color = focusColors.heroTextPrimary
                    )
                    Text(
                        text = when {
                            state.strictActive -> "No take-backs until countdown ends."
                            state.settings.timerRunning -> "${state.settings.timerLabel} • distractions shielded"
                            else -> com.example.ui.components.VibeCopy.pickHeroLine(
                                (state.nowMillis / 86_400_000L).toInt()
                            )
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = focusColors.heroTextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = onPrimaryAction,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (state.strictActive) focusColors.strict else MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier.testTag("hero_primary_button")
                    ) {
                        Icon(
                            if (state.strictActive) Icons.Filled.Lock else Icons.Filled.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            if (state.strictActive) "View Lock"
                            else if (state.settings.timerRunning) "Open Timer"
                            else "Start Timer"
                        )
                    }
                    if (!state.strictActive) {
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onSecondaryAction() }
                                .testTag("hero_strict_mode_button"),
                            shape = RoundedCornerShape(14.dp),
                            color = Color.White.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = "Strict Mode",
                                style = MaterialTheme.typography.labelLarge,
                                color = focusColors.heroTextPrimary,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

private val Int.sp get() = androidx.compose.ui.unit.TextUnit(this.toFloat(), androidx.compose.ui.unit.TextUnitType.Sp)

@Composable
private fun StatsGrid(
    completedTasks: Int,
    pendingTasks: Int,
    blockedApps: Int,
    silencedAlerts: Int,
    focusMinutes: Int,
    onTabClick: (MainTab) -> Unit
) {
    val focusColors = FocusTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            MetricCard(
                icon = Icons.Filled.CheckCircle,
                tint = focusColors.allowed,
                value = "$completedTasks/${completedTasks + pendingTasks}",
                label = "Tasks done",
                onClick = { onTabClick(MainTab.TASKS) },
                modifier = Modifier.weight(1f)
            )
            MetricCard(
                icon = Icons.Filled.Shield,
                tint = MaterialTheme.colorScheme.primary,
                value = "$blockedApps",
                label = "Apps blocked",
                onClick = { onTabClick(MainTab.APPS) },
                modifier = Modifier.weight(1f)
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            MetricCard(
                icon = Icons.Filled.NotificationsOff,
                tint = focusColors.warning,
                value = "$silencedAlerts",
                label = "Alerts muted",
                onClick = { onTabClick(MainTab.APPS) },
                modifier = Modifier.weight(1f)
            )
            MetricCard(
                icon = Icons.Filled.Timer,
                tint = focusColors.strict,
                value = "${focusMinutes}m",
                label = "Focus today",
                onClick = { onTabClick(MainTab.CLOCK) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun MetricCard(
    icon: ImageVector,
    tint: Color,
    value: String,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable { onClick() },
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(tint.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column {
                Text(
                    text = value,
                    fontFamily = JetBrainsMonoFontFamily,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun CompactTaskRow(
    task: TaskEntity,
    onToggle: () -> Unit,
    onFocus: () -> Unit
) {
    val focusColors = FocusTheme.colors
    val priority = TaskPriority.fromLevel(task.priority)
    val accentColor = when (priority) {
        TaskPriority.HIGH -> focusColors.strict
        TaskPriority.MEDIUM -> focusColors.warning
        TaskPriority.LOW -> focusColors.allowed
    }
    val timeText = remember(task.scheduledAtMillis) {
        SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(task.scheduledAtMillis))
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onToggle) {
                Icon(
                    Icons.Filled.RadioButtonUnchecked,
                    contentDescription = "Mark task done",
                    tint = accentColor
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val freq = TaskFrequency.fromCode(task.frequency)
                    if (freq != TaskFrequency.ONCE) {
                        Text(
                            text = freq.badge,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text("•", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text(
                        text = priority.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = accentColor,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text("•", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        text = timeText,
                        fontFamily = JetBrainsMonoFontFamily,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            IconButton(onClick = onFocus) {
                Icon(
                    Icons.Filled.PlayArrow,
                    contentDescription = "Start focus timer for task",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun RecurringProgressRow(
    dailyDone: Int,
    dailyTotal: Int,
    monthlyDone: Int,
    monthlyTotal: Int,
    onClick: () -> Unit
) {
    val focusColors = FocusTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Surface(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(16.dp))
                .clickable { onClick() },
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.primaryContainer
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    "DAILY GOALS",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    "$dailyDone / $dailyTotal",
                    fontFamily = JetBrainsMonoFontFamily,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        Surface(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(16.dp))
                .clickable { onClick() },
            shape = RoundedCornerShape(16.dp),
            color = focusColors.allowedContainer
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    "MONTHLY GOALS",
                    style = MaterialTheme.typography.labelSmall,
                    color = focusColors.allowed
                )
                Text(
                    "$monthlyDone / $monthlyTotal",
                    fontFamily = JetBrainsMonoFontFamily,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun WindowRulePreviewCard(
    rule: AppRuleEntity,
    state: MainUiState,
    onClick: () -> Unit
) {
    val focusColors = FocusTheme.colors
    val (statusText, blocked) = TimeWindowEvaluator.describeStatus(
        rule = rule,
        nowMillis = state.nowMillis,
        strictModeActive = state.strictActive,
        protectionPausedUntilMillis = state.settings.protectionPausedUntilMillis,
        focusTimerBlockingActive = state.settings.isTimerBlockingActive(state.nowMillis)
    )
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(if (blocked) focusColors.strictContainer else focusColors.allowedContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Filled.Schedule,
                    contentDescription = null,
                    tint = if (blocked) focusColors.strict else focusColors.allowed,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = rule.appName,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (blocked) focusColors.strict else focusColors.allowed,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
