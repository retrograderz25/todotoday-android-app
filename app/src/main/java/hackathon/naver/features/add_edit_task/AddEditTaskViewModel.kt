// Vị trí: features/add_edit_task/AddEditTaskViewModel.kt

package hackathon.naver.features.add_edit_task

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import hackathon.naver.data.local.entity.Task
import hackathon.naver.data.repository.TaskRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import hackathon.naver.data.local.entity.Category
import hackathon.naver.util.NotificationWorker
import kotlinx.coroutines.flow.first
import java.util.concurrent.TimeUnit

enum class Priority {
    IMPORTANT, // Quan trọng 🔥
    NORMAL     // Sẽ làm ⭐
}

enum class ReminderUnit { MINUTE, HOUR, DAY }

//region 1. UI STATE DEFINITION

/**
 * Lớp dữ liệu (data class) đại diện cho toàn bộ trạng thái của màn hình Add/Edit.
 * Sử dụng một đối tượng duy nhất giúp quản lý trạng thái dễ dàng và nhất quán hơn.
 */
data class AddEditTaskUiState(
    // --- Dữ liệu của Task ---
    val title: String = "",
    val description: String = "",
    val deadline: Long = System.currentTimeMillis(),
    val estimatedTime: String = "", // Lưu dưới dạng String để TextField xử lý
    val category: String = "Học tập",
    val priority: Priority? = null,
    val reminderMinutes: Int? = null,

    // --- Trạng thái của màn hình ---
    val isNewTask: Boolean = true,
    val isTaskSaved: Boolean = false, // Dùng để trigger điều hướng quay lại
    val isTaskDeleted: Boolean = false, // Dùng để trigger điều hướng quay lại
    val isSaveButtonEnabled: Boolean = false,

    // --- Trạng thái quản lý Dialog ---
    val showDatePicker: Boolean = false,
    val showTimePicker: Boolean = false,
    val showDeleteConfirmDialog: Boolean = false,
    val showReminderDialog: Boolean = false,

    // Các state cho dialog tùy chỉnh
    val showCustomReminderDialog: Boolean = false,
    val customReminderValue: String = "10", // Giá trị mặc định khi mở dialog
    val customReminderUnit: ReminderUnit = ReminderUnit.MINUTE,

    // --- Dữ liệu hỗ trợ ---
    val availableCategories: List<String> = emptyList(),
    val reminderConfirmationText: String = "", // Dòng chữ xác nhận thời gian thông báo

    val showManageCategoriesDialog: Boolean = false,
    val newCategoryName: String = "",
    val newCategoryError: String? = null
)

//endregion


