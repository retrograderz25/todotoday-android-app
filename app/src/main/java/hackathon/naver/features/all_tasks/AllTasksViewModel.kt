package hackathon.naver.features.all_tasks

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import hackathon.naver.data.local.entity.Task
import hackathon.naver.data.repository.TaskRepository
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.WeekFields
import java.util.*
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

// =================================================================================
// ĐỊNH NGHĨA CÁC LỚP VÀ ENUM DÙNG CHUNG
// =================================================================================

/** Đại diện cho một item trong danh sách dòng thời gian (timeline). */
sealed interface TimelineItem {
    /** Item tiêu đề, dùng để phân nhóm các công việc (ví dụ: "Hôm nay", "Tuần này"). */
    data class Header(val title: String) : TimelineItem
    /** Item chứa thông tin của một công việc. */
    data class TaskItem(val task: Task) : TimelineItem
    /** Tiêu đề có thể mở rộng/thu gọn, dùng cho nhóm "Đã hoàn thành". */
    data class ExpandableCompletedHeader(val groupKey: String, val count: Int, val isExpanded: Boolean) : TimelineItem
}

/** Đại diện cho các chế độ xem trên tab Lịch trình. */
enum class ScheduleViewMode { SCHEDULE, ALL_TASKS }

/** Đại diện cho các sự kiện chỉ xảy ra một lần, như hiển thị Snackbar. */
sealed class SnackbarEvent {
    data class ShowUndoDeleteSnackbar(val taskTitle: String) : SnackbarEvent()
}

// =================================================================================
// VIEWMODEL CHÍNH
// =================================================================================

class AllTasksViewModel(val repository: TaskRepository) : ViewModel() {

    //region 1. State Management & Data Sources
    // ---------------------------------------------------------------------------------

