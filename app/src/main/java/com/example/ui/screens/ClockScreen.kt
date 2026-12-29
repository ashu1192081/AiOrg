package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AlarmEntity
import com.example.data.DayBits
import com.example.data.FocusSessionEntity
import com.example.data.TimeWindowEvaluator
import com.example.ui.MainUiState
import com.example.ui.components.DayOfWeekSelector
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.FocusTimePickerDialog
import com.example.ui.components.StatusPill
import com.example.ui.theme.FocusTheme
import com.example.ui.theme.JetBrainsMonoFontFamily
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ClockScreen(
    state: MainUiState,
    onSelectPreset: (Int) -> Unit,
    onStartResumeTimer: () -> Unit,
    onPauseTimer: () -> Unit,
    onResetTimer: () -> Unit,
    onFinishTimerEarly: () -> Unit,
    onToggleTimerBlockApps: (Boolean) -> Unit,
    onSaveAlarm: (AlarmEntity) -> Unit,
    onToggleAlarm: (AlarmEntity) -> Unit,
    onDeleteAlarm: (AlarmEntity) -> Unit,
    externalSubTab: Int?,
    onExternalSubTabConsumed: () -> Unit,
    modifier: Modifier = Modifier
) {
    var subTab by remember { mutableIntStateOf(0) } // 0 = Timer, 1 = Alarms
    var editingAlarm by remember { mutableStateOf<AlarmEntity?>(null) }
    var showAlarmEditor by remember { mutableStateOf(false) }
    var showCustomTimerDialog by remember { mutableStateOf(false) }

    if (externalSubTab != null) {
        subTab = externalSubTab
        onExternalSubTabConsumed()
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
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Timer & Alarms",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        SegmentedButton(
                            selected = subTab == 0,
                            onClick = { subTab = 0 },
                            shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                            modifier = Modifier.testTag("clock_tab_timer")
                        ) {
                            Icon(Icons.Filled.Timer, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Focus Timer")
                        }
                        SegmentedButton(
                            selected = subTab == 1,
                            onClick = { subTab = 1 },
                            shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                            modifier = Modifier.testTag("clock_tab_alarms")
                        ) {
                            Icon(Icons.Filled.Alarm, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Alarms (${state.alarms.size})")
                        }
                    }
                }
            }

            if (subTab == 0) {
                item {
                    FocusTimerSection(
                        state = state,
                        onSelectPreset = onSelectPreset,
                        onOpenCustom = { showCustomTimerDialog = true },
                        onStartResume = onStartResumeTimer,
                        onPause = onPauseTimer,
                        onReset = onResetTimer,
                        onFinishEarly = onFinishTimerEarly,
                        onToggleBlockApps = onToggleTimerBlockApps
                    )
                }

                if (state.recentSessions.isNotEmpty()) {
                    item {
                        Text(
                            text = "Recent Focus Sessions",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    items(state.recentSessions.take(6), key = { it.id }) { session ->
                        SessionRow(session)
                    }
                }
            } else {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Scheduled Alarms",
                            style = MaterialTheme.typography.titleLarge
                        )
                        Button(
                            onClick = {
                                editingAlarm = null
                                showAlarmEditor = true
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.testTag("add_alarm_button")
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("New Alarm")
                        }
                    }
                }

                if (state.alarms.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = {
                                Icon(
                                    Icons.Filled.Alarm,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            },
                            title = "No alarms set",
                            subtitle = "Create wake-up or study alarms with custom repeat days and optional auto-focus.",
                            actionLabel = "Add Alarm",
                            onAction = {
                                editingAlarm = null
                                showAlarmEditor = true
                            }
                        )
                    }
                } else {
                    items(state.alarms, key = { it.id }) { alarm ->
                        AlarmCard(
                            alarm = alarm,
                            onToggle = { onToggleAlarm(alarm) },
                            onClick = {
                                editingAlarm = alarm
                                showAlarmEditor = true
                            }
                        )
                    }
                }
            }

            item { Spacer(Modifier.height(76.dp)) }
        }
    }

    if (showCustomTimerDialog) {
        CustomTimerMinutesDialog(
            onConfirm = { mins ->
                onSelectPreset(mins)
                showCustomTimerDialog = false
            },
            onDismiss = { showCustomTimerDialog = false }
        )
    }

    if (showAlarmEditor) {
        AlarmEditorSheet(
            initial = editingAlarm,
            onSave = {
                onSaveAlarm(it)
                showAlarmEditor = false
            },
            onDelete = editingAlarm?.let { a ->
                {
                    onDeleteAlarm(a)
                    showAlarmEditor = false
                }
            },
            onDismiss = { showAlarmEditor = false }
        )
    }
}

