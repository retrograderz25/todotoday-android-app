package hackathon.naver.features.shared

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import hackathon.naver.data.local.entity.Task
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * Lớp dữ liệu (data class) đóng gói tất cả thông tin cần thiết để hiển thị một `Task` trên UI.
 * Việc sử dụng lớp này giúp tách biệt logic chuẩn bị dữ liệu (ví dụ: tính toán màu sắc,
 * định dạng ngày tháng) ra khỏi Composable, làm cho Composable gọn gàng hơn.
 *
 * @param task Đối tượng Task gốc.
 * @param borderColor Màu sắc của viền thẻ, được xác định dựa trên mức độ khẩn cấp.
 * @param priorityIcon Icon đại diện cho mức độ ưu tiên (nếu có).
 * @param formattedDeadline Chuỗi thời gian deadline đã được định dạng để hiển thị.
 */
data class TaskDisplayInfo(
    val task: Task,
    val borderColor: Color,
    val priorityIcon: ImageVector?,
    val formattedDeadline: String
)

/**
 * Định dạng một timestamp (Long) thành một chuỗi String thân thiện với người dùng
 * (ví dụ: "Hôm nay, 14:30", "Ngày mai, 09:00", "25/12/2025, 18:00").
 *
 * @param deadline Timestamp cần định dạng.
 * @return Chuỗi String đã được định dạng.
 */
private fun formatDeadlineTimestamp(deadline: Long): String {
    val calendar = Calendar.getInstance()
    val today = calendar.get(Calendar.DAY_OF_YEAR)
    val currentYear = calendar.get(Calendar.YEAR)

    // Thiết lập calendar về thời gian của deadline để so sánh
    calendar.timeInMillis = deadline
    val deadlineDay = calendar.get(Calendar.DAY_OF_YEAR)
    val deadlineYear = calendar.get(Calendar.YEAR)

    val timeFormat = SimpleDateFormat("HH:mm", Locale.getDefault())
    val dateFormatWithYear = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())

    return when {
        // Nếu là cùng ngày, cùng năm
        deadlineYear == currentYear && deadlineDay == today -> "Hôm nay, ${timeFormat.format(Date(deadline))}"
        // Nếu là ngày mai, cùng năm
        deadlineYear == currentYear && deadlineDay == today + 1 -> "Ngày mai, ${timeFormat.format(Date(deadline))}"
        // Các trường hợp khác
        else -> "${dateFormatWithYear.format(Date(deadline))}, ${timeFormat.format(Date(deadline))}"
    }
}

/**
 * Hàm mở rộng (extension function) để chuyển đổi một đối tượng `Task`
 * thành một đối tượng `TaskDisplayInfo` sẵn sàng để hiển thị.
 *
 * @param warningColor Màu sắc để hiển thị cho trạng thái "cảnh báo" (sắp hết hạn).
 * @param errorColor Màu sắc để hiển thị cho trạng thái "khẩn cấp" (sắp hết hạn trong 24h).
 * @param starIcon Icon cho các công việc quan trọng.
 * @param fireIcon Icon cho các công việc vừa quan trọng vừa khẩn cấp.
 * @return Một đối tượng `TaskDisplayInfo`.
 */
fun Task.toDisplayInfo(warningColor: Color, errorColor: Color, starIcon: ImageVector, fireIcon: ImageVector): TaskDisplayInfo {
    val currentTime = System.currentTimeMillis()
    val timeDiff = deadline - currentTime // Chênh lệch thời gian còn lại

    // --- Định nghĩa các ngưỡng thời gian ---
    val twentyFourHoursInMillis = 24 * 60 * 60 * 1000L
    val seventyTwoHoursInMillis = 72 * 60 * 60 * 1000L

    // --- Xác định trạng thái khẩn cấp ---
    // Khẩn cấp: còn lại <= 24 giờ
    val isUrgent = timeDiff <= twentyFourHoursInMillis
    // Cảnh báo: còn lại trong khoảng (24 giờ, 72 giờ]
    val isWarning = timeDiff in (twentyFourHoursInMillis + 1)..seventyTwoHoursInMillis

    // --- Xác định màu viền dựa trên trạng thái ---
    val borderColor = when {
        isUrgent -> errorColor
        isWarning -> warningColor
        else -> Color.Transparent // Mặc định không có viền
    }

    // --- Xác định icon ưu tiên ---
    val priorityIcon = if (isHighImpact) {
        // Nếu quan trọng VÀ khẩn cấp -> icon lửa
        // Nếu chỉ quan trọng -> icon sao
        if (isUrgent) fireIcon else starIcon
    } else {
        // Không quan trọng -> không có icon
        null
    }

    // --- Tạo đối tượng TaskDisplayInfo cuối cùng ---
    return TaskDisplayInfo(
        task = this,
        borderColor = borderColor,
        priorityIcon = priorityIcon,
        // Gọi hàm tiện ích để định dạng deadline
        formattedDeadline = formatDeadlineTimestamp(this.deadline)
    )
}