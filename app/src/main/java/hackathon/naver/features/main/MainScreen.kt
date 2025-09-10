package hackathon.naver.features.main

import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Dashboard
import hackathon.naver.features.stats.StatsScreen
import hackathon.naver.features.stats.StatsViewModel
import hackathon.naver.features.stats.StatsViewModelFactory
import androidx.lifecycle.viewmodel.compose.viewModel
import hackathon.naver.features.calendar.CalendarScreen
import hackathon.naver.data.local.entity.Task
import hackathon.naver.features.all_tasks.AllTasksViewModel
import hackathon.naver.features.shared.TaskListView
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import hackathon.naver.features.all_tasks.SnackbarEvent
import hackathon.naver.features.shared.TaskListView
import hackathon.naver.ui.theme.PrimaryBlue

// Định nghĩa các route cho các tab
sealed class BottomBarScreen(
    val route: String,
    val title: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector
) {
    object FocusZone : BottomBarScreen("focus_zone", "Focus", Icons.Rounded.Star)
    object Schedule : BottomBarScreen("schedule", "Schedule", Icons.Rounded.Schedule)
    object Calendar : BottomBarScreen("calendar", "Calendar", Icons.Filled.CalendarMonth)
    object Dashboard : BottomBarScreen("dashboard", "Stats", Icons.Filled.Dashboard)
    object AllTasks : BottomBarScreen("all_tasks", "All", Icons.Rounded.Checklist)
}

@RequiresApi(Build.VERSION_CODES.O)
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    mainNavController: NavHostController, // NavController từ AppNavigation để điều hướng ra ngoài
    allTasksViewModel: AllTasksViewModel, // Đổi tên cho rõ ràng
    statsViewModel: StatsViewModel // Thêm StatsViewModel
) {
    val bottomNavController = rememberNavController() // NavController riêng cho các tab
    val snackbarHostState = remember { SnackbarHostState() }

    // Lắng nghe sự kiện từ ViewModel để hiển thị Snackbar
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
            TopAppBar(
                title = { Text("Smart Focus Assistant") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = PrimaryBlue,
                    titleContentColor = Color.White
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { mainNavController.navigate("${hackathon.naver.navigation.AppRoutes.ADD_EDIT_TASK}/-1") },
                containerColor = hackathon.naver.ui.theme.AccentYellow
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Add Task", tint = Color.Black)
            }
        },
        bottomBar = {
            BottomNavigationBar(navController = bottomNavController)
        }
    ) { innerPadding ->
        NavHost(
            navController = bottomNavController,
            startDestination = BottomBarScreen.FocusZone.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            val onTaskClick: (Task) -> Unit = { task ->
                mainNavController.navigate("${hackathon.naver.navigation.AppRoutes.ADD_EDIT_TASK}/${task.id}")
            }

            composable(BottomBarScreen.FocusZone.route) {
                // Sửa lại màn hình FocusZone, không gọi trực tiếp nữa
                TaskListView(
                    tasks = allTasksViewModel.focusZoneTasks.collectAsState().value,
                    viewModel = allTasksViewModel,
                    onTaskClick = onTaskClick
                )
            }
            composable(BottomBarScreen.Schedule.route) {
                TaskListView(
                    tasks = allTasksViewModel.scheduleTasks.collectAsState().value,
                    viewModel = allTasksViewModel,
                    onTaskClick = onTaskClick
                )
            }
            composable(BottomBarScreen.Calendar.route) {
                CalendarScreen(viewModel = allTasksViewModel, onTaskClick = onTaskClick)
            }
            composable(BottomBarScreen.Dashboard.route) {
                StatsScreen(viewModel = statsViewModel)
            }
            composable(BottomBarScreen.AllTasks.route) {
                TaskListView(
                    tasks = allTasksViewModel.allTasks.collectAsState().value,
                    viewModel = allTasksViewModel,
                    onTaskClick = onTaskClick
                )
            }
        }
    }
}

@Composable
fun BottomNavigationBar(navController: NavHostController) {
    val screens = listOf(
        BottomBarScreen.FocusZone,
        BottomBarScreen.Schedule,
        BottomBarScreen.Calendar,
        BottomBarScreen.Dashboard,
        BottomBarScreen.AllTasks,
    )
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    NavigationBar {
        screens.forEach { screen ->
            NavigationBarItem(
                icon = { Icon(screen.icon, contentDescription = screen.title) },
                label = { Text(screen.title) },
                selected = currentDestination?.route == screen.route,
                onClick = {
                    navController.navigate(screen.route) {
                        popUpTo(navController.graph.startDestinationId)
                        launchSingleTop = true
                    }
                }
            )
        }
    }
}