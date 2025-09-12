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
import hackathon.naver.features.all_tasks.TimelineItem
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.*
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.modifier.modifierLocalConsumer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign

@Composable
fun TaskListView(
    // SỬA Ở ĐÂY: Nhận vào List<TaskDisplayInfo>
    taskDisplayInfos: List<TaskDisplayInfo>,
    viewModel: AllTasksViewModel,
    onTaskClick: (Task) -> Unit
) {
    val expandedTaskId by viewModel.expandedTaskId.collectAsStateWithLifecycle()
    LazyColumn(
        modifier = Modifier
            .padding(horizontal = 8.dp, vertical = 4.dp) // Xóa padding ở đây để mỗi màn hình tự quyết định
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

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TimelineTaskListView(
    timelineItems: List<TimelineItem>,
    viewModel: AllTasksViewModel,
    onTaskClick: (Task) -> Unit
) {
    val expandedTaskId by viewModel.expandedTaskId.collectAsState()

    // <<< THÊM CÁC BIẾN MÀU VÀ ICON VÀO ĐÂY
    val warningColor = MaterialTheme.colorScheme.tertiary
    val errorColor = MaterialTheme.colorScheme.error
    val starIcon = Icons.Filled.Star
    val fireIcon = Icons.Filled.LocalFireDepartment

    if (timelineItems.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
                "Tuyệt vời! Mọi việc quan trọng đã được lên kế hoạch.",
                modifier = Modifier.padding(16.dp),
                textAlign = TextAlign.Center
            )
        }
        return
    }

    LazyColumn(contentPadding = PaddingValues(bottom = 16.dp)) {
        timelineItems.forEach { item ->
            when (item) {
                is TimelineItem.Header -> {
                    stickyHeader {
                        val headerBackgroundColor = if (item.title == "Chưa hoàn thành") {
                            MaterialTheme.colorScheme.errorContainer // Màu nền cảnh báo
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant // Màu nền mặc định
                        }
                        val headerTextColor = if (item.title == "Chưa hoàn thành") {
                            MaterialTheme.colorScheme.onErrorContainer // Màu chữ tương phản
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant // Màu chữ mặc định
                        }

                        Column(modifier = Modifier.background(headerBackgroundColor)) { // <<< SỬ DỤNG MÀU NỀN ĐỘNG
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = headerTextColor, // <<< SỬ DỤNG MÀU CHỮ ĐỘNG
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp)
                            )
                        }
                    }
                }

                is TimelineItem.TaskItem -> {
                    item(key = "task_${item.task.id}") {
                        val displayInfo = item.task.toDisplayInfo(warningColor, errorColor, starIcon, fireIcon)
                        Spacer(Modifier.height(4.dp))
                        SwipeableTask(
                            displayInfo = displayInfo,
                            isExpanded = item.task.id == expandedTaskId,
                            onSwipeToComplete = { viewModel.markTaskAsDone(it) },
                            onSwipeToDelete = { viewModel.deleteTask(it) },
                            onExpand = { viewModel.onTaskCardExpanded(item.task.id) },
                            onEdit = { onTaskClick(item.task) }
                        )
                    }
                }
            }
        }
    }
}