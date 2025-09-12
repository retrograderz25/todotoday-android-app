// Vị trí: features/all_tasks/AllTasksViewModel.kt

package hackathon.naver.features.all_tasks

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import hackathon.naver.data.local.entity.Task
import hackathon.naver.data.repository.TaskRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.WeekFields
import java.util.*
import java.util.concurrent.TimeUnit

// --- CÁC ĐỊNH NGHĨA CHUNG ---

sealed interface TimelineItem {
    data class Header(val title: String) : TimelineItem
    data class TaskItem(val task: Task) : TimelineItem
}

enum class ScheduleViewMode {
    SCHEDULE, ALL_TASKS
}

sealed class SnackbarEvent {
    data class ShowUndoDeleteSnackbar(val taskTitle: String) : SnackbarEvent()
}


// --- VIEWMODEL CHÍNH ---

class AllTasksViewModel(val repository: TaskRepository) : ViewModel() {

    // --- LUỒNG DỮ LIỆU GỐC ---
    private val allTasksFlow: StateFlow<List<Task>> = repository.allTasks.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = emptyList()
    )
    val allTasks: StateFlow<List<Task>> get() = allTasksFlow

    // --- CÁC HÀM CRUD CƠ BẢN & QUẢN LÝ TRẠNG THÁI CHUNG ---

    private val _expandedTaskId = MutableStateFlow<Int?>(null)
    val expandedTaskId: StateFlow<Int?> = _expandedTaskId.asStateFlow()

    fun onTaskCardExpanded(taskId: Int) {
        _expandedTaskId.value = if (_expandedTaskId.value == taskId) null else taskId
    }

    fun updateTask(task: Task) {
        viewModelScope.launch {
            repository.insert(task)
        }
    }

    fun deleteTask(task: Task) = viewModelScope.launch {
        repository.delete(task)
    }

    // --- LOGIC CHO MÀN HÌNH FOCUS ZONE ---
    val focusZoneTasks: StateFlow<List<Task>> = allTasksFlow.map { tasks ->
        val fortyEightHoursInMillis = 48 * 60 * 60 * 1000
        val currentTime = System.currentTimeMillis()

        tasks.filter { task ->
            task.isHighImpact && (task.deadline - currentTime) <= fortyEightHoursInMillis && task.status == "TODO"
        }.sortedBy { it.deadline }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())


    // --- LOGIC HOÀN TÁC ---
    private val _snackbarEvent = Channel<SnackbarEvent>()
    val snackbarEvent = _snackbarEvent.receiveAsFlow()
    private var recentlyDeletedTask: Task? = null

    fun deleteTaskWithUndo(task: Task) {
        recentlyDeletedTask = task
        viewModelScope.launch {
            repository.delete(task)
            _snackbarEvent.send(SnackbarEvent.ShowUndoDeleteSnackbar(task.title))
        }
    }

    fun undoDelete() {
        recentlyDeletedTask?.let { taskToRestore ->
            viewModelScope.launch {
                repository.insert(taskToRestore)
                recentlyDeletedTask = null
            }
        }
    }

    fun markTaskAsDone(task: Task) {
        viewModelScope.launch {
            val completionTime = System.currentTimeMillis()
            val timeTakenInMillis = completionTime - task.createdAt
            val timeTakenInMinutes = TimeUnit.MILLISECONDS.toMinutes(timeTakenInMillis).toInt()
            val actualTime = if (timeTakenInMinutes > 0) timeTakenInMinutes else 1

            repository.update(task.copy(
                status = "DONE",
                actualTime = actualTime,
                completedAt = completionTime
            ))
        }
    }

    // --- LOGIC CHO TAB SCHEDULE (CHẾ ĐỘ XEM KÉP & DÒNG THỜI GIAN) ---

    private val _currentViewMode = MutableStateFlow(ScheduleViewMode.SCHEDULE)
    val currentViewMode: StateFlow<ScheduleViewMode> = _currentViewMode.asStateFlow()

    fun toggleScheduleViewMode() {
        _currentViewMode.value = when (_currentViewMode.value) {
            ScheduleViewMode.SCHEDULE -> ScheduleViewMode.ALL_TASKS
            ScheduleViewMode.ALL_TASKS -> ScheduleViewMode.SCHEDULE
        }
    }

    // Luồng dữ liệu cho chế độ xem "Tất cả Nhiệm vụ" (danh sách phẳng)
    private val allPendingTasks: Flow<List<Task>> = allTasksFlow.map { tasks ->
        tasks
            .filter { it.status != "DONE" }
            .sortedBy { it.deadline }
    }

    // Luồng dữ liệu cho chế độ xem "Lịch trình" (dòng thời gian)
    private val allTodoTasksForTimeline: Flow<List<Task>> = allTasksFlow.map { tasks ->
        tasks.filter { it.status == "TODO" }
    }

    val timelineScheduledTasks: StateFlow<List<TimelineItem>> = allTodoTasksForTimeline
        .map { tasks -> groupTasksIntoTimeline(tasks) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    // Luồng dữ liệu chính cho UI, tự động chuyển đổi dựa trên chế độ xem
    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val displayedTasksOnScheduleTab: StateFlow<List<Task>> = currentViewMode
        .flatMapLatest { viewMode ->
            when (viewMode) {
                // Quan trọng: Chế độ SCHEDULE giờ đây không còn flow riêng, nó được xử lý bằng Timeline.
                // Flow này chỉ dùng cho chế độ ALL_TASKS.
                ScheduleViewMode.SCHEDULE -> emptyFlow() // Sẽ được xử lý bởi timelineScheduledTasks
                ScheduleViewMode.ALL_TASKS -> allPendingTasks
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private fun groupTasksIntoTimeline(tasks: List<Task>): List<TimelineItem> {
        if (tasks.isEmpty()) return emptyList()

        val now = LocalDate.now()
        val tomorrow = now.plusDays(1)
        val endOfWeek = now.with(WeekFields.of(Locale.getDefault()).dayOfWeek(), 7)
        val endOfNextWeek = endOfWeek.plusWeeks(1)
        val endOfMonth = now.withDayOfMonth(now.lengthOfMonth())

        val groupedByDate = tasks.groupBy { task ->
            val taskDate = Instant.ofEpochMilli(task.deadline).atZone(ZoneId.systemDefault()).toLocalDate()
            when {
                taskDate.isBefore(now) -> "Chưa hoàn thành"
                taskDate.isEqual(now) -> "Hôm nay"
                taskDate.isEqual(tomorrow) -> "Ngày mai"
                taskDate.isAfter(tomorrow) && !taskDate.isAfter(endOfWeek) -> "Tuần này"
                taskDate.isAfter(endOfWeek) && !taskDate.isAfter(endOfNextWeek) -> "Tuần tới"
                taskDate.isAfter(endOfNextWeek) && !taskDate.isAfter(endOfMonth) -> "Tháng ${now.monthValue}"
                else -> "Sau này"
            }
        }

        val timelineItems = mutableListOf<TimelineItem>()
        val groupOrder = listOf("Chưa hoàn thành", "Hôm nay", "Ngày mai", "Tuần này", "Tuần tới", "Tháng ${now.monthValue}", "Sau này")

        groupOrder.forEach { groupName ->
            groupedByDate[groupName]?.let { tasksInGroup ->
                timelineItems.add(TimelineItem.Header(groupName))

                val sortedTasks = tasksInGroup.sortedWith(
                    compareByDescending<Task> { it.isHighImpact }
                        .thenBy { it.deadline }
                )

                sortedTasks.forEach { task ->
                    timelineItems.add(TimelineItem.TaskItem(task))
                }
            }
        }
        return timelineItems
    }
}