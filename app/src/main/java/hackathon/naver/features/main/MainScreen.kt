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

//region 1. ĐỊNH NGHĨA CÁC THÀNH PHẦN ĐIỀU HƯỚNG (NAVIGATION DEFINITIONS)

/** Lớp niêm phong (sealed class) định nghĩa thông tin cho mỗi màn hình trên thanh điều hướng dưới cùng. */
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

/** Danh sách các màn hình sẽ được hiển thị trên thanh điều hướng dưới cùng. */
private val bottomNavScreens = listOf(
    BottomBarScreen.FocusZone,
    BottomBarScreen.Schedule,
    BottomBarScreen.AddTask,
    BottomBarScreen.Calendar,
    BottomBarScreen.Profile,
)

//endregion


//region 2. COMPOSABLE MÀN HÌNH CHÍNH (MAIN SCREEN COMPOSABLE)

/**
 * Composable chính, đóng vai trò là "bộ khung" cho toàn bộ ứng dụng sau khi đăng nhập.
 * Nó quản lý `Scaffold`, `NavHost` cho các tab chính, và các thành phần UI chung như TopBar, BottomBar.
 *
 * @param mainNavController Bộ điều hướng chính của ứng dụng, dùng để điều hướng đến các màn hình không thuộc BottomBar (như Add/Edit, Search, Stats).
 * @param allTasksViewModel ViewModel chung, chứa logic và trạng thái của tất cả các công việc.
 * @param statsViewModel ViewModel cho màn hình thống kê.
 * @param focusZoneViewModel ViewModel cho màn hình Focus Zone.
 * @param sharedAppBarViewModel ViewModel cung cấp dữ liệu cho AppBar động.
 * @param settingsDataStore Đối tượng để truy cập cài đặt của ứng dụng.
 */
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
    // --- KHỞI TẠO STATE VÀ CÁC BỘ ĐIỀU KHIỂN ---
    val bottomNavController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val navBackStackEntry by bottomNavController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    // Khởi tạo ProfileViewModel với repository từ AllTasksViewModel để chia sẻ dữ liệu.
    val profileViewModel: ProfileViewModel = viewModel(
        factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return ProfileViewModel(allTasksViewModel.repository) as T
            }
        }
    )

    // --- KHAI BÁO TÀI NGUYÊN CHUNG ---
    val warningColor = MaterialTheme.colorScheme.tertiary
    val errorColor = MaterialTheme.colorScheme.error
    val starIcon = Icons.Filled.Star
    val fireIcon = Icons.Filled.LocalFireDepartment

    // --- XỬ LÝ HIỆU ỨNG PHỤ (SIDE-EFFECTS) ---
    // Lắng nghe các sự kiện một lần từ ViewModel, ví dụ như hiển thị Snackbar.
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

    // --- BỐ CỤC GIAO DIỆN CHÍNH ---
    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            // Hiển thị TopAppBar phù hợp với màn hình hiện tại.
            val currentScreen = bottomNavScreens.find { it.route == currentRoute }
            when (currentScreen) {
                is BottomBarScreen.Schedule -> {
                    val viewMode by allTasksViewModel.currentViewMode.collectAsState()
                    val showCompleted by allTasksViewModel.showCompletedTasks.collectAsState()
                    TopAppBar(
                        title = { ScheduleAppBarTitle(currentMode = viewMode, onClick = allTasksViewModel::toggleScheduleViewMode) },
                        actions = { // <-- THÊM MỚI: Thêm `actions`
                            IconButton(onClick = { allTasksViewModel.toggleShowCompletedTasks() }) {
                                Icon(
                                    imageVector = if (showCompleted) Icons.Default.DoneAll else Icons.Default.AllInbox,
                                    contentDescription = if (showCompleted) "Ẩn việc đã hoàn thành" else "Hiện việc đã hoàn thành",
                                    tint = Color.White // Đảm bảo icon có màu trắng trên nền xanh
                                )
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(containerColor = PrimaryBlue, titleContentColor = Color.White)
                    )
                }
                is BottomBarScreen.Profile -> {
                    TopAppBar(
                        title = { Text("Cá nhân & Cài đặt") },
                        colors = TopAppBarDefaults.topAppBarColors(containerColor = PrimaryBlue, titleContentColor = Color.White)
                    )
                }
                is BottomBarScreen.FocusZone, is BottomBarScreen.Calendar -> {
                    if (currentScreen != null) {
                        DynamicAppBar(viewModel = sharedAppBarViewModel, title = currentScreen.title)
                    }
                }
                else -> { /* Không hiển thị TopAppBar cho các màn hình khác như AddTask */ }
            }
        },
        floatingActionButton = {
            // Hiển thị nút FAB tìm kiếm trên các màn hình có danh sách.
            if (currentRoute == BottomBarScreen.FocusZone.route || currentRoute == BottomBarScreen.Schedule.route) {
                SmallFloatingActionButton(
                    onClick = { mainNavController.navigate(AppRoutes.SEARCH) },
                    containerColor = MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Icon(Icons.Default.Search, "Search Tasks")
                }
            }
        },
        bottomBar = {
            BottomNavigationBar(bottomNavController = bottomNavController, mainNavController = mainNavController)
        }
    ) { innerPadding ->
        // NavHost quản lý việc chuyển đổi giữa các màn hình trong BottomBar.
        NavHost(
            navController = bottomNavController,
            startDestination = BottomBarScreen.FocusZone.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            // Định nghĩa callback chung để điều hướng đến màn hình Add/Edit.
            val onTaskClick: (Task) -> Unit = { task -> mainNavController.navigate("${AppRoutes.ADD_EDIT_TASK}/${task.id}") }

            composable(BottomBarScreen.FocusZone.route) {
                FocusZoneScreen(focusZoneViewModel, allTasksViewModel, onTaskClick)
            }
            composable(BottomBarScreen.Schedule.route) {
                val viewMode by allTasksViewModel.currentViewMode.collectAsState()
                when (viewMode) {
                    ScheduleViewMode.SCHEDULE -> {
                        val timelineItems by allTasksViewModel.timelineScheduledTasks.collectAsState()
                        TimelineTaskListView(timelineItems, allTasksViewModel, onTaskClick)
                    }
                    ScheduleViewMode.ALL_TASKS -> {
                        val tasksToDisplay by allTasksViewModel.displayedTasksOnScheduleTab.collectAsState()
                        val displayInfos = tasksToDisplay.map { it.toDisplayInfo(warningColor, errorColor, starIcon, fireIcon) }
                        TaskListView(displayInfos, allTasksViewModel, onTaskClick)
                    }
                }
            }
            composable(BottomBarScreen.Calendar.route) {
                CalendarScreen(allTasksViewModel, onTaskClick)
            }
            composable(BottomBarScreen.Profile.route) {
                ProfileScreen(profileViewModel, settingsDataStore) { mainNavController.navigate(AppRoutes.STATS) }
            }
        }
    }
}

