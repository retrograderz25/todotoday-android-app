package hackathon.naver.util

import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.ZoneId
import java.util.Date
import java.util.Locale

object DateFormatter {
    // Định nghĩa khuôn mẫu ngày tháng mong muốn
    private val format = SimpleDateFormat("EEE, dd MMM yyyy", Locale.getDefault())
    private val deadlineFormat = SimpleDateFormat("EEE, dd MMM yyyy, HH:mm", Locale.getDefault())


    fun formatDate(timestamp: Long): String {
        return format.format(Date(timestamp))
    }

    fun formatDate(date: LocalDate): String {
        // Chuyển LocalDate về đầu ngày (00:00) theo múi giờ hệ thống
        // Sau đó lấy ra timestamp dạng Long
        val timestamp = date.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
        return formatDate(timestamp) // Gọi lại hàm cũ để định dạng
    }

    fun formatDeadlineForDisplay(timestamp: Long): String {
        return deadlineFormat.format(Date(timestamp))
    }
}