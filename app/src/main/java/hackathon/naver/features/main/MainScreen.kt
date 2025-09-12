// Vị trí: features/main/MainScreen.kt

package hackathon.naver.features.main

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import hackathon.naver.ui.theme.AccentYellow
import hackathon.naver.ui.theme.PrimaryBlue
import hackathon.naver.util.SettingsDataStore

// --- ĐỊNH NGHĨA CÁC MÀN HÌNH ---

private val bottomNavScreens = listOf(
    BottomBarScreen.FocusZone,
    BottomBarScreen.Schedule,
    BottomBarScreen.AddTask,
    BottomBarScreen.Calendar,
    BottomBarScreen.Profile,
)

sealed class BottomBarScreen(
    val route: String,
    val title: String,
    val icon: ImageVector
) {
    object FocusZone : BottomBarScreen("focus_zone", "Focus", Icons.Rounded.Star)
    object Schedule : BottomBarScreen("schedule", "Schedule", Icons.Rounded.Schedule)
    object AddTask : BottomBarScreen("add_task_action", "", Icons.Default.Add)
    object Calendar : BottomBarScreen("calendar", "Calendar", Icons.Default.CalendarMonth)
    object Profile : BottomBarScreen("profile", "Cá nhân", Icons.Default.Person)
}


// --- COMPOSABLE CHÍNH ---

@OptIn(ExperimentalMaterial3Api::class)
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
    val navBackStackEntry by bottomNavController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val profileViewModel: ProfileViewModel = viewModel(
        factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return ProfileViewModel(allTasksViewModel.repository) as T
            }
        }
    )

    val warningColor = MaterialTheme.colorScheme.tertiary
    val errorColor = MaterialTheme.colorScheme.error
    val starIcon = Icons.Filled.Star
    val fireIcon = Icons.Filled.LocalFireDepartment

    LaunchedEffect(key1 = Unit) {
        allTasksViewModel.snackbarEvent.collect { event ->
            when (event) {
                is SnackbarEvent.ShowUndoDeleteSnackbar -> {
                    val result = snackbarHostState.showSnackbar(
                        message = "Đã xóa '${event.taskTitle}'",
                        actionLabel = "HOÀN TÁC",
                        duration = SnackbarDuration.Short
                    )
                    if (result == SnackbarResult.ActionPerformed) {
                        allTasksViewModel.undoDelete()
                    }
                }
            }
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            val currentScreen = bottomNavScreens.find { it.route == currentRoute }

            // <<< LOGIC HIỂN THỊ APPBAR ĐÃ ĐƯỢC CẬP NHẬT
            when (currentScreen) {
                is BottomBarScreen.Schedule -> {
                    val viewMode by allTasksViewModel.currentViewMode.collectAsState()
                    TopAppBar(
                        title = {
                            ScheduleAppBarTitle(
                                currentMode = viewMode,
                                onClick = { allTasksViewModel.toggleScheduleViewMode() }
                            )
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = PrimaryBlue,
                            titleContentColor = Color.White
                        )
                    )
                }
                is BottomBarScreen.Profile -> {
                    TopAppBar(
                        title = { Text("Cá nhân & Cài đặt") },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = PrimaryBlue,
                            titleContentColor = Color.White
                        )
                    )
                }
                is BottomBarScreen.FocusZone, is BottomBarScreen.Calendar -> {
                    if (currentScreen != null) {
                        DynamicAppBar(viewModel = sharedAppBarViewModel, title = currentScreen.title)
                    }
                }
                else -> { // Dành cho các trường hợp khác, ví dụ AddTask
                    // Không hiển thị AppBar đặc biệt
                }
            }
        },
        floatingActionButton = {
            if (currentRoute == BottomBarScreen.FocusZone.route || currentRoute == BottomBarScreen.Schedule.route) {
                SmallFloatingActionButton(
                    onClick = { mainNavController.navigate(AppRoutes.SEARCH) },
                    containerColor = MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Icon(Icons.Default.Search, contentDescription = "Search Tasks")
                }
            }
        },
        bottomBar = {
            BottomNavigationBar(
                bottomNavController = bottomNavController,
                mainNavController = mainNavController
            )
        }
    ) { innerPadding ->
        NavHost(
            navController = bottomNavController,
            startDestination = BottomBarScreen.FocusZone.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            val onTaskClick: (Task) -> Unit = { task ->
                mainNavController.navigate("${AppRoutes.ADD_EDIT_TASK}/${task.id}")
            }

            composable(BottomBarScreen.FocusZone.route) {
                FocusZoneScreen(
                    focusZoneViewModel = focusZoneViewModel,
                    allTasksViewModel = allTasksViewModel,
                    onTaskClick = onTaskClick
                )
            }

            // <<< COMPOSABLE CỦA SCHEDULE ĐÃ ĐƯỢC CẬP NHẬT
            composable(BottomBarScreen.Schedule.route) {
                val viewMode by allTasksViewModel.currentViewMode.collectAsState()

                // <<< LOGIC MỚI: Chọn Composable để hiển thị
                when (viewMode) {
                    ScheduleViewMode.SCHEDULE -> {
                        val timelineItems by allTasksViewModel.timelineScheduledTasks.collectAsState()
                        TimelineTaskListView(
                            timelineItems = timelineItems,
                            viewModel = allTasksViewModel,
                            onTaskClick = onTaskClick
                        )
                    }
                    ScheduleViewMode.ALL_TASKS -> {
                        val tasksToDisplay by allTasksViewModel.displayedTasksOnScheduleTab.collectAsState()
                        val displayInfos = tasksToDisplay.map {
                            it.toDisplayInfo(warningColor, errorColor, starIcon, fireIcon)
                        }
                        TaskListView(
                            taskDisplayInfos = displayInfos,
                            viewModel = allTasksViewModel,
                            onTaskClick = onTaskClick
                        )
                    }
                }
            }

            composable(BottomBarScreen.Calendar.route) {
                CalendarScreen(viewModel = allTasksViewModel, onTaskClick = onTaskClick)
            }

            composable(BottomBarScreen.Profile.route) {
                ProfileScreen(
                    viewModel = profileViewModel,
                    settingsDataStore = settingsDataStore,
                    onNavigateToStats = { mainNavController.navigate(AppRoutes.STATS) }
                )
            }
        }
    }
}


