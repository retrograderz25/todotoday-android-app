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
import hackathon.naver.ui.theme.ErrorRed
import hackathon.naver.ui.theme.SuccessGreen

/**
 * Một Composable bao bọc TaskCard, cho phép người dùng thực hiện hành động
 * bằng cách vuốt sang trái hoặc sang phải.
 *
 * @param displayInfo Dữ liệu cần thiết để hiển thị task.
 * @param isExpanded Trạng thái cho biết card có đang được mở rộng hay không.
 * @param onSwipeToComplete Callback được gọi khi vuốt từ trái sang phải (hoàn thành).
 * @param onSwipeToDelete Callback được gọi khi vuốt từ phải sang trái (xóa).
 * @param onExpand Callback được gọi khi người dùng nhấn vào card.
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
    // Trạng thái để quản lý việc ẩn/hiện của item sau khi vuốt.
    var show by remember { mutableStateOf(true) }

    // Quản lý trạng thái của cử chỉ vuốt để xóa/hoàn thành.
    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { dismissValue ->
            when (dismissValue) {
                // Vuốt từ phải sang trái -> Xóa
                SwipeToDismissBoxValue.EndToStart -> {
                    onSwipeToDelete(task)
                    true // Xác nhận thay đổi trạng thái
                }
                // Vuốt từ trái sang phải -> Hoàn thành
                SwipeToDismissBoxValue.StartToEnd -> false
                // Trạng thái chờ, không làm gì cả
                SwipeToDismissBoxValue.Settled -> false
            }
        },
        // Yêu cầu người dùng phải vuốt 1/4 chiều rộng của item để kích hoạt hành động.
        positionalThreshold = { it * .25f }
    )

    SwipeToDismissBox(
        modifier = Modifier,
        state = dismissState,
        backgroundContent = {
            // Chỉ hiển thị nền khi vuốt để xóa
            val color = if (dismissState.targetValue == SwipeToDismissBoxValue.EndToStart) {
                MaterialTheme.colorScheme.errorContainer
            } else {
                Color.Transparent
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(color)
                    .padding(horizontal = 20.dp),
                contentAlignment = Alignment.CenterEnd
            ) {
                if (dismissState.targetValue == SwipeToDismissBoxValue.EndToStart) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Swipe to Delete",
                        tint = MaterialTheme.colorScheme.onErrorContainer
                    )
                }
            }
        },
        content = {
            TaskCard(
                displayInfo = displayInfo,
                isExpanded = isExpanded,
                onExpand = onExpand,
                onEdit = onEdit,
                onToggleCompleted = { onToggleCompleted(task) } // <-- THAY ĐỔI
            )
        }
    )
}


// --- COMPONENT TASKCARD ---

/**
 * Composable hiển thị thông tin chi tiết của một công việc dưới dạng thẻ (Card).
 * Hỗ trợ các cử chỉ nhấn, nhấn đúp và nhấn giữ.
 *
 * @param displayInfo Dữ liệu cần thiết để hiển thị task.
 * @param isExpanded Trạng thái cho biết card có đang được mở rộng hay không.
 * @param onExpand Callback được gọi khi người dùng nhấn vào card.
 * @param onEdit Callback được gọi khi người dùng nhấn giữ hoặc nhấn đúp.
 * @param modifier Modifier cho phép tùy chỉnh từ bên ngoài.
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
            .animateContentSize() // Animation khi kích thước thay đổi (lúc mở rộng/thu gọn).
            .pointerInput(task.id) {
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
            // Tăng độ nổi của card khi được mở rộng để tạo sự tập trung.
            defaultElevation = if (isExpanded) 8.dp else 2.dp
        ),
        // Thêm viền nếu có màu viền được chỉ định.
        border = if (displayInfo.borderColor != Color.Transparent && !isCompleted) BorderStroke(2.dp, displayInfo.borderColor) else null
    ) {
        Column(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth()
                .alpha(if (isCompleted) 0.6f else 1.0f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            // Hàng chính chứa Checkbox và nội dung
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                // <-- THAY ĐỔI: Thêm Checkbox
                Checkbox(
                    checked = isCompleted,
                    onCheckedChange = { onToggleCompleted() }
                )
                Spacer(modifier = Modifier.width(8.dp))

                // Cột chứa nội dung task (tiêu đề, icon, deadline)
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (task.isHighImpact) {
                            Text(
                                text = "🔥",
                                fontSize = 20.sp,
                                modifier = Modifier.padding(end = 8.dp)
                            )
                        } else {
                            Text(
                                text = "⭐",
                                fontSize = 20.sp,
                                modifier = Modifier.padding(end = 8.dp)
                            )
                        }
                        Text(
                            text = task.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            // <-- THAY ĐỔI: Áp dụng gạch ngang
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

            // Phần nội dung mở rộng (giữ nguyên)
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


// --- COMPONENT SWIPE BACKGROUND ---

/**
 * Composable hiển thị nền (icon và màu sắc) khi người dùng vuốt `TaskCard`.
 *
 * @param dismissDirection Hướng vuốt hiện tại của người dùng.
 */
@Composable
fun SwipeBackground(dismissDirection: SwipeToDismissBoxValue) {
    // Animation chuyển đổi màu nền một cách mượt mà.
    val color by animateColorAsState(
        targetValue = when (dismissDirection) {
            SwipeToDismissBoxValue.StartToEnd -> MaterialTheme.colorScheme.primaryContainer // Hoàn thành
            SwipeToDismissBoxValue.EndToStart -> MaterialTheme.colorScheme.errorContainer   // Xóa
            SwipeToDismissBoxValue.Settled -> Color.Transparent                             // Trạng thái tĩnh
        },
        label = "swipe background color"
    )

    // Animation chuyển đổi màu icon.
    val iconColor by animateColorAsState(
        targetValue = when (dismissDirection) {
            SwipeToDismissBoxValue.StartToEnd -> MaterialTheme.colorScheme.onPrimaryContainer
            SwipeToDismissBoxValue.EndToStart -> MaterialTheme.colorScheme.onErrorContainer
            SwipeToDismissBoxValue.Settled -> Color.Transparent
        },
        label = "swipe icon color"
    )

    // Chọn icon dựa trên hướng vuốt.
    val icon = when (dismissDirection) {
        SwipeToDismissBoxValue.StartToEnd -> Icons.Default.Check
        SwipeToDismissBoxValue.EndToStart -> Icons.Default.Delete
        SwipeToDismissBoxValue.Settled -> null
    }

    // Căn chỉnh vị trí icon dựa trên hướng vuốt.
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