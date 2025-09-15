package hackathon.naver.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// =================================================================================
// ĐỊNH NGHĨA BẢNG MÀU (COLOR SCHEMES)
// =================================================================================

/**
 * Bảng màu tùy chỉnh cho Giao diện Tối (Dark Theme)
 */
private val DarkColorScheme = darkColorScheme(
    primary = RoyalBlue,
    onPrimary = Neutral5_White,
    secondary = RoyalBlue,
    onSecondary = Neutral5_White,
    secondaryContainer = Neutral6_Blue,
    onSecondaryContainer = Neutral0_Black,
    tertiary = SunshineYellow,
    onTertiary = Neutral0_Black,
    background = Color(0xFF121212),
    onBackground = Neutral5_White,
    surface = Color(0xFF1E1E1E),
    onSurface = Neutral5_White,
    onSurfaceVariant = Neutral3_Grey,
    error = ErrorRed,
    onError = Neutral5_White,
)


/**
 * Định nghĩa ColorScheme hoàn chỉnh cho Giao diện Sáng (Light Theme)
 * theo chuẩn Material 3 và định hướng thiết kế.
 */
private val LightColorScheme = lightColorScheme(
    // --- Vai trò Màu Chính (Primary Roles) ---
    primary = RoyalBlue,
    onPrimary = Neutral5_White,
    primaryContainer = RoyalBlue,
    onPrimaryContainer = Neutral5_White,
    inversePrimary = RoyalBlueDarker,

    // --- Vai trò Màu Phụ (Secondary Roles) ---
    secondary = Neutral1_Graphite,
    onSecondary = Neutral5_White,
    secondaryContainer = Neutral6_Blue,
    onSecondaryContainer = Neutral0_Black,

    // --- Vai trò Màu Nhấn (Tertiary Roles) ---
    tertiary = SunshineYellow,
    onTertiary = Neutral0_Black,
    tertiaryContainer = SunshineYellow,
    onTertiaryContainer = YellowDarker,

    // --- Vai trò Màu Lỗi (Error Roles) ---
    error = ErrorRed,
    onError = Neutral5_White,
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),

    // --- Vai trò Nền & Bề mặt (Background & Surface Roles) ---
    background = Neutral4_Silver,
    onBackground = Neutral0_Black,
    surface = Neutral5_White,
    onSurface = Neutral0_Black,
    surfaceVariant = Neutral3_Grey,
    onSurfaceVariant = Neutral1_Graphite,
    inverseSurface = Neutral1_Graphite,
    inverseOnSurface = Neutral5_White,

    // --- Các loại Bề mặt Container theo cấp độ nổi ---
    surfaceContainerLowest = Neutral5_White,
    surfaceContainerLow = Neutral3_Grey,
    surfaceContainer = Color(0xFFEDEFF2),
    surfaceContainerHigh = Color(0xFFE8EAEE),
    surfaceContainerHighest = Color(0xFFE2E6EA),

    // --- Các vai trò khác ---
    outline = Neutral2_Charcoal,
    outlineVariant = Neutral3_Grey,
    scrim = Neutral0_Black.copy(alpha = 0.5f),
    surfaceTint = RoyalBlue,
    surfaceBright = Neutral4_Silver,
    surfaceDim = Neutral4_Silver
)

// =================================================================================
// ÁP DỤNG THEME
// =================================================================================

@Composable
fun AppTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false, // Đã tắt để đảm bảo màu thương hiệu nhất quán
    content: @Composable () -> Unit
) {
    // Lựa chọn bảng màu phù hợp dựa trên trạng thái darkTheme.
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}