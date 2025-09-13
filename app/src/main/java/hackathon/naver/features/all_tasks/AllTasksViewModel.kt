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

//region Định nghĩa các lớp và enum dùng chung trong feature này

/** Đại diện cho một item trong danh sách dòng thời gian (timeline). */
sealed interface TimelineItem {
    /** Item tiêu đề, dùng để phân nhóm các công việc (ví dụ: "Hôm nay", "Tuần này"). */
    data class Header(val title: String) : TimelineItem
    /** Item chứa thông tin của một công việc. */
    data class TaskItem(val task: Task) : TimelineItem
}

/** Đại diện cho các chế độ xem trên tab Lịch trình. */
enum class ScheduleViewMode {
    /** Chế độ xem dạng dòng thời gian, nhóm theo ngày. */
    SCHEDULE,
    /** Chế độ xem dạng danh sách phẳng, liệt kê tất cả công việc. */
    ALL_TASKS
}

/** Đại diện cho các sự kiện chỉ xảy ra một lần, như hiển thị Snackbar. */
sealed class SnackbarEvent {
    /** Sự kiện yêu cầu hiển thị Snackbar hoàn tác xóa. */
    data class ShowUndoDeleteSnackbar(val taskTitle: String) : SnackbarEvent()
}

//endregion


/**
 * ViewModel quản lý trạng thái và logic cho các màn hình liên quan đến danh sách công việc.
 *
 * @param repository Nguồn cung cấp dữ liệu cho ViewModel.
 */
class AllTasksViewModel(val repository: TaskRepository) : ViewModel() {

    //region 1. NGUỒN DỮ LIỆU GỐC & TRẠNG THÁI CHUNG

