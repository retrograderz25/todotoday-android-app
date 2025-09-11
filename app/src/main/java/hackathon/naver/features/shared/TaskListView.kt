// Vị trí: features/shared/TaskListView.kt

package hackathon.naver.features.shared

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import hackathon.naver.data.local.entity.Task
import hackathon.naver.features.all_tasks.AllTasksViewModel
import hackathon.naver.ui.components.SwipeableTask

@Composable
fun TaskListView(
    // SỬA Ở ĐÂY: Nhận vào List<TaskDisplayInfo>
    taskDisplayInfos: List<TaskDisplayInfo>,
    viewModel: AllTasksViewModel,
    onTaskClick: (Task) -> Unit
) {
    val expandedTaskId by viewModel.expandedTaskId.collectAsStateWithLifecycle()
    LazyColumn(
        modifier = Modifier.padding(horizontal = 8.dp) // Xóa padding ở đây để mỗi màn hình tự quyết định
    ) {
        items(
            items = taskDisplayInfos, // Sử dụng danh sách mới
            key = { displayInfo -> displayInfo.task.id } // Key vẫn là task.id
        ) { displayInfo ->
            SwipeableTask(
                displayInfo = displayInfo,
                onSwipeToComplete = { viewModel.markTaskAsDone(it) },
                onSwipeToDelete = { viewModel.deleteTaskWithUndo(it) },
                // 2. Cung cấp trạng thái mở rộng cho mỗi card
                isExpanded = displayInfo.task.id == expandedTaskId,

                // 3. Khi người dùng nhấn 1 lần (onExpand), gọi hàm trong ViewModel
                onExpand = { viewModel.onTaskCardExpanded(displayInfo.task.id) },

                // 4. Khi người dùng nhấn giữ/đúp (onEdit), gọi lambda onTaskClick để điều hướng
                onEdit = { onTaskClick(displayInfo.task) }
            )
        }
    }
}