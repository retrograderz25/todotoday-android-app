package hackathon.naver.features.main

import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.ExperimentalFoundationApi // <<< THÊM CÁC IMPORT NÀY
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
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
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.ColorScheme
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
import hackathon.naver.features.focus_zone.FocusZoneScreen
import hackathon.naver.features.focus_zone.FocusZoneViewModel
import hackathon.naver.features.shared.toDisplayInfo
import androidx.compose.material.icons.filled.Search
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import hackathon.naver.navigation.AppRoutes
import hackathon.naver.ui.theme.AccentYellow
import androidx.compose.material.icons.filled.Person
import androidx.lifecycle.ViewModel
import hackathon.naver.features.profile.ProfileScreen
import hackathon.naver.features.profile.ProfileViewModel
import hackathon.naver.util.SettingsDataStore
import androidx.lifecycle.ViewModelProvider
import androidx.compose.foundation.background // <<< THÊM các import này
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import hackathon.naver.features.shared.SharedAppBarViewModel


private val screens = listOf(
    BottomBarScreen.FocusZone,
    BottomBarScreen.Schedule,
    BottomBarScreen.Calendar,
    BottomBarScreen.Profile,
)

// Định nghĩa các route cho các tab
sealed class BottomBarScreen(
    val route: String,
    val title: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector
) {
    object FocusZone : BottomBarScreen("focus_zone", "Focus", Icons.Rounded.Star)
    object Schedule : BottomBarScreen("schedule", "Schedule", Icons.Rounded.Schedule)
    object AddTask : BottomBarScreen("add_task_action", "", Icons.Filled.Add)

    object Calendar : BottomBarScreen("calendar", "Calendar", Icons.Filled.CalendarMonth)
//    object Dashboard : BottomBarScreen("dashboard", "Stats", Icons.Filled.Dashboard)
//    object AllTasks : BottomBarScreen("all_tasks", "All", Icons.Rounded.Checklist)
    object Profile : BottomBarScreen("profile", "Cá nhân", Icons.Filled.Person)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    mainNavController: NavHostController, // NavController từ AppNavigation để điều hướng ra ngoài
    allTasksViewModel: AllTasksViewModel, // Đổi tên cho rõ ràng
    statsViewModel: StatsViewModel, // Thêm StatsViewModel
    focusZoneViewModel: FocusZoneViewModel,
    sharedAppBarViewModel: SharedAppBarViewModel,
    settingsDataStore: SettingsDataStore
) {
    val bottomNavController = rememberNavController() // NavController riêng cho các tab
    val snackbarHostState = remember { SnackbarHostState() }
    val navBackStackEntry by bottomNavController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val profileViewModel: ProfileViewModel = viewModel(
        factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                // Chúng ta cần TaskRepository, cách tốt nhất là lấy nó từ AllTasksViewModel
                // vì nó đã được khởi tạo và truyền vào MainScreen.
                val repository = allTasksViewModel.repository
                return ProfileViewModel(repository) as T
            }
        }
    )

    val warningColor = MaterialTheme.colorScheme.tertiary
    val errorColor = MaterialTheme.colorScheme.error
    val starIcon = Icons.Filled.Star
    val fireIcon = Icons.Filled.LocalFireDepartment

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
            // <<< LOGIC MỚI: Chọn AppBar để hiển thị
            val currentScreen = screens.find { it.route == currentRoute }
            if (currentScreen != null && currentScreen !is BottomBarScreen.Profile) {
                // Hiển thị Dynamic AppBar cho các màn hình chính
                DynamicAppBar(viewModel = sharedAppBarViewModel, title = currentScreen.title)
            } else {
                // Hiển thị AppBar tiêu chuẩn cho Profile
                TopAppBar(
                    title = { Text("Cá nhân & Cài đặt") },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = PrimaryBlue,
                        titleContentColor = Color.White
                    )
                )
            }
        },
        floatingActionButton = {
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // FAB Tìm kiếm - chỉ hiển thị ở Focus và Schedule
                if (currentRoute == BottomBarScreen.FocusZone.route || currentRoute == BottomBarScreen.Schedule.route) {
                    SmallFloatingActionButton(
                        onClick = { mainNavController.navigate(AppRoutes.SEARCH) },
                        containerColor = MaterialTheme.colorScheme.secondaryContainer
                    ) {
                        Icon(Icons.Default.Search, contentDescription = "Search Tasks")
                    }
                }

                // FAB Thêm mới (FAB chính)
//                FloatingActionButton(
//                    onClick = { mainNavController.navigate("${AppRoutes.ADD_EDIT_TASK}/-1") },
//                    containerColor = AccentYellow
//                ) {
//                    Icon(Icons.Default.Add, contentDescription = "Add Task", tint = Color.Black)
//                }
            }
        },
        bottomBar = {
            BottomNavigationBar(
                bottomNavController = bottomNavController,
                mainNavController = mainNavController // Truyền mainNavController vào
            )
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
                FocusZoneScreen(
                    focusZoneViewModel = focusZoneViewModel, // <-- TRUYỀN VÀO ĐÂY
                    allTasksViewModel = allTasksViewModel,
                    onTaskClick = onTaskClick
                )
            }
            composable(BottomBarScreen.Schedule.route) {
                val scheduleTasks by allTasksViewModel.scheduleTasks.collectAsState()
                val displayInfos = scheduleTasks.map {
                    it.toDisplayInfo(
                        warningColor,
                        errorColor,
                        starIcon,
                        fireIcon
                    )
                }
                TaskListView(
                    taskDisplayInfos = displayInfos,
                    viewModel = allTasksViewModel,
                    onTaskClick = onTaskClick
                )
            }
            composable(BottomBarScreen.Calendar.route) {
                CalendarScreen(viewModel = allTasksViewModel, onTaskClick = onTaskClick)
            }
