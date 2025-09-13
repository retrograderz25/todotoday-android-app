package hackathon.naver.util

import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.ZoneId
import java.util.Date
import java.util.Locale

/**
 * Object tiện ích để xử lý việc định dạng ngày tháng.
 * Cung cấp các phương thức để chuyển đổi timestamp (Long) và LocalDate
 * sang chuỗi String có thể đọc được bởi người dùng.
 */
object DateFormatter {

    // Định dạng ngày tháng năm (ví dụ: "Th 5, 13 Thg 9 2025")
    private val dateFormat = SimpleDateFormat("EEE, dd MMM yyyy", Locale.getDefault())

    // Định dạng ngày giờ chi tiết cho hạn chót (ví dụ: "Th 5, 13 Thg 9 2025, 14:30")
    private val deadlineFormat = SimpleDateFormat("EEE, dd MMM yyyy, HH:mm", Locale.getDefault())

    /**
     * Định dạng một timestamp (Long) thành một chuỗi ngày tháng (chỉ ngày, không có giờ).
     *
     * @param timestamp Thời gian cần định dạng, tính bằng milliseconds từ epoch.
     * @return Chuỗi String đại diện cho ngày tháng, ví dụ: "Th 5, 13 Thg 9 2025".
     */
    fun formatDate(timestamp: Long): String {
        return dateFormat.format(Date(timestamp))
    }

    /**
     * Định dạng một đối tượng LocalDate thành một chuỗi ngày tháng (chỉ ngày, không có giờ).
     *
     * @param date Đối tượng LocalDate cần định dạng.
     * @return Chuỗi String đại diện cho ngày tháng, ví dụ: "Th 5, 13 Thg 9 2025".
     */
    fun formatDate(date: LocalDate): String {
        // Chuyển LocalDate về thời điểm đầu ngày (00:00) theo múi giờ hệ thống
        // và lấy ra giá trị timestamp để tái sử dụng hàm định dạng ở trên.
        val timestamp = date.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
        return formatDate(timestamp)
    }

    /**
     * Định dạng một timestamp (Long) thành một chuỗi ngày giờ chi tiết cho deadline.
     *
     * @param timestamp Thời gian cần định dạng, tính bằng milliseconds từ epoch.
     * @return Chuỗi String đại diện cho ngày giờ, ví dụ: "Th 5, 13 Thg 9 2025, 14:30".
     */
    fun formatDeadlineForDisplay(timestamp: Long): String {
        return deadlineFormat.format(Date(timestamp))
    }
}