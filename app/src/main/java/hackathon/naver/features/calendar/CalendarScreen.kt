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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import hackathon.naver.data.local.entity.Task
import hackathon.naver.features.all_tasks.AllTasksViewModel
import hackathon.naver.features.shared.toDisplayInfo
import hackathon.naver.ui.components.SwipeableTask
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

//region 1. COMPOSABLE CON (CHILD COMPOSABLE)

/**
 * Một Composable tùy chỉnh để hiển thị một ngày trong lịch.
 * Nó bao bọc `DefaultDay` và thêm một dấu chấm (indicator) bên dưới nếu ngày đó có sự kiện.
 *
 * @param state Trạng thái của ngày, được cung cấp bởi thư viện lịch.
 * @param hasEvent `true` nếu ngày này có ít nhất một công việc, `false` nếu không.
 * @param modifier Modifier cho phép tùy chỉnh từ bên ngoài.
 */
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
        // Hiển thị giao diện mặc định của một ngày (số, nền chọn, v.v.).
        DefaultDay(
            state = state,
            modifier = Modifier.fillMaxWidth()
        )
        // Nếu có sự kiện, vẽ một chấm tròn nhỏ ở dưới.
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

//endregion


//region 2. COMPOSABLE MÀN HÌNH CHÍNH (MAIN SCREEN COMPOSABLE)

/**
 * Composable chính cho màn hình Lịch.
 * Hiển thị một lịch tương tác và danh sách các công việc tương ứng với ngày được chọn.
 *
 * @param viewModel ViewModel cung cấp danh sách công việc và xử lý các hành động.
 * @param onTaskClick Callback để điều hướng đến màn hình chỉnh sửa khi người dùng chọn một công việc.
 */
@Composable
fun CalendarScreen(
    viewModel: AllTasksViewModel,
    onTaskClick: (Task) -> Unit
) {
    // --- KHAI BÁO STATE VÀ DỮ LIỆU ĐÃ QUA XỬ LÝ (DERIVED STATE) ---

    val allTasks by viewModel.allTasks.collectAsState<List<Task>>()
    val expandedTaskId by viewModel.expandedTaskId.collectAsState()
    val calendarState = rememberSelectableCalendarState(
        initialSelection = listOf(LocalDate.now()),
        initialSelectionMode = SelectionMode.Single,
    )

    // Tính toán một tập hợp (Set) các ngày có sự kiện (công việc).
    // `derivedStateOf` giúp tối ưu hóa, chỉ tính toán lại khi `allTasks` thay đổi.
    val daysWithEvents by remember(allTasks) {
        derivedStateOf {
            allTasks.map { task ->
                Instant.ofEpochMilli(task.deadline).atZone(ZoneId.systemDefault()).toLocalDate()
            }.toSet()
        }
    }

    // Lọc và sắp xếp danh sách công việc cho ngày đang được chọn trên lịch.
    val tasksForSelectedDate by remember(allTasks, calendarState.selectionState.selection) {
        derivedStateOf {
            val selectedDate = calendarState.selectionState.selection.firstOrNull()
            if (selectedDate != null) {
                allTasks.filter { task ->
                    val taskDeadlineDate = Instant.ofEpochMilli(task.deadline).atZone(ZoneId.systemDefault()).toLocalDate()
                    taskDeadlineDate == selectedDate && task.status != "DONE"
                }.sortedWith(
                    compareByDescending<Task> { it.isHighImpact }.thenBy { it.deadline }
                )
            } else {
                emptyList()
            }
        }
    }

    // Lọc và sắp xếp danh sách các công việc đã quá hạn.
    val overdueTasks by remember(allTasks) {
        derivedStateOf {
            val startOfToday = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
            }.timeInMillis
            allTasks.filter { it.deadline < startOfToday && it.status != "DONE" }
                .sortedBy { it.deadline }
        }
    }

    // Khai báo các tài nguyên cần thiết cho việc tạo `TaskDisplayInfo`.
    val warningColor = MaterialTheme.colorScheme.tertiary
    val errorColor = MaterialTheme.colorScheme.error
    val starIcon = Icons.Filled.Star
    val fireIcon = Icons.Filled.LocalFireDepartment

    // --- BỐ CỤC GIAO DIỆN ---
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Phần Lịch
        SelectableCalendar(
            calendarState = calendarState,
            dayContent = { dayState ->
                DayContentWithIndicator(
                    state = dayState,
                    hasEvent = dayState.date in daysWithEvents
                )
            }
        )

        // Phần Danh sách Công việc
        LazyColumn(contentPadding = PaddingValues(bottom = 16.dp)) {
            val selectedDate = calendarState.selectionState.selection.firstOrNull()

            // --- HIỂN THỊ CÔNG VIỆC CỦA NGÀY ĐƯỢC CHỌN ---
            if (selectedDate != null) {
                item {
                    Text(
                        text = "Công việc ngày: ${DateFormatter.formatDate(selectedDate)}",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }

                if (tasksForSelectedDate.isNotEmpty()) {
                    items(tasksForSelectedDate, key = { "selected_${it.id}" }) { task ->
                        val displayInfo = task.toDisplayInfo(warningColor, errorColor, starIcon, fireIcon)
                        SwipeableTask(
                            displayInfo = displayInfo,
                            isExpanded = task.id == expandedTaskId,
                            onToggleCompleted = { viewModel.toggleTaskCompleted(it) },
                            onSwipeToDelete = { viewModel.deleteTaskWithUndo(it) }, // Sử dụng Undo để nhất quán
                            onExpand = { viewModel.onTaskCardExpanded(task.id) },
                            onEdit = { onTaskClick(task) }
                        )
                    }
                }
            }

            // --- HIỂN THỊ CÔNG VIỆC QUÁ HẠN ---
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
                        onToggleCompleted = { viewModel.toggleTaskCompleted(it) },
                        onSwipeToDelete = { viewModel.deleteTaskWithUndo(it) }, // Sử dụng Undo để nhất quán
                        onExpand = { viewModel.onTaskCardExpanded(task.id) },
                        onEdit = { onTaskClick(task) }
                    )
                }
            }

            // --- HIỂN THỊ THÔNG BÁO RỖNG ---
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
//endregion