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
    /**
     * CHỨC NĂNG MỚI: Một tiêu đề có thể mở rộng/thu gọn.
     * Dùng để hiển thị nhóm "Đã hoàn thành".
     * @param groupKey Một khóa duy nhất để xác định nhóm (ví dụ: "Hôm nay", "Tuần này").
     * @param count Số lượng công việc trong nhóm này.
     * @param isExpanded Trạng thái hiện tại (mở hay đóng).
     */
    data class ExpandableCompletedHeader(val groupKey: String, val count: Int, val isExpanded: Boolean) : TimelineItem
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

    /**
     * CHỨC NĂNG MỚI: State để theo dõi các nhóm "Đã hoàn thành" đang được mở rộng.
     * Lưu một tập hợp (Set) các `groupKey` của các header đang mở.
     */
    private val _expandedCompletedGroups = MutableStateFlow<Set<String>>(emptySet())

    /**
     * CHỨC NĂNG MỚI: State để theo dõi việc có nên hiển thị các công việc đã hoàn thành hay không.
     * Mặc định là `false` (ẩn).
     */
    private val _showCompletedTasks = MutableStateFlow(false)
    val showCompletedTasks: StateFlow<Boolean> = _showCompletedTasks.asStateFlow()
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

    // Luồng dữ liệu cho chế độ xem "Lịch trình" (dòng thời gian)
    // Sửa đổi để luồng này chứa tất cả các task, không chỉ TODO
    private val allTasksForTimeline: Flow<List<Task>> = allTasksFlow

    /** [PUBLIC] Luồng dữ liệu đã được nhóm thành dòng thời gian (Timeline). */
    val timelineScheduledTasks: StateFlow<List<TimelineItem>> =
        combine(
            allTasksForTimeline,
            _expandedCompletedGroups,
            _showCompletedTasks // <-- THÊM MỚI: Lắng nghe trạng thái này
        ) { tasks, expandedGroups, showCompleted ->
            groupTasksIntoTimeline(tasks, expandedGroups, showCompleted)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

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
     * CHỨC NĂNG MỚI: Bật/tắt việc hiển thị các công việc đã hoàn thành.
     */
    fun toggleShowCompletedTasks() {
        _showCompletedTasks.update { !it }
    }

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
     * CHỨC NĂNG MỚI: Chuyển đổi trạng thái hoàn thành của một công việc (TODO <-> DONE).
     * Thay thế cho hàm markTaskAsDone cũ.
     *
     * @param task Công việc cần thay đổi trạng thái.
     */
    fun toggleTaskCompleted(task: Task) {
        viewModelScope.launch {
            val newStatus = if (task.status == "DONE") "TODO" else "DONE"
            var completedAt: Long? = if (newStatus == "DONE") System.currentTimeMillis() else null
            var actualTime: Int? = task.actualTime

            // Chỉ tính toán actualTime khi công việc được đánh dấu là HOÀN THÀNH lần đầu tiên.
            if (newStatus == "DONE") {
                val completionTime = completedAt ?: System.currentTimeMillis()
                val timeTakenInMillis = completionTime - task.createdAt
                val timeTakenInMinutes = TimeUnit.MILLISECONDS.toMinutes(timeTakenInMillis).toInt()
                // Đảm bảo thời gian thực tế ít nhất là 1 phút.
                actualTime = if (timeTakenInMinutes > 0) timeTakenInMinutes else 1
            }

            repository.update(task.copy(
                status = newStatus,
                actualTime = actualTime,
                completedAt = completedAt
            ))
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

    /**
     * CHỨC NĂNG MỚI: Mở rộng hoặc thu gọn một nhóm công việc đã hoàn thành.
     * @param groupKey Khóa của nhóm cần thay đổi trạng thái.
     */
    fun toggleCompletedGroup(groupKey: String) {
        _expandedCompletedGroups.update { currentSet ->
            if (currentSet.contains(groupKey)) {
                currentSet - groupKey
            } else {
                currentSet + groupKey
            }
        }
    }

    //endregion


    //region 4. HÀM HỖ TRỢ (PRIVATE HELPERS)

    /**
     * HÀM ĐÃ CẬP NHẬT: Nhóm một danh sách các công việc thành các mục trong dòng thời gian.
     * @param allTasks Danh sách TẤT CẢ các công việc.
     * @param expandedGroups Tập hợp các khóa của nhóm "Đã hoàn thành" đang được mở.
     * @return Một danh sách các `TimelineItem` đã được sắp xếp và phân nhóm.
     */
    private fun groupTasksIntoTimeline(
        allTasks: List<Task>,
        expandedGroups: Set<String>,
        showCompleted: Boolean
    ): List<TimelineItem> {
        if (allTasks.isEmpty()) return emptyList()

        val now = LocalDate.now()
        val tomorrow = now.plusDays(1)
        val endOfWeek = now.with(WeekFields.of(Locale.getDefault()).dayOfWeek(), 7)
        val endOfNextWeek = endOfWeek.plusWeeks(1)
        val endOfMonth = now.withDayOfMonth(now.lengthOfMonth())

        // Hàm helper để phân loại ngày
        fun getTaskGroupKey(task: Task): String {
            val taskDate = Instant.ofEpochMilli(task.deadline).atZone(ZoneId.systemDefault()).toLocalDate()
            return when {
                taskDate.isBefore(now) && task.status != "DONE" -> "Chưa hoàn thành"
                taskDate.isEqual(now) -> "Hôm nay"
                taskDate.isEqual(tomorrow) -> "Ngày mai"
                taskDate.isAfter(tomorrow) && !taskDate.isAfter(endOfWeek) -> "Tuần này"
                taskDate.isAfter(endOfWeek) && !taskDate.isAfter(endOfNextWeek) -> "Tuần tới"
                taskDate.isAfter(endOfNextWeek) && !taskDate.isAfter(endOfMonth) -> "Tháng ${now.monthValue}"
                else -> "Sau này"
            }
        }

        // Bước 1: Phân loại cả task CHƯA HOÀN THÀNH và ĐÃ HOÀN THÀNH
        val groupedTasks = allTasks.groupBy(::getTaskGroupKey)

        val timelineItems = mutableListOf<TimelineItem>()
        val groupOrder = listOf("Chưa hoàn thành", "Hôm nay", "Ngày mai", "Tuần này", "Tuần tới", "Tháng ${now.monthValue}", "Sau này")

        // Bước 2: Duyệt qua thứ tự đã định và xây dựng danh sách timeline
        groupOrder.forEach { groupKey ->
            val tasksInGroup = groupedTasks[groupKey].orEmpty()

            val nonCompletedTasksInGroup = tasksInGroup.filter { it.status != "DONE" }
            val completedTasksInGroup = tasksInGroup.filter { it.status == "DONE" }

            // Chỉ thêm Header nếu có ít nhất một task (chưa xong hoặc đã xong) trong nhóm
            if (tasksInGroup.isNotEmpty()) {
                timelineItems.add(TimelineItem.Header(groupKey))

                // Thêm các task chưa hoàn thành, sắp xếp theo ưu tiên và deadline
                val sortedNonCompleted = nonCompletedTasksInGroup.sortedWith(
                    compareByDescending<Task> { it.isHighImpact }.thenBy { it.deadline }
                )
                sortedNonCompleted.forEach { timelineItems.add(TimelineItem.TaskItem(it)) }

                // Nếu có task đã hoàn thành, thêm Expandable Header
                if (showCompleted && completedTasksInGroup.isNotEmpty()) {
                    val isExpanded = expandedGroups.contains(groupKey)
                    timelineItems.add(
                        TimelineItem.ExpandableCompletedHeader(
                            groupKey = groupKey,
                            count = completedTasksInGroup.size,
                            isExpanded = isExpanded
                        )
                    )

                    if (isExpanded) {
                        val sortedCompleted = completedTasksInGroup.sortedByDescending { it.completedAt }
                        sortedCompleted.forEach { timelineItems.add(TimelineItem.TaskItem(it)) }
                    }
                }
            }
        }
        return timelineItems
    }

    //endregion
}