class AddEditTaskViewModel(
    private val repository: TaskRepository,
    private val applicationContext: Context
) : ViewModel() {

    //region 2. STATE & INITIALIZATION

    /** ID của task đang được chỉnh sửa. Mặc định là -1 cho task mới. */
    private var taskId: Int = -1

    /** StateFlow riêng tư để quản lý trạng thái UI. */
    private val _uiState = MutableStateFlow(AddEditTaskUiState())
    /** StateFlow công khai, chỉ cho phép đọc, để UI quan sát. */
    val uiState: StateFlow<AddEditTaskUiState> = _uiState.asStateFlow()

    /** Lấy danh sách category từ repository và cập nhật vào UiState. */
    private val _availableCategories = repository.allCategories
        .map { cats -> cats.map { it.name }.sorted() }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList()
        )

    /** Các tùy chọn cho việc cài đặt thông báo, được định nghĩa sẵn. */
    val reminderOptions = mapOf(
        "Không thông báo" to null,
        "5 phút trước" to 5,
        "15 phút trước" to 15,
        "30 phút trước" to 30,
        "1 giờ trước" to 60,
        "2 giờ trước" to 120,
        "1 ngày trước" to 1440,
        "2 ngày trước" to 2880
    )

    init {
        // Lắng nghe sự thay đổi của danh sách categories và cập nhật vào uiState.
        viewModelScope.launch {
            _availableCategories.collect { categories ->
                _uiState.update { it.copy(availableCategories = categories) }
            }
        }
    }

    //endregion
    // --- Các hàm quản lý Category
    fun showManageCategoriesDialog(show: Boolean) {
        _uiState.update { it.copy(
            showManageCategoriesDialog = show,
            newCategoryName = "",
            newCategoryError = null
        ) }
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
            // Nếu phân loại bị xóa đang được chọn, chuyển về category đầu tiên
            if (_uiState.value.category == categoryName) {
                val firstCategory = _uiState.value.availableCategories.firstOrNull { it != categoryName } ?: "Cá nhân"
                _uiState.update { it.copy(category = firstCategory) }
            }
            // Logic xóa và chuyển task (cần repository)
            val allTasks = repository.allTasks.first()
            val tasksToUpdate = allTasks.filter { it.category == categoryName }
            if (uiState.value.availableCategories.none { it == "Cá nhân" }) {
                repository.insertCategory(Category(name = "Cá nhân"))
            }
            repository.updateCategoryForTasks(tasksToUpdate, "Cá nhân")
            repository.deleteCategory(Category(name = categoryName))
        }
    }

    //region 3. DATA LOADING

    /**
     * Tải dữ liệu của một task dựa vào ID. Nếu ID là -1, chuẩn bị cho việc tạo task mới.
     * @param id ID của task cần tải.
     */
    fun loadTaskById(id: Int) {
        if (id == this.taskId) return // Tránh tải lại dữ liệu không cần thiết
        this.taskId = id

        if (id == -1) { // Trường hợp tạo task mới
            _uiState.update {
                it.copy(
                    isNewTask = true,
                    // Đặt category mặc định là category đầu tiên trong danh sách
                    category = _availableCategories.value.firstOrNull() ?: "Cá nhân"
                )
            }
        } else { // Trường hợp chỉnh sửa task đã có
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
                            priority = if (task.isHighImpact) Priority.IMPORTANT else null,
                            isNewTask = false,
                            isSaveButtonEnabled = task.title.isNotBlank(),
                            reminderMinutes = task.reminderMinutesBefore
                        )
                    }
                    // Cập nhật dòng chữ xác nhận thông báo sau khi tải dữ liệu xong
                    updateReminderConfirmationText()
                }
            }
        }
    }

    //endregion


    //region 4. UI EVENT HANDLERS (Xử lý sự kiện từ UI)

    fun onTitleChange(newTitle: String) {
        _uiState.update {
            it.copy(
                title = newTitle,
                isSaveButtonEnabled = newTitle.isNotBlank()
            )
        }
    }

    fun onDescriptionChange(newDescription: String) {
        _uiState.update { it.copy(description = newDescription) }
    }

    fun onCategoryChange(newCategory: String) {
        _uiState.update { it.copy(category = newCategory) }
    }

    fun onEstimatedTimeChange(newTime: String) {
        // Chỉ cho phép cập nhật state nếu chuỗi nhập vào là số
        if (newTime.all { it.isDigit() }) {
            _uiState.update { it.copy(estimatedTime = newTime) }
        }
    }

    /**
     * CHỨC NĂNG MỚI: Xử lý sự kiện khi người dùng chọn một mức độ ưu tiên.
     * @param newPriority Mức độ ưu tiên mới, có thể là null (không chọn).
     */
    fun onPriorityChange(newPriority: Priority?) {
        _uiState.update {
            // Nếu người dùng nhấn lại vào chip đang được chọn -> bỏ chọn (null)
            if (it.priority == newPriority) {
                it.copy(priority = null)
            } else {
                it.copy(priority = newPriority)
            }
        }
    }

    /** Mở hoặc đóng dialog chọn thông báo. */
    fun showReminderDialog(show: Boolean) {
        _uiState.update { it.copy(showReminderDialog = show) }
    }

    /** Mở hoặc đóng dialog nhập thông báo tùy chỉnh. */
    fun showCustomReminderDialog(show: Boolean) {
        _uiState.update { it.copy(showCustomReminderDialog = show, showReminderDialog = false) } // Đóng dialog cũ khi mở dialog mới
    }

    /** Cập nhật giá trị số khi người dùng nhập. */
    fun onCustomReminderValueChange(value: String) {
        // Chỉ cho phép nhập số
        if (value.all { it.isDigit() }) {
            _uiState.update { it.copy(customReminderValue = value) }
        }
    }

    /** Cập nhật đơn vị thời gian khi người dùng chọn. */
    fun onCustomReminderUnitChange(unit: ReminderUnit) {
        _uiState.update { it.copy(customReminderUnit = unit) }
    }

    /**
     * Xác nhận và lưu thông báo tùy chỉnh.
     * Chuyển đổi giá trị và đơn vị thành tổng số phút.
     */
    fun confirmCustomReminder() {
        val value = _uiState.value.customReminderValue.toIntOrNull() ?: 0
        val unit = _uiState.value.customReminderUnit

        val totalMinutes = when (unit) {
            ReminderUnit.MINUTE -> value
            ReminderUnit.HOUR -> value * 60
            ReminderUnit.DAY -> value * 60 * 24
        }

        onReminderChange(totalMinutes) // Gọi hàm cũ để cập nhật state chính
        showCustomReminderDialog(false) // Đóng dialog
    }

    /** Cập nhật lựa chọn thông báo và đóng dialog. */
    fun onReminderChange(minutes: Int?) {
        _uiState.update { it.copy(reminderMinutes = minutes, showReminderDialog = false) }
        updateReminderConfirmationText() // Cập nhật lại text xác nhận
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


    //region 5. DIALOG VISIBILITY HANDLERS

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


    //region 6. CORE ACTIONS (Lưu & Xóa)

    fun saveTask() {
        if (!uiState.value.isSaveButtonEnabled) return // Kiểm tra điều kiện có thể lưu

        viewModelScope.launch {
            val currentState = uiState.value
            val currentTask = if (taskId != -1) repository.getTaskById(taskId) else null

            // Xác định `createdAt`: dùng giá trị cũ nếu có, nếu không thì dùng thời gian hiện tại
            val createdAtValue = currentTask?.createdAt ?: System.currentTimeMillis()

            // Xác định `status` dựa trên logic nghiệp vụ
            val status = when {
                currentTask == null && currentState.description.isBlank() && currentState.estimatedTime.isBlank() -> "INBOX"
                currentTask?.status == "INBOX" -> "TODO"
                currentTask == null -> "TODO"
                else -> currentTask.status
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
                createdAt = createdAtValue,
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
                val taskToDelete = repository.getTaskById(taskId) ?: return@launch
                repository.delete(taskToDelete)
                cancelNotification(taskToDelete)
                _uiState.update { it.copy(isTaskDeleted = true) }
            }
        }
    }

    // --- CÁC HÀM HỖ TRỢ THÔNG BÁO ---

    private fun handleNotificationScheduling(task: Task) {
        // Hủy bỏ thông báo cũ trước khi lên lịch mới, để đảm bảo không bị trùng lặp
        cancelNotification(task)

        // Chỉ lên lịch nếu người dùng đã chọn thời gian thông báo
        if (task.reminderMinutesBefore != null) {
            scheduleNotification(task)
        }
    }

    private fun scheduleNotification(task: Task) {
        val workManager = WorkManager.getInstance(applicationContext)

        val reminderMinutes = task.reminderMinutesBefore ?: return
        val currentTime = System.currentTimeMillis()
        val notificationTime = task.deadline - TimeUnit.MINUTES.toMillis(reminderMinutes.toLong())

        // Chỉ lên lịch nếu thời gian thông báo là ở tương lai
        if (notificationTime > currentTime) {
            val delay = notificationTime - currentTime

            // Dữ liệu cần truyền cho Worker
            val data = Data.Builder()
                .putInt(NotificationWorker.KEY_TASK_ID, task.id)
                .putString(NotificationWorker.KEY_TASK_TITLE, task.title)
                .putString(NotificationWorker.KEY_TASK_MESSAGE, "Công việc của bạn sắp đến hạn!")
                .build()

            val workRequest = OneTimeWorkRequestBuilder<NotificationWorker>()
                .setInitialDelay(delay, TimeUnit.MILLISECONDS)
                .setInputData(data)
                .build()

            // Gửi yêu cầu đến WorkManager với một tag duy nhất
            workManager.enqueueUniqueWork(
                "notification_${task.id}",
                ExistingWorkPolicy.REPLACE, // Thay thế công việc cũ nếu có
                workRequest
            )
        }
    }

    private fun cancelNotification(task: Task) {
        WorkManager.getInstance(applicationContext).cancelUniqueWork("notification_${task.id}")
    }

    //endregion


    //region 7. PRIVATE HELPERS

    /**
     * Cập nhật dòng chữ xác nhận thời gian thông báo dựa trên `deadline` và `reminderMinutes`.
     */
    private fun updateReminderConfirmationText() {
        val state = _uiState.value
        if (state.reminderMinutes == null) {
            _uiState.update { it.copy(reminderConfirmationText = "") }
            return
        }

        // <-- THAY ĐỔI: Hiển thị văn bản thân thiện hơn cho các giá trị lớn
        val minutes = state.reminderMinutes
        val confirmationText = when {
            minutes == 0 -> "Ngay lúc hết hạn"
            minutes < 60 -> "Trước $minutes phút"
            minutes < 1440 -> "Trước ${minutes / 60} giờ"
            else -> "Trước ${minutes / 1440} ngày"
        }

        val deadline = state.deadline
        val reminderMillis = state.reminderMinutes * 60 * 1000L
        val notificationTime = deadline - reminderMillis

        val formattedTime = SimpleDateFormat("HH:mm, dd/MM/yyyy", Locale.getDefault()).format(Date(notificationTime))
        val fullText = "$confirmationText (lúc $formattedTime)"
        _uiState.update { it.copy(reminderConfirmationText = fullText) }
    }

    //endregion
}