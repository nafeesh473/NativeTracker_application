package com.example.ui.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.TrackChanges
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.TrackChanges
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.R
import com.example.core.model.TargetType
import com.example.data.db.TargetEntity
import com.example.data.db.TaskEntity
import com.example.ui.components.ConfirmDialog
import com.example.ui.components.TargetFormSheet
import com.example.ui.components.TaskFormSheet
import com.example.ui.screens.CalendarScreen
import com.example.ui.screens.ChallengeDetailScreen
import com.example.ui.screens.ChallengesScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TargetsScreen
import com.example.ui.viewmodel.MyTargetViewModel
import com.example.ui.viewmodel.UiEvent

private object Routes {
    const val HOME = "home"
    const val TARGETS = "targets"
    const val CHALLENGES = "challenges"
    const val CALENDAR = "calendar"
    const val SETTINGS = "settings"
    const val REPORTS = "reports"
    const val TARGET_DETAIL = "target_detail/{targetId}"

    fun targetDetail(id: String) = "target_detail/$id"
}

private data class BottomNavTab(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
)

private val MAIN_TABS = listOf(
    BottomNavTab(Routes.HOME, R.string.nav_home, Icons.Filled.Home, Icons.Outlined.Home),
    BottomNavTab(Routes.TARGETS, R.string.nav_targets, Icons.Filled.Flag, Icons.Outlined.Flag),
    BottomNavTab(Routes.CHALLENGES, R.string.nav_challenges, Icons.Filled.TrackChanges, Icons.Outlined.TrackChanges),
    BottomNavTab(Routes.CALENDAR, R.string.nav_calendar, Icons.Filled.CalendarMonth, Icons.Outlined.CalendarMonth),
    BottomNavTab(Routes.SETTINGS, R.string.nav_settings, Icons.Filled.Settings, Icons.Outlined.Settings),
)