//            composable(BottomBarScreen.Dashboard.route) {
//                StatsScreen(viewModel = statsViewModel)
//            }
//            composable(BottomBarScreen.AllTasks.route) {
//                val allTasks by allTasksViewModel.allTasks.collectAsState()
//                val displayInfos =
//                    allTasks.map { it.toDisplayInfo(warningColor, errorColor, starIcon, fireIcon) }
//                TaskListView(
//                    taskDisplayInfos = displayInfos,
//                    viewModel = allTasksViewModel,
//                    onTaskClick = onTaskClick
//                )
//            }

            composable(BottomBarScreen.Profile.route) {
                ProfileScreen(
                    viewModel = profileViewModel,
                    settingsDataStore = settingsDataStore,
                    onNavigateToStats = {
                        // Điều hướng đến tab Stats
                        mainNavController.navigate(AppRoutes.STATS)
                    }
                )
            }
        }
    }
}

@Composable
fun BottomNavigationBar(
    bottomNavController: NavHostController,
    mainNavController: NavHostController // <<< THÊM tham số này để xử lý hành động
) {
    val screens = listOf(
        BottomBarScreen.FocusZone,
        BottomBarScreen.Schedule,
        BottomBarScreen.AddTask, // <<< THÊM mục mới vào danh sách
        BottomBarScreen.Calendar,
        BottomBarScreen.Profile,
    )
    val navBackStackEntry by bottomNavController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    NavigationBar {
        screens.forEach { screen ->
            // Kiểm tra xem mục hiện tại có phải là nút AddTask đặc biệt không
            if (screen is BottomBarScreen.AddTask) {
                // --- MỤC Ở GIỮA (NÚT HÀNH ĐỘNG) ---
                NavigationBarItem(
                    selected = false, // Nút này không bao giờ ở trạng thái "selected"
                    onClick = {
                        // Sử dụng mainNavController để mở màn hình thêm mới
                        mainNavController.navigate("${AppRoutes.ADD_EDIT_TASK}/-1")
                    },
                    icon = {
                        // Giao diện tùy chỉnh cho icon
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(AccentYellow), // Màu nền nổi bật
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = screen.icon,
                                contentDescription = "Add Task",
                                tint = Color.Black // Màu icon tương phản
                            )
                        }
                    },
                    // Quan trọng: Không có nhãn chữ
                    label = null
                )
            } else {
                // --- CÁC MỤC ĐIỀU HƯỚNG TIÊU CHUẨN ---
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
                // Chip "Còn lại" -> Ánh xạ với màu Tertiary (AccentYellow)
                if (uiState.remainingToday > 0) {
                    StatChip(
                        value = uiState.remainingToday,
                        tooltipText = "Còn lại trong ngày",
                        // <<< THAY ĐỔI: Sử dụng màu từ Theme
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                        borderColor = MaterialTheme.colorScheme.tertiary
                    )
                }
                // Chip "Đã xong" -> Ánh xạ với màu Primary (PrimaryBlue)
                if (uiState.completedToday > 0) {
                    StatChip(
                        value = uiState.completedToday,
                        tooltipText = "Đã hoàn thành hôm nay",
                        // <<< THAY ĐỔI: Sử dụng màu từ Theme
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        borderColor = MaterialTheme.colorScheme.primary
                    )
                }
                // Chip "Quá hạn" -> Ánh xạ với màu Error (ErrorRed)
                if (uiState.overdue > 0) {
                    StatChip(
                        value = uiState.overdue,
                        tooltipText = "Quá hạn",
                        // <<< THAY ĐỔI: Sử dụng màu từ Theme
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer,
                        borderColor = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        // Phần này giữ nguyên màu PrimaryBlue cứng vì nó là màu thương hiệu của TopBar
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
    // <<< THÊM MỚI: Tham số cho màu viền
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
                // <<< THAY ĐỔI: Thêm Modifier.border
                .border(
                    width = 1.5.dp,
                    color = borderColor, // Sử dụng màu viền được truyền vào
                    shape = CircleShape
                )
                .background(
                    color = containerColor,
                    shape = CircleShape
                )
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