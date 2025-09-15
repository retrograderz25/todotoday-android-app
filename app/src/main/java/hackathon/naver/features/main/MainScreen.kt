package hackathon.naver.features.main

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import hackathon.naver.R
import hackathon.naver.data.local.entity.Task
import hackathon.naver.features.all_tasks.AllTasksViewModel
import hackathon.naver.features.all_tasks.ScheduleViewMode
import hackathon.naver.features.all_tasks.SnackbarEvent
import hackathon.naver.features.calendar.CalendarScreen
import hackathon.naver.features.focus_zone.FocusZoneScreen
import hackathon.naver.features.focus_zone.FocusZoneViewModel
import hackathon.naver.features.profile.ProfileScreen
import hackathon.naver.features.profile.ProfileViewModel
import hackathon.naver.features.shared.SharedAppBarViewModel
import hackathon.naver.features.shared.TaskListView
import hackathon.naver.features.shared.TimelineTaskListView
import hackathon.naver.features.shared.toDisplayInfo
import hackathon.naver.features.stats.StatsViewModel
import hackathon.naver.navigation.AppRoutes
import hackathon.naver.ui.theme.*
import hackathon.naver.util.SettingsDataStore
import androidx.lifecycle.compose.collectAsStateWithLifecycle

// =================================================================================
// ĐỊNH NGHĨA ĐIỀU HƯỚNG
// =================================================================================

sealed class BottomBarScreen(val route: String, val titleResId: Int, val icon: ImageVector) {
    object FocusZone : BottomBarScreen("focus_zone", R.string.bottom_nav_focus, Icons.Rounded.Star)
    object Schedule : BottomBarScreen("schedule", R.string.bottom_nav_schedule, Icons.Rounded.Schedule)
    object AddTask : BottomBarScreen("add_task_action", 0, Icons.Default.Add)
    object Calendar : BottomBarScreen("calendar", R.string.bottom_nav_calendar, Icons.Default.CalendarMonth)
    object Profile : BottomBarScreen("profile", R.string.bottom_nav_profile, Icons.Default.Person)
}

private val bottomNavScreens = listOf(
    BottomBarScreen.FocusZone, BottomBarScreen.Schedule, BottomBarScreen.AddTask,
    BottomBarScreen.Calendar, BottomBarScreen.Profile
)

// =================================================================================
// COMPOSABLE MÀN HÌNH CHÍNH
// =================================================================================

@Composable
fun MainScreen(
    mainNavController: NavHostController,
    allTasksViewModel: AllTasksViewModel,
    statsViewModel: StatsViewModel,
    focusZoneViewModel: FocusZoneViewModel,
    sharedAppBarViewModel: SharedAppBarViewModel,
    settingsDataStore: SettingsDataStore
) {
    val bottomNavController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    HandleSnackbarEvents(allTasksViewModel, snackbarHostState)

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            MainTopAppBar(bottomNavController, allTasksViewModel, sharedAppBarViewModel, focusZoneViewModel)
        },
        floatingActionButton = {
            MainFloatingActionButton(bottomNavController, mainNavController)
        },
        bottomBar = {
            MainBottomNavigationBar(bottomNavController, mainNavController)
        }
    ) { innerPadding ->
        MainContentNavHost(
            modifier = Modifier.padding(innerPadding),
            bottomNavController = bottomNavController,
            mainNavController = mainNavController,
            allTasksViewModel = allTasksViewModel,
            focusZoneViewModel = focusZoneViewModel,
            statsViewModel = statsViewModel,
            settingsDataStore = settingsDataStore
        )
    }
}

// =================================================================================
// CÁC COMPOSABLE CẤU TRÚC CHÍNH
// =================================================================================

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MainTopAppBar(
    bottomNavController: NavHostController,
    allTasksViewModel: AllTasksViewModel,
    sharedAppBarViewModel: SharedAppBarViewModel,
    focusZoneViewModel: FocusZoneViewModel
) {
    val navBackStackEntry by bottomNavController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val currentScreen = bottomNavScreens.find { it.route == currentRoute }

    val appBarColors = TopAppBarDefaults.topAppBarColors(
        containerColor = MaterialTheme.colorScheme.primary,
        titleContentColor = MaterialTheme.colorScheme.onPrimary,
        actionIconContentColor = MaterialTheme.colorScheme.onPrimary
    )

    when (currentScreen) {
        is BottomBarScreen.Schedule -> {
            val viewMode by allTasksViewModel.currentViewMode.collectAsState()
            val showCompleted by allTasksViewModel.showCompletedTasks.collectAsState()
            ScheduleTopAppBar(
                currentMode = viewMode,
                showCompleted = showCompleted,
                onToggleViewMode = allTasksViewModel::toggleScheduleViewMode,
                onToggleShowCompleted = allTasksViewModel::toggleShowCompletedTasks,
                colors = appBarColors
            )
        }
        is BottomBarScreen.FocusZone -> {
            // Lắng nghe trạng thái isShowingInbox từ FocusZoneViewModel
            val focusZoneUiState by focusZoneViewModel.uiState.collectAsStateWithLifecycle()

            val appBarTitle = if (focusZoneUiState.isShowingInbox) {
                "Inbox"
            } else {
                stringResource(id = currentScreen.titleResId)
            }

            DynamicAppBar(
                viewModel = sharedAppBarViewModel,
                title = appBarTitle,
                colors = appBarColors
            )
        }
        is BottomBarScreen.Profile, is BottomBarScreen.Calendar -> {
            if (currentScreen != null) {
                DynamicAppBar(
                    viewModel = sharedAppBarViewModel,
                    title = stringResource(id = currentScreen.titleResId),
                    colors = appBarColors
                )
            }
        }
        else -> { /* No TopAppBar */ }
    }
}

