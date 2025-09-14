// Vị trí: navigation/AppNavigation.kt
package hackathon.naver.navigation

import android.content.Context
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import hackathon.naver.data.local.AppDatabase
import hackathon.naver.data.repository.TaskRepository
import hackathon.naver.features.add_edit_task.AddEditTaskScreen
import hackathon.naver.features.add_edit_task.AddEditTaskViewModel
import hackathon.naver.features.add_edit_task.AddEditTaskViewModelFactory
import hackathon.naver.features.all_tasks.AllTasksViewModel
import hackathon.naver.features.all_tasks.AllTasksViewModelFactory
import hackathon.naver.features.focus_zone.FocusZoneViewModel
import hackathon.naver.features.focus_zone.FocusZoneViewModelFactory
import hackathon.naver.features.main.MainScreen
import hackathon.naver.features.search.SearchScreen
import hackathon.naver.features.search.SearchViewModel
import hackathon.naver.features.search.SearchViewModelFactory
import hackathon.naver.features.shared.SharedAppBarViewModel
import hackathon.naver.features.stats.StatsScreen
import hackathon.naver.features.stats.StatsViewModel
import hackathon.naver.features.stats.StatsViewModelFactory
import hackathon.naver.util.SettingsDataStore

// =================================================================================
// ĐỊNH NGHĨA ROUTE
// =================================================================================

/**
 * Object chứa các hằng số định danh cho các route (đường dẫn) của các màn hình trong ứng dụng.
 * Việc quản lý tập trung giúp tránh lỗi gõ sai chuỗi và dễ dàng bảo trì.
 */
object AppRoutes {
    const val MAIN = "main"
    const val ADD_EDIT_TASK = "add_edit_task"
    const val SEARCH = "search"
    const val STATS = "stats"
}

private const val ANIMATION_DURATION = 300 // Thời gian chuyển cảnh (milliseconds)

// =================================================================================
// COMPOSABLE ĐIỀU HƯỚNG CHÍNH
// =================================================================================

@Composable
fun AppNavigation(
    settingsDataStore: SettingsDataStore
) {
    val navController = rememberNavController()

    // --- Khởi tạo các Dependencies và ViewModels ở cấp cao nhất ---
    // Các ViewModel này có vòng đời gắn liền với NavHost, được chia sẻ cho các màn hình con.
    val context = LocalContext.current
    val repository = rememberRepository(context)

    val allTasksViewModel: AllTasksViewModel = viewModel(factory = AllTasksViewModelFactory(repository))
    val statsViewModel: StatsViewModel = viewModel(factory = StatsViewModelFactory(repository))
    val focusZoneViewModel: FocusZoneViewModel = viewModel(factory = FocusZoneViewModelFactory(repository))
    val searchViewModel: SearchViewModel = viewModel(factory = SearchViewModelFactory(repository))
    val sharedAppBarViewModel: SharedAppBarViewModel = viewModel(factory = createSharedAppBarViewModelFactory(repository))

    NavHost(
        navController = navController,
        startDestination = AppRoutes.MAIN,
        // --- Cấu hình animation chuyển cảnh mặc định cho NavHost ---
        enterTransition = { slideInHorizontally(initialOffsetX = { it }, animationSpec = tween(ANIMATION_DURATION)) },
        exitTransition = { slideOutHorizontally(targetOffsetX = { -it }, animationSpec = tween(ANIMATION_DURATION)) },
        popEnterTransition = { slideInHorizontally(initialOffsetX = { -it }, animationSpec = tween(ANIMATION_DURATION)) },
        popExitTransition = { slideOutHorizontally(targetOffsetX = { it }, animationSpec = tween(ANIMATION_DURATION)) }
    ) {
        // --- Định nghĩa các màn hình (Composable destinations) ---

        composable(route = AppRoutes.MAIN) {
            MainScreen(
                mainNavController = navController,
                allTasksViewModel = allTasksViewModel,
                statsViewModel = statsViewModel,
                focusZoneViewModel = focusZoneViewModel,
                sharedAppBarViewModel = sharedAppBarViewModel,
                settingsDataStore = settingsDataStore
            )
        }

        composable(route = AppRoutes.SEARCH) {
            SearchScreen(
                viewModel = searchViewModel,
                allTasksViewModel = allTasksViewModel,
                onNavigateBack = { navController.popBackStack() },
                onTaskClick = { task -> navController.navigate("${AppRoutes.ADD_EDIT_TASK}/${task.id}") }
            )
        }

        composable(
            route = "${AppRoutes.ADD_EDIT_TASK}/{taskId}",
            arguments = listOf(navArgument("taskId") { type = NavType.IntType })
        ) { backStackEntry ->
            val taskId = backStackEntry.arguments?.getInt("taskId") ?: -1
            // ViewModel này có vòng đời gắn với màn hình AddEditTask, không được chia sẻ.
            val addEditTaskViewModel: AddEditTaskViewModel = viewModel(
                factory = AddEditTaskViewModelFactory(repository, context.applicationContext)
            )

            // Tải dữ liệu task chỉ một lần khi màn hình được tạo.
            LaunchedEffect(key1 = taskId) {
                addEditTaskViewModel.loadTaskById(taskId)
            }

            AddEditTaskScreen(
                viewModel = addEditTaskViewModel,
                onNavigateUp = { navController.popBackStack() }
            )
        }

        composable(route = AppRoutes.STATS) {
            StatsScreen(
                viewModel = statsViewModel,
                onNavigateBack = { navController.popBackStack() }
            )
        }
    }
}

// =================================================================================
// HÀM HỖ TRỢ KHỞI TẠO
// =================================================================================

/**
 * Composable helper để khởi tạo và ghi nhớ (remember) instance của TaskRepository.
 * Giúp tránh việc khởi tạo lại không cần thiết mỗi khi recomposition.
 */
@Composable
private fun rememberRepository(context: Context): TaskRepository {
    return remember {
        val database = AppDatabase.getDatabase(context)
        TaskRepository(database.taskDao(), database.categoryDao())
    }
}

/**
 * Hàm helper để tạo một instance của ViewModelProvider.Factory cho SharedAppBarViewModel.
 * Giúp code trong Composable chính gọn gàng hơn.
 */
private fun createSharedAppBarViewModelFactory(repository: TaskRepository): ViewModelProvider.Factory {
    return object : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SharedAppBarViewModel(repository) as T
        }
    }
}