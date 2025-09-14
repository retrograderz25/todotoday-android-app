package hackathon.naver.features.shared

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.ArrowRight
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import hackathon.naver.R
import hackathon.naver.data.local.entity.Task
import hackathon.naver.features.all_tasks.AllTasksViewModel
import hackathon.naver.features.all_tasks.TimelineItem
import hackathon.naver.ui.components.SwipeableTask

// =================================================================================
// CÁC COMPOSABLE DANH SÁCH DÙNG CHUNG
// =================================================================================

/**
 * Hiển thị một danh sách phẳng các công việc.
 * Composable này yêu cầu danh sách đầu vào đã được xử lý thành `List<TaskDisplayInfo>`.
 *
 * @param taskDisplayInfos Danh sách các công việc đã được xử lý để hiển thị.
 * @param viewModel ViewModel chung để xử lý các hành động (hoàn thành, xóa, mở rộng).
 * @param onTaskClick Callback được gọi khi người dùng muốn chỉnh sửa một công việc.
 */
@Composable
fun TaskListView(
    taskDisplayInfos: List<TaskDisplayInfo>,
    viewModel: AllTasksViewModel,
    onTaskClick: (Task) -> Unit
) {
    val expandedTaskId by viewModel.expandedTaskId.collectAsStateWithLifecycle()

    LazyColumn(
        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
        contentPadding = PaddingValues(bottom = 16.dp)
    ) {
        items(
            items = taskDisplayInfos,
            key = { it.task.id } // Cung cấp key duy nhất để tối ưu hóa hiệu suất
        ) { displayInfo ->
            SwipeableTask(
                modifier = Modifier.animateItem(),
                displayInfo = displayInfo,
                isExpanded = displayInfo.task.id == expandedTaskId,
                onToggleCompleted = viewModel::toggleTaskCompleted,
                onSwipeToDelete = viewModel::deleteTaskWithUndo,
                onExpand = { viewModel.onTaskCardExpanded(displayInfo.task.id) },
                onEdit = { onTaskClick(displayInfo.task) }
            )
        }
    }
}

/**
 * Hiển thị danh sách công việc dưới dạng dòng thời gian, được nhóm theo các tiêu đề.
 * Composable này tự thực hiện việc chuyển đổi từ `Task` sang `TaskDisplayInfo`.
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
    val expandedTaskId by viewModel.expandedTaskId.collectAsStateWithLifecycle()
    val warningColor = MaterialTheme.colorScheme.tertiary
    val errorColor = MaterialTheme.colorScheme.error

    if (timelineItems.isEmpty()) {
        EmptyStateMessage(message = stringResource(id = R.string.empty_timeline_message))
        return
    }

    LazyColumn(contentPadding = PaddingValues(bottom = 16.dp)) {
        timelineItems.forEach { item ->
            when (item) {
                is TimelineItem.Header -> {
                    stickyHeader(key = item.title) {
                        TimelineHeader(title = item.title)
                    }
                }
                is TimelineItem.TaskItem -> {
                    item(key = "task_${item.task.id}") {
                        val displayInfo = item.task.toDisplayInfo(
                            warningColor = warningColor,
                            errorColor = errorColor,
                            starIcon = Icons.Filled.Star,
                            fireIcon = Icons.Filled.LocalFireDepartment
                        )
                        SwipeableTask(
                            modifier = Modifier.animateItem(),
                            displayInfo = displayInfo,
                            isExpanded = item.task.id == expandedTaskId,
                            onToggleCompleted = viewModel::toggleTaskCompleted,
                            onSwipeToDelete = viewModel::deleteTaskWithUndo,
                            onExpand = { viewModel.onTaskCardExpanded(item.task.id) },
                            onEdit = { onTaskClick(item.task) }
                        )
                    }
                }
                is TimelineItem.ExpandableCompletedHeader -> {
                    item(key = "completed_header_${item.groupKey}") {
                        ExpandableCompletedHeader(
                            item = item,
                            onToggle = { viewModel.toggleCompletedGroup(item.groupKey) }
                        )
                    }
                }
            }
        }
    }
}

// =================================================================================
// CÁC COMPOSABLE CON (UI Components)
// =================================================================================

@Composable
private fun EmptyStateMessage(message: String) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(
            text = message,
            modifier = Modifier.padding(16.dp),
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.bodyLarge
        )
    }
}

@Composable
private fun TimelineHeader(title: String) {
    val isOverdue = title == "Chưa hoàn thành" // Giả sử chuỗi này không đổi
    val backgroundColor = if (isOverdue) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.surfaceVariant
    val textColor = if (isOverdue) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSurfaceVariant

    Column(modifier = Modifier.background(backgroundColor)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = textColor,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)
        )
    }
}

@Composable
private fun ExpandableCompletedHeader(
    item: TimelineItem.ExpandableCompletedHeader,
    onToggle: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggle)
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .animateContentSize(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val icon = if (item.isExpanded) Icons.Default.ArrowDropDown else Icons.Default.ArrowRight
        val contentDescRes = if (item.isExpanded) R.string.cd_collapse_group else R.string.cd_expand_group
        Icon(
            imageVector = icon,
            contentDescription = stringResource(id = contentDescRes),
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = pluralStringResource(id = R.plurals.completed_tasks_header, count = item.count, item.count),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}