@Composable
private fun MainFloatingActionButton(
    bottomNavController: NavHostController,
    mainNavController: NavHostController
) {
    val navBackStackEntry by bottomNavController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    if (currentRoute == BottomBarScreen.FocusZone.route || currentRoute == BottomBarScreen.Schedule.route) {
        SmallFloatingActionButton(
            onClick = { mainNavController.navigate(AppRoutes.SEARCH) },
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
            elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 4.dp)
        ) {
            Icon(Icons.Default.Search, stringResource(id = R.string.cd_search_tasks))
        }
    }
}

@Composable
private fun MainContentNavHost(
    modifier: Modifier,
    bottomNavController: NavHostController,
    mainNavController: NavHostController,
    allTasksViewModel: AllTasksViewModel,
    focusZoneViewModel: FocusZoneViewModel,
    statsViewModel: StatsViewModel,
    settingsDataStore: SettingsDataStore
) {
    val onTaskClick: (Task) -> Unit = { task -> mainNavController.navigate("${AppRoutes.ADD_EDIT_TASK}/${task.id}") }
    val warningColor = MaterialTheme.colorScheme.tertiary
    val errorColor = MaterialTheme.colorScheme.error

    val themeState by settingsDataStore.getTheme.collectAsState(initial = "System")
    val useDarkTheme = when (themeState) {
        "Light" -> false
        "Dark" -> true
        else -> isSystemInDarkTheme()
    }

    NavHost(
        navController = bottomNavController,
        startDestination = BottomBarScreen.FocusZone.route,
        modifier = modifier
    ) {
        composable(BottomBarScreen.FocusZone.route) {
            FocusZoneScreen(focusZoneViewModel, allTasksViewModel, onTaskClick)
        }
        composable(BottomBarScreen.Schedule.route) {
            val viewMode by allTasksViewModel.currentViewMode.collectAsState()
            if (viewMode == ScheduleViewMode.SCHEDULE) {
                val timelineItems by allTasksViewModel.timelineScheduledTasks.collectAsState()
                TimelineTaskListView(timelineItems, allTasksViewModel, onTaskClick)
            } else {
                val tasks by allTasksViewModel.displayedTasksOnScheduleTab.collectAsState()
                val displayInfos = tasks.map { it.toDisplayInfo(warningColor, errorColor, Icons.Default.Star, Icons.Default.LocalFireDepartment) }
                TaskListView(displayInfos, allTasksViewModel, onTaskClick)
            }
        }
        composable(BottomBarScreen.Calendar.route) {
            CalendarScreen(allTasksViewModel, onTaskClick, useDarkTheme)
        }
        composable(BottomBarScreen.Profile.route) {
            val profileViewModel: ProfileViewModel = viewModel(factory = object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T = ProfileViewModel(allTasksViewModel.repository) as T
            })
            ProfileScreen(profileViewModel, settingsDataStore) { mainNavController.navigate(AppRoutes.STATS) }
        }
    }
}

// =================================================================================
// CÁC COMPOSABLE CON (UI Components)
// =================================================================================

