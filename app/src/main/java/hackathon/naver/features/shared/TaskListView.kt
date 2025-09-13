package hackathon.naver.features.shared

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import hackathon.naver.data.local.entity.Task
import hackathon.naver.features.all_tasks.AllTasksViewModel
import hackathon.naver.features.all_tasks.TimelineItem
import hackathon.naver.ui.components.SwipeableTask
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.ArrowRight
import androidx.compose.material3.Icon
import androidx.lifecycle.compose.collectAsStateWithLifecycle

//region 1. DANH SÁCH CÔNG VIỆC DẠNG PHẲNG (FLAT LIST VIEW)

/**
 * Một Composable có thể tái sử dụng để hiển thị một danh sách phẳng các công việc.
 * Composable này yêu cầu danh sách đầu vào phải là `List<TaskDisplayInfo>`,
 * nghĩa là logic chuẩn bị dữ liệu hiển thị phải được thực hiện trước khi gọi Composable này.
 *
 * @param taskDisplayInfos Danh sách các công việc đã được xử lý để hiển thị.
 * @param viewModel ViewModel chung để xử lý các hành động (hoàn thành, xóa, mở rộng).
 * @param onTaskClick Callback được gọi khi người dùng muốn chỉnh sửa một công việc (nhấn giữ/đúp).
 */
@Composable
fun TaskListView(
    taskDisplayInfos: List<TaskDisplayInfo>,
    viewModel: AllTasksViewModel,
    onTaskClick: (Task) -> Unit
) {
    // Lắng nghe trạng thái ID của task đang được mở rộng từ ViewModel.
    val expandedTaskId by viewModel.expandedTaskId.collectAsStateWithLifecycle()

    LazyColumn(
        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        items(
            items = taskDisplayInfos,
            // Cung cấp một key duy nhất cho mỗi item để tối ưu hóa hiệu suất của LazyColumn.
            key = { displayInfo -> displayInfo.task.id }
        ) { displayInfo ->
            SwipeableTask(
                modifier = Modifier.animateItem(),
                displayInfo = displayInfo,
                onToggleCompleted = { viewModel.toggleTaskCompleted(it) },
                onSwipeToDelete = { viewModel.deleteTaskWithUndo(it) },
                // Trạng thái mở rộng được quyết định bằng cách so sánh ID của task hiện tại
                // với ID đang được lưu trong ViewModel.
                isExpanded = displayInfo.task.id == expandedTaskId,
                // Khi nhấn 1 lần (onExpand), gọi hàm trong ViewModel để cập nhật trạng thái mở rộng.
                onExpand = { viewModel.onTaskCardExpanded(displayInfo.task.id) },
                // Khi nhấn giữ/đúp (onEdit), gọi lambda onTaskClick để điều hướng sang màn hình chỉnh sửa.
                onEdit = { onTaskClick(displayInfo.task) }
            )
        }
    }
}

//endregion


//region 2. DANH SÁCH CÔNG VIỆC DẠNG DÒNG THỜI GIAN (TIMELINE LIST VIEW)

/**
 * Một Composable chuyên dụng để hiển thị danh sách công việc dưới dạng dòng thời gian,
 * được nhóm theo các tiêu đề (ví dụ: "Hôm nay", "Tuần này").
 * Composable này tự thực hiện việc chuyển đổi từ `Task` sang `TaskDisplayInfo` bên trong.
 *
 * @param timelineItems Danh sách các item (Header hoặc TaskItem) cho dòng thời gian.
 * @param viewModel ViewModel chung để xử lý các hành động.
 * @param onTaskClick Callback được gọi khi người dùng muốn chỉnh sửa một công việc.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TimelineTaskListView(
    timelineItems: List<TimelineItem>,
    viewModel: AllTasksViewModel,
    onTaskClick: (Task) -> Unit
) {
    val expandedTaskId by viewModel.expandedTaskId.collectAsState()

    // Định nghĩa các tài nguyên (màu sắc, icon) cần thiết để chuyển đổi Task -> TaskDisplayInfo.
    val warningColor = MaterialTheme.colorScheme.tertiary
    val errorColor = MaterialTheme.colorScheme.error
    val starIcon = Icons.Filled.Star
    val fireIcon = Icons.Filled.LocalFireDepartment

    // Hiển thị một thông báo nếu danh sách rỗng.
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
        // Duyệt qua danh sách timelineItems để hiển thị Header hoặc TaskItem.
        timelineItems.forEach { item ->
            when (item) {
                // Trường hợp item là một tiêu đề (Header).
                is TimelineItem.Header -> {
                    // stickyHeader giữ cho tiêu đề ghim ở đầu màn hình khi cuộn qua.
                    stickyHeader {
                        // Logic để xác định màu nền và màu chữ động cho tiêu đề.
                        val headerBackgroundColor = if (item.title == "Chưa hoàn thành") {
                            MaterialTheme.colorScheme.errorContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        }
                        val headerTextColor = if (item.title == "Chưa hoàn thành") {
                            MaterialTheme.colorScheme.onErrorContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }

                        Column(modifier = Modifier.background(headerBackgroundColor)) {
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = headerTextColor,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp)
                            )
                        }
                    }
                }

                // Trường hợp item là một công việc (TaskItem).
                is TimelineItem.TaskItem -> {
                    item(key = "task_${item.task.id}") {
                        // Bọc trong Box để có thể áp dụng animateItemPlacement
                        Box(modifier = Modifier.animateItem()) {
                            val displayInfo = item.task.toDisplayInfo(warningColor, errorColor, starIcon, fireIcon)
                            SwipeableTask(
                                modifier = Modifier.animateItem(),
                                displayInfo = displayInfo,
                                isExpanded = item.task.id == expandedTaskId,
                                onToggleCompleted = { viewModel.toggleTaskCompleted(it) },
                                onSwipeToDelete = { viewModel.deleteTaskWithUndo(it) },
                                onExpand = { viewModel.onTaskCardExpanded(item.task.id) },
                                onEdit = { onTaskClick(item.task) }
                            )
                        }
                    }
                }

                /**
                 * CHỨC NĂNG MỚI: Hiển thị tiêu đề cho nhóm đã hoàn thành.
                 */
                is TimelineItem.ExpandableCompletedHeader -> {
                    item(key = "completed_header_${item.groupKey}") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { viewModel.toggleCompletedGroup(item.groupKey) }
                                .padding(horizontal = 16.dp, vertical = 8.dp)
                                .animateItem(), // Animation cho header
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val icon = if (item.isExpanded) Icons.Default.ArrowDropDown else Icons.Default.ArrowRight
                            Icon(
                                imageVector = icon,
                                contentDescription = if (item.isExpanded) "Thu gọn" else "Mở rộng",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Đã hoàn thành (${item.count})",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

//endregion