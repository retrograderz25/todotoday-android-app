// Vị trí: features/focus_zone/FocusZoneViewModel.kt

package hackathon.naver.features.focus_zone

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import hackathon.naver.data.local.entity.Category
import hackathon.naver.data.local.entity.Task
import hackathon.naver.data.repository.TaskRepository
import hackathon.naver.features.shared.TaskDisplayInfo
import hackathon.naver.features.shared.toDisplayInfo
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Star
import androidx.compose.ui.graphics.Color

data class FocusZoneUiState(
    val tasks: List<TaskDisplayInfo> = emptyList(),
    val categories: List<String> = emptyList(),
    val selectedCategory: String = "Tất cả",
    val showAddCategoryDialog: Boolean = false,
    val newCategoryName: String = "",
    val newCategoryError: String? = null
)

class FocusZoneViewModel(private val repository: TaskRepository) : ViewModel() {

    // --- State cho các luồng dữ liệu gốc ---
    private val _selectedCategory = MutableStateFlow("Tất cả")
    private val _allCategories: StateFlow<List<String>> = repository.allCategories
        .map { cats -> cats.map { it.name } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // --- State cho trạng thái của Dialog ---
    private val _dialogState = MutableStateFlow(DialogState())

    // --- Luồng dữ liệu cuối cùng cho UI ---
    val uiState: StateFlow<FocusZoneUiState> =
        combine(
            repository.allTasks, // Lấy tasks gốc
            _selectedCategory,
            _allCategories,
            _dialogState
        ) { allTasks, selectedCategory, categories, dialogState ->

            // Lọc ra các task cho Focus Zone
            val focusZoneTasks = filterFocusZoneTasks(allTasks)

            // Lọc tiếp theo category đã chọn
            val filteredTasks = filterTasksByCategory(focusZoneTasks, selectedCategory)

            // Chuyển đổi sang DisplayInfo
            val displayInfos = convertToDisplayInfo(filteredTasks)

            // Tạo state cuối cùng
            FocusZoneUiState(
                tasks = displayInfos,
                categories = listOf("Tất cả") + categories.sorted(),
                selectedCategory = selectedCategory,
                showAddCategoryDialog = dialogState.showDialog,
                newCategoryName = dialogState.categoryName,
                newCategoryError = dialogState.error
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), FocusZoneUiState())

    // --- Các hàm private để xử lý logic ---
    private fun filterFocusZoneTasks(tasks: List<Task>): List<Task> {
        val fortyEightHoursInMillis = 48 * 60 * 60 * 1000L
        val currentTime = System.currentTimeMillis()
        return tasks.filter { task ->
            task.isHighImpact && (task.deadline - currentTime) <= fortyEightHoursInMillis && task.status != "DONE"
        }.sortedBy { it.deadline }
    }

    private fun filterTasksByCategory(tasks: List<Task>, category: String): List<Task> {
        return if (category == "Tất cả") tasks else tasks.filter { it.category == category }
    }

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

    // --- Các hàm public để UI gọi ---
    fun selectCategory(category: String) {
        _selectedCategory.value = category
    }

    fun onNewCategoryNameChange(name: String) {
        val error = if (name.isNotBlank() && _allCategories.value.any { it.equals(name, ignoreCase = true) }) {
            "Phân loại này đã tồn tại."
        } else null
        _dialogState.update { it.copy(categoryName = name, error = error) }
    }

    fun showAddCategoryDialog(show: Boolean) {
        _dialogState.value = DialogState(showDialog = show)
    }

    fun saveNewCategory() {
        val newName = _dialogState.value.categoryName.trim()
        if (newName.isBlank() || _dialogState.value.error != null) return

        viewModelScope.launch {
            repository.insertCategory(Category(name = newName))
            showAddCategoryDialog(false)
        }
    }
}

// Data class riêng để quản lý trạng thái của dialog cho gọn gàng
private data class DialogState(
    val showDialog: Boolean = false,
    val categoryName: String = "",
    val error: String? = null
)