    /** Luồng dữ liệu gốc, lấy tất cả các task từ repository. Được chia sẻ và lưu trữ trong ViewModel. */
    private val allTasksFlow: StateFlow<List<Task>> = repository.allTasks.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = emptyList()
    )

    /** [PUBLIC] Luồng dữ liệu gốc, chỉ cung cấp quyền đọc ra bên ngoài. */
    val allTasks: StateFlow<List<Task>> get() = allTasksFlow

    /** Trạng thái lưu ID của task đang được mở rộng trong danh sách. `null` nếu không có task nào được mở rộng. */
    private val _expandedTaskId = MutableStateFlow<Int?>(null)
    val expandedTaskId: StateFlow<Int?> = _expandedTaskId.asStateFlow()

    /** Kênh (Channel) để gửi các sự kiện một lần (one-time events) như Snackbar tới UI. */
    private val _snackbarEvent = Channel<SnackbarEvent>()
    val snackbarEvent = _snackbarEvent.receiveAsFlow()

    /** Biến tạm để lưu trữ công việc vừa bị xóa, phục vụ cho chức năng hoàn tác. */
    private var recentlyDeletedTask: Task? = null

    //endregion


    //region 2. LOGIC NGHIỆP VỤ & LUỒNG DỮ LIỆU ĐÃ QUA XỬ LÝ (DERIVED STATE)

    // --- Logic cho Tab "Focus Zone" ---

    /** [PUBLIC] Luồng dữ liệu cho màn hình Focus Zone.
     * Lọc ra các công việc có tác động cao (high impact), chưa hoàn thành,
     * và có hạn chót trong vòng 48 giờ tới. */
    val focusZoneTasks: StateFlow<List<Task>> = allTasksFlow.map { tasks ->
        val fortyEightHoursInMillis = 48 * 60 * 60 * 1000
        val currentTime = System.currentTimeMillis()

        tasks.filter { task ->
            task.isHighImpact && (task.deadline - currentTime) <= fortyEightHoursInMillis && task.status == "TODO"
        }.sortedBy { it.deadline }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())


    // --- Logic cho Tab "Schedule" ---

    /** Trạng thái hiện tại của chế độ xem trên tab Schedule. */
    private val _currentViewMode = MutableStateFlow(ScheduleViewMode.SCHEDULE)
    val currentViewMode: StateFlow<ScheduleViewMode> = _currentViewMode.asStateFlow()

    /** Luồng dữ liệu chỉ chứa các task chưa hoàn thành, sắp xếp theo deadline, dùng cho chế độ xem ALL_TASKS. */
    private val allPendingTasks: Flow<List<Task>> = allTasksFlow.map { tasks ->
        tasks
            .filter { it.status != "DONE" }
            .sortedBy { it.deadline }
    }

    /** Luồng dữ liệu chỉ chứa các task có trạng thái TODO, dùng làm đầu vào cho việc tạo timeline. */
    private val allTodoTasksForTimeline: Flow<List<Task>> = allTasksFlow.map { tasks ->
        tasks.filter { it.status == "TODO" }
    }

    /** [PUBLIC] Luồng dữ liệu đã được nhóm thành dòng thời gian (Timeline).
     * Được sử dụng khi `currentViewMode` là `SCHEDULE`. */
    val timelineScheduledTasks: StateFlow<List<TimelineItem>> = allTodoTasksForTimeline
        .map { tasks -> groupTasksIntoTimeline(tasks) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    /** [PUBLIC] Luồng dữ liệu cho danh sách phẳng trên tab Schedule.
     * Chỉ phát ra dữ liệu khi `currentViewMode` là `ALL_TASKS`. */
    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val displayedTasksOnScheduleTab: StateFlow<List<Task>> = currentViewMode
        .flatMapLatest { viewMode ->
            when (viewMode) {
                // Khi ở chế độ SCHEDULE, UI sẽ sử dụng `timelineScheduledTasks`. Flow này sẽ không phát ra gì.
                ScheduleViewMode.SCHEDULE -> emptyFlow()
                ScheduleViewMode.ALL_TASKS -> allPendingTasks
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    //endregion


    //region 3. HÀNH ĐỘNG TỪ NGƯỜI DÙNG (USER ACTIONS)

    /**
     * Xử lý sự kiện khi người dùng nhấn vào một card công việc để mở rộng hoặc thu gọn.
     * @param taskId ID của công việc được nhấn.
     */
    fun onTaskCardExpanded(taskId: Int) {
        _expandedTaskId.value = if (_expandedTaskId.value == taskId) null else taskId
    }

    /**
     * Cập nhật thông tin một công việc.
     * @param task Công việc với thông tin đã được cập nhật.
     */
    fun updateTask(task: Task) {
        viewModelScope.launch {
            repository.insert(task)
        }
    }

    /**
     * Xóa một công việc khỏi cơ sở dữ liệu.
     * @param task Công việc cần xóa.
     */
    fun deleteTask(task: Task) = viewModelScope.launch {
        repository.delete(task)
    }

    /**
     * Xóa một công việc và cho phép người dùng hoàn tác.
     * @param task Công việc cần xóa.
     */
    fun deleteTaskWithUndo(task: Task) {
        viewModelScope.launch {
            recentlyDeletedTask = task
            repository.delete(task)
            _snackbarEvent.send(SnackbarEvent.ShowUndoDeleteSnackbar(task.title))
        }
    }

    /**
     * Khôi phục lại công việc vừa bị xóa.
     */
    fun undoDelete() {
        recentlyDeletedTask?.let { taskToRestore ->
            viewModelScope.launch {
                repository.insert(taskToRestore)
                recentlyDeletedTask = null
            }
        }
    }

    /**
     * Đánh dấu một công việc là đã hoàn thành (DONE).
     * @param task Công việc cần đánh dấu.
     */
    fun markTaskAsDone(task: Task) {
        viewModelScope.launch {
            val completionTime = System.currentTimeMillis()
            val timeTakenInMillis = completionTime - task.createdAt
            val timeTakenInMinutes = TimeUnit.MILLISECONDS.toMinutes(timeTakenInMillis).toInt()
            // Đảm bảo thời gian thực tế ít nhất là 1 phút.
            val actualTime = if (timeTakenInMinutes > 0) timeTakenInMinutes else 1

            repository.update(task.copy(
                status = "DONE",
                actualTime = actualTime,
                completedAt = completionTime
            ))
        }
    }

    /**
     * Chuyển đổi giữa hai chế độ xem `SCHEDULE` và `ALL_TASKS` trên tab Schedule.
     */
    fun toggleScheduleViewMode() {
        _currentViewMode.value = when (_currentViewMode.value) {
            ScheduleViewMode.SCHEDULE -> ScheduleViewMode.ALL_TASKS
            ScheduleViewMode.ALL_TASKS -> ScheduleViewMode.SCHEDULE
        }
    }

    //endregion


    //region 4. HÀM HỖ TRỢ (PRIVATE HELPERS)

    /**
     * Nhóm một danh sách các công việc thành các mục trong dòng thời gian.
     * @param tasks Danh sách các công việc cần nhóm.
     * @return Một danh sách các `TimelineItem` đã được sắp xếp và phân nhóm.
     */
    private fun groupTasksIntoTimeline(tasks: List<Task>): List<TimelineItem> {
        if (tasks.isEmpty()) return emptyList()

        val now = LocalDate.now()
        val tomorrow = now.plusDays(1)
        val endOfWeek = now.with(WeekFields.of(Locale.getDefault()).dayOfWeek(), 7)
        val endOfNextWeek = endOfWeek.plusWeeks(1)
        val endOfMonth = now.withDayOfMonth(now.lengthOfMonth())

        // Bước 1: Phân loại các task vào các nhóm dựa trên deadline.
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
        // Bước 2: Định nghĩa thứ tự hiển thị của các nhóm.
        val groupOrder = listOf("Chưa hoàn thành", "Hôm nay", "Ngày mai", "Tuần này", "Tuần tới", "Tháng ${now.monthValue}", "Sau này")

        // Bước 3: Duyệt qua thứ tự đã định và xây dựng danh sách timeline cuối cùng.
        groupOrder.forEach { groupName ->
            groupedByDate[groupName]?.let { tasksInGroup ->
                timelineItems.add(TimelineItem.Header(groupName))

                // Sắp xếp các task trong cùng một nhóm: ưu tiên high impact, sau đó đến deadline.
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

    //endregion
}