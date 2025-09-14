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

/**
 * Bảng màu tùy chỉnh cho Giao diện Tối (Dark Theme).
 * Các màu sắc được lựa chọn cẩn thận để đảm bảo độ tương phản tốt và trải nghiệm người dùng dễ chịu.
 */
private val DarkColorScheme = darkColorScheme(
    primary = PrimaryBlueLight,
    secondary = PrimaryBlueLight,
    tertiary = AccentYellow,
    background = DarkBackground,
    surface = DarkSurface,
    error = ErrorRed,

    // Định nghĩa màu cho các thành phần hiển thị TRÊN các màu nền tương ứng.
    // Ví dụ: onPrimary là màu của văn bản/icon nằm trên một container có màu primary.
    onPrimary = DarkBackground,
    onSecondary = DarkBackground,
    onTertiary = DarkBackground,
    onBackground = TextOnDark,
    onSurface = TextOnDark,
    onError = Color.White
)

/**
 * Bảng màu tùy chỉnh cho Giao diện Sáng (Light Theme).
 */
private val LightColorScheme = lightColorScheme(
    primary = PrimaryBlue,
    secondary = PrimaryBlue,
    tertiary = AccentYellow,
    background = BackgroundCream,
    surface = SurfaceWhite,
    error = ErrorRed,

    // Định nghĩa màu cho các thành phần hiển thị TRÊN các màu nền tương ứng.
    onPrimary = Color.White,
    onSecondary = Color.White,
    onTertiary = TextPrimary,
    onBackground = TextPrimary,
    onSurface = TextPrimary,
    onError = Color.White
)

/**
 * Composable chính để áp dụng theme cho toàn bộ ứng dụng.
 * Composable này sẽ quyết định sử dụng bảng màu nào (Sáng, Tối, hay Dynamic Color)
 * dựa trên cài đặt của hệ thống và phiên bản Android.
 *
 * @param darkTheme Xác định có sử dụng theme tối hay không. Mặc định là theo cài đặt hệ thống.
 * @param dynamicColor Cho phép sử dụng màu sắc động (Material You) trên Android 12+.
 *                     Nếu được bật, theme sẽ tự động điều chỉnh theo hình nền của người dùng.
 * @param content Nội dung Composable con sẽ được áp dụng theme này.
 */
@Composable
fun AppTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        // Ưu tiên Dynamic Color (Material You) nếu được bật và thiết bị hỗ trợ (Android 12+).
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        // Nếu không, sử dụng bảng màu tùy chỉnh đã định nghĩa.
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    // Áp dụng colorScheme, typography và hiển thị nội dung của ứng dụng.
    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}