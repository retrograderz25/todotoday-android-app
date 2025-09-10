package hackathon.naver.util

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object DateFormatter {
    // Định nghĩa khuôn mẫu ngày tháng mong muốn
    private val format = SimpleDateFormat("EEE, dd MMM yyyy", Locale.getDefault())

    fun formatDate(timestamp: Long): String {
        return format.format(Date(timestamp))
    }
}