@Composable
private fun MainBottomNavigationBar(bottomNavController: NavHostController, mainNavController: NavHostController) {
    val navBackStackEntry by bottomNavController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    NavigationBar(
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
    ) {
        bottomNavScreens.forEach { screen ->
            val title = if (screen.titleResId != 0) stringResource(id = screen.titleResId) else ""
            if (screen is BottomBarScreen.AddTask) {
                NavigationBarItem(
                    selected = false,
                    onClick = { mainNavController.navigate("${AppRoutes.ADD_EDIT_TASK}/-1") },
                    icon = {
                        Box(
                            modifier = Modifier.size(56.dp).clip(RoundedCornerShape(16.dp))
                                .background(MaterialTheme.colorScheme.tertiary), // Màu Vàng Năng Lượng
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(screen.icon, stringResource(id = R.string.cd_add_task), tint = MaterialTheme.colorScheme.onTertiary)
                        }
                    },
                    label = null
                )
            } else {
                NavigationBarItem(
                    selected = currentDestination?.route == screen.route,
                    onClick = {
                        bottomNavController.navigate(screen.route) {
                            popUpTo(bottomNavController.graph.startDestinationId) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    icon = { Icon(screen.icon, title) },
                    label = { Text(title) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = MaterialTheme.colorScheme.primary,
                        selectedTextColor = MaterialTheme.colorScheme.primary,
                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ScheduleTopAppBar(
    currentMode: ScheduleViewMode,
    showCompleted: Boolean,
    onToggleViewMode: () -> Unit,
    onToggleShowCompleted: () -> Unit,
    colors: TopAppBarColors
) {
    TopAppBar(
        title = { ScheduleAppBarTitle(currentMode = currentMode, onClick = onToggleViewMode) },
        actions = {
            val contentDesc = if (showCompleted) stringResource(R.string.cd_hide_completed) else stringResource(R.string.cd_show_completed)
            IconButton(onClick = onToggleShowCompleted) {
                Icon(
                    imageVector = if (showCompleted) Icons.Default.DoneAll else Icons.Default.AllInbox,
                    contentDescription = contentDesc
                )
            }
        },
        colors = colors
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DynamicAppBar(viewModel: SharedAppBarViewModel, title: String, colors: TopAppBarColors) {
    val uiState by viewModel.appBarUiState.collectAsState()

    TopAppBar(
        title = { Text(title) },
        actions = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(end = 8.dp)) {
                if (uiState.remainingToday > 0) {
                    StatChip(uiState.remainingToday, stringResource(R.string.stats_chip_remaining_today),
                        containerColor = MaterialTheme.colorScheme.tertiary,
                        contentColor = Neutral5_White,
                        borderColor = WarningOrange
                    )
                }
                if (uiState.completedToday > 0) {
                    StatChip(uiState.completedToday, stringResource(R.string.stats_chip_completed_today),
                        containerColor = IndicatorTeal,
//                        contentColor = MaterialTheme.colorScheme.onSurface,
                        contentColor = Neutral5_White,
                        borderColor = IndicatorTeal
                    )
                }
                if (uiState.overdue > 0) {
                    StatChip(uiState.overdue, stringResource(R.string.stats_chip_overdue),
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = Neutral5_White,
                        borderColor = ErrorRed
                    )
                }
            }
        },
        colors = colors
    )
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun StatChip(value: Int, tooltipText: String, containerColor: Color, contentColor: Color, borderColor: Color) {
    TooltipBox(
        positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
        tooltip = { PlainTooltip { Text(tooltipText) } },
        state = rememberTooltipState()
    ) {
        Box(
            modifier = Modifier.height(32.dp).border(2.dp, borderColor, CircleShape)
                .background(containerColor, CircleShape).padding(horizontal = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(value.toString(), color = contentColor, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun ScheduleAppBarTitle(currentMode: ScheduleViewMode, onClick: () -> Unit) {
    val titleRes = when (currentMode) {
        ScheduleViewMode.SCHEDULE -> R.string.schedule_view_timeline
        ScheduleViewMode.ALL_TASKS -> R.string.schedule_view_all_tasks
    }
    Row(
        modifier = Modifier.clickable(onClick = onClick, role = Role.Button),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(text = stringResource(id = titleRes))
        Icon(Icons.Default.SwapHoriz, stringResource(id = R.string.cd_toggle_view_mode))
    }
}

// =================================================================================
// LOGIC HỖ TRỢ & SIDE EFFECTS
// =================================================================================

@Composable
private fun HandleSnackbarEvents(
    allTasksViewModel: AllTasksViewModel,
    snackbarHostState: SnackbarHostState
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    LaunchedEffect(key1 = snackbarHostState) {
        allTasksViewModel.snackbarEvent.collect { event ->
            when (event) {
                is SnackbarEvent.ShowUndoDeleteSnackbar -> {
                    val result = snackbarHostState.showSnackbar(
                        message = context.getString(R.string.snackbar_task_deleted, event.taskTitle),
                        actionLabel = context.getString(R.string.snackbar_action_undo),
                        duration = SnackbarDuration.Short
                    )
                    if (result == SnackbarResult.ActionPerformed) {
                        allTasksViewModel.undoDelete()
                    }
                }
            }
        }
    }
}