@Composable
private fun FocusTimerSection(
    state: MainUiState,
    onSelectPreset: (Int) -> Unit,
    onOpenCustom: () -> Unit,
    onStartResume: () -> Unit,
    onPause: () -> Unit,
    onReset: () -> Unit,
    onFinishEarly: () -> Unit,
    onToggleBlockApps: (Boolean) -> Unit
) {
    val focusColors = FocusTheme.colors
    val settings = state.settings
    val total = settings.timerTotalMillis.coerceAtLeast(1_000L)
    val remaining = state.timerRemainingMillis.coerceIn(0L, total)
    val progress = (remaining.toFloat() / total.toFloat()).coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = progress,
        animationSpec = tween(durationMillis = 450),
        label = "timerRing"
    )
    val ringTrackColor = MaterialTheme.colorScheme.surfaceVariant
    val primaryColor = if (state.strictActive) focusColors.strict else MaterialTheme.colorScheme.primary
    val secondaryColor = if (state.strictActive) focusColors.warning else MaterialTheme.colorScheme.secondary

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            StatusPill(
                text = settings.timerLabel.ifBlank { "Deep Study" },
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.primary
            )

            Box(
                modifier = Modifier.size(230.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokeWidth = 14.dp.toPx()
                    val inset = strokeWidth / 2f + 6.dp.toPx()
                    val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
                    val topLeft = Offset(inset, inset)

                    drawArc(
                        color = ringTrackColor,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                    )
                    drawArc(
                        brush = Brush.sweepGradient(listOf(primaryColor, secondaryColor, primaryColor)),
                        startAngle = -90f,
                        sweepAngle = 360f * animatedProgress,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = TimeWindowEvaluator.formatDurationMillis(remaining),
                        style = MaterialTheme.typography.displayLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = when {
                            settings.timerRunning -> if (state.strictActive) "STRICT LOCKED" else "FOCUSING"
                            remaining < total -> "PAUSED"
                            else -> "READY"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (state.strictActive) focusColors.strict else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (!settings.timerRunning) {
                val selectedMinutes = (total / 60_000L).toInt()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(15, 25, 45, 60, 90).forEach { mins ->
                        FilterChip(
                            selected = selectedMinutes == mins,
                            onClick = { onSelectPreset(mins) },
                            label = { Text("${mins}m", fontFamily = JetBrainsMonoFontFamily) },
                            modifier = Modifier.testTag("timer_preset_${mins}")
                        )
                    }
                    FilterChip(
                        selected = selectedMinutes !in listOf(15, 25, 45, 60, 90),
                        onClick = onOpenCustom,
                        label = { Text("Custom") }
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Block apps during timer", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Shields all blocked apps while timer runs",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = settings.timerBlockApps,
                        enabled = !state.strictActive,
                        onCheckedChange = onToggleBlockApps,
                        modifier = Modifier.testTag("timer_block_apps_switch")
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (remaining < total && !state.strictActive) {
                    OutlinedButton(
                        onClick = onReset,
                        modifier = Modifier
                            .height(52.dp)
                            .testTag("timer_reset_button"),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Icon(Icons.Filled.Refresh, contentDescription = "Reset timer")
                    }
                }

                Button(
                    onClick = {
                        if (settings.timerRunning) onPause() else onStartResume()
                    },
                    enabled = !(settings.timerRunning && state.strictActive),
                    modifier = Modifier
                        .weight(1f)
                        .height(54.dp)
                        .testTag("timer_start_pause_button"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = primaryColor)
                ) {
                    Icon(
                        when {
                            settings.timerRunning && state.strictActive -> Icons.Filled.Lock
                            settings.timerRunning -> Icons.Filled.Pause
                            else -> Icons.Filled.PlayArrow
                        },
                        contentDescription = null
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        when {
                            settings.timerRunning && state.strictActive -> "Locked in Strict Mode"
                            settings.timerRunning -> "Pause"
                            remaining < total -> "Resume"
                            else -> "Start Focus"
                        },
                        fontWeight = FontWeight.Bold
                    )
                }

                if (remaining < total && !state.strictActive) {
                    OutlinedButton(
                        onClick = onFinishEarly,
                        modifier = Modifier
                            .height(52.dp)
                            .testTag("timer_finish_button"),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Icon(Icons.Filled.Check, contentDescription = "Save and finish session")
                    }
                }
            }
        }
    }
}

@Composable
private fun AlarmCard(
    alarm: AlarmEntity,
    onToggle: () -> Unit,
    onClick: () -> Unit
) {
    val amPm = if (alarm.hour >= 12) "PM" else "AM"
    val h12 = when {
        alarm.hour == 0 -> 12
        alarm.hour > 12 -> alarm.hour - 12
        else -> alarm.hour
    }
    val timeText = String.format(Locale.US, "%d:%02d", h12, alarm.minute)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable { onClick() }
            .testTag("alarm_card_${alarm.id}"),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = if (alarm.enabled) 2.dp else 0.dp
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = timeText,
                        fontFamily = JetBrainsMonoFontFamily,
                        style = MaterialTheme.typography.headlineLarge,
                        color = if (alarm.enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = amPm,
                        style = MaterialTheme.typography.titleMedium,
                        color = if (alarm.enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 3.dp)
                    )
                }
                Text(
                    text = "${alarm.label} • ${DayBits.formatDays(alarm.daysMask)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (alarm.autoStartFocusMinutes > 0) {
                    StatusPill(
                        text = "Auto-focus ${alarm.autoStartFocusMinutes}m",
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.primary
                    )
                }
            }
            Switch(
                checked = alarm.enabled,
                onCheckedChange = { onToggle() },
                modifier = Modifier.testTag("alarm_switch_${alarm.id}")
            )
        }
    }
}

@Composable
private fun SessionRow(session: FocusSessionEntity) {
    val timeStr = remember(session.startedAtMillis) {
        SimpleDateFormat("EEE, h:mm a", Locale.getDefault()).format(Date(session.startedAtMillis))
    }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(session.taskTitle, style = MaterialTheme.typography.titleMedium)
                Text(
                    "$timeStr • ${session.mode.replaceFirstChar { it.uppercase() }}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                "${session.durationMinutes}m",
                fontFamily = JetBrainsMonoFontFamily,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun CustomTimerMinutesDialog(
    onConfirm: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    var input by remember { mutableStateOf("40") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Custom Timer Duration") },
        text = {
            OutlinedTextField(
                value = input,
                onValueChange = { if (it.all(Char::isDigit)) input = it.take(3) },
                label = { Text("Minutes (1–240)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Button(onClick = {
                val mins = input.toIntOrNull()?.coerceIn(1, 240) ?: 25
                onConfirm(mins)
            }) { Text("Set") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AlarmEditorSheet(
    initial: AlarmEntity?,
    onSave: (AlarmEntity) -> Unit,
    onDelete: (() -> Unit)?,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var hour by remember { mutableIntStateOf(initial?.hour ?: 6) }
    var minute by remember { mutableIntStateOf(initial?.minute ?: 30) }
    var label by remember { mutableStateOf(initial?.label ?: "Morning Study") }
    var daysMask by remember { mutableIntStateOf(initial?.daysMask ?: DayBits.ALL) }
    var vibrate by remember { mutableStateOf(initial?.vibrate ?: true) }
    var autoFocus by remember { mutableIntStateOf(initial?.autoStartFocusMinutes ?: 0) }
    var showTimePicker by remember { mutableStateOf(false) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                if (initial == null) "New Alarm" else "Edit Alarm",
                style = MaterialTheme.typography.headlineMedium
            )

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .clickable { showTimePicker = true }
                    .testTag("alarm_time_picker_trigger"),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Box(
                    modifier = Modifier.padding(vertical = 22.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = TimeWindowEvaluator.format24Hour(hour, minute),
                        style = MaterialTheme.typography.displayLarge.copy(
                            color = MaterialTheme.colorScheme.primary
                        )
                    )
                }
            }

            OutlinedTextField(
                value = label,
                onValueChange = { label = it },
                label = { Text("Alarm label") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("alarm_label_input")
            )

            Text("Repeat Days", style = MaterialTheme.typography.labelLarge)
            DayOfWeekSelector(daysMask = daysMask, onDaysMaskChange = { daysMask = it })

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Vibrate", style = MaterialTheme.typography.titleMedium)
                Switch(checked = vibrate, onCheckedChange = { vibrate = it })
            }

            Text("Auto-start Focus Timer when alarm rings", style = MaterialTheme.typography.labelLarge)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(0 to "Off", 15 to "15m", 25 to "25m", 45 to "45m", 60 to "60m").forEach { (mins, text) ->
                    FilterChip(
                        selected = autoFocus == mins,
                        onClick = { autoFocus = mins },
                        label = { Text(text) }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (onDelete != null) {
                    OutlinedButton(
                        onClick = onDelete,
                        modifier = Modifier.height(50.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Filled.Delete, contentDescription = "Delete alarm", tint = FocusTheme.colors.strict)
                    }
                }
                Button(
                    onClick = {
                        onSave(
                            (initial ?: AlarmEntity()).copy(
                                hour = hour,
                                minute = minute,
                                label = label.trim().ifBlank { "Alarm" },
                                enabled = true,
                                daysMask = daysMask,
                                vibrate = vibrate,
                                autoStartFocusMinutes = autoFocus
                            )
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("save_alarm_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Save Alarm", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }

    if (showTimePicker) {
        FocusTimePickerDialog(
            title = "Alarm Time",
            initialHour = hour,
            initialMinute = minute,
            onConfirm = { h, m ->
                hour = h
                minute = m
                showTimePicker = false
            },
            onDismiss = { showTimePicker = false }
        )
    }
}
