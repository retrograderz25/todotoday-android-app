package hackathon.naver

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import hackathon.naver.navigation.AppNavigation
import hackathon.naver.ui.theme.AppTheme
import hackathon.naver.util.SettingsDataStore

class MainActivity : ComponentActivity() {

    /**
     * Đối tượng quản lý việc lưu và đọc cài đặt của người dùng, cụ thể là cài đặt chủ đề (theme).
     * Được khởi tạo trong `onCreate`.
     */
    private lateinit var settingsDataStore: SettingsDataStore

    /**
     * Phương thức vòng đời được gọi khi Activity được tạo.
     * Chịu trách nhiệm thiết lập giao diện người dùng ban đầu.
     */
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Kích hoạt chế độ hiển thị tràn cạnh (edge-to-edge), cho phép ứng dụng
        // vẽ nội dung bên dưới các thanh hệ thống (status bar, navigation bar).
        enableEdgeToEdge()

        // Khởi tạo SettingsDataStore với context của ứng dụng.
        settingsDataStore = SettingsDataStore(applicationContext)

        // Thiết lập nội dung giao diện người dùng bằng Jetpack Compose.
        setContent {
            // --- LOGIC XÁC ĐỊNH CHỦ ĐỀ (THEME) ---

            // Lắng nghe sự thay đổi của cài đặt chủ đề từ DataStore.
            // Giá trị ban đầu được giả định là "System" để tránh nhấp nháy khi khởi động.
            val themeState by settingsDataStore.getTheme.collectAsState(initial = "System")

            // Dựa vào giá trị đã lưu, quyết định có sử dụng chủ đề tối hay không.
            val useDarkTheme = when (themeState) {
                "Light" -> false
                "Dark" -> true
                else -> isSystemInDarkTheme() // "System" hoặc giá trị không xác định sẽ theo cài đặt hệ thống.
            }

            // --- XÂY DỰNG CÂY GIAO DIỆN (UI TREE) ---

            // Áp dụng chủ đề đã được xác định cho toàn bộ ứng dụng.
            AppTheme(darkTheme = useDarkTheme) {
                // Surface là một container cơ bản từ Material Design,
                // áp dụng màu nền mặc định từ theme.
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    // AppNavigation là Composable chịu trách nhiệm quản lý
                    // việc điều hướng giữa tất cả các màn hình trong ứng dụng.
                    AppNavigation(settingsDataStore = settingsDataStore)
                }
            }
        }
    }
}