    /** [Source of Truth] Luồng dữ liệu gốc, lấy TẤT CẢ các task từ repository. */
    private val allTasksFlow: StateFlow<List<Task>> = repository.allTasks.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = emptyList()
    )

    // --- Trạng thái (State) của UI ---
    private val _expandedTaskId = MutableStateFlow<Int?>(null)
    private val _currentViewMode = MutableStateFlow(ScheduleViewMode.SCHEDULE)
    private val _showCompletedTasks = MutableStateFlow(false)
    private val _expandedCompletedGroups = MutableStateFlow<Set<String>>(emptySet())

    // --- Các sự kiện (Event) gửi tới UI ---
    private val _snackbarEvent = Channel<SnackbarEvent>()

    // --- Biến tạm cho logic nghiệp vụ ---
    private var recentlyDeletedTask: Task? = null

    //endregion

    //region 2. Public State & Event Flows (Dành cho UI quan sát)
    // ---------------------------------------------------------------------------------

    val allTasks: StateFlow<List<Task>> get() = allTasksFlow
    val expandedTaskId: StateFlow<Int?> = _expandedTaskId.asStateFlow()
    val currentViewMode: StateFlow<ScheduleViewMode> = _currentViewMode.asStateFlow()
    val showCompletedTasks: StateFlow<Boolean> = _showCompletedTasks.asStateFlow()
    val snackbarEvent = _snackbarEvent.receiveAsFlow()

    //endregion

    //region 3. Derived State Flows (Luồng dữ liệu đã qua xử lý cho từng màn hình)
    // ---------------------------------------------------------------------------------

    /** [UI Flow] Dữ liệu cho màn hình Focus Zone. */
    val focusZoneTasks: StateFlow<List<Task>> = allTasksFlow.map { tasks ->
        val fortyEightHoursInMillis = TimeUnit.HOURS.toMillis(48)
        tasks.filter { task ->
            task.isHighImpact &&
                    (task.deadline - System.currentTimeMillis()) <= fortyEightHoursInMillis &&
                    task.status == "TODO"
        }.sortedBy { it.deadline }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    /** [UI Flow] Dữ liệu cho tab Lịch trình ở chế độ xem dòng thời gian (Timeline). */
    val timelineScheduledTasks: StateFlow<List<TimelineItem>> = combine(
        allTasksFlow, _expandedCompletedGroups, _showCompletedTasks
    ) { tasks, expandedGroups, showCompleted ->
        groupTasksIntoTimeline(tasks, expandedGroups, showCompleted)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    /** [UI Flow] Dữ liệu cho tab Lịch trình ở chế độ xem danh sách phẳng (All Tasks). */
    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val displayedTasksOnScheduleTab: StateFlow<List<Task>> = _currentViewMode.flatMapLatest { viewMode ->
        if (viewMode == ScheduleViewMode.ALL_TASKS) {
            allTasksFlow.map { tasks ->
                tasks.filter { it.status != "DONE" }.sortedBy { it.deadline }
            }
        } else {
            emptyFlow() // Ở chế độ SCHEDULE, UI sẽ dùng `timelineScheduledTasks`
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    //endregion

    //region 4. User Actions
    // ---------------------------------------------------------------------------------

    fun onTaskCardExpanded(taskId: Int) {
        _expandedTaskId.update { if (it == taskId) null else taskId }
    }

    fun toggleScheduleViewMode() {
        _currentViewMode.update {
            if (it == ScheduleViewMode.SCHEDULE) ScheduleViewMode.ALL_TASKS else ScheduleViewMode.SCHEDULE
        }
    }

    fun toggleShowCompletedTasks() {
        _showCompletedTasks.update { !it }
    }

    fun toggleCompletedGroup(groupKey: String) {
        _expandedCompletedGroups.update { currentSet ->
            if (currentSet.contains(groupKey)) currentSet - groupKey else currentSet + groupKey
        }
    }

    fun toggleTaskCompleted(task: Task) = viewModelScope.launch {
        val isDone = task.status == "DONE"
        val newStatus = if (isDone) "TODO" else "DONE"
        val completedAt = if (isDone) null else System.currentTimeMillis()
        var actualTime = task.actualTime

        if (!isDone) { // Chỉ tính toán thời gian thực tế khi chuyển sang DONE
            val timeTakenInMinutes = TimeUnit.MILLISECONDS.toMinutes(System.currentTimeMillis() - task.createdAt)
            actualTime = if (timeTakenInMinutes > 0) timeTakenInMinutes.toInt() else 1
        }

        repository.update(task.copy(status = newStatus, actualTime = actualTime, completedAt = completedAt))
    }

    fun deleteTaskWithUndo(task: Task) = viewModelScope.launch {
        recentlyDeletedTask = task
        repository.delete(task)
        _snackbarEvent.send(SnackbarEvent.ShowUndoDeleteSnackbar(task.title))
    }

    fun undoDelete() = viewModelScope.launch {
        recentlyDeletedTask?.let {
            repository.insert(it)
            recentlyDeletedTask = null
        }
    }

    //endregion

    //region 5. Private Helper Functions
    // ---------------------------------------------------------------------------------

    private fun groupTasksIntoTimeline(
        allTasks: List<Task>,
        expandedGroups: Set<String>,
        showCompleted: Boolean
    ): List<TimelineItem> {
        if (allTasks.isEmpty()) return emptyList()

        val now = LocalDate.now()
        val groupOrder = listOf("Chưa hoàn thành", "Hôm nay", "Ngày mai", "Tuần này", "Tuần tới", "Tháng ${now.monthValue}", "Sau này", "Cũ")
        val groupedTasks = allTasks.groupBy { getTaskGroupKey(it, now) }
        val timelineItems = mutableListOf<TimelineItem>()

        groupOrder.forEach { groupKey ->
            val tasksInGroup = groupedTasks[groupKey].orEmpty()
            if (tasksInGroup.isEmpty()) return@forEach

            val (completedTasks, nonCompletedTasks) = tasksInGroup.partition { it.status == "DONE" }

            timelineItems.add(TimelineItem.Header(groupKey))

            // Thêm các task chưa hoàn thành
            val sortedNonCompleted = nonCompletedTasks.sortedWith(compareByDescending<Task> { it.isHighImpact }.thenBy { it.deadline })
            sortedNonCompleted.forEach { timelineItems.add(TimelineItem.TaskItem(it)) }

            // Thêm nhóm các task đã hoàn thành (nếu có)
            if (showCompleted && completedTasks.isNotEmpty()) {
                val isExpanded = expandedGroups.contains(groupKey)
                timelineItems.add(TimelineItem.ExpandableCompletedHeader(groupKey, completedTasks.size, isExpanded))
                if (isExpanded) {
                    val sortedCompleted = completedTasks.sortedByDescending { it.completedAt }
                    sortedCompleted.forEach { timelineItems.add(TimelineItem.TaskItem(it)) }
                }
            }
        }
        return timelineItems
    }

    private fun getTaskGroupKey(task: Task, now: LocalDate): String {
        val taskDate = Instant.ofEpochMilli(task.deadline).atZone(ZoneId.systemDefault()).toLocalDate()
        val tomorrow = now.plusDays(1)
        val endOfWeek = now.with(WeekFields.of(Locale.getDefault()).dayOfWeek(), 7)
        val endOfNextWeek = endOfWeek.plusWeeks(1)
        val endOfMonth = now.withDayOfMonth(now.lengthOfMonth())


        return when {
            taskDate.isBefore(now) && task.status == "DONE" -> "Cũ"
            taskDate.isBefore(now) && task.status != "DONE" -> "Chưa hoàn thành"
            taskDate.isEqual(now) -> "Hôm nay"
            taskDate.isEqual(tomorrow) -> "Ngày mai"
            taskDate.isAfter(tomorrow) && !taskDate.isAfter(endOfWeek) -> "Tuần này"
            taskDate.isAfter(endOfWeek) && !taskDate.isAfter(endOfNextWeek) -> "Tuần tới"
            taskDate.isAfter(endOfNextWeek) && !taskDate.isAfter(endOfMonth) -> "Tháng ${now.monthValue}"
            else -> "Sau này"
        }
    }

    //endregion
}