package hackathon.naver.util

import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.ZoneId
import java.util.Date
import java.util.Locale

/**
 * Singleton object cung cấp các hàm tiện ích để xử lý việc định dạng ngày tháng.
 * Chuyển đổi giữa các định dạng thời gian (Long, LocalDate) sang chuỗi String
 * mà người dùng có thể đọc được.
 */
object DateFormatter {

    // Định dạng chỉ hiển thị ngày, tháng, năm (ví dụ: "Th 5, 13 Thg 9 2025").
    private val dateFormat = SimpleDateFormat("EEE, dd MMM yyyy", Locale.getDefault())

    // Định dạng hiển thị đầy đủ ngày, tháng, năm và giờ, phút (ví dụ: "Th 5, 13 Thg 9 2025, 14:30").
    private val deadlineFormat = SimpleDateFormat("EEE, dd MMM yyyy, HH:mm", Locale.getDefault())

    /**
     * Định dạng một timestamp (kiểu Long) thành chuỗi ngày tháng.
     * Chỉ bao gồm ngày, không có thông tin về giờ.
     *
     * @param timestamp Thời gian cần định dạng, tính bằng milliseconds kể từ epoch.
     * @return Chuỗi String đại diện cho ngày tháng, ví dụ: "Th 5, 13 Thg 9 2025".
     */
    fun formatDate(timestamp: Long): String {
        return dateFormat.format(Date(timestamp))
    }

    /**
     * Định dạng một đối tượng LocalDate thành chuỗi ngày tháng.
     * Chỉ bao gồm ngày, không có thông tin về giờ.
     *
     * @param date Đối tượng LocalDate cần định dạng.
     * @return Chuỗi String đại diện cho ngày tháng, ví dụ: "Th 5, 13 Thg 9 2025".
     */
    fun formatDate(date: LocalDate): String {
        // Chuyển LocalDate về thời điểm bắt đầu của ngày (00:00) theo múi giờ hệ thống,
        // sau đó lấy giá trị timestamp để tái sử dụng hàm formatDate(timestamp: Long).
        val timestamp = date.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
        return formatDate(timestamp)
    }

    /**
     * Định dạng một timestamp (kiểu Long) thành chuỗi ngày giờ chi tiết, phù hợp cho việc hiển thị deadline.
     *
     * @param timestamp Thời gian cần định dạng, tính bằng milliseconds kể từ epoch.
     * @return Chuỗi String đại diện cho ngày và giờ, ví dụ: "Th 5, 13 Thg 9 2025, 14:30".
     */
    fun formatDeadlineForDisplay(timestamp: Long): String {
        return deadlineFormat.format(Date(timestamp))
    }
}