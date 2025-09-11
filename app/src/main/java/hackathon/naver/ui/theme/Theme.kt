package hackathon.naver.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

// Bảng màu cho Chế độ Tối (Dark Theme) - Thiết kế lại
private val DarkColorScheme = darkColorScheme(
    primary = PrimaryBlueLight,     // Dùng màu xanh nhạt hơn để có độ tương phản tốt
    secondary = PrimaryBlueLight,   // Có thể dùng chung hoặc tạo màu riêng
    tertiary = AccentYellow,        // Màu vàng nhấn vẫn nổi bật
    background = DarkBackground,    // Nền xám than đậm, tạo chiều sâu
    surface = DarkSurface,          // Bề mặt thẻ/component sáng hơn nền
    error = ErrorRed,

    // Màu chữ "On" - màu của văn bản/icon hiển thị TRÊN các màu nền tương ứng
    onPrimary = DarkBackground,     // Chữ màu tối trên nền Primary sáng
    onSecondary = DarkBackground,
    onTertiary = DarkBackground,    // Chữ màu tối trên nền Vàng sáng
    onBackground = TextOnDark,      // Chữ trắng ngà trên nền tối
    onSurface = TextOnDark,         // Chữ trắng ngà trên bề mặt tối
    onError = Color.White
)

// Bảng màu cho Chế độ Sáng (Light Theme) - Giữ nguyên
private val LightColorScheme = lightColorScheme(
    primary = PrimaryBlue,
    secondary = PrimaryBlue,
    tertiary = AccentYellow,
    background = BackgroundCream,
    surface = SurfaceWhite,
    error = ErrorRed,

    // Màu chữ "On"
    onPrimary = Color.White,
    onSecondary = Color.White,
    onTertiary = TextPrimary,
    onBackground = TextPrimary,
    onSurface = TextPrimary,
    onError = Color.White
)

@Composable
fun AppTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true, // Giữ tùy chọn Material You cho Android 12+
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        // Ưu tiên Dynamic Color nếu được bật và hỗ trợ
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        // Nếu không, dùng bảng màu tùy chỉnh của chúng ta
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}