@Composable
fun MyTargetApp(viewModel: MyTargetViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val isSaving by viewModel.isSaving.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is UiEvent.ShowMessage -> {
                    snackbarHostState.showSnackbar(
                        message = event.message,
                        duration = if (event.isError) SnackbarDuration.Long else SnackbarDuration.Short,
                    )
                }
            }
        }
    }

    // Modal state
    var showTargetSheet by remember { mutableStateOf(false) }
    var editingTarget by remember { mutableStateOf<TargetEntity?>(null) }
    var targetInitialType by remember { mutableStateOf(TargetType.CUSTOM) }

    var showTaskSheet by remember { mutableStateOf(false) }
    var editingTask by remember { mutableStateOf<TaskEntity?>(null) }
    var taskDefaultDate by remember { mutableStateOf(state.todayDate) }
    var taskDefaultTargetId by remember { mutableStateOf<String?>(null) }

    var targetPendingDelete by remember { mutableStateOf<TargetEntity?>(null) }
    var taskPendingDelete by remember { mutableStateOf<TaskEntity?>(null) }

    val showChrome = currentRoute in MAIN_TABS.map { it.route }

    fun openCreateTarget(type: TargetType = TargetType.CUSTOM) {
        editingTarget = null
        targetInitialType = type
        showTargetSheet = true
    }

    fun openEditTarget(target: TargetEntity) {
        editingTarget = target
        showTargetSheet = true
    }

    fun openCreateTask(date: String = state.todayDate, linkedTargetId: String? = null) {
        editingTask = null
        taskDefaultDate = date
        taskDefaultTargetId = linkedTargetId
        showTaskSheet = true
    }

    fun openEditTask(task: TaskEntity) {
        editingTask = task
        taskDefaultDate = task.taskDate
        taskDefaultTargetId = task.targetId
        showTaskSheet = true
    }

    fun navigateTopLevel(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = {
                SnackbarHost(snackbarHostState) { data ->
                    Snackbar(snackbarData = data)
                }
            },
            bottomBar = {
                if (showChrome && !useRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                        windowInsets = WindowInsets.navigationBars,
                    ) {
                        MAIN_TABS.forEach { tab ->
                            val selected = currentRoute == tab.route
                            val label = stringResource(tab.labelRes)
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTopLevel(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = label,
                                    )
                                },
                                label = { Text(label, maxLines = 1) },
                                modifier = Modifier.testTag("nav_tab_${tab.route}"),
                            )
                        }
                    }
                }
            },
            floatingActionButton = {
                if (currentRoute == Routes.TARGETS || currentRoute == Routes.CHALLENGES) {
                    FloatingActionButton(
                        onClick = {
                            openCreateTarget(
                                if (currentRoute == Routes.CHALLENGES) TargetType.CUSTOM else TargetType.DAILY,
                            )
                        },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.testTag("fab_add_target"),
                    ) {
                        Icon(
                            Icons.Outlined.Add,
                            contentDescription = stringResource(R.string.cd_add_target),
                        )
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (showChrome && useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                        modifier = Modifier
                            .fillMaxHeight()
                            .windowInsetsPadding(WindowInsets.navigationBars),
                    ) {
                        MAIN_TABS.forEach { tab ->
                            val selected = currentRoute == tab.route
                            val label = stringResource(tab.labelRes)
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTopLevel(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = label,
                                    )
                                },
                                label = { Text(label, maxLines = 1) },
                                modifier = Modifier.testTag("rail_tab_${tab.route}"),
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = Routes.HOME,
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 840.dp),
                    ) {
                        composable(Routes.HOME) {
                            DashboardScreen(
                                state = state,
                                onQuickAddTarget = { openCreateTarget(TargetType.CUSTOM) },
                                onQuickAddTask = { openCreateTask(state.todayDate) },
                                onOpenTarget = { id -> navController.navigate(Routes.targetDetail(id)) },
                                onSeeAllTargets = { navigateTopLevel(Routes.TARGETS) },
                                onSeeAllChallenges = { navigateTopLevel(Routes.CHALLENGES) },
                                onOpenReports = { navController.navigate(Routes.REPORTS) },
                                onEditTask = { openEditTask(it) },
                                onChangeTaskStatus = { id, status -> viewModel.updateTaskStatus(id, status) },
                                onDeleteTask = { taskPendingDelete = it },
                            )
                        }

                        composable(Routes.TARGETS) {
                            TargetsScreen(
                                state = state,
                                onCreateTarget = { openCreateTarget(TargetType.MONTHLY) },
                                onOpenTarget = { id -> navController.navigate(Routes.targetDetail(id)) },
                                onEditTarget = { openEditTarget(it) },
                                onChangeTargetStatus = { id, status -> viewModel.updateTargetStatus(id, status) },
                                onDeleteTarget = { targetPendingDelete = it },
                            )
                        }

                        composable(Routes.CHALLENGES) {
                            ChallengesScreen(
                                state = state,
                                onCreateChallenge = { openCreateTarget(TargetType.CUSTOM) },
                                onOpenChallenge = { id -> navController.navigate(Routes.targetDetail(id)) },
                                onEditTarget = { openEditTarget(it) },
                                onChangeTargetStatus = { id, status -> viewModel.updateTargetStatus(id, status) },
                                onDeleteTarget = { targetPendingDelete = it },
                            )
                        }

                        composable(Routes.CALENDAR) {
                            CalendarScreen(
                                state = state,
                                isSaving = isSaving,
                                onAddTaskForDate = { date -> openCreateTask(date) },
                                onEditTask = { openEditTask(it) },
                                onChangeTaskStatus = { id, status -> viewModel.updateTaskStatus(id, status) },
                                onDeleteTask = { taskPendingDelete = it },
                                onOpenTarget = { id -> navController.navigate(Routes.targetDetail(id)) },
                                onUpdateChallengeDay = { dayId, status, note, onDone ->
                                    viewModel.updateChallengeDay(dayId, status, note, onDone)
                                },
                            )
                        }

                        composable(Routes.SETTINGS) {
                            SettingsScreen(
                                state = state,
                                onUpdateSettings = { viewModel.updateSettings(it) },
                                onExportJson = { viewModel.exportBackupJson() },
                                onImportJson = { viewModel.importBackupJson(it) },
                                onClearAllData = { viewModel.clearAllUserData() },
                                onOpenReports = { navController.navigate(Routes.REPORTS) },
                                onNotifyMessage = { msg, err -> viewModel.emitMessage(msg, err) },
                            )
                        }

                        composable(Routes.REPORTS) {
                            ReportsScreen(
                                state = state,
                                computeReports = viewModel::computeReports,
                                onBack = { navController.popBackStack() },
                            )
                        }

                        composable(
                            route = Routes.TARGET_DETAIL,
                            arguments = listOf(navArgument("targetId") { type = NavType.StringType }),
                        ) { backStackEntry ->
                            val targetId = backStackEntry.arguments?.getString("targetId").orEmpty()
                            ChallengeDetailScreen(
                                targetId = targetId,
                                state = state,
                                isSaving = isSaving,
                                onBack = { navController.popBackStack() },
                                onEditTarget = { openEditTarget(it) },
                                onChangeTargetStatus = { id, status -> viewModel.updateTargetStatus(id, status) },
                                onDeleteTarget = { targetPendingDelete = it },
                                onUpdateDay = { dayId, status, note, onDone ->
                                    viewModel.updateChallengeDay(dayId, status, note, onDone)
                                },
                                onAddLinkedTask = { linkedId -> openCreateTask(state.todayDate, linkedId) },
                                onEditTask = { openEditTask(it) },
                                onChangeTaskStatus = { id, status -> viewModel.updateTaskStatus(id, status) },
                                onDeleteTask = { taskPendingDelete = it },
                            )
                        }
                    }
                }
            }
        }
    }

    if (showTargetSheet) {
        TargetFormSheet(
            editingTarget = editingTarget,
            initialType = targetInitialType,
            defaultStartDate = state.todayDate,
            dateFormatPattern = state.settings.dateFormat.pattern,
            isSaving = isSaving,
            onDismiss = { showTargetSheet = false },
            onSave = { title, desc, type, startDate, duration, status ->
                val editingId = editingTarget?.id
                viewModel.saveTarget(
                    editingId = editingId,
                    title = title,
                    description = desc,
                    targetType = type,
                    startDate = startDate,
                    durationDays = duration,
                    status = status,
                ) {
                    showTargetSheet = false
                }
            },
        )
    }

    if (showTaskSheet) {
        val currentEditingTask = editingTask
        TaskFormSheet(
            editingTask = currentEditingTask,
            defaultDate = taskDefaultDate,
            initialTargetId = if (currentEditingTask == null) taskDefaultTargetId else null,
            availableTargets = state.targets,
            dateFormatPattern = state.settings.dateFormat.pattern,
            isSaving = isSaving,
            onDismiss = { showTaskSheet = false },
            onDelete = if (currentEditingTask != null) {
                {
                    showTaskSheet = false
                    taskPendingDelete = currentEditingTask
                }
            } else {
                null
            },
            onSave = { title, desc, taskDate, targetId, startTime, status ->
                viewModel.saveTask(
                    editingId = currentEditingTask?.id,
                    title = title,
                    description = desc,
                    taskDate = taskDate,
                    targetId = targetId,
                    startTime = startTime,
                    status = status,
                ) {
                    showTaskSheet = false
                }
            },
        )
    }

    targetPendingDelete?.let { target ->
        ConfirmDialog(
            title = "Delete Target?",
            message = "Delete \"${target.title}\" and all of its day-wise challenge records? Linked tasks will be kept as standalone tasks.",
            confirmLabel = "Delete",
            onConfirm = {
                targetPendingDelete = null
                viewModel.deleteTarget(target.id) {
                    if (currentRoute == Routes.TARGET_DETAIL) {
                        navController.popBackStack()
                    }
                }
            },
            onDismiss = { targetPendingDelete = null },
        )
    }

    taskPendingDelete?.let { task ->
        ConfirmDialog(
            title = "Delete Task?",
            message = "Delete \"${task.title}\" permanently?",
            confirmLabel = "Delete",
            onConfirm = {
                taskPendingDelete = null
                viewModel.deleteTask(task.id)
            },
            onDismiss = { taskPendingDelete = null },
        )
    }
}
