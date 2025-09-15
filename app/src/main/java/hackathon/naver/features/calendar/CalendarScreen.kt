package hackathon.naver.features.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.Divider
import androidx.compose.material3.DividerDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import hackathon.naver.R
import hackathon.naver.data.local.entity.Task
import hackathon.naver.features.all_tasks.AllTasksViewModel
import hackathon.naver.features.shared.toDisplayInfo
import hackathon.naver.ui.components.SwipeableTask
import hackathon.naver.ui.theme.IndicatorTeal
import hackathon.naver.ui.theme.Neutral2_Charcoal
import hackathon.naver.util.DateFormatter
import io.github.boguszpawlowski.composecalendar.SelectableCalendar
import io.github.boguszpawlowski.composecalendar.day.DayState
import io.github.boguszpawlowski.composecalendar.day.DefaultDay
import io.github.boguszpawlowski.composecalendar.rememberSelectableCalendarState
import io.github.boguszpawlowski.composecalendar.selection.SelectionMode
import io.github.boguszpawlowski.composecalendar.selection.SelectionState
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.Calendar

// =================================================================================
// COMPOSABLE MÀN HÌNH CHÍNH
// =================================================================================

@Composable
fun CalendarScreen(
    viewModel: AllTasksViewModel,
    onTaskClick: (Task) -> Unit,
    isDarkTheme: Boolean
) {
    // --- State & Derived State ---
    val allTasks by viewModel.allTasks.collectAsStateWithLifecycle()
    val calendarState = rememberSelectableCalendarState(initialSelectionMode = SelectionMode.Single)
    val selectedDate = calendarState.selectionState.selection.firstOrNull() ?: LocalDate.now()

    val daysWithEvents by remember(allTasks) {
        derivedStateOf { allTasks.map { it.deadline.toLocalDate() }.toSet() }
    }
    val tasksForSelectedDate by remember(allTasks, selectedDate) {
        derivedStateOf { getTasksForDate(allTasks, selectedDate) }
    }
    val overdueTasks by remember(allTasks) {
        derivedStateOf { getOverdueTasks(allTasks) }
    }

    // --- Bố cục UI ---
    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        val calendarModifier = if (isDarkTheme) {
            Modifier
                .padding(12.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Neutral2_Charcoal)
        } else {
            Modifier
                .padding(all = 12.dp) // Giữ padding cho LightMode để nhất quán
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
        }

        Box(modifier = calendarModifier) {
            SelectableCalendar(
                calendarState = calendarState,
                dayContent = { dayState ->
                    DayContentWithIndicator(
                        state = dayState,
                        hasEvent = dayState.date in daysWithEvents
                    )
                }
            )
        }

        // Danh sách công việc
        TaskListSection(
            selectedDate = selectedDate,
            tasksForSelectedDate = tasksForSelectedDate,
            overdueTasks = overdueTasks,
            viewModel = viewModel,
            onTaskClick = onTaskClick
        )
    }
}

// =================================================================================
// CÁC COMPOSABLE CẤU TRÚC PHỤ
// =================================================================================

@Composable
private fun TaskListSection(
    selectedDate: LocalDate,
    tasksForSelectedDate: List<Task>,
    overdueTasks: List<Task>,
    viewModel: AllTasksViewModel,
    onTaskClick: (Task) -> Unit
) {
    val expandedTaskId by viewModel.expandedTaskId.collectAsStateWithLifecycle()

    LazyColumn(contentPadding = PaddingValues(bottom = 72.dp)) {
        item(key = "header_selected_date") {
            ListHeader(
                text = stringResource(id = R.string.tasks_for_date_header, DateFormatter.formatDate(selectedDate))
            )
        }

        if (tasksForSelectedDate.isNotEmpty()) {
            items(tasksForSelectedDate, key = { "selected_${it.id}" }) { task ->
                TaskListItem(task, expandedTaskId, viewModel, onTaskClick)
            }
        }

        if (overdueTasks.isNotEmpty()) {
            item(key = "header_overdue") {
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    thickness = DividerDefaults.Thickness,
                    color = DividerDefaults.color
                )
                ListHeader(
                    text = pluralStringResource(id = R.plurals.overdue_tasks_header, count = overdueTasks.size, overdueTasks.size),
                    isError = true
                )
            }
            items(overdueTasks, key = { "overdue_${it.id}" }) { task ->
                TaskListItem(task, expandedTaskId, viewModel, onTaskClick)
            }
        }

        if (tasksForSelectedDate.isEmpty() && overdueTasks.isEmpty()) {
            item(key = "empty_state") {
                Box(modifier = Modifier.fillParentMaxHeight(0.5f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text(
                        text = stringResource(id = R.string.empty_calendar_day_message),
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        }
    }
}

// =================================================================================
// CÁC COMPOSABLE CON (UI Components)
// =================================================================================

@Composable
private fun TaskListItem(
    task: Task,
    expandedTaskId: Int?,
    viewModel: AllTasksViewModel,
    onTaskClick: (Task) -> Unit
) {
    val warningColor = MaterialTheme.colorScheme.tertiary
    val errorColor = MaterialTheme.colorScheme.error
    val starIcon = Icons.Filled.Star
    val fireIcon = Icons.Filled.LocalFireDepartment

    val displayInfo = task.toDisplayInfo(warningColor, errorColor, starIcon, fireIcon)
    SwipeableTask(
        displayInfo = displayInfo,
        isExpanded = task.id == expandedTaskId,
        onToggleCompleted = viewModel::toggleTaskCompleted,
        onSwipeToDelete = viewModel::deleteTaskWithUndo,
        onExpand = { viewModel.onTaskCardExpanded(task.id) },
        onEdit = { onTaskClick(task) }
    )
}

@Composable
private fun ListHeader(text: String, isError: Boolean = false) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        color = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
    )
}

@Composable
private fun DayContentWithIndicator(
    state: DayState<out SelectionState>,
    hasEvent: Boolean,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.padding(2.dp), contentAlignment = Alignment.TopCenter) {
        DefaultDay(state = state, modifier = Modifier.fillMaxWidth())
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

// =================================================================================
// LOGIC HỖ TRỢ (Private Helper Logic)
// =================================================================================

private fun Long.toLocalDate(): LocalDate =
    Instant.ofEpochMilli(this).atZone(ZoneId.systemDefault()).toLocalDate()

private fun getTasksForDate(tasks: List<Task>, date: LocalDate): List<Task> {
    return tasks.filter { task ->
        task.deadline.toLocalDate() == date && task.status != "DONE"
    }.sortedWith(compareByDescending<Task> { it.isHighImpact }.thenBy { it.deadline })
}

private fun getOverdueTasks(tasks: List<Task>): List<Task> {
    val startOfToday = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
    }.timeInMillis
    return tasks.filter { it.deadline < startOfToday && it.status != "DONE" }.sortedBy { it.deadline }
}