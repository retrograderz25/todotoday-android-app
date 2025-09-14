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
import hackathon.naver.ui.theme.*
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

// =================================================================================
// ĐỊNH NGHĨA STATE
// =================================================================================

/**
 * Lớp dữ liệu đại diện cho toàn bộ trạng thái của màn hình Focus Zone.
 *
 * @param inboxTasks Danh sách các công việc ở trạng thái INBOX để hiển thị.
 * @param focusTasks Danh sách các công việc thuộc Focus Zone để hiển thị.
 * @param isShowingInbox `true` nếu người dùng đang xem danh sách INBOX, `false` nếu đang xem Focus Zone.
 * @param categories Danh sách tất cả các danh mục có sẵn để lọc.
 * @param selectedCategory Danh mục hiện tại đang được chọn để lọc.
 * @param showManageCategoriesDialog `true` nếu dialog "Quản lý Danh mục" đang hiển thị.
 * @param newCategoryName Tên của danh mục mới đang được nhập trong dialog.
 * @param newCategoryError Thông báo lỗi cho việc nhập tên danh mục mới (nếu có).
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

// =================================================================================
// VIEWMODEL
// =================================================================================

class FocusZoneViewModel(private val repository: TaskRepository) : ViewModel() {

    //region 1. Input State Flows (Các nguồn dữ liệu đầu vào)
    // ---------------------------------------------------------------------------------

    /** State: Lưu trữ danh mục đang được người dùng chọn. Mặc định là "Tất cả". */
    private val _selectedCategory = MutableStateFlow("Tất cả")

    /** State: Lấy và lưu trữ danh sách tên của tất cả các danh mục từ repository. */
    private val _allCategories: StateFlow<List<String>> = repository.allCategories
        .map { cats -> cats.map { it.name } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /** State: Quản lý việc người dùng đang muốn xem danh sách INBOX hay Focus Zone. */
    private val _isShowingInbox = MutableStateFlow(false)

    /** State riêng tư để quản lý các trạng thái con không liên quan trực tiếp đến dữ liệu, như trạng thái dialog. */
    private val _internalState = MutableStateFlow(FocusZoneUiState())

    //endregion

    //region 2. Public UI State Flow (Kết hợp các nguồn để tạo trạng thái cuối cùng)
    // ---------------------------------------------------------------------------------

    /**
     * [PUBLIC] StateFlow chính cho UI.
     * Sử dụng `combine` để lắng nghe sự thay đổi từ tất cả các nguồn dữ liệu (tasks, category được chọn, v.v.)
     * và tính toán lại `FocusZoneUiState` một cách tự động và hiệu quả.
     */
    val uiState: StateFlow<FocusZoneUiState> = combine(
        repository.allTasks,
        _selectedCategory,
        _allCategories,
        _isShowingInbox,
        _internalState
    ) { allTasks, selectedCategory, categories, isShowingInbox, internalState ->

        val (inboxTasks, todoTasks) = allTasks.partition { it.status == "INBOX" }
        val focusZoneTodoTasks = filterFocusZoneTasks(todoTasks)

        val filteredInbox = filterTasksByCategory(inboxTasks, selectedCategory)
        val filteredFocus = filterTasksByCategory(focusZoneTodoTasks, selectedCategory)

        val inboxDisplayInfos = convertToDisplayInfo(filteredInbox)
        val focusDisplayInfos = convertToDisplayInfo(filteredFocus)

        FocusZoneUiState(
            inboxTasks = inboxDisplayInfos,
            focusTasks = focusDisplayInfos,
            isShowingInbox = isShowingInbox,
            categories = listOf("Tất cả") + categories.sorted(),
            selectedCategory = selectedCategory,
            // Lấy các trạng thái của dialog từ `internalState`
            showManageCategoriesDialog = internalState.showManageCategoriesDialog,
            newCategoryName = internalState.newCategoryName,
            newCategoryError = internalState.newCategoryError
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), FocusZoneUiState())

    //endregion

    //region 3. User Actions
    // ---------------------------------------------------------------------------------

    /** Được gọi khi người dùng chọn một danh mục khác để lọc. */
    fun selectCategory(category: String) {
        _selectedCategory.value = category
    }

    /** Chuyển đổi giữa chế độ xem INBOX và Focus Zone. */
    fun toggleInboxView(showInbox: Boolean) {
        _isShowingInbox.value = showInbox
    }

    /** Mở hoặc đóng dialog "Quản lý Danh mục". */
    fun showManageCategoriesDialog(show: Boolean) {
        _internalState.update {
            it.copy(
                showManageCategoriesDialog = show,
                newCategoryName = "", // Reset các trường khi mở dialog
                newCategoryError = null
            )
        }
    }

    /** Cập nhật tên danh mục mới khi người dùng nhập trong dialog. */
    fun onNewCategoryNameChange(name: String) {
        val error = if (name.isNotBlank() && _allCategories.value.any { it.equals(name, ignoreCase = true) }) {
            "Phân loại này đã tồn tại."
        } else null
        _internalState.update { it.copy(newCategoryName = name, newCategoryError = error) }
    }

    /** Lưu danh mục mới vào cơ sở dữ liệu. */
    fun saveNewCategory() {
        val newName = _internalState.value.newCategoryName.trim()
        if (newName.isBlank() || _internalState.value.newCategoryError != null) return

        viewModelScope.launch {
            repository.insertCategory(Category(name = newName))
            _internalState.update { it.copy(newCategoryName = "", newCategoryError = null) }
        }
    }

    /** Xóa một danh mục và chuyển các task liên quan sang mục "Cá nhân". */
    fun deleteCategory(categoryName: String) = viewModelScope.launch {
        // Nếu danh mục đang được chọn để lọc bị xóa, quay về bộ lọc "Tất cả".
        if (_selectedCategory.value == categoryName) {
            _selectedCategory.value = "Tất cả"
        }

        val allTasks = repository.allTasks.first()
        val tasksToUpdate = allTasks.filter { it.category == categoryName }

        if (!_allCategories.value.contains("Cá nhân")) {
            repository.insertCategory(Category(name = "Cá nhân"))
        }
        repository.updateCategoryForTasks(tasksToUpdate, "Cá nhân")
        repository.deleteCategory(Category(name = categoryName))
    }

    //endregion

    //region 4. Private Helper Functions
    // ---------------------------------------------------------------------------------

    /** Lọc ra danh sách các công việc thuộc Focus Zone (ưu tiên cao và deadline trong 48h). */
    private fun filterFocusZoneTasks(tasks: List<Task>): List<Task> {
        val fortyEightHoursInMillis = TimeUnit.HOURS.toMillis(48)
        return tasks.filter { task ->
            task.isHighImpact && (task.deadline - System.currentTimeMillis()) <= fortyEightHoursInMillis
        }.sortedBy { it.deadline }
    }

    /** Lọc danh sách công việc theo một danh mục cụ thể. */
    private fun filterTasksByCategory(tasks: List<Task>, category: String): List<Task> {
        return if (category == "Tất cả") tasks else tasks.filter { it.category == category }
    }

    /** Chuyển đổi một danh sách Task thành danh sách TaskDisplayInfo. */
    private fun convertToDisplayInfo(tasks: List<Task>): List<TaskDisplayInfo> {
        // Màu sắc hardcode ở đây vì chúng là một phần của logic nghiệp vụ của màn hình này,
        // không phải là màu chung của theme.
        return tasks.map { task ->
            task.toDisplayInfo(
                warningColor = AccentYellow, // AccentYellow
                errorColor = ErrorRed,   // ErrorRed
                starIcon = Icons.Filled.Star,
                fireIcon = Icons.Filled.LocalFireDepartment
            )
        }
    }

    //endregion
}