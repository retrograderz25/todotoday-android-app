// Vị trí: features/calendar/CalendarScreen.kt

package hackathon.naver.features.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.Divider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.collectAsState
import io.github.boguszpawlowski.composecalendar.day.DefaultDay
import io.github.boguszpawlowski.composecalendar.SelectableCalendar
import io.github.boguszpawlowski.composecalendar.rememberSelectableCalendarState
import io.github.boguszpawlowski.composecalendar.selection.SelectionMode
import hackathon.naver.data.local.entity.Task
import hackathon.naver.features.all_tasks.AllTasksViewModel
import io.github.boguszpawlowski.composecalendar.day.DayState
import io.github.boguszpawlowski.composecalendar.selection.SelectionState
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.font.FontWeight
import hackathon.naver.features.shared.toDisplayInfo
import hackathon.naver.ui.components.SwipeableTask
import hackathon.naver.util.DateFormatter
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.Calendar

@Composable
fun CalendarScreen(
    viewModel: AllTasksViewModel,
    onTaskClick: (Task) -> Unit
) {
    val allTasks by viewModel.allTasks.collectAsState<List<Task>>()
    val calendarState = rememberSelectableCalendarState(
        initialSelection = listOf(LocalDate.now()),
        initialSelectionMode = SelectionMode.Single,
    )

    // Sử dụng expandedTaskId từ ViewModel để trạng thái được giữ lại khi chuyển tab
    val expandedTaskId by viewModel.expandedTaskId.collectAsState()

    val daysWithEvents by remember(allTasks) {
        derivedStateOf {
            allTasks.map { task ->
                Instant.ofEpochMilli(task.deadline)
                    .atZone(ZoneId.systemDefault())
                    .toLocalDate()
            }.toSet()
        }
    }

    val tasksForSelectedDate by remember(allTasks, calendarState.selectionState.selection) {
        derivedStateOf {
            val selectedDate = calendarState.selectionState.selection.firstOrNull()
            if (selectedDate != null) {
                allTasks.filter { task -> // <<< BIẾN 'task' ĐƯỢC ĐỊNH NGHĨA Ở ĐÂY
                    val taskDeadlineDate = Instant.ofEpochMilli(task.deadline)
                        .atZone(ZoneId.systemDefault())
                        .toLocalDate()
                    // <<< SỬA LỖI Ở ĐÂY: Dùng 'task' thay cho 'it'
                    taskDeadlineDate == selectedDate && task.status != "DONE"
                }.sortedWith(
                    // <<< SỬA LỖI Ở ĐÂY: Dùng 'task' thay cho 'it'
                    compareByDescending<Task> { task -> task.isHighImpact }
                        .thenBy { task -> task.deadline }
                )
            } else {
                emptyList()
            }
        }
    }

    val overdueTasks by remember(allTasks) {
        derivedStateOf {
            val startOfToday = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis
            allTasks.filter { it.deadline < startOfToday && it.status != "DONE" }
                .sortedBy { it.deadline }
        }
    }

    val warningColor = MaterialTheme.colorScheme.tertiary
    val errorColor = MaterialTheme.colorScheme.error
    val starIcon = Icons.Filled.Star
    val fireIcon = Icons.Filled.LocalFireDepartment

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        SelectableCalendar(
            calendarState = calendarState,
            dayContent = { dayState ->
                DayContentWithIndicator(
                    state = dayState,
                    hasEvent = dayState.date in daysWithEvents
                )
            }
        )

        LazyColumn(
            contentPadding = PaddingValues(bottom = 16.dp)
        ) {
            val selectedDate = calendarState.selectionState.selection.firstOrNull()
            if (selectedDate != null) {
                item {
                    Text(
                        text = "Công việc ngày: ${DateFormatter.formatDate(selectedDate)}",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }
            }

            if (tasksForSelectedDate.isNotEmpty()) {
                items(tasksForSelectedDate, key = { "selected_${it.id}" }) { task ->
                    val displayInfo = task.toDisplayInfo(warningColor, errorColor, starIcon, fireIcon)
                    SwipeableTask(
                        displayInfo = displayInfo,
                        isExpanded = task.id == expandedTaskId,
                        // <<< THAY ĐỔI QUAN TRỌNG Ở ĐÂY
                        onSwipeToComplete = { viewModel.markTaskAsDone(it) },
                        onSwipeToDelete = { viewModel.deleteTask(it) },
                        onExpand = { viewModel.onTaskCardExpanded(task.id) },
                        onEdit = { onTaskClick(task) }
                    )
                }
            }

            if (overdueTasks.isNotEmpty()) {
                item {
                    Divider(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
                    Text(
                        text = "Đã quá hạn (${overdueTasks.size})",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }
                items(overdueTasks, key = { "overdue_${it.id}" }) { task ->
                    val displayInfo = task.toDisplayInfo(warningColor, errorColor, starIcon, fireIcon)
                    SwipeableTask(
                        displayInfo = displayInfo,
                        isExpanded = task.id == expandedTaskId,
                        // <<< VÀ CẢ Ở ĐÂY
                        onSwipeToComplete = { viewModel.markTaskAsDone(it) },
                        onSwipeToDelete = { viewModel.deleteTask(it) },
                        onExpand = { viewModel.onTaskCardExpanded(task.id) },
                        onEdit = { onTaskClick(task) }
                    )
                }
            }

            if (tasksForSelectedDate.isEmpty() && overdueTasks.isEmpty() && selectedDate != null) {
                item {
                    Box(modifier = Modifier.fillParentMaxHeight(0.5f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Text(
                            text = "Ngày này không có công việc nào đang chờ.",
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            }
        }
    }
}


@Composable
private fun DayContentWithIndicator(
    state: DayState<out SelectionState>,
    hasEvent: Boolean,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier.padding(2.dp),
        contentAlignment = Alignment.TopCenter
    ) {
        DefaultDay(
            state = state,
            modifier = Modifier.fillMaxWidth()
        )
        if (hasEvent) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 4.dp)
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary)
            )
        }
    }
}