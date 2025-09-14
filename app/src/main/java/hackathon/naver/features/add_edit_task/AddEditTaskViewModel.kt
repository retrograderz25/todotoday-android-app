package hackathon.naver.features.add_edit_task

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import hackathon.naver.data.local.entity.Category
import hackathon.naver.data.local.entity.Task
import hackathon.naver.data.repository.TaskRepository
import hackathon.naver.util.NotificationWorker
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// =================================================================================
// ĐỊNH NGHĨA ENUM VÀ STATE
// =================================================================================

enum class Priority { IMPORTANT, NORMAL }
enum class ReminderUnit { MINUTE, HOUR, DAY }

/**
 * Lớp dữ liệu đại diện cho toàn bộ trạng thái của màn hình Add/Edit Task.
 * Việc gom tất cả trạng thái vào một data class giúp quản lý nhất quán và dễ dàng hơn.
 */
data class AddEditTaskUiState(
    // --- Dữ liệu lõi của Task ---
    val title: String = "",
    val description: String = "",
    val deadline: Long = System.currentTimeMillis(),
    val estimatedTime: String = "", // Lưu dạng String để TextField dễ dàng xử lý
    val category: String = "Học tập",
    val priority: Priority? = null,
    val reminderMinutes: Int? = null,

    // --- Trạng thái điều hướng và logic của màn hình ---
    val isNewTask: Boolean = true,
    val isTaskSaved: Boolean = false, // Trigger để điều hướng quay lại sau khi lưu
    val isTaskDeleted: Boolean = false, // Trigger để điều hướng quay lại sau khi xóa
    val isSaveButtonEnabled: Boolean = false,

    // --- Trạng thái quản lý các Dialog ---
    val showDatePicker: Boolean = false,
    val showTimePicker: Boolean = false,
    val showDeleteConfirmDialog: Boolean = false,
    val showReminderDialog: Boolean = false,
    val showCustomReminderDialog: Boolean = false,
    val showManageCategoriesDialog: Boolean = false,

    // --- Dữ liệu cho các Dialog ---
    val customReminderValue: String = "10",
    val customReminderUnit: ReminderUnit = ReminderUnit.MINUTE,
    val newCategoryName: String = "",
    val newCategoryError: String? = null,

    // --- Dữ liệu hỗ trợ cho UI ---
    val availableCategories: List<String> = emptyList(),
    val reminderConfirmationText: String = ""
)

// =================================================================================
// VIEWMODEL CHÍNH
// =================================================================================

