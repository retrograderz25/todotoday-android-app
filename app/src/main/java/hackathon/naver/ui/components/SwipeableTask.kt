package hackathon.naver.ui.components
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import hackathon.naver.data.local.entity.Task
import hackathon.naver.features.shared.TaskDisplayInfo
import hackathon.naver.ui.theme.ErrorRed
import hackathon.naver.ui.theme.SuccessGreen
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SwipeableTask(
    displayInfo: TaskDisplayInfo,
    isExpanded: Boolean,
    onSwipeToComplete: (Task) -> Unit,
    onSwipeToDelete: (Task) -> Unit,
    onExpand: () -> Unit, // Thay cho onClick
    onEdit: () -> Unit    // Cho việc nhấn giữ/nhấn đúp
) {
    val task = displayInfo.task
    var show by remember { mutableStateOf(true) }
    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { dismissValue ->
            when (dismissValue) {
                SwipeToDismissBoxValue.EndToStart -> {
                    onSwipeToDelete(task)
                    show = false
                    true
                }
                SwipeToDismissBoxValue.StartToEnd -> {
                    onSwipeToComplete(task)
                    show = false
                    true
                }
                SwipeToDismissBoxValue.Settled -> false
            }
        },
        positionalThreshold = { it * .33f }
    )

    AnimatedVisibility(
        visible = show,
        exit = shrinkVertically(
            animationSpec = tween(durationMillis = 500),
            shrinkTowards = Alignment.Top
        ) + fadeOut()
    ) {
        SwipeToDismissBox(
            state = dismissState,
            backgroundContent = {
                SwipeBackground(dismissDirection = dismissState.targetValue)
            },

            content = {
                TaskCard(
                    displayInfo = displayInfo,
                    isExpanded = isExpanded,
                    onExpand = onExpand,
                    onEdit = onEdit
                )
            }
        )
    }
}
// --- BẮT ĐẦU PHIÊN BẢN TASKCARD MỚI ---
@Composable
fun TaskCard(
    displayInfo: TaskDisplayInfo,
    isExpanded: Boolean,
    onExpand: () -> Unit,
    onEdit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val task = displayInfo.task
    val haptic = LocalHapticFeedback.current

    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp, horizontal = 8.dp)
            // Animation mượt mà khi kích thước thay đổi
            .animateContentSize()
            // Xử lý các loại cử chỉ khác nhau
            .pointerInput(task.id) {
                detectTapGestures(
                    onTap = { onExpand() },        // Nhấn 1 lần
                    onDoubleTap = { onEdit() },    // Nhấn đúp
                    onLongPress = {                // Nhấn giữ
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onEdit()
                    }
                )
            },

        // Tăng độ nổi để làm nổi bật card đang mở rộng
        elevation = CardDefaults.cardElevation(
            defaultElevation = if (isExpanded) 8.dp else 2.dp
        ),

        border = if (displayInfo.borderColor != Color.Transparent) BorderStroke(2.dp, displayInfo.borderColor) else null
    ) {
        Column(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            // Phần luôn hiển thị
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = if (task.isHighImpact) "🔥" else "⭐",
                    fontSize = 20.sp,
                    modifier = Modifier.padding(end = 8.dp)
                )
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                // Bạn có thể dùng displayInfo.formattedDeadline ở đây
                text = "${task.category} • Deadline: ${displayInfo.formattedDeadline}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Phần chỉ hiển thị khi mở rộng
            if (isExpanded) {
                Divider(modifier = Modifier.padding(vertical = 12.dp))

                task.description?.let {
                    if (it.isNotBlank()) { // Chỉ hiển thị nếu có mô tả
                        Text(
                            text = "Mô tả: $it",
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                    }
                }
                Text(
                    text = "Dự kiến: ${task.estimatedTime} phút",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
    }
}
// --- KẾT THÚC PHIÊN BẢN TASKCARD MỚI ---
@Composable
fun SwipeBackground(dismissDirection: SwipeToDismissBoxValue) {
    // <<< TOÀN BỘ LOGIC NÀY SẼ ĐƯỢC THAY ĐỔI
    val color by animateColorAsState(
        targetValue = when (dismissDirection) {
            SwipeToDismissBoxValue.StartToEnd -> MaterialTheme.colorScheme.primaryContainer
            SwipeToDismissBoxValue.EndToStart -> MaterialTheme.colorScheme.errorContainer
            SwipeToDismissBoxValue.Settled -> Color.Transparent
        },
        label = "swipe background color"
    )
    val iconColor by animateColorAsState(
        targetValue = when (dismissDirection) {
            SwipeToDismissBoxValue.StartToEnd -> MaterialTheme.colorScheme.onPrimaryContainer
            SwipeToDismissBoxValue.EndToStart -> MaterialTheme.colorScheme.onErrorContainer
            SwipeToDismissBoxValue.Settled -> Color.Transparent
        },
        label = "swipe icon color"
    )
    val icon = when (dismissDirection) {
        SwipeToDismissBoxValue.StartToEnd -> Icons.Default.Check
        SwipeToDismissBoxValue.EndToStart -> Icons.Default.Delete
        SwipeToDismissBoxValue.Settled -> null
    }
    val alignment = when (dismissDirection) {
        SwipeToDismissBoxValue.StartToEnd -> Alignment.CenterStart
        SwipeToDismissBoxValue.EndToStart -> Alignment.CenterEnd
        SwipeToDismissBoxValue.Settled -> Alignment.Center
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(color)
            .padding(horizontal = 20.dp),
        contentAlignment = alignment
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = "Swipe Action",
                tint = iconColor
            )
        }
    }
}