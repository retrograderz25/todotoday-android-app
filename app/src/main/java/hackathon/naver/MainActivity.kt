package hackathon.naver

import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.activity.enableEdgeToEdge
import androidx.annotation.RequiresApi
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import hackathon.naver.data.local.AppDatabase
import hackathon.naver.data.repository.TaskRepository
import hackathon.naver.features.all_tasks.AllTasksViewModel
import hackathon.naver.features.all_tasks.AllTasksViewModelFactory
import hackathon.naver.navigation.AppNavigation
import hackathon.naver.ui.theme.AppTheme

class MainActivity : ComponentActivity() {

    // Sử dụng by viewModels để khởi tạo ViewModel một cách an toàn theo vòng đời của Activity
    private val allTasksViewModel: AllTasksViewModel by viewModels {
        // Đây là nơi chúng ta xây dựng chuỗi phụ thuộc
        val database = AppDatabase.getDatabase(application)
        val repository = TaskRepository(database.taskDao())
        AllTasksViewModelFactory(repository)
    }

    @RequiresApi(Build.VERSION_CODES.O)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AppTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    // Gọi màn hình chính và truyền ViewModel đã được khởi tạo vào
                    AppNavigation()
                }
            }
        }
    }
}