class AddEditTaskViewModel(
    private val repository: TaskRepository,
    private val applicationContext: Context
) : ViewModel() {

    //region State Management & Initialization
    // ---------------------------------------------------------------------------------

    /** ID của task đang được chỉnh sửa. Mặc định là -1 cho một task mới. */
    private var taskId: Int = -1

    /** StateFlow riêng tư để quản lý và cập nhật trạng thái UI. */
    private val _uiState = MutableStateFlow(AddEditTaskUiState())
    /** StateFlow công khai, chỉ cho phép đọc, để UI có thể quan sát và phản ứng với thay đổi. */
    val uiState: StateFlow<AddEditTaskUiState> = _uiState.asStateFlow()

    /**
     * Flow lấy danh sách các category từ repository, chuyển đổi thành List<String>,
     * và biến nó thành một StateFlow để chia sẻ trong ViewModel.
     */
    private val _availableCategories = repository.allCategories
        .map { cats -> cats.map { it.name }.sorted() }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList()
        )

    /** Các tùy chọn cho việc cài đặt thông báo, được định nghĩa sẵn. */
    val reminderOptions = mapOf(
        "Không thông báo" to null, "5 phút trước" to 5, "15 phút trước" to 15,
        "30 phút trước" to 30, "1 giờ trước" to 60, "2 giờ trước" to 120,
        "1 ngày trước" to 1440, "2 ngày trước" to 2880
    )

    init {
        // Khởi tạo: Lắng nghe sự thay đổi của danh sách categories và cập nhật vào uiState.
        viewModelScope.launch {
            _availableCategories.collect { categories ->
                _uiState.update { it.copy(availableCategories = categories) }
            }
        }
    }

    //endregion

    //region Data Loading
    // ---------------------------------------------------------------------------------

    /**
     * Tải dữ liệu của một task dựa vào ID. Nếu ID là -1, chuẩn bị trạng thái cho việc tạo task mới.
     * @param id ID của task cần tải.
     */
    fun loadTaskById(id: Int) {
        if (id == this.taskId) return // Tránh tải lại dữ liệu không cần thiết

        this.taskId = id
        if (id == -1) { // Trường hợp tạo task mới
            _uiState.update {
                it.copy(
                    isNewTask = true,
                    category = _availableCategories.value.firstOrNull() ?: "Cá nhân"
                )
            }
        } else { // Trường hợp chỉnh sửa task đã có
            viewModelScope.launch {
                repository.getTaskById(id)?.let { task ->
                    _uiState.update {
                        it.copy(
                            title = task.title,
                            description = task.description ?: "",
                            deadline = task.deadline,
                            estimatedTime = task.estimatedTime.toString(),
                            category = task.category,
                            priority = if (task.isHighImpact) Priority.IMPORTANT else null,
                            isNewTask = false,
                            isSaveButtonEnabled = task.title.isNotBlank(),
                            reminderMinutes = task.reminderMinutesBefore
                        )
                    }
                    updateReminderConfirmationText() // Cập nhật text xác nhận sau khi tải xong
                }
            }
        }
    }

    //endregion

    //region UI Event Handlers
    // ---------------------------------------------------------------------------------

    fun onTitleChange(newTitle: String) {
        _uiState.update { it.copy(title = newTitle, isSaveButtonEnabled = newTitle.isNotBlank()) }
    }

    fun onDescriptionChange(newDescription: String) {
        _uiState.update { it.copy(description = newDescription) }
    }

    fun onCategoryChange(newCategory: String) {
        _uiState.update { it.copy(category = newCategory) }
    }

    fun onEstimatedTimeChange(newTime: String) {
        if (newTime.all { it.isDigit() }) { // Chỉ cho phép nhập số
            _uiState.update { it.copy(estimatedTime = newTime) }
        }
    }

    fun onPriorityChange(newPriority: Priority?) {
        _uiState.update {
            // Nếu người dùng nhấn lại vào chip đang được chọn -> bỏ chọn (set thành null)
            if (it.priority == newPriority) it.copy(priority = null) else it.copy(priority = newPriority)
        }
    }

    fun onDeadlineDateSelected(dateMillis: Long) {
        val calendar = Calendar.getInstance().apply { timeInMillis = dateMillis }
        val currentDeadline = Calendar.getInstance().apply { timeInMillis = uiState.value.deadline }
        // Giữ lại giờ và phút từ state hiện tại, chỉ cập nhật ngày-tháng-năm
        calendar.set(Calendar.HOUR_OF_DAY, currentDeadline.get(Calendar.HOUR_OF_DAY))
        calendar.set(Calendar.MINUTE, currentDeadline.get(Calendar.MINUTE))

        _uiState.update {
            it.copy(
                deadline = calendar.timeInMillis,
                showDatePicker = false,
                showTimePicker = true // Tự động mở TimePicker sau khi chọn ngày
            )
        }
        updateReminderConfirmationText()
    }

    fun onDeadlineTimeSelected(hour: Int, minute: Int) {
        val calendar = Calendar.getInstance().apply { timeInMillis = uiState.value.deadline }
        calendar.set(Calendar.HOUR_OF_DAY, hour)
        calendar.set(Calendar.MINUTE, minute)
        _uiState.update { it.copy(deadline = calendar.timeInMillis, showTimePicker = false) }
        updateReminderConfirmationText()
    }

    //endregion

    //region Reminder Dialog Handlers
    // ---------------------------------------------------------------------------------

    fun showReminderDialog(show: Boolean) {
        _uiState.update { it.copy(showReminderDialog = show) }
    }

    fun onReminderChange(minutes: Int?) {
        _uiState.update { it.copy(reminderMinutes = minutes, showReminderDialog = false) }
        updateReminderConfirmationText()
    }

    fun showCustomReminderDialog(show: Boolean) {
        _uiState.update { it.copy(showCustomReminderDialog = show, showReminderDialog = false) }
    }

    fun onCustomReminderValueChange(value: String) {
        if (value.all { it.isDigit() }) {
            _uiState.update { it.copy(customReminderValue = value) }
        }
    }

    fun onCustomReminderUnitChange(unit: ReminderUnit) {
        _uiState.update { it.copy(customReminderUnit = unit) }
    }

    fun confirmCustomReminder() {
        val value = _uiState.value.customReminderValue.toIntOrNull() ?: 0
        val totalMinutes = when (_uiState.value.customReminderUnit) {
            ReminderUnit.MINUTE -> value
            ReminderUnit.HOUR -> value * 60
            ReminderUnit.DAY -> value * 24 * 60
        }
        onReminderChange(totalMinutes)
        showCustomReminderDialog(false)
    }

    //endregion

    //region Category Management Handlers
    // ---------------------------------------------------------------------------------

    fun showManageCategoriesDialog(show: Boolean) {
        _uiState.update { it.copy(showManageCategoriesDialog = show, newCategoryName = "", newCategoryError = null) }
    }

    fun onNewCategoryNameChange(name: String) {
        val error = if (name.isNotBlank() && uiState.value.availableCategories.any { it.equals(name, ignoreCase = true) }) {
            "Phân loại này đã tồn tại."
        } else null
        _uiState.update { it.copy(newCategoryName = name, newCategoryError = error) }
    }

    fun saveNewCategory() {
        val newName = _uiState.value.newCategoryName.trim()
        if (newName.isBlank() || _uiState.value.newCategoryError != null) return

        viewModelScope.launch {
            repository.insertCategory(Category(name = newName))
            _uiState.update { it.copy(newCategoryName = "", newCategoryError = null) }
        }
    }

    fun deleteCategory(categoryName: String) {
        viewModelScope.launch {
            // Nếu category bị xóa đang được chọn, chuyển sang category khác
            if (_uiState.value.category == categoryName) {
                val fallbackCategory = _uiState.value.availableCategories.firstOrNull { it != categoryName } ?: "Cá nhân"
                _uiState.update { it.copy(category = fallbackCategory) }
            }
            // Di chuyển các task thuộc category bị xóa sang category "Cá nhân"
            val allTasks = repository.allTasks.first()
            val tasksToUpdate = allTasks.filter { it.category == categoryName }
            if (uiState.value.availableCategories.none { it == "Cá nhân" }) {
                repository.insertCategory(Category(name = "Cá nhân"))
            }
            repository.updateCategoryForTasks(tasksToUpdate, "Cá nhân")
            repository.deleteCategory(Category(name = categoryName))
        }
    }

    //endregion

    //region Dialog Visibility Handlers
    // ---------------------------------------------------------------------------------

    fun showDatePicker(show: Boolean) {
        _uiState.update { it.copy(showDatePicker = show) }
    }

    fun showTimePicker(show: Boolean) {
        _uiState.update { it.copy(showTimePicker = show) }
    }

    fun showDeleteConfirmDialog(show: Boolean) {
        _uiState.update { it.copy(showDeleteConfirmDialog = show) }
    }

    //endregion

    //region Core Actions (Save & Delete)
    // ---------------------------------------------------------------------------------

    fun saveTask() {
        if (!uiState.value.isSaveButtonEnabled) return

        viewModelScope.launch {
            val currentState = uiState.value
            val existingTask = if (taskId != -1) repository.getTaskById(taskId) else null
            val status = when {
                existingTask == null && currentState.description.isBlank() && currentState.estimatedTime.isBlank() -> "INBOX"
                existingTask?.status == "INBOX" -> "TODO"
                existingTask == null -> "TODO"
                else -> existingTask.status
            }

            val taskToSave = Task(
                id = if (taskId != -1) taskId else 0,
                title = currentState.title,
                description = currentState.description.takeIf { it.isNotBlank() },
                deadline = currentState.deadline,
                estimatedTime = currentState.estimatedTime.toIntOrNull() ?: 0,
                category = currentState.category,
                isHighImpact = currentState.priority != null,
                status = status,
                createdAt = existingTask?.createdAt ?: System.currentTimeMillis(),
                reminderMinutesBefore = currentState.reminderMinutes
            )
            repository.insert(taskToSave)
            handleNotificationScheduling(taskToSave)
            _uiState.update { it.copy(isTaskSaved = true) }
        }
    }

    fun deleteTask() {
        if (taskId != -1) {
            viewModelScope.launch {
                repository.getTaskById(taskId)?.let { taskToDelete ->
                    repository.delete(taskToDelete)
                    cancelNotification(taskToDelete)
                    _uiState.update { it.copy(isTaskDeleted = true) }
                }
            }
        }
    }

    //endregion

    //region Notification Helpers (Private)
    // ---------------------------------------------------------------------------------

    private fun handleNotificationScheduling(task: Task) {
        cancelNotification(task) // Luôn hủy thông báo cũ để tránh trùng lặp
        if (task.reminderMinutesBefore != null) {
            scheduleNotification(task)
        }
    }

    private fun scheduleNotification(task: Task) {
        val reminderMinutes = task.reminderMinutesBefore ?: return
        val notificationTime = task.deadline - TimeUnit.MINUTES.toMillis(reminderMinutes.toLong())

        if (notificationTime > System.currentTimeMillis()) { // Chỉ lên lịch nếu thời gian ở tương lai
            val delay = notificationTime - System.currentTimeMillis()
            val data = Data.Builder()
                .putInt(NotificationWorker.KEY_TASK_ID, task.id)
                .putString(NotificationWorker.KEY_TASK_TITLE, task.title)
                .putString(NotificationWorker.KEY_TASK_MESSAGE, "Công việc của bạn sắp đến hạn!")
                .build()

            val workRequest = OneTimeWorkRequestBuilder<NotificationWorker>()
                .setInitialDelay(delay, TimeUnit.MILLISECONDS)
                .setInputData(data)
                .build()

            WorkManager.getInstance(applicationContext).enqueueUniqueWork(
                "notification_${task.id}", // Tag duy nhất để quản lý
                ExistingWorkPolicy.REPLACE, // Thay thế công việc cũ nếu có
                workRequest
            )
        }
    }

    private fun cancelNotification(task: Task) {
        WorkManager.getInstance(applicationContext).cancelUniqueWork("notification_${task.id}")
    }

    private fun updateReminderConfirmationText() {
        val state = _uiState.value
        val minutes = state.reminderMinutes
        if (minutes == null) {
            _uiState.update { it.copy(reminderConfirmationText = "") }
            return
        }

        val confirmationText = when {
            minutes == 0 -> "Ngay lúc hết hạn"
            minutes < 60 -> "Trước $minutes phút"
            minutes < 1440 -> "Trước ${minutes / 60} giờ"
            else -> "Trước ${minutes / 1440} ngày"
        }
        val notificationTime = state.deadline - TimeUnit.MINUTES.toMillis(minutes.toLong())
        val formattedTime = SimpleDateFormat("HH:mm, dd/MM/yyyy", Locale.getDefault()).format(Date(notificationTime))
        _uiState.update { it.copy(reminderConfirmationText = "$confirmationText (lúc $formattedTime)") }
    }

    //endregion
}