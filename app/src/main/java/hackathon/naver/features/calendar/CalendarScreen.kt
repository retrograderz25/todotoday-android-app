package hackathon.naver.features.calendar

import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Star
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
import hackathon.naver.ui.components.TaskCard
import io.github.boguszpawlowski.composecalendar.day.DayState
import io.github.boguszpawlowski.composecalendar.selection.SelectionState
import androidx.compose.ui.Alignment
import hackathon.naver.ui.theme.ErrorRed
import hackathon.naver.features.shared.toDisplayInfo
import hackathon.naver.util.DateFormatter
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

@RequiresApi(Build.VERSION_CODES.O)
@Composable
fun CalendarScreen(
    viewModel: AllTasksViewModel,
    onTaskClick: (Task) -> Unit
) {
    val allTasks by viewModel.allTasks.collectAsState()
    val calendarState = rememberSelectableCalendarState(
        initialSelectionMode = SelectionMode.Single,
    )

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
        modifier = Modifier.fillMaxSize()
    ) {
        // Lịch
        SelectableCalendar(
            calendarState = calendarState,
            // Đánh dấu ngày có deadline
            dayContent = { dayState ->
                DayContentWithIndicator(
                    state = dayState,
                    hasEvent = dayState.date in daysWithEvents
                )
            }
            // Bạn có thể tùy chỉnh DayContent ở đây để thêm chấm đỏ
            // Tạm thời để mặc định để đảm bảo chạy được
//                io.github.boguszpawlowski.composecalendar.day.DefaultDay(state = dayState)
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Danh sách task cho ngày được chọn
        if (tasksForSelectedDate.isNotEmpty()) {
            Text(
                "Tasks for ${calendarState.selectionState.selection.first()}",
                modifier = Modifier.padding(horizontal = 8.dp)
            )
            LazyColumn(
                modifier = Modifier.padding(top = 8.dp)
            ) {
                items(tasksForSelectedDate) { task ->
                    val displayInfo = task.toDisplayInfo(
                        warningColor = warningColor,
                        errorColor = errorColor,
                        starIcon = starIcon,
                        fireIcon = fireIcon
                    )
                    TaskCard(
                        displayInfo = displayInfo,
                        onClick = { onTaskClick(task) }
                    )
                }
            }
        }
    }
}

/**
 * Một Composable tùy chỉnh để hiển thị một ngày trên lịch,
 * kèm theo một chấm chỉ báo nếu ngày đó có sự kiện.
 */
@Composable
private fun DayContentWithIndicator(
    state: DayState<out SelectionState>,
    hasEvent: Boolean,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier,
        contentAlignment = Alignment.TopEnd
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
                    .padding(top = 6.dp, end = 6.dp)
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(ErrorRed) // Dùng màu Accent
            )
        }
    }
}