//endregion


//region 3. CÁC COMPOSABLE PHỤ (CHILD COMPOSABLES)

/** Composable cho thanh điều hướng dưới cùng. */
@Composable
private fun BottomNavigationBar(bottomNavController: NavHostController, mainNavController: NavHostController) {
    val navBackStackEntry by bottomNavController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    NavigationBar {
        bottomNavScreens.forEach { screen ->
            if (screen is BottomBarScreen.AddTask) {
                // Xử lý riêng cho nút "Thêm Task" ở giữa.
                NavigationBarItem(
                    selected = false,
                    onClick = { mainNavController.navigate("${AppRoutes.ADD_EDIT_TASK}/-1") },
                    icon = {
                        Box(
                            modifier = Modifier.size(56.dp).clip(RoundedCornerShape(16.dp)).background(AccentYellow),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(screen.icon, "Add Task", tint = Color.Black)
                        }
                    },
                    label = null
                )
            } else {
                // Xử lý cho các mục điều hướng thông thường.
                NavigationBarItem(
                    selected = currentDestination?.route == screen.route,
                    onClick = {
                        bottomNavController.navigate(screen.route) {
                            popUpTo(bottomNavController.graph.startDestinationId) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    icon = { Icon(screen.icon, screen.title) },
                    label = { Text(screen.title) }
                )
            }
        }
    }
}

/** Composable cho TopAppBar động, hiển thị các chỉ số thống kê. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DynamicAppBar(viewModel: SharedAppBarViewModel, title: String) {
    val uiState by viewModel.appBarUiState.collectAsState()

    TopAppBar(
        title = { Text(title) },
        actions = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(end = 8.dp)) {
                if (uiState.remainingToday > 0) {
                    StatChip(uiState.remainingToday, "Còn lại trong ngày", MaterialTheme.colorScheme.tertiaryContainer, MaterialTheme.colorScheme.onTertiaryContainer, MaterialTheme.colorScheme.tertiary)
                }
                if (uiState.completedToday > 0) {
                    StatChip(uiState.completedToday, "Đã hoàn thành hôm nay", MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer, MaterialTheme.colorScheme.primary)
                }
                if (uiState.overdue > 0) {
                    StatChip(uiState.overdue, "Quá hạn", MaterialTheme.colorScheme.errorContainer, MaterialTheme.colorScheme.onErrorContainer, MaterialTheme.colorScheme.error)
                }
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(containerColor = PrimaryBlue, titleContentColor = Color.White)
    )
}

/** Composable cho một "chip" thống kê nhỏ hiển thị trên `DynamicAppBar`. */
@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun StatChip(value: Int, tooltipText: String, containerColor: Color, contentColor: Color, borderColor: Color) {
    val tooltipState = rememberTooltipState()
    TooltipBox(
        positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
        tooltip = { PlainTooltip { Text(tooltipText) } },
        state = tooltipState
    ) {
        Box(
            modifier = Modifier.height(32.dp).border(1.5.dp, borderColor, CircleShape).background(containerColor, CircleShape).padding(horizontal = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(value.toString(), color = contentColor, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold)
        }
    }
}

/** Composable cho tiêu đề của TopAppBar trên màn hình Schedule, cho phép chuyển đổi chế độ xem. */
@Composable
private fun ScheduleAppBarTitle(currentMode: ScheduleViewMode, onClick: () -> Unit) {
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
        Icon(Icons.Default.SwapHoriz, "Chuyển đổi chế độ xem")
    }
}

//endregion