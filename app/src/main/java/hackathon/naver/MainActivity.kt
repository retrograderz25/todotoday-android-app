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
import androidx.compose.runtime.Composable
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

    // Khởi tạo SettingsDataStore để quản lý cài đặt theme
    private lateinit var settingsDataStore: SettingsDataStore

    /**
     * Trình khởi chạy (launcher) để yêu cầu quyền gửi thông báo từ người dùng.
     * Đây là API chuẩn để xử lý kết quả của việc yêu cầu quyền.
     */
    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted: Boolean ->
        if (isGranted) {
            // Quyền đã được cấp. Có thể thực hiện các hành động tiếp theo nếu cần.
        } else {
            // Người dùng từ chối cấp quyền.
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Kích hoạt chế độ hiển thị tràn cạnh (edge-to-edge)
        enableEdgeToEdge()
        settingsDataStore = SettingsDataStore(applicationContext)

        setContent {
            // --- Quản lý Theme ---
            val themeState by settingsDataStore.getTheme.collectAsState(initial = "System")
            val useDarkTheme = when (themeState) {
                "Light" -> false
                "Dark" -> true
                else -> isSystemInDarkTheme() // "System" theme
            }

            // --- Quản lý Quyền ---
            RequestNotificationPermission()

            // --- Xây dựng cây UI chính ---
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

    /**
     * Một Composable riêng biệt chịu trách nhiệm kiểm tra và yêu cầu quyền gửi thông báo.
     * Chỉ thực hiện trên Android 13 (Tiramisu, API 33) trở lên.
     */
    @Composable
    private fun RequestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val context = LocalContext.current
            // Sử dụng LaunchedEffect để đảm bảo việc yêu cầu quyền chỉ chạy một lần
            // khi Composable này được đưa vào cây UI lần đầu tiên.
            LaunchedEffect(Unit) {
                val permissionStatus = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                )
                if (permissionStatus != PackageManager.PERMISSION_GRANTED) {
                    // Nếu chưa có quyền, khởi chạy yêu cầu
                    requestPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }
        }
    }
}