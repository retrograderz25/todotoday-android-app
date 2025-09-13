package hackathon.naver.ui.theme

import androidx.compose.ui.graphics.Color

/*
 * -------------------------------------------------
 * BẢNG MÀU CỦA ỨNG DỤNG
 * -------------------------------------------------
 * File này định nghĩa tất cả các màu sắc được sử dụng trong toàn bộ ứng dụng,
 * được tổ chức theo từng mục đích sử dụng cụ thể.
 */


// --- Bảng màu thương hiệu (Brand Palette) ---

/** Màu xanh dương đậm, là màu chủ đạo của ứng dụng (đặc biệt trong Light Mode). */
val PrimaryBlue = Color(0xFF0D47A1)

/** Màu vàng hổ phách, dùng làm màu nhấn (accent) cho các yếu tố cần nổi bật. */
val AccentYellow = Color(0xFFFFC107)


// --- Bảng màu cho Giao diện Sáng (Light Theme) ---

/** Màu nền chính cho giao diện sáng, có sắc kem nhẹ. */
val BackgroundCream = Color(0xFFF5F5F5)

/** Màu trắng tinh, sử dụng cho các bề mặt như Card, Dialog. */
val SurfaceWhite = Color(0xFFFFFFFF)

/** Màu văn bản chính trên nền sáng, là màu đen than. */
val TextPrimary = Color(0xFF212121)


// --- Bảng màu cho Giao diện Tối (Dark Theme) ---

/** Màu xanh dương sáng hơn, đảm bảo độ tương phản tốt trên nền tối. */
val PrimaryBlueLight = Color(0xFF5C9BFF)

/** Màu nền chính cho giao diện tối, là màu xám than rất đậm. */
val DarkBackground = Color(0xFF1A1C20)

/** Màu cho các bề mặt (Card, Dialog) trong giao diện tối, sáng hơn nền một chút. */
val DarkSurface = Color(0xFF24272C)

/** Màu văn bản chính trên nền tối, là màu trắng ngà để dịu mắt hơn. */
val TextOnDark = Color(0xFFE0E0E0)


// --- Bảng màu chức năng (Functional Colors) ---

/** Màu xanh lá, biểu thị trạng thái thành công. */
val SuccessGreen = Color(0xFF4CAF50)

/** Màu cam, biểu thị trạng thái cảnh báo. */
val WarningOrange = Color(0xFFFB8C00)

/** Màu đỏ, biểu thị trạng thái lỗi. */
val ErrorRed = Color(0xFFD32F2F)