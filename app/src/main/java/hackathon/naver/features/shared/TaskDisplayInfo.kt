package hackathon.naver.features.shared

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import hackathon.naver.data.local.entity.Task

// Data class để chứa thông tin hiển thị
data class TaskDisplayInfo(
    val task: Task,
    val borderColor: Color,
    val priorityIcon: ImageVector?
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
        priorityIcon = priorityIcon
    )
}