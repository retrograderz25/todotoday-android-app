package hackathon.naver.features.shared

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import hackathon.naver.data.local.entity.Task
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

// =================================================================================
// DATA TRANSFER OBJECT (DTO) CHO UI
// =================================================================================

/**
 * Lớp dữ liệu đóng gói tất cả thông tin đã được xử lý và sẵn sàng để hiển thị một `Task` trên UI.
 *
 * Việc sử dụng lớp này giúp:
 * 1. Tách biệt logic chuẩn bị dữ liệu (ví dụ: định dạng ngày, tính toán màu sắc) ra khỏi Composable.
 * 2. Giúp các Composable trở nên "ngu ngốc" (dumb), chỉ nhận dữ liệu và hiển thị,
 *    làm cho chúng gọn gàng và dễ kiểm thử hơn.
 *
 * @param task Đối tượng `Task` gốc từ cơ sở dữ liệu.
 * @param borderColor Màu sắc của viền thẻ, được xác định dựa trên mức độ khẩn cấp của deadline.
 * @param priorityIcon Icon đại diện cho mức độ ưu tiên (nếu có).
 * @param formattedDeadline Chuỗi thời gian deadline đã được định dạng để hiển thị (ví dụ: "Hôm nay, 14:30").
 */
data class TaskDisplayInfo(
    val task: Task,
    val borderColor: Color,
    val priorityIcon: ImageVector?,
    val formattedDeadline: String
)

// =================================================================================
// HÀM MỞ RỘNG (EXTENSION FUNCTION) ĐỂ BIẾN ĐỔI DỮ LIỆU
// =================================================================================

/**
 * Hàm mở rộng (extension function) để chuyển đổi một đối tượng `Task`
 * thành một đối tượng `TaskDisplayInfo` sẵn sàng để hiển thị trên UI.
 *
 * @param warningColor Màu sắc để hiển thị cho trạng thái "cảnh báo" (sắp hết hạn).
 * @param errorColor Màu sắc để hiển thị cho trạng thái "khẩn cấp" (sắp hết hạn trong 24h).
 * @param starIcon Icon cho các công việc quan trọng nhưng chưa khẩn cấp.
 * @param fireIcon Icon cho các công việc vừa quan trọng vừa khẩn cấp.
 * @return Một đối tượng `TaskDisplayInfo` đã được xử lý.
 */
fun Task.toDisplayInfo(
    warningColor: Color,
    errorColor: Color,
    starIcon: ImageVector,
    fireIcon: ImageVector
): TaskDisplayInfo {
    // --- Tính toán trạng thái khẩn cấp dựa trên thời gian còn lại ---
    val timeDiff = this.deadline - System.currentTimeMillis()
    val isUrgent = timeDiff <= TimeUnit.HOURS.toMillis(24) // Khẩn cấp: <= 24 giờ
    val isWarning = timeDiff > TimeUnit.HOURS.toMillis(24) && timeDiff <= TimeUnit.HOURS.toMillis(72) // Cảnh báo: (24, 72] giờ

    // --- Xác định màu viền ---
    val borderColor = when {
        isUrgent -> errorColor
        isWarning -> warningColor
        else -> Color.Transparent // Mặc định không có viền
    }

    // --- Xác định icon ưu tiên ---
    val priorityIcon = if (this.isHighImpact) {
        if (isUrgent) fireIcon else starIcon
    } else {
        null
    }

    return TaskDisplayInfo(
        task = this,
        borderColor = borderColor,
        priorityIcon = priorityIcon,
        formattedDeadline = formatDeadlineTimestamp(this.deadline)
    )
}

// =================================================================================
// HÀM HỖ TRỢ (PRIVATE HELPERS)
// =================================================================================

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

    // Định nghĩa các format
    val timeFormat = SimpleDateFormat("HH:mm", Locale.getDefault())
    val dateFormatWithYear = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())

    return when {
        deadlineYear == currentYear && deadlineDay == today -> "Hôm nay, ${timeFormat.format(Date(deadline))}"
        deadlineYear == currentYear && deadlineDay == today + 1 -> "Ngày mai, ${timeFormat.format(Date(deadline))}"
        else -> "${dateFormatWithYear.format(Date(deadline))}, ${timeFormat.format(Date(deadline))}"
    }
}