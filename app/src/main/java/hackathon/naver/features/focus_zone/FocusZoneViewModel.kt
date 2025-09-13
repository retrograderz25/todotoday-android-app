package hackathon.naver.features.focus_zone

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Star
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import hackathon.naver.data.local.entity.Category
import hackathon.naver.data.local.entity.Task
import hackathon.naver.data.repository.TaskRepository
import hackathon.naver.features.shared.TaskDisplayInfo
import hackathon.naver.features.shared.toDisplayInfo
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

//region 1. UI STATE DEFINITION

/**
 * Lớp dữ liệu (data class) đại diện cho toàn bộ trạng thái của màn hình Focus Zone.
 *
 * @param inboxTasks Danh sách các công việc ở trạng thái INBOX để hiển thị.
 * @param focusTasks Danh sách các công việc thuộc Focus Zone để hiển thị.
 * @param isShowingInbox `true` nếu người dùng đang xem danh sách INBOX, `false` nếu đang xem Focus Zone.
 * @param categories Danh sách tất cả các phân loại có sẵn để lọc và quản lý.
 * @param selectedCategory Phân loại hiện tại đang được chọn để lọc.
 * @param showManageCategoriesDialog `true` nếu dialog "Quản lý Phân loại" đang hiển thị.
 * @param newCategoryName Tên của phân loại mới đang được nhập trong dialog.
 * @param newCategoryError Thông báo lỗi cho việc nhập tên phân loại mới (nếu có).
 */
data class FocusZoneUiState(
    val inboxTasks: List<TaskDisplayInfo> = emptyList(),
    val focusTasks: List<TaskDisplayInfo> = emptyList(),
    val isShowingInbox: Boolean = false,
    val categories: List<String> = emptyList(),
    val selectedCategory: String = "Tất cả",
    val showManageCategoriesDialog: Boolean = false,
    val newCategoryName: String = "",
    val newCategoryError: String? = null
)

//endregion


class FocusZoneViewModel(private val repository: TaskRepository) : ViewModel() {

    //region 2. STATE FLOWS - NGUỒN DỮ LIỆU ĐẦU VÀO

    /** State: Lưu trữ phân loại đang được người dùng chọn. */
    private val _selectedCategory = MutableStateFlow("Tất cả")

