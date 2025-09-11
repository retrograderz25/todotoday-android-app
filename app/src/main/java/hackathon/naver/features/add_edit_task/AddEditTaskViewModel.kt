// Vị trí: features/add_edit_task/AddEditTaskViewModel.kt

package hackathon.naver.features.add_edit_task

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import hackathon.naver.data.local.entity.Task
import hackathon.naver.data.repository.TaskRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.util.Calendar

// UiState được mở rộng để quản lý toàn bộ màn hình
data class AddEditTaskUiState(
    val title: String = "",
    val description: String = "",
    val deadline: Long = System.currentTimeMillis(),
    val estimatedTime: String = "", // Lưu dưới dạng String để TextField xử lý
    val category: String = "Học tập", // Giá trị mặc định
    val isHighImpact: Boolean = false,

    val isNewTask: Boolean = true,
    val isTaskSaved: Boolean = false,
    val isTaskDeleted: Boolean = false,
    val isSaveButtonEnabled: Boolean = false,

    // Trạng thái quản lý dialog
    val showDatePicker: Boolean = false,
    val showTimePicker: Boolean = false,
    val showDeleteConfirmDialog: Boolean = false,

    val availableCategories: List<String> = emptyList()
)

class AddEditTaskViewModel(
    private val repository: TaskRepository
) : ViewModel() {

    // Lấy danh sách category và đưa vào StateFlow
    private val _availableCategories = repository.allCategories
        .map { cats -> cats.map { it.name }.sorted() }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList()
        )

    private var taskId: Int = -1
    private val _uiState = MutableStateFlow(AddEditTaskUiState())
    val uiState: StateFlow<AddEditTaskUiState> = _uiState.asStateFlow()

    init {
        // Kết hợp state của các trường nhập liệu với danh sách category
        viewModelScope.launch {
            _availableCategories.collect { categories ->
                _uiState.update { it.copy(availableCategories = categories) }
            }
        }
    }

    fun loadTaskById(id: Int) {
        if (id == this.taskId) return
        this.taskId = id

        if (id == -1) {
            _uiState.update {
                it.copy(
                    isNewTask = true,
                    category = _availableCategories.value.firstOrNull() ?: "Cá nhân"
                )
            }
        } else {
            viewModelScope.launch {
                val task = repository.getTaskById(id)
                if (task != null) {
                    _uiState.update {
                        it.copy(
                            title = task.title,
                            description = task.description ?: "",
                            deadline = task.deadline,
                            estimatedTime = task.estimatedTime.toString(),
                            category = task.category,
                            isHighImpact = task.isHighImpact,
                            isNewTask = false,
                            isSaveButtonEnabled = task.title.isNotBlank()
                        )
                    }
                }
            }
        }
    }

    // --- Các hàm xử lý sự kiện từ UI ---

    fun onTitleChange(newTitle: String) {
        _uiState.update { it.copy(
            title = newTitle,
            isSaveButtonEnabled = newTitle.isNotBlank() // Nút Save được bật/tắt dựa trên title
        ) }
    }

    fun onDescriptionChange(newDescription: String) {
        _uiState.update { it.copy(description = newDescription) }
    }

    fun onCategoryChange(newCategory: String) {
        _uiState.update { it.copy(category = newCategory) }
    }

    fun onEstimatedTimeChange(newTime: String) {
        // Chỉ cho phép nhập số
        if (newTime.all { it.isDigit() }) {
            _uiState.update { it.copy(estimatedTime = newTime) }
        }
    }

    fun onHighImpactChange(isHighImpact: Boolean) {
        _uiState.update { it.copy(isHighImpact = isHighImpact) }
    }

    fun onDeadlineDateSelected(dateMillis: Long) {
        val calendar = Calendar.getInstance().apply { timeInMillis = dateMillis }
        val currentDeadline = Calendar.getInstance().apply { timeInMillis = uiState.value.deadline }
        // Giữ lại giờ và phút cũ, chỉ cập nhật ngày tháng năm
        calendar.set(Calendar.HOUR_OF_DAY, currentDeadline.get(Calendar.HOUR_OF_DAY))
        calendar.set(Calendar.MINUTE, currentDeadline.get(Calendar.MINUTE))

        _uiState.update { it.copy(deadline = calendar.timeInMillis, showDatePicker = false, showTimePicker = true) }
    }

    fun onDeadlineTimeSelected(hour: Int, minute: Int) {
        val calendar = Calendar.getInstance().apply { timeInMillis = uiState.value.deadline }
        calendar.set(Calendar.HOUR_OF_DAY, hour)
        calendar.set(Calendar.MINUTE, minute)
        _uiState.update { it.copy(deadline = calendar.timeInMillis, showTimePicker = false) }
    }

    fun showDatePicker(show: Boolean) {
        _uiState.update { it.copy(showDatePicker = show) }
    }

    fun showDeleteConfirmDialog(show: Boolean) {
        _uiState.update { it.copy(showDeleteConfirmDialog = show) }
    }

    // --- Các hành động chính ---

    fun saveTask() {
        if (!uiState.value.isSaveButtonEnabled) return

        viewModelScope.launch {
            val currentState = uiState.value

            // SỬA Ở ĐÂY: Lấy createdAt một cách an toàn
            val createdAtValue = if (taskId == -1) {
                // Nếu là task mới, dùng thời gian hiện tại
                System.currentTimeMillis()
            } else {
                // Nếu là task cũ, lấy createdAt từ DB, nếu không có thì dùng thời gian hiện tại
                repository.getTaskById(taskId)?.createdAt ?: System.currentTimeMillis()
            }

            val taskToSave = Task(
                id = if (taskId != -1) taskId else 0,
                title = currentState.title,
                description = currentState.description.takeIf { it.isNotBlank() },
                deadline = currentState.deadline,
                estimatedTime = currentState.estimatedTime.toIntOrNull() ?: 0,
                category = currentState.category,
                isHighImpact = currentState.isHighImpact,
                status = "TODO",
                createdAt = createdAtValue // Gán giá trị đã được xử lý
            )
            repository.insert(taskToSave)
            _uiState.update { it.copy(isTaskSaved = true) }
        }
    }
    fun deleteTask() {
        if (taskId != -1) {
            viewModelScope.launch {
                val currentState = uiState.value
                val taskToDelete = Task(
                    id = taskId,
                    title = currentState.title,
                    deadline = currentState.deadline,
                    // Các trường khác không quan trọng khi xóa
                    description = null,
                    estimatedTime = 0,
                    category = "",
                    isHighImpact = false,
                    status = "",
                    createdAt = 0L
                )
                repository.delete(taskToDelete)
                _uiState.update { it.copy(isTaskDeleted = true) }
            }
        }
    }
}