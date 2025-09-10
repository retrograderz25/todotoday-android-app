package hackathon.naver.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import hackathon.naver.features.shared.TaskDisplayInfo
import hackathon.naver.util.DateFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskCard(
    displayInfo: TaskDisplayInfo, // <-- Nhận vào TaskDisplayInfo
    onClick: () -> Unit
) {
    val task = displayInfo.task

    Card(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp, horizontal = 8.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        // Sử dụng borderColor từ displayInfo
        border = if (displayInfo.borderColor != Color.Transparent) BorderStroke(2.dp, displayInfo.borderColor) else null
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                // Hiển thị icon nếu có
                displayInfo.priorityIcon?.let { icon ->
                    Icon(
                        imageVector = icon,
                        contentDescription = "Priority Icon",
                        modifier = Modifier.size(20.dp),
                        tint = if (displayInfo.borderColor == Color.Transparent) MaterialTheme.colorScheme.primary else displayInfo.borderColor
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Text(
                text = "Deadline: ${DateFormatter.formatDate(task.deadline)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}