// --- CÁC COMPOSABLE PHỤ ---

@Composable
fun BottomNavigationBar(
    bottomNavController: NavHostController,
    mainNavController: NavHostController
) {
    val navBackStackEntry by bottomNavController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    NavigationBar {
        bottomNavScreens.forEach { screen ->
            if (screen is BottomBarScreen.AddTask) {
                NavigationBarItem(
                    selected = false,
                    onClick = { mainNavController.navigate("${AppRoutes.ADD_EDIT_TASK}/-1") },
                    icon = {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(AccentYellow),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = screen.icon,
                                contentDescription = "Add Task",
                                tint = Color.Black
                            )
                        }
                    },
                    label = null
                )
            } else {
                NavigationBarItem(
                    selected = currentDestination?.route == screen.route,
                    onClick = {
                        bottomNavController.navigate(screen.route) {
                            popUpTo(bottomNavController.graph.startDestinationId)
                            launchSingleTop = true
                        }
                    },
                    icon = { Icon(screen.icon, contentDescription = screen.title) },
                    label = { Text(screen.title) }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DynamicAppBar(
    viewModel: SharedAppBarViewModel,
    title: String
) {
    val uiState by viewModel.appBarUiState.collectAsState()

    TopAppBar(
        title = { Text(title) },
        actions = {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(end = 8.dp)
            ) {
                if (uiState.remainingToday > 0) {
                    StatChip(
                        value = uiState.remainingToday,
                        tooltipText = "Còn lại trong ngày",
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                        borderColor = MaterialTheme.colorScheme.tertiary
                    )
                }
                if (uiState.completedToday > 0) {
                    StatChip(
                        value = uiState.completedToday,
                        tooltipText = "Đã hoàn thành hôm nay",
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        borderColor = MaterialTheme.colorScheme.primary
                    )
                }
                if (uiState.overdue > 0) {
                    StatChip(
                        value = uiState.overdue,
                        tooltipText = "Quá hạn",
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer,
                        borderColor = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = PrimaryBlue,
            titleContentColor = Color.White
        )
    )
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun StatChip(
    value: Int,
    tooltipText: String,
    containerColor: Color,
    contentColor: Color,
    borderColor: Color
) {
    val tooltipState = rememberTooltipState()

    TooltipBox(
        positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
        tooltip = { PlainTooltip { Text(tooltipText) } },
        state = tooltipState
    ) {
        Box(
            modifier = Modifier
                .height(32.dp)
                .border(width = 1.5.dp, color = borderColor, shape = CircleShape)
                .background(color = containerColor, shape = CircleShape)
                .padding(horizontal = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = value.toString(),
                color = contentColor,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun ScheduleAppBarTitle(
    currentMode: ScheduleViewMode,
    onClick: () -> Unit
) {
    val title = when (currentMode) {
        ScheduleViewMode.SCHEDULE -> "Lịch trình"
        ScheduleViewMode.ALL_TASKS -> "Tất cả Nhiệm vụ"
    }

    Row(
        modifier = Modifier.clickable(onClick = onClick, role = Role.Button),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(text = title)
        Icon(
            imageVector = Icons.Default.SwapHoriz,
            contentDescription = "Chuyển đổi chế độ xem"
        )
    }
}