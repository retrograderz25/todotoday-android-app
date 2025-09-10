// Vị trí: ui/theme/Theme.kt

package hackathon.naver.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.Color

// Bảng màu cho Chế độ Tối (Dark Theme)
// Vì không có hướng dẫn cụ thể, chúng ta sẽ tạo một phiên bản tương phản hợp lý.
private val DarkColorScheme = darkColorScheme(
    primary = PrimaryBlue, // Vẫn giữ màu xanh chính
    tertiary = AccentYellow, // Vẫn giữ màu vàng nhấn
    background = Color(0xFF121212), // Nền đen tiêu chuẩn của Material Design
    surface = Color(0xFF1E1E1E), // Bề mặt thẻ hơi sáng hơn nền
    onPrimary = Color.White,
    onBackground = BackgroundCream, // Chữ màu trắng sữa trên nền đen
    onSurface = BackgroundCream
)

// Bảng màu cho Chế độ Sáng (Light Theme) - Dựa trên Hướng dẫn UI/UX
private val LightColorScheme = lightColorScheme(
    primary = PrimaryBlue,
    tertiary = AccentYellow,
    background = BackgroundCream,
    surface = SurfaceWhite,
    error = ErrorRed,

    // Màu chữ "On" - màu của văn bản/icon hiển thị TRÊN các màu nền tương ứng
    onPrimary = Color.White, // Chữ trắng trên nền xanh Primary
    onSecondary = Color.Black,
    onTertiary = Color.Black, // Chữ đen trên nền vàng Accent
    onBackground = TextPrimary, // Chữ đen than trên nền trắng sữa
    onSurface = TextPrimary, // Chữ đen than trên nền trắng của Card
    onError = Color.White
)

@Composable
fun AppTheme( // Đã đổi tên hàm thành AppTheme
    darkTheme: Boolean = isSystemInDarkTheme(),
    // Dynamic color (Material You) chỉ khả dụng trên Android 12+
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }

        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography, // Typography được giữ nguyên từ file Type.kt
        content = content
    )
}