    /** State: Lấy và lưu trữ danh sách tên của tất cả các phân loại từ repository. */
    private val _allCategories: StateFlow<List<String>> = repository.allCategories
        .map { cats -> cats.map { it.name } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /** State: Quản lý việc người dùng đang muốn xem danh sách INBOX hay Focus Zone. */
    private val _isShowingInbox = MutableStateFlow(false)

    /** State riêng tư để quản lý các trạng thái con của màn hình, như dialog. */
    private val _internalState = MutableStateFlow(FocusZoneUiState())

    //endregion


    //region 3. UI STATE - KẾT HỢP CÁC FLOW ĐỂ TẠO TRẠNG THÁI CUỐI CÙNG

    /**
     * [PUBLIC] StateFlow chính cho UI.
     * Sử dụng `combine` để lắng nghe sự thay đổi từ tất cả các nguồn dữ liệu và tính toán lại
     * `FocusZoneUiState` một cách tự động.
     */
    val uiState: StateFlow<FocusZoneUiState> =
        combine(
            repository.allTasks,
            _selectedCategory,
            _allCategories,
            _isShowingInbox,
            _internalState // Lắng nghe các thay đổi trạng thái nội bộ (ví dụ: dialog)
        ) { allTasks, selectedCategory, categories, isShowingInbox, internalState ->

            // Bước 1: Phân tách toàn bộ công việc thành hai nhóm: INBOX và TODO.
            val inboxTasks = allTasks.filter { it.status == "INBOX" }
            val todoTasks = allTasks.filter { it.status == "TODO" }

            // Bước 2: Từ nhóm TODO, lọc ra những công việc thuộc Focus Zone.
            val focusZoneTodoTasks = filterFocusZoneTasks(todoTasks)

            // Bước 3: Áp dụng bộ lọc theo phân loại cho cả hai danh sách.
            val filteredInbox = filterTasksByCategory(inboxTasks, selectedCategory)
            val filteredFocus = filterTasksByCategory(focusZoneTodoTasks, selectedCategory)

            // Bước 4: Chuyển đổi các đối tượng Task thành TaskDisplayInfo.
            val inboxDisplayInfos = convertToDisplayInfo(filteredInbox)
            val focusDisplayInfos = convertToDisplayInfo(filteredFocus)

            // Bước 5: Tạo đối tượng UiState cuối cùng.
            FocusZoneUiState(
                inboxTasks = inboxDisplayInfos,
                focusTasks = focusDisplayInfos,
                isShowingInbox = isShowingInbox,
                categories = listOf("Tất cả") + categories.sorted(),
                selectedCategory = selectedCategory,
                showManageCategoriesDialog = internalState.showManageCategoriesDialog,
                newCategoryName = internalState.newCategoryName,
                newCategoryError = internalState.newCategoryError
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), FocusZoneUiState())

    //endregion


    //region 4. USER ACTIONS - CÁC HÀM CÔNG KHAI MÀ UI SẼ GỌI

    /** Được gọi khi người dùng chọn một phân loại khác từ dropdown. */
    fun selectCategory(category: String) {
        _selectedCategory.value = category
    }

    /** Chuyển đổi giữa chế độ xem INBOX và Focus Zone. */
    fun toggleInboxView(showInbox: Boolean) {
        _isShowingInbox.value = showInbox
    }

    /** Mở hoặc đóng dialog "Quản lý Phân loại". */
    fun showManageCategoriesDialog(show: Boolean) {
        // Khi mở, reset các trường nhập liệu để đảm bảo dialog luôn sạch sẽ.
        _internalState.update { it.copy(
            showManageCategoriesDialog = show,
            newCategoryName = "",
            newCategoryError = null
        ) }
    }

    /** Cập nhật tên phân loại mới đang được nhập trong dialog. */
    fun onNewCategoryNameChange(name: String) {
        val error = if (name.isNotBlank() && _allCategories.value.any { it.equals(name, ignoreCase = true) }) {
            "Phân loại này đã tồn tại."
        } else null
        _internalState.update { it.copy(newCategoryName = name, newCategoryError = error) }
    }

    /** Lưu phân loại mới vào cơ sở dữ liệu. */
    fun saveNewCategory() {
        val newName = _internalState.value.newCategoryName.trim()
        if (newName.isBlank() || _internalState.value.newCategoryError != null) return

        viewModelScope.launch {
            repository.insertCategory(Category(name = newName))
            // Reset trường nhập liệu sau khi thêm thành công.
            _internalState.update { it.copy(newCategoryName = "", newCategoryError = null) }
        }
    }

    /**
     * Xóa một phân loại và chuyển các task liên quan sang mục "Cá nhân".
     * @param categoryName Tên phân loại cần xóa.
     */
    fun deleteCategory(categoryName: String) {
        viewModelScope.launch {
            val allTasks = repository.allTasks.first()
            val tasksToUpdate = allTasks.filter { it.category == categoryName }

            // Đảm bảo phân loại "Cá nhân" tồn tại trước khi gán.
            if (!_allCategories.value.contains("Cá nhân")) {
                repository.insertCategory(Category(name = "Cá nhân"))
            }
            repository.updateCategoryForTasks(tasksToUpdate, "Cá nhân")
            repository.deleteCategory(Category(name = categoryName))

            // Nếu phân loại đang được chọn để lọc bị xóa, quay về bộ lọc "Tất cả".
            if (_selectedCategory.value == categoryName) {
                _selectedCategory.value = "Tất cả"
            }
        }
    }

    //endregion


    //region 5. PRIVATE HELPERS - CÁC HÀM HỖ TRỢ LOGIC

    /** Lọc ra danh sách các công việc thuộc Focus Zone. */
    private fun filterFocusZoneTasks(tasks: List<Task>): List<Task> {
        val fortyEightHoursInMillis = 48 * 60 * 60 * 1000L
        val currentTime = System.currentTimeMillis()
        return tasks.filter { task ->
            task.isHighImpact && (task.deadline - currentTime) <= fortyEightHoursInMillis
        }.sortedBy { it.deadline }
    }

    /** Lọc danh sách công việc theo một phân loại cụ thể. */
    private fun filterTasksByCategory(tasks: List<Task>, category: String): List<Task> {
        return if (category == "Tất cả") tasks else tasks.filter { it.category == category }
    }

    /** Chuyển đổi một danh sách Task thành danh sách TaskDisplayInfo. */
    private fun convertToDisplayInfo(tasks: List<Task>): List<TaskDisplayInfo> {
        return tasks.map { task ->
            task.toDisplayInfo(
                warningColor = Color(0xFFFFC107),
                errorColor = Color(0xFFD32F2F),
                starIcon = Icons.Filled.Star,
                fireIcon = Icons.Filled.LocalFireDepartment
            )
        }
    }
    //endregion
}