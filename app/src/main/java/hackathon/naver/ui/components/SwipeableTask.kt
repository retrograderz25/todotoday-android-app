package hackathon.naver.ui.components

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import hackathon.naver.data.local.entity.Task
import hackathon.naver.features.shared.TaskDisplayInfo

// =================================================================================
// COMPOSABLE BỌC NGOÀI (Wrapper)
// =================================================================================

/**
 * Một Composable bao bọc `TaskCard`, cung cấp chức năng vuốt để thực hiện hành động.
 * Hiện tại, chỉ hỗ trợ vuốt từ phải sang trái để xóa.
 *
 * @param displayInfo Dữ liệu cần thiết để hiển thị task.
 * @param isExpanded Trạng thái cho biết card có đang được mở rộng hay không.
 * @param onToggleCompleted Callback được gọi khi người dùng thay đổi trạng thái hoàn thành (ví dụ: qua Checkbox).
 * @param onSwipeToDelete Callback được gọi khi người dùng vuốt từ phải sang trái để xóa.
 * @param onExpand Callback được gọi khi người dùng nhấn (tap) vào card.
 * @param onEdit Callback được gọi khi người dùng nhấn giữ hoặc nhấn đúp vào card.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SwipeableTask(
    displayInfo: TaskDisplayInfo,
    isExpanded: Boolean,
    onToggleCompleted: (Task) -> Unit,
    onSwipeToDelete: (Task) -> Unit,
    onExpand: () -> Unit,
    onEdit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val task = displayInfo.task

    // Quản lý trạng thái của cử chỉ vuốt.
    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { dismissValue ->
            when (dismissValue) {
                // Hành động vuốt từ phải sang trái (EndToStart) -> Kích hoạt xóa.
                SwipeToDismissBoxValue.EndToStart -> {
                    onSwipeToDelete(task)
                    true // Xác nhận sự thay đổi, cho phép item bị dismiss.
                }
                // Các hướng vuốt khác không được xử lý ở đây.
                SwipeToDismissBoxValue.StartToEnd -> false
                SwipeToDismissBoxValue.Settled -> false
            }
        },
        // Yêu cầu người dùng phải vuốt một khoảng tối thiểu để hành động được kích hoạt.
        positionalThreshold = { it * .25f }
    )

    SwipeToDismissBox(
        modifier = modifier,
        state = dismissState,
        // Nền sẽ hiển thị phía sau khi người dùng vuốt.
        backgroundContent = {
            SwipeBackground(dismissDirection = dismissState.targetValue)
        },
        // Nội dung chính là TaskCard.
        content = {
            TaskCard(
                displayInfo = displayInfo,
                isExpanded = isExpanded,
                onExpand = onExpand,
                onEdit = onEdit,
                onToggleCompleted = { onToggleCompleted(task) }
            )
        }
    )
}

// =================================================================================
// COMPOSABLE THẺ CÔNG VIỆC (Card)
// =================================================================================

/**
 * Composable hiển thị thông tin chi tiết của một công việc dưới dạng một thẻ (Card).
 * Hỗ trợ các cử chỉ: nhấn để mở rộng, nhấn đúp hoặc nhấn giữ để sửa.
 *
 * @param displayInfo Dữ liệu cần thiết để hiển thị task.
 * @param isExpanded Trạng thái cho biết card có đang được mở rộng hay không.
 * @param onExpand Callback được gọi khi người dùng nhấn vào card.
 * @param onEdit Callback được gọi khi người dùng nhấn giữ hoặc nhấn đúp.
 * @param onToggleCompleted Callback được gọi khi người dùng nhấn vào Checkbox.
 */
@Composable
fun TaskCard(
    displayInfo: TaskDisplayInfo,
    isExpanded: Boolean,
    onExpand: () -> Unit,
    onEdit: () -> Unit,
    onToggleCompleted: () -> Unit,
    modifier: Modifier = Modifier
) {
    val task = displayInfo.task
    val haptic = LocalHapticFeedback.current
    val isCompleted = task.status == "DONE"

    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp, horizontal = 8.dp)
            .animateContentSize() // Animation khi kích thước card thay đổi (mở rộng/thu gọn).
            .pointerInput(task.id) { // Gán các hành động cho cử chỉ chạm.
                detectTapGestures(
                    onTap = { onExpand() },
                    onDoubleTap = { onEdit() },
                    onLongPress = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onEdit()
                    }
                )
            },
        elevation = CardDefaults.cardElevation(
            // Tăng độ nổi của card khi được mở rộng để thu hút sự chú ý.
            defaultElevation = if (isExpanded) 8.dp else 2.dp
        ),
        // Thêm viền nếu có màu viền được chỉ định và task chưa hoàn thành.
        border = if (displayInfo.borderColor != Color.Transparent && !isCompleted) {
            BorderStroke(2.dp, displayInfo.borderColor)
        } else {
            null
        }
    ) {
        Column(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth()
                // Giảm độ trong suốt của card nếu công việc đã hoàn thành.
                .alpha(if (isCompleted) 0.6f else 1.0f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            // --- Hàng chính: Checkbox và Nội dung ---
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Checkbox(
                    checked = isCompleted,
                    onCheckedChange = { onToggleCompleted() }
                )
                Spacer(modifier = Modifier.width(8.dp))

                // Cột chứa tiêu đề, icon và deadline.
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        // Hiển thị icon dựa trên độ ưu tiên.
                        val priorityIcon = if (task.isHighImpact) "🔥" else "⭐"
                        Text(
                            text = priorityIcon,
                            fontSize = 20.sp,
                            modifier = Modifier.padding(end = 8.dp)
                        )
                        Text(
                            text = task.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            // Thêm gạch ngang nếu công việc đã hoàn thành.
                            textDecoration = if (isCompleted) TextDecoration.LineThrough else null
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "${task.category} • Deadline: ${displayInfo.formattedDeadline}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // --- Phần mở rộng: Mô tả và Thời gian dự kiến ---
            // Chỉ hiển thị khi isExpanded là true.
            if (isExpanded) {
                Divider(modifier = Modifier.padding(vertical = 12.dp))

                task.description?.let {
                    if (it.isNotBlank()) {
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


// =================================================================================
// COMPOSABLE NỀN KHI VUỐT (Swipe Background)
// =================================================================================

/**
 * Composable hiển thị nền (icon và màu sắc) phía sau `TaskCard` khi người dùng vuốt.
 *
 * @param dismissDirection Hướng vuốt hiện tại của người dùng.
 */
@Composable
private fun SwipeBackground(dismissDirection: SwipeToDismissBoxValue) {
    // Animation chuyển đổi màu nền một cách mượt mà.
    val color by animateColorAsState(
        targetValue = if (dismissDirection == SwipeToDismissBoxValue.EndToStart) {
            MaterialTheme.colorScheme.errorContainer // Màu xóa
        } else {
            Color.Transparent // Trạng thái tĩnh hoặc các hướng khác
        },
        label = "swipe background color"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(color)
            .padding(horizontal = 20.dp),
        contentAlignment = Alignment.CenterEnd // Căn chỉnh icon sang bên phải
    ) {
        // Chỉ hiển thị icon khi người dùng đang vuốt sang để xóa.
        if (dismissDirection == SwipeToDismissBoxValue.EndToStart) {
            Icon(
                imageVector = Icons.Default.Delete,
                contentDescription = "Swipe to Delete",
                tint = MaterialTheme.colorScheme.onErrorContainer
            )
        }
    }
}