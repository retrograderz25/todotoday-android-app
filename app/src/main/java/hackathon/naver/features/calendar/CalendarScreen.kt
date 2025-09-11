// Vị trí: features/calendar/CalendarScreen.kt

package hackathon.naver.features.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import io.github.boguszpawlowski.composecalendar.day.DefaultDay
import io.github.boguszpawlowski.composecalendar.SelectableCalendar
import io.github.boguszpawlowski.composecalendar.rememberSelectableCalendarState
import io.github.boguszpawlowski.composecalendar.selection.SelectionMode
import hackathon.naver.data.local.entity.Task
import hackathon.naver.features.all_tasks.AllTasksViewModel
import io.github.boguszpawlowski.composecalendar.day.DayState
import io.github.boguszpawlowski.composecalendar.selection.SelectionState
import androidx.compose.ui.Alignment
import hackathon.naver.features.shared.toDisplayInfo
import hackathon.naver.ui.components.SwipeableTask
import hackathon.naver.util.DateFormatter
import java.time.Instant
import java.time.ZoneId

@Composable
fun CalendarScreen(
    viewModel: AllTasksViewModel,
    onTaskClick: (Task) -> Unit // Sẽ được dùng cho hành động Edit
) {
    val allTasks by viewModel.allTasks.collectAsState()
    val calendarState = rememberSelectableCalendarState(
        initialSelectionMode = SelectionMode.Single,
    )

    // <<< THÊM MỚI: State để quản lý card nào đang được mở rộng (expanded)
    var expandedTaskId by remember { mutableStateOf<Int?>(null) }

    // Tạo một Set chứa các ngày có deadline để tra cứu nhanh hơn
    val daysWithEvents by remember(allTasks) {
        derivedStateOf {
            allTasks.map { task ->
                Instant.ofEpochMilli(task.deadline)
                    .atZone(ZoneId.systemDefault())
                    .toLocalDate()
            }.toSet()
        }
    }

    // Lọc ra danh sách các task có deadline vào ngày được chọn trên lịch
    val tasksForSelectedDate by remember(allTasks, calendarState.selectionState.selection) {
        derivedStateOf {
            val selectedDate = calendarState.selectionState.selection.firstOrNull()
            if (selectedDate != null) {
                allTasks.filter { task ->
                    val taskDeadlineDate = Instant.ofEpochMilli(task.deadline)
                        .atZone(ZoneId.systemDefault())
                        .toLocalDate()
                    taskDeadlineDate == selectedDate
                }
            } else {
                emptyList()
            }
        }
    }

    val warningColor = MaterialTheme.colorScheme.tertiary
    val errorColor = MaterialTheme.colorScheme.error
    val starIcon = Icons.Filled.Star
    val fireIcon = Icons.Filled.LocalFireDepartment

    Column(
        modifier = Modifier
            .fillMaxSize()
            // <<< THAY ĐỔI: Áp dụng màu nền từ theme
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Lịch
        SelectableCalendar(
            calendarState = calendarState,
            dayContent = { dayState ->
                DayContentWithIndicator(
                    state = dayState,
                    hasEvent = dayState.date in daysWithEvents
                )
            }
        )

        Spacer(modifier = Modifier.height(8.dp))

        // Tiêu đề cho danh sách công việc
        val selectedDate = calendarState.selectionState.selection.firstOrNull()
        if (selectedDate != null) {
            Text(
                text = "Công việc ngày: ${DateFormatter.formatDate(selectedDate)}",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )
        }

        // Danh sách task cho ngày được chọn
        if (tasksForSelectedDate.isNotEmpty()) {
            // <<< THAY ĐỔI: Tích hợp SwipeableTask vào LazyColumn
            LazyColumn(
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                items(tasksForSelectedDate, key = { it.id }) { task ->
                    val displayInfo = task.toDisplayInfo(
                        warningColor = warningColor,
                        errorColor = errorColor,
                        starIcon = starIcon,
                        fireIcon = fireIcon
                    )

                    SwipeableTask(
                        displayInfo = displayInfo,
                        isExpanded = task.id == expandedTaskId,
                        onSwipeToComplete = { taskToComplete ->
                            // Tạo một bản sao của task và thay đổi trạng thái
                            val updatedTask = taskToComplete.copy(status = "DONE")
                            viewModel.updateTask(updatedTask)
                        },
                        onSwipeToDelete = { viewModel.deleteTask(it) },
                        onExpand = {
                            // Nếu nhấn vào task đang mở thì đóng lại, nếu không thì mở task mới
                            expandedTaskId = if (task.id == expandedTaskId) null else task.id
                        },
                        onEdit = { onTaskClick(task) } // Nhấn giữ/đúp sẽ mở màn hình Edit
                    )
                }
            }
        }
    }
}

/**
Một Composable tùy chỉnh để hiển thị một ngày trên lịch,
kèm theo một chấm chỉ báo nếu ngày đó có sự kiện.
 */
@Composable
private fun DayContentWithIndicator(
    state: DayState<out SelectionState>,
    hasEvent: Boolean,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier.padding(2.dp),
        contentAlignment = Alignment.TopCenter // Căn giữa cho đẹp hơn
    ) {
        // Hiển thị số ngày mặc định
        DefaultDay(
            state = state,
            modifier = Modifier.fillMaxWidth()
        )

        // Nếu có sự kiện, vẽ một chấm nhỏ bên dưới
        if (hasEvent) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter) // Đặt chấm ở dưới cho rõ ràng
                    .padding(bottom = 4.dp)
                    .size(6.dp)
                    .clip(CircleShape)
                    // <<< THAY ĐỔI: Dùng màu primary từ theme
                    .background(MaterialTheme.colorScheme.primary)
            )
        }
    }
}