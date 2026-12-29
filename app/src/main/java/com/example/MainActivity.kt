package com.example

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.MainTab
import com.example.ui.FocusViewModel
import com.example.ui.components.CelebrationOverlay
import com.example.ui.components.LockInBackdrop
import com.example.ui.screens.AppsScreen
import com.example.ui.screens.ClockScreen
import com.example.ui.screens.ModesScreen
import com.example.ui.screens.TasksScreen
import com.example.ui.screens.TodayScreen
import com.example.ui.theme.FocusTheme
import com.example.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {

    private val viewModel: FocusViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()
            val celebrationMessage by viewModel.celebrationMessage.collectAsStateWithLifecycle()
            val snackbarHostState = remember { SnackbarHostState() }

            val notifPermLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestPermission(),
                onResult = { viewModel.refreshPermissions() }
            )

            LaunchedEffect(snackbarMessage) {
                snackbarMessage?.let { msg ->
                    snackbarHostState.showSnackbar(msg)
                    viewModel.clearSnackbar()
                }
            }

            MyApplicationTheme(themeOption = state.settings.themeOption) {
                Box(modifier = Modifier.fillMaxSize()) {
                    FocusLockShell(
                        state = state,
                        snackbarHostState = snackbarHostState,
                        viewModel = viewModel,
                        onRequestPostNotifications = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                viewModel.refreshPermissions()
                            }
                        }
                    )
                    CelebrationOverlay(
                        message = celebrationMessage,
                        onDismiss = viewModel::clearCelebration
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshPermissions()
    }
}

