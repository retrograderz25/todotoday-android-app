package hackathon.naver

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import hackathon.naver.navigation.AppNavigation
import hackathon.naver.ui.theme.AppTheme
import hackathon.naver.util.SettingsDataStore

class MainActivity : ComponentActivity() {
    private lateinit var settingsDataStore: SettingsDataStore

    // Trình khởi chạy yêu cầu quyền vẫn được định nghĩa ở cấp Activity
    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted: Boolean ->
        if (isGranted) {
            // Quyền được cấp
        } else {
            // Người dùng từ chối
        }
    }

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

            // <-- THAY ĐỔI VÀ DI CHUYỂN LOGIC VÀO ĐÂY
            // Sử dụng LaunchedEffect để yêu cầu quyền khi Composable được khởi tạo lần đầu.
            // Điều này đảm bảo nó chỉ chạy một lần và trong đúng ngữ cảnh.
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val context = LocalContext.current
                LaunchedEffect(Unit) {
                    // Kiểm tra xem quyền đã được cấp chưa
                    if (ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.POST_NOTIFICATIONS
                        ) != PackageManager.PERMISSION_GRANTED
                    ) {
                        // Nếu chưa, yêu cầu quyền
                        requestPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                }
            }

            AppTheme(darkTheme = useDarkTheme) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    AppNavigation(settingsDataStore = settingsDataStore)
                }
            }
        }
    }
}