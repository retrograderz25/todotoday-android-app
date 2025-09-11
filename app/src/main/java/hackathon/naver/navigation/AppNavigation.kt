// Vị trí: navigation/AppNavigation.kt

package hackathon.naver.navigation

import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import hackathon.naver.features.all_tasks.AllTasksViewModel
import hackathon.naver.features.all_tasks.AllTasksViewModelFactory
import hackathon.naver.features.main.MainScreen
import hackathon.naver.features.stats.StatsViewModel
import hackathon.naver.features.stats.StatsViewModelFactory
import hackathon.naver.features.focus_zone.FocusZoneViewModel
import hackathon.naver.features.focus_zone.FocusZoneViewModelFactory
import hackathon.naver.features.search.SearchScreen
import hackathon.naver.features.search.SearchViewModel
import hackathon.naver.features.search.SearchViewModelFactory

// Định nghĩa các route cho ứng dụng
object AppRoutes {
    const val MAIN = "main"
//    const val ALL_TASKS = "all_tasks"
    const val ADD_EDIT_TASK = "add_edit_task"
    const val SEARCH = "search"
}

@RequiresApi(Build.VERSION_CODES.O)
@Composable
fun AppNavigation(
    navController: NavHostController = rememberNavController()
) {
    // Khởi tạo các dependency cần thiết ở cấp cao nhất của navigation
    val context = LocalContext.current.applicationContext
    val database = AppDatabase.getDatabase(context)
    val repository = TaskRepository(database.taskDao(), database.categoryDao())
    val allTasksViewModel: AllTasksViewModel =
        viewModel(factory = AllTasksViewModelFactory(repository))
    val statsViewModel: StatsViewModel = viewModel(factory = StatsViewModelFactory(repository))
    val focusZoneViewModel: FocusZoneViewModel = viewModel(factory = FocusZoneViewModelFactory(repository))
    val searchViewModel: SearchViewModel = viewModel(factory = SearchViewModelFactory(repository))

    val animationTime: Int = 300

    NavHost(
        navController = navController,
        startDestination = AppRoutes.MAIN,
        enterTransition = {
            slideInHorizontally(
                initialOffsetX = { fullWidth -> fullWidth },
                animationSpec = tween(durationMillis = animationTime)
            )
        },
        exitTransition = {
            slideOutHorizontally(
                targetOffsetX = { fullWidth -> -fullWidth },
                animationSpec = tween(durationMillis = animationTime)
            )
        },
        popEnterTransition = {
            slideInHorizontally(
                initialOffsetX = { fullWidth -> -fullWidth },
                animationSpec = tween(durationMillis = animationTime)
            )
        },
        popExitTransition = {
            slideOutHorizontally(
                targetOffsetX = { fullWidth -> fullWidth },
                animationSpec = tween(durationMillis = animationTime)
            )
        }
    ) {

        composable(route = AppRoutes.MAIN) {
            MainScreen(
                mainNavController = navController,
                allTasksViewModel = allTasksViewModel,
                statsViewModel = statsViewModel,
                focusZoneViewModel = focusZoneViewModel
            )
        }

        composable(route = AppRoutes.SEARCH) {
            SearchScreen(
                viewModel = searchViewModel,
                onNavigateBack = { navController.popBackStack() },
                onTaskClick = { task ->
                    // Điều hướng đến màn hình edit từ kết quả tìm kiếm
                    navController.navigate("${AppRoutes.ADD_EDIT_TASK}/${task.id}")
                }
            )
        }

        // 1. Màn hình danh sách công việc
//        composable(route = AppRoutes.ALL_TASKS) {
//            // Sử dụng AllTasksViewModelFactory để tạo ViewModel
//            val factory = AllTasksViewModelFactory(repository)
//            val allTasksViewModel: AllTasksViewModel = viewModel(factory = factory)
//
//            AllTasksScreen(
//                viewModel = allTasksViewModel,
//                onAddTaskClick = {
//                    navController.navigate("${AppRoutes.ADD_EDIT_TASK}/-1")
//                },
//                onTaskClick = { task ->
//                    navController.navigate("${AppRoutes.ADD_EDIT_TASK}/${task.id}")
//                }
//            )
//        }

        // 2. Màn hình thêm/sửa công việc
        composable(
            route = "${AppRoutes.ADD_EDIT_TASK}/{taskId}",
            arguments = listOf(navArgument("taskId") {
                type = NavType.IntType
            })
        ) { backStackEntry ->

            // Khởi tạo ViewModel một cách đơn giản bằng factory tùy chỉnh
            val addEditTaskViewModel: AddEditTaskViewModel = viewModel(
                factory = object : ViewModelProvider.Factory {
                    @Suppress("UNCHECKED_CAST")
                    override fun <T : ViewModel> create(modelClass: Class<T>): T {
                        return AddEditTaskViewModel(repository) as T
                    }
                }
            )

            // Lấy taskId trực tiếp từ argument của route
            val taskIdFromNav = backStackEntry.arguments?.getInt("taskId") ?: -1

            // Sử dụng LaunchedEffect để gọi hàm loadTaskById chỉ một lần
            // khi màn hình được tạo hoặc khi taskId thay đổi.
            LaunchedEffect(key1 = taskIdFromNav) {
                addEditTaskViewModel.loadTaskById(taskIdFromNav)
            }

            AddEditTaskScreen(
                viewModel = addEditTaskViewModel,
                onNavigateUp = {
                    navController.navigateUp()
                }
            )
        }
    }
}