package hackathon.naver.features.shared

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import hackathon.naver.data.local.entity.Task
import java.text.SimpleDateFormat
import java.util.*

// Data class để chứa thông tin hiển thị
data class TaskDisplayInfo(
    val task: Task,
    val borderColor: Color,
    val priorityIcon: ImageVector?,
    val formattedDeadline: String
)

// Hàm mở rộng để chuyển đổi từ Task sang TaskDisplayInfo
fun Task.toDisplayInfo(warningColor: Color, errorColor: Color, starIcon: ImageVector, fireIcon: ImageVector): TaskDisplayInfo {
    val currentTime = System.currentTimeMillis()
    val timeDiff = deadline - currentTime

    val twentyFourHoursInMillis = 24 * 60 * 60 * 1000L
    val seventyTwoHoursInMillis = 72 * 60 * 60 * 1000L

    val isUrgent = timeDiff <= twentyFourHoursInMillis
    val isWarning = timeDiff in (twentyFourHoursInMillis + 1)..seventyTwoHoursInMillis

    val borderColor = when {
        isUrgent -> errorColor
        isWarning -> warningColor
        else -> Color.Transparent // Không có viền
    }

    val priorityIcon = if (isHighImpact) {
        if (isUrgent) fireIcon else starIcon
    } else {
        null // Không có icon nếu không quan trọng
    }

    return TaskDisplayInfo(
        task = this,
        borderColor = borderColor,
        priorityIcon = priorityIcon,
        formattedDeadline = formatDeadlineTimestamp(this.deadline)
    )
}

fun formatDeadlineTimestamp(deadline: Long): String {
    val calendar = Calendar.getInstance()
    val today = calendar.get(Calendar.DAY_OF_YEAR)
    val currentYear = calendar.get(Calendar.YEAR)

    calendar.timeInMillis = deadline
    val deadlineDay = calendar.get(Calendar.DAY_OF_YEAR)
    val deadlineYear = calendar.get(Calendar.YEAR)

    val timeFormat = SimpleDateFormat("HH:mm", Locale.getDefault())
    val dateFormat = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())

    return when {
        deadlineYear == currentYear && deadlineDay == today -> "Hôm nay, ${timeFormat.format(Date(deadline))}"
        deadlineYear == currentYear && deadlineDay == today + 1 -> "Ngày mai, ${timeFormat.format(Date(deadline))}"
        else -> "${dateFormat.format(Date(deadline))}, ${timeFormat.format(Date(deadline))}"
    }
}