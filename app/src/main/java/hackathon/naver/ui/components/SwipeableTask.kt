package hackathon.naver.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import hackathon.naver.data.local.entity.Task
import hackathon.naver.features.shared.TaskDisplayInfo
import hackathon.naver.ui.theme.ErrorRed
import hackathon.naver.ui.theme.SuccessGreen
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SwipeableTask(
    displayInfo: TaskDisplayInfo,
    onSwipeToComplete: (Task) -> Unit,
    onSwipeToDelete: (Task) -> Unit,
    onClick: (Task) -> Unit
) {
    val task = displayInfo.task
    var show by remember { mutableStateOf(true) }
    val coroutineScope = rememberCoroutineScope()

    val dismissState = rememberSwipeToDismissBoxState( // <-- SỬ DỤNG HÀM MỚI
        confirmValueChange = { dismissValue ->
            when (dismissValue) {
                SwipeToDismissBoxValue.EndToStart -> { // Vuốt sang trái (Xóa)
                    onSwipeToDelete(task)
                    show = false
                    true
                }

                SwipeToDismissBoxValue.StartToEnd -> { // Vuốt sang phải (Hoàn thành)
                    onSwipeToComplete(task)
                    show = false
                    true
                }

                SwipeToDismissBoxValue.Settled -> false
            }
        },
        // Đặt ngưỡng vuốt là 1/3 chiều rộng
        positionalThreshold = { it * .33f }
    )

    AnimatedVisibility(
        visible = show,
        exit = shrinkVertically(
            animationSpec = tween(durationMillis = 500),
            shrinkTowards = Alignment.Top
        ) + fadeOut()
    ) {
        SwipeToDismissBox( // <-- SỬ DỤNG COMPOSABLE MỚI
            state = dismissState,
            backgroundContent = {
                // BackgroundContent giờ nhận hướng vuốt làm tham số
                SwipeBackground(dismissDirection = dismissState.targetValue)
            },
            content = { TaskCard(displayInfo = displayInfo, onClick = { onClick(task) }) }
        )
    }
}

@Composable
fun SwipeBackground(dismissDirection: SwipeToDismissBoxValue) {
    val (color, icon, alignment) = when (dismissDirection) {
        SwipeToDismissBoxValue.StartToEnd -> Triple(
            SuccessGreen,
            Icons.Default.Check,
            Alignment.CenterStart
        )

        SwipeToDismissBoxValue.EndToStart -> Triple(
            ErrorRed,
            Icons.Default.Delete,
            Alignment.CenterEnd
        )

        SwipeToDismissBoxValue.Settled -> Triple(Color.Transparent, null, Alignment.Center)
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
                icon,
                contentDescription = "Swipe Action",
                tint = Color.White
            )
        }
    }
}