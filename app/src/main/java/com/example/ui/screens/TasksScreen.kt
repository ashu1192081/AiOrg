package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.TaskEntity
import com.example.data.TaskFrequency
import com.example.data.TaskPeriodHelper
import com.example.data.TaskPriority
import com.example.ui.MainUiState
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.FocusTimePickerDialog
import com.example.ui.components.StatusPill
import com.example.ui.theme.FocusTheme
import com.example.ui.theme.JetBrainsMonoFontFamily
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private enum class TaskFilter(val label: String) {
    ALL("All"),
    DAILY("Daily"),
    MONTHLY("Monthly"),
    HIGH("High Priority"),
    ONCE("One-Time"),
    DONE("Done")
}

@Composable
fun TasksScreen(
    state: MainUiState,
    onSaveTask: (TaskEntity) -> Unit,
    onToggleTask: (TaskEntity) -> Unit,
    onDeleteTask: (TaskEntity) -> Unit,
    onFocusOnTask: (TaskEntity) -> Unit,
    externalOpenAdd: Boolean,
    onExternalAddConsumed: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedFilter by remember { mutableStateOf(TaskFilter.ALL) }
    var sortByTime by remember { mutableStateOf(false) }
    var editingTask by remember { mutableStateOf<TaskEntity?>(null) }
    var showEditor by remember { mutableStateOf(false) }

    if (externalOpenAdd) {
        editingTask = null
        showEditor = true
        onExternalAddConsumed()
    }

    val now = state.nowMillis
    val filteredTasks = remember(state.tasks, selectedFilter, sortByTime, now / 60_000L) {
        val base = when (selectedFilter) {
            TaskFilter.ALL -> state.tasks
            TaskFilter.DAILY -> state.tasks.filter { it.frequency == TaskFrequency.DAILY.code }
            TaskFilter.MONTHLY -> state.tasks.filter { it.frequency == TaskFrequency.MONTHLY.code }
            TaskFilter.HIGH -> state.tasks.filter {
                !TaskPeriodHelper.isCompletedForCurrentPeriod(it, now) && it.priority == TaskPriority.HIGH.level
            }
            TaskFilter.ONCE -> state.tasks.filter { it.frequency == TaskFrequency.ONCE.code }
            TaskFilter.DONE -> state.tasks.filter { TaskPeriodHelper.isCompletedForCurrentPeriod(it, now) }
        }
        if (sortByTime) {
            base.sortedWith(
                compareBy<TaskEntity> { TaskPeriodHelper.isCompletedForCurrentPeriod(it, now) }
                    .thenBy { it.scheduledAtMillis }
            )
        } else {
            base.sortedWith(
                compareBy<TaskEntity> { TaskPeriodHelper.isCompletedForCurrentPeriod(it, now) }
                    .thenBy { it.priority }
                    .thenBy { it.scheduledAtMillis }
            )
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Tasks & Goals",
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "${state.dailyCompletedCount}/${state.dailyTasksCount} daily • ${state.monthlyCompletedCount}/${state.monthlyTasksCount} monthly",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { sortByTime = !sortByTime }
                            .testTag("tasks_sort_toggle"),
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Filled.Sort,
                                contentDescription = "Sort tasks",
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (sortByTime) "By Time" else "By Priority",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TaskFilter.entries.forEach { filter ->
                        FilterChip(
                            selected = selectedFilter == filter,
                            onClick = { selectedFilter = filter },
                            label = { Text(filter.label) },
                            modifier = Modifier.testTag("task_filter_${filter.name.lowercase()}")
                        )
                    }
                }
            }

            if (filteredTasks.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = {
                            Icon(
                                Icons.Filled.TaskAlt,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        },
                        title = when (selectedFilter) {
                            TaskFilter.DAILY -> "No daily tasks yet"
                            TaskFilter.MONTHLY -> "No monthly tasks yet"
                            TaskFilter.ALL -> "No tasks scheduled yet"
                            else -> "No matching tasks"
                        },
                        subtitle = "Create Daily habits, Monthly goals, or One-Time tasks. Tick them complete for applause!",
                        actionLabel = "Add Task",
                        onAction = {
                            editingTask = null
                            showEditor = true
                        }
                    )
                }
            } else {
                items(filteredTasks, key = { it.id }) { task ->
                    val isDoneNow = TaskPeriodHelper.isCompletedForCurrentPeriod(task, now)
                    TaskCard(
                        task = task,
                        isDoneForPeriod = isDoneNow,
                        onToggle = { onToggleTask(task) },
                        onEdit = {
                            editingTask = task
                            showEditor = true
                        },
                        onFocus = { onFocusOnTask(task) }
                    )
                }
            }

            item { Spacer(Modifier.height(80.dp)) }
        }
    }

    if (showEditor) {
        val defaultFreq = when (selectedFilter) {
            TaskFilter.DAILY -> TaskFrequency.DAILY
            TaskFilter.MONTHLY -> TaskFrequency.MONTHLY
            else -> TaskFrequency.ONCE
        }
        TaskEditorSheet(
            initial = editingTask,
            defaultFrequency = defaultFreq,
            onSave = { task ->
                onSaveTask(task)
                showEditor = false
            },
            onDelete = editingTask?.let { t ->
                {
                    onDeleteTask(t)
                    showEditor = false
                }
            },
            onDismiss = { showEditor = false }
        )
    }
}

@Composable
private fun TaskCard(
    task: TaskEntity,
    isDoneForPeriod: Boolean,
    onToggle: () -> Unit,
    onEdit: () -> Unit,
    onFocus: () -> Unit
) {
    val focusColors = FocusTheme.colors
    val priority = TaskPriority.fromLevel(task.priority)
    val frequency = TaskFrequency.fromCode(task.frequency)
    val accentColor by animateColorAsState(
        targetValue = when {
            isDoneForPeriod -> focusColors.allowed
            priority == TaskPriority.HIGH -> focusColors.strict
            priority == TaskPriority.MEDIUM -> focusColors.warning
            else -> focusColors.allowed
        },
        label = "priorityAccent"
    )
    val formattedSchedule = remember(task.scheduledAtMillis, task.frequency, task.dayOfMonth) {
        val timePart = SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(task.scheduledAtMillis))
        when (frequency) {
            TaskFrequency.DAILY -> "Every day • $timePart"
            TaskFrequency.MONTHLY -> "Day ${task.dayOfMonth} each month • $timePart"
            TaskFrequency.ONCE -> SimpleDateFormat("EEE, d MMM • h:mm a", Locale.getDefault()).format(Date(task.scheduledAtMillis))
        }
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable { onEdit() }
            .testTag("task_item_card_${task.id}"),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = if (isDoneForPeriod) 0.dp else 1.5.dp
    ) {
        Row(
            modifier = Modifier.padding(end = 6.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(58.dp)
                    .clip(RoundedCornerShape(topEnd = 4.dp, bottomEnd = 4.dp))
                    .background(accentColor)
            )
            IconButton(
                onClick = onToggle,
                modifier = Modifier.testTag("task_toggle_${task.id}")
            ) {
                Icon(
                    if (isDoneForPeriod) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                    contentDescription = if (isDoneForPeriod) "Completed" else "Mark complete",
                    tint = accentColor
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (isDoneForPeriod) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                    textDecoration = if (isDoneForPeriod) TextDecoration.LineThrough else TextDecoration.None,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (task.notes.isNotBlank()) {
                    Text(
                        text = task.notes,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (frequency != TaskFrequency.ONCE) {
                        StatusPill(
                            text = if (frequency == TaskFrequency.DAILY) "Daily" else "Monthly",
                            containerColor = if (frequency == TaskFrequency.DAILY) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                focusColors.allowedContainer
                            },
                            contentColor = if (frequency == TaskFrequency.DAILY) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                focusColors.allowed
                            }
                        )
                    }
                    StatusPill(
                        text = priority.label,
                        containerColor = accentColor.copy(alpha = 0.14f),
                        contentColor = accentColor
                    )
                    if (task.totalCompletions > 0 && frequency != TaskFrequency.ONCE) {
                        StatusPill(
                            text = "${task.totalCompletions}x done",
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        StatusPill(
                            text = task.category,
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        when {
                            frequency == TaskFrequency.DAILY -> Icons.Filled.Repeat
                            frequency == TaskFrequency.MONTHLY -> Icons.Filled.CalendarMonth
                            task.hasReminder -> Icons.Filled.NotificationsActive
                            else -> Icons.Filled.Schedule
                        },
                        contentDescription = null,
                        tint = if (task.hasReminder && !isDoneForPeriod) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = formattedSchedule,
                        fontFamily = JetBrainsMonoFontFamily,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (!isDoneForPeriod) {
                IconButton(
                    onClick = onFocus,
                    modifier = Modifier.testTag("task_focus_${task.id}")
                ) {
                    Icon(
                        Icons.Filled.PlayArrow,
                        contentDescription = "Focus on this task",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TaskEditorSheet(
    initial: TaskEntity?,
    defaultFrequency: TaskFrequency,
    onSave: (TaskEntity) -> Unit,
    onDelete: (() -> Unit)?,
    onDismiss: () -> Unit
) {
    val focusColors = FocusTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val initialCal = remember(initial) {
        Calendar.getInstance().apply {
            if (initial != null) {
                timeInMillis = initial.scheduledAtMillis
            } else {
                add(Calendar.HOUR_OF_DAY, 1)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
            }
        }
    }

    var title by remember { mutableStateOf(initial?.title.orEmpty()) }
    var notes by remember { mutableStateOf(initial?.notes.orEmpty()) }
    var frequency by remember {
        mutableStateOf(
            if (initial != null) TaskFrequency.fromCode(initial.frequency) else defaultFrequency
        )
    }
    var dayOfMonth by remember {
        mutableIntStateOf(initial?.dayOfMonth ?: initialCal.get(Calendar.DAY_OF_MONTH))
    }
    var priority by remember { mutableIntStateOf(initial?.priority ?: TaskPriority.HIGH.level) }
    var category by remember { mutableStateOf(initial?.category ?: "Study") }
    var hasReminder by remember { mutableStateOf(initial?.hasReminder ?: true) }
    var scheduledMillis by remember { mutableLongStateOf(initialCal.timeInMillis) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }

    val categories = listOf("Study", "Work", "Health", "Personal")
    val formattedDate = remember(scheduledMillis) {
        SimpleDateFormat("EEE, d MMM yyyy", Locale.getDefault()).format(Date(scheduledMillis))
    }
    val formattedTime = remember(scheduledMillis) {
        SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(scheduledMillis))
    }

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
            Text(
                text = if (initial == null) "Assign Task" else "Edit Task",
                style = MaterialTheme.typography.headlineMedium
            )

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Task title") },
                placeholder = {
                    Text(
                        when (frequency) {
                            TaskFrequency.DAILY -> "e.g., Practice Maths 1 hour"
                            TaskFrequency.MONTHLY -> "e.g., Pay rent / Monthly mock review"
                            TaskFrequency.ONCE -> "e.g., Revise Physics Chapter 4"
                        }
                    )
                },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("task_title_input")
            )

            Text("Repeat Schedule", style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TaskFrequency.entries.forEach { freq ->
                    FilterChip(
                        selected = frequency == freq,
                        onClick = { frequency = freq },
                        label = { Text(freq.label) },
                        modifier = Modifier.testTag("task_freq_${freq.name.lowercase()}")
                    )
                }
            }

            if (frequency == TaskFrequency.MONTHLY) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                        Text(
                            text = "Repeat on day $dayOfMonth of every month",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Slider(
                            value = dayOfMonth.toFloat(),
                            onValueChange = { dayOfMonth = it.toInt().coerceIn(1, 31) },
                            valueRange = 1f..31f,
                            steps = 29
                        )
                    }
                }
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Notes (optional)") },
                minLines = 2,
                maxLines = 3,
                modifier = Modifier.fillMaxWidth()
            )

            Text("Priority", style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TaskPriority.entries.forEach { p ->
                    val tint = when (p) {
                        TaskPriority.HIGH -> focusColors.strict
                        TaskPriority.MEDIUM -> focusColors.warning
                        TaskPriority.LOW -> focusColors.allowed
                    }
                    FilterChip(
                        selected = priority == p.level,
                        onClick = { priority = p.level },
                        label = {
                            Text(
                                p.label,
                                color = if (priority == p.level) tint else MaterialTheme.colorScheme.onSurface
                            )
                        },
                        modifier = Modifier.testTag("task_priority_${p.name.lowercase()}")
                    )
                }
            }

            Text("Category", style = MaterialTheme.typography.labelLarge)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                categories.forEach { cat ->
                    FilterChip(
                        selected = category == cat,
                        onClick = { category = cat },
                        label = { Text(cat) }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (frequency == TaskFrequency.ONCE) {
                    OutlinedButton(
                        onClick = { showDatePicker = true },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text(formattedDate, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                OutlinedButton(
                    onClick = { showTimePicker = true },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(
                        if (frequency == TaskFrequency.ONCE) formattedTime else "Reminder • $formattedTime",
                        fontFamily = JetBrainsMonoFontFamily
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Reminder Notification", style = MaterialTheme.typography.titleMedium)
                    Text(
                        when (frequency) {
                            TaskFrequency.DAILY -> "Notify every day at this time"
                            TaskFrequency.MONTHLY -> "Notify on day $dayOfMonth each month"
                            TaskFrequency.ONCE -> "Notify me at the scheduled time"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = hasReminder,
                    onCheckedChange = { hasReminder = it },
                    modifier = Modifier.testTag("task_reminder_switch")
                )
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
                        Icon(Icons.Filled.Delete, contentDescription = "Delete task", tint = focusColors.strict)
                    }
                }
                Button(
                    onClick = {
                        if (title.isNotBlank()) {
                            onSave(
                                (initial ?: TaskEntity(title = title.trim())).copy(
                                    title = title.trim(),
                                    notes = notes.trim(),
                                    priority = priority,
                                    category = category,
                                    scheduledAtMillis = scheduledMillis,
                                    hasReminder = hasReminder,
                                    frequency = frequency.code,
                                    dayOfMonth = dayOfMonth.coerceIn(1, 31)
                                )
                            )
                        }
                    },
                    enabled = title.isNotBlank(),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("save_task_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (initial == null) "Save Task" else "Update Task", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = scheduledMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    val picked = datePickerState.selectedDateMillis
                    if (picked != null) {
                        val oldCal = Calendar.getInstance().apply { timeInMillis = scheduledMillis }
                        val newCal = Calendar.getInstance().apply { timeInMillis = picked }
                        oldCal.set(
                            newCal.get(Calendar.YEAR),
                            newCal.get(Calendar.MONTH),
                            newCal.get(Calendar.DAY_OF_MONTH)
                        )
                        scheduledMillis = oldCal.timeInMillis
                    }
                    showDatePicker = false
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showTimePicker) {
        val cal = Calendar.getInstance().apply { timeInMillis = scheduledMillis }
        FocusTimePickerDialog(
            title = "Reminder Time",
            initialHour = cal.get(Calendar.HOUR_OF_DAY),
            initialMinute = cal.get(Calendar.MINUTE),
            onConfirm = { h, m ->
                cal.set(Calendar.HOUR_OF_DAY, h)
                cal.set(Calendar.MINUTE, m)
                cal.set(Calendar.SECOND, 0)
                scheduledMillis = cal.timeInMillis
                showTimePicker = false
            },
            onDismiss = { showTimePicker = false }
        )
    }
}
