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
import hackathon.naver.util.SettingsDataStore
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.foundation.isSystemInDarkTheme

class MainActivity : ComponentActivity() {
    private lateinit var settingsDataStore: SettingsDataStore

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        settingsDataStore = SettingsDataStore(applicationContext)
        setContent {
            val themeState by settingsDataStore.getTheme.collectAsState(initial = "System")
            val useDarkTheme = when (themeState) {
                "Light" -> false
                "Dark" -> true
                else -> isSystemInDarkTheme()
            }
            AppTheme(darkTheme = useDarkTheme) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    // <<< THAY ĐỔI: Truyền settingsDataStore xuống AppNavigation
                    AppNavigation(settingsDataStore = settingsDataStore)
                }
            }
        }
    }
}