@Composable
private fun FocusLockShell(
    state: com.example.ui.MainUiState,
    snackbarHostState: SnackbarHostState,
    viewModel: FocusViewModel,
    onRequestPostNotifications: () -> Unit
) {
    var currentTab by rememberSaveable { mutableStateOf(MainTab.TODAY) }
    var openNewTaskTrigger by remember { mutableStateOf(false) }
    var clockSubTabTrigger by remember { mutableStateOf<Int?>(null) }

    BackHandler(enabled = currentTab != MainTab.TODAY) {
        currentTab = MainTab.TODAY
    }

    LockInBackdrop(modifier = Modifier.fillMaxSize()) {
        BoxWithConstraints(
            modifier = Modifier.fillMaxSize()
        ) {
            val useRail = maxWidth >= 600.dp

            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(snackbarHostState) },
            floatingActionButton = {
                if (currentTab == MainTab.TODAY || currentTab == MainTab.TASKS) {
                    FloatingActionButton(
                        onClick = {
                            currentTab = MainTab.TASKS
                            openNewTaskTrigger = true
                        },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.testTag("fab_add_task")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = "Add task")
                    }
                }
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar {
                        MainTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    TabIcon(tab = tab, selected = selected, strictActive = state.strictActive)
                                },
                                label = { Text(tab.label, maxLines = 1) },
                                modifier = Modifier.testTag("nav_${tab.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                        modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing)
                    ) {
                        MainTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    TabIcon(tab = tab, selected = selected, strictActive = state.strictActive)
                                },
                                label = { Text(tab.label, maxLines = 1) },
                                modifier = Modifier.testTag("rail_${tab.name.lowercase()}")
                            )
                        }
                    }
                }

                when (currentTab) {
                    MainTab.TODAY -> TodayScreen(
                        state = state,
                        onNavigateTab = { currentTab = it },
                        onToggleTask = viewModel::toggleTaskCompleted,
                        onFocusOnTask = { task ->
                            viewModel.setTimerLabelAndFocus(task.title, 25)
                            clockSubTabTrigger = 0
                            currentTab = MainTab.CLOCK
                        },
                        onOpenNewTask = {
                            currentTab = MainTab.TASKS
                            openNewTaskTrigger = true
                        },
                        onRequestPermissionsSheet = { currentTab = MainTab.MODES },
                        modifier = Modifier.weight(1f)
                    )

                    MainTab.TASKS -> TasksScreen(
                        state = state,
                        onSaveTask = viewModel::saveTask,
                        onToggleTask = viewModel::toggleTaskCompleted,
                        onDeleteTask = viewModel::deleteTask,
                        onFocusOnTask = { task ->
                            viewModel.setTimerLabelAndFocus(task.title, 25)
                            clockSubTabTrigger = 0
                            currentTab = MainTab.CLOCK
                        },
                        externalOpenAdd = openNewTaskTrigger,
                        onExternalAddConsumed = { openNewTaskTrigger = false },
                        modifier = Modifier.weight(1f)
                    )

                    MainTab.APPS -> AppsScreen(
                        state = state,
                        onSaveRule = viewModel::saveAppRule,
                        onToggleAppBlock = viewModel::toggleAppBlockDirect,
                        onToggleNotifBlock = viewModel::toggleNotificationBlockDirect,
                        onBypassApp = { pkg -> viewModel.bypassAppTemporarily(pkg) },
                        onVerifyPassword = viewModel::verifyPassword,
                        onClearSilencedLog = viewModel::clearSilencedLog,
                        onOpenPermissions = { currentTab = MainTab.MODES },
                        modifier = Modifier.weight(1f)
                    )

                    MainTab.CLOCK -> ClockScreen(
                        state = state,
                        onSelectPreset = viewModel::selectTimerPreset,
                        onStartResumeTimer = viewModel::startOrResumeTimer,
                        onPauseTimer = viewModel::pauseTimer,
                        onResetTimer = viewModel::resetTimer,
                        onFinishTimerEarly = viewModel::finishTimerEarly,
                        onToggleTimerBlockApps = viewModel::toggleTimerBlockApps,
                        onSaveAlarm = viewModel::saveAlarm,
                        onToggleAlarm = viewModel::toggleAlarm,
                        onDeleteAlarm = viewModel::deleteAlarm,
                        externalSubTab = clockSubTabTrigger,
                        onExternalSubTabConsumed = { clockSubTabTrigger = null },
                        modifier = Modifier.weight(1f)
                    )

                    MainTab.MODES -> ModesScreen(
                        state = state,
                        onStartStrictMode = viewModel::startStrictMode,
                        onSetStrictBlockAllNotifs = viewModel::setStrictBlockAllNotifications,
                        onSavePassword = viewModel::savePassword,
                        onRemovePassword = viewModel::removePassword,
                        onVerifyPassword = viewModel::verifyPassword,
                        onSetBypassMinutes = viewModel::setBypassMinutesDefault,
                        onPauseProtection = viewModel::pauseProtection,
                        onResumeProtection = viewModel::resumeProtectionNow,
                        onSetTheme = viewModel::setThemeOption,
                        onSetClapSoundEnabled = viewModel::setClapSoundEnabled,
                        onRequestPostNotifications = onRequestPostNotifications,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
    }
}

@Composable
private fun TabIcon(tab: MainTab, selected: Boolean, strictActive: Boolean) {
    val icon = when (tab) {
        MainTab.TODAY -> if (selected) Icons.Filled.Dashboard else Icons.Outlined.Dashboard
        MainTab.TASKS -> if (selected) Icons.Filled.TaskAlt else Icons.Outlined.TaskAlt
        MainTab.APPS -> if (selected) Icons.Filled.Apps else Icons.Outlined.Apps
        MainTab.CLOCK -> if (selected) Icons.Filled.Timer else Icons.Outlined.Timer
        MainTab.MODES -> when {
            strictActive -> Icons.Filled.Lock
            selected -> Icons.Filled.Shield
            else -> Icons.Outlined.Shield
        }
    }
    Icon(
        imageVector = icon,
        contentDescription = tab.label,
        tint = if (tab == MainTab.MODES && strictActive) {
            FocusTheme.colors.strict
        } else {
            androidx.compose.material3.LocalContentColor.current
        }
    )
}
