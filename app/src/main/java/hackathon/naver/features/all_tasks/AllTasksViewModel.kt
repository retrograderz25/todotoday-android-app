package hackathon.naver.features.all_tasks

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import hackathon.naver.data.local.entity.Task
import hackathon.naver.data.repository.TaskRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit

enum class ScheduleViewMode {
    SCHEDULE, ALL_TASKS
}


class AllTasksViewModel(val repository: TaskRepository) : ViewModel() {

    fun updateTask(task: Task) {
        viewModelScope.launch {
            repository.insert(task) // Room's insert with OnConflictStrategy.REPLACE acts as an upsert (update/insert)
        }
    }

    private val allTasksFlow: StateFlow<List<Task>> = repository.allTasks.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = emptyList()
    )

    // Luồng dữ liệu cho FOCUS ZONE (Quan trọng & Khẩn cấp) - PUBLIC
    val focusZoneTasks: StateFlow<List<Task>> = allTasksFlow.map { tasks ->
        val fortyEightHoursInMillis = 48 * 60 * 60 * 1000
        val currentTime = System.currentTimeMillis()

        tasks.filter { task ->
            task.isHighImpact && (task.deadline - currentTime) <= fortyEightHoursInMillis && task.status != "DONE"
        }.sortedBy { it.deadline }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = emptyList()
    )

    // Luồng dữ liệu cho SCHEDULE (Quan trọng & Không khẩn cấp) - PUBLIC
    val scheduleTasks: StateFlow<List<Task>> = allTasksFlow.map { tasks ->
        val fortyEightHoursInMillis = 48 * 60 * 60 * 1000
        val currentTime = System.currentTimeMillis()

        tasks.filter { task ->
            task.status == "TODO" && task.isHighImpact && (task.deadline - currentTime) > fortyEightHoursInMillis
        }.sortedBy { it.deadline }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = emptyList()
    )

    // SỬA Ở ĐÂY: Cung cấp một StateFlow public cho màn hình All Tasks
    // Nó sẽ chỉ đơn giản là trỏ đến flow gốc.
    val allTasks: StateFlow<List<Task>> = allTasksFlow

    // --- LOGIC MỚI CHO VUỐT & HOÀN TÁC ---

    // Channel để gửi sự kiện một lần từ ViewModel đến UI
    private val _snackbarEvent = Channel<SnackbarEvent>()
    val snackbarEvent = _snackbarEvent.receiveAsFlow()

    private var recentlyDeletedTask: Task? = null
    private var deleteJob: Job? = null

    /**
     * Cập nhật trạng thái của task thành "DONE".
     */
    fun markTaskAsDone(task: Task) {
        viewModelScope.launch {
            val completionTime = System.currentTimeMillis()
            val timeTakenInMillis = completionTime - task.createdAt
            // Chuyển đổi từ mili-giây sang phút
            val timeTakenInMinutes = TimeUnit.MILLISECONDS.toMinutes(timeTakenInMillis).toInt()

            // Đảm bảo thời gian thực tế ít nhất là 1 phút để tránh chia cho 0
            val actualTime = if (timeTakenInMinutes > 0) timeTakenInMinutes else 1

            repository.update(task.copy(
                status = "DONE",
                actualTime = actualTime,
                completedAt = completionTime
            ))
        }
    }

    /**
     * Bắt đầu quá trình xóa một task, cho phép hoàn tác.
     */
    fun deleteTaskWithUndo(task: Task) {
        // Hủy bỏ tác vụ xóa trước đó nếu có
        deleteJob?.cancel()

        // Lưu task lại để có thể hoàn tác
        recentlyDeletedTask = task

        viewModelScope.launch {
            // Xóa task khỏi database ngay lập tức (cách tiếp cận đơn giản hơn)
            // Logic hoàn tác sẽ chèn lại task này.
            repository.delete(task)

            // Gửi sự kiện để UI hiển thị Snackbar
            _snackbarEvent.send(SnackbarEvent.ShowUndoDeleteSnackbar(task.title))
        }
    }

    /**
     * Hoàn tác hành động xóa.
     */
    fun undoDelete() {
        recentlyDeletedTask?.let { taskToRestore ->
            viewModelScope.launch {
                repository.insert(taskToRestore) // Chèn lại task đã xóa
                recentlyDeletedTask = null // Xóa task tạm
            }
        }
    }

    private val _expandedTaskId = MutableStateFlow<Int?>(null)
    val expandedTaskId: StateFlow<Int?> = _expandedTaskId.asStateFlow()

    fun onTaskCardExpanded(taskId: Int) {
        _expandedTaskId.value = if (_expandedTaskId.value == taskId) null else taskId
    }
    // Các hàm CRUD giữ nguyên, chỉ cần đảm bảo chúng ta gọi chúng từ ViewModel này
    // khi xử lý các sự kiện từ các màn hình tương ứng.
    fun deleteTask(task: Task) = viewModelScope.launch {
        repository.delete(task)
    }

    // --- LOGIC MỚI CHO CHẾ ĐỘ XEM KÉP ---

    // 1. State để quản lý chế độ xem hiện tại
    private val _currentViewMode = MutableStateFlow(ScheduleViewMode.SCHEDULE)
    val currentViewMode: StateFlow<ScheduleViewMode> = _currentViewMode.asStateFlow()

    // 2. Luồng dữ liệu cho chế độ xem "Tất cả Nhiệm vụ"
    private val allPendingTasks: Flow<List<Task>> = allTasksFlow.map { tasks ->
        tasks
            .filter { it.status != "DONE" } // Lấy cả INBOX và TODO
            .sortedBy { it.deadline } // Sắp xếp theo deadline
    }

    // 3. Luồng dữ liệu chính cho UI, tự động chuyển đổi dựa trên chế độ xem
    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val displayedTasksOnScheduleTab: StateFlow<List<Task>> = currentViewMode
        .flatMapLatest { viewMode ->
            when (viewMode) {
                ScheduleViewMode.SCHEDULE -> scheduleTasks // Dùng lại flow scheduleTasks đã có
                ScheduleViewMode.ALL_TASKS -> allPendingTasks
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList()
        )

    // 4. Hàm để UI gọi khi người dùng nhấn nút chuyển đổi
    fun toggleScheduleViewMode() {
        _currentViewMode.value = when (_currentViewMode.value) {
            ScheduleViewMode.SCHEDULE -> ScheduleViewMode.ALL_TASKS
            ScheduleViewMode.ALL_TASKS -> ScheduleViewMode.SCHEDULE
        }
    }

}

// Sealed class để định nghĩa các loại sự kiện Snackbar
sealed class SnackbarEvent {
    data class ShowUndoDeleteSnackbar(val taskTitle: String) : SnackbarEvent()
}