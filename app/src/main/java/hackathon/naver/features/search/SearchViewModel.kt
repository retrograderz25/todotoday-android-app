package hackathon.naver.features.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import hackathon.naver.data.local.entity.Task
import hackathon.naver.data.repository.TaskRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

// =================================================================================
// ĐỊNH NGHĨA STATE
// =================================================================================

/**
 * Lớp dữ liệu đại diện cho toàn bộ trạng thái của màn hình Tìm kiếm.
 *
 * @param keyword Từ khóa người dùng nhập để tìm kiếm.
 * @param startDate Mốc thời gian bắt đầu để lọc (dưới dạng timestamp).
 * @param endDate Mốc thời gian kết thúc để lọc (dưới dạng timestamp).
 * @param availableCategories Danh sách tất cả các danh mục có sẵn để hiển thị.
 * @param selectedCategories Tập hợp (Set) các danh mục đang được chọn để lọc.
 * @param searchResults Danh sách các công việc là kết quả của lần tìm kiếm cuối cùng.
 * @param isLoading `true` nếu quá trình tìm kiếm đang diễn ra.
 * @param searchPerformed `true` nếu người dùng đã thực hiện tìm kiếm ít nhất một lần.
 * @param showStartDatePicker `true` nếu dialog chọn ngày bắt đầu đang hiển thị.
 * @param showEndDatePicker `true` nếu dialog chọn ngày kết thúc đang hiển thị.
 */
data class SearchUiState(
    // --- Trạng thái các bộ lọc ---
    val keyword: String = "",
    val startDate: Long? = null,
    val endDate: Long? = null,
    val availableCategories: List<String> = emptyList(),
    val selectedCategories: Set<String> = emptySet(),

    // --- Trạng thái kết quả ---
    val searchResults: List<Task> = emptyList(),
    val isLoading: Boolean = false,
    val searchPerformed: Boolean = false,

    // --- Trạng thái dialog ---
    val showStartDatePicker: Boolean = false,
    val showEndDatePicker: Boolean = false
)

// =================================================================================
// VIEWMODEL
// =================================================================================

class SearchViewModel(private val repository: TaskRepository) : ViewModel() {

    //region 1. State Management & Initialization
    // ---------------------------------------------------------------------------------

    private val _uiState = MutableStateFlow(SearchUiState())
    val uiState: StateFlow<SearchUiState> = _uiState.asStateFlow()

    init {
        // Tải danh sách các danh mục có sẵn ngay khi ViewModel được khởi tạo.
        viewModelScope.launch {
            repository.allCategories.collect { categories ->
                _uiState.update { it.copy(availableCategories = categories.map { c -> c.name }) }
            }
        }
    }

    //endregion

    //region 2. User Actions
    // ---------------------------------------------------------------------------------

    /** Thực hiện truy vấn tìm kiếm tới repository với các bộ lọc hiện tại. */
    fun performSearch() = viewModelScope.launch {
        _uiState.update { it.copy(isLoading = true, searchPerformed = true) }
        val state = _uiState.value
        val results = repository.searchTasks(
            keyword = state.keyword,
            startDate = state.startDate,
            endDate = state.endDate,
            categories = state.selectedCategories.toList()
        )
        _uiState.update { it.copy(searchResults = results, isLoading = false) }
    }

    /** Xóa tất cả các bộ lọc đã chọn và đặt lại trạng thái tìm kiếm. */
    fun clearFilters() {
        _uiState.update {
            // Giữ lại danh sách các danh mục đã tải, reset các trường khác.
            SearchUiState(availableCategories = it.availableCategories)
        }
    }

    //endregion

    //region 3. Filter Update Handlers
    // ---------------------------------------------------------------------------------

    fun onKeywordChange(newKeyword: String) {
        _uiState.update { it.copy(keyword = newKeyword) }
    }

    fun onStartDateSelected(dateMillis: Long?) {
        _uiState.update { it.copy(startDate = dateMillis, showStartDatePicker = false) }
    }

    fun onEndDateSelected(dateMillis: Long?) {
        _uiState.update { it.copy(endDate = dateMillis, showEndDatePicker = false) }
    }

    fun onCategorySelected(category: String) {
        _uiState.update { state ->
            val newSelected = state.selectedCategories.toMutableSet().apply {
                if (contains(category)) remove(category) else add(category)
            }
            state.copy(selectedCategories = newSelected)
        }
    }

    fun onSelectAllCategories() {
        _uiState.update { state ->
            val allCategories = state.availableCategories
            val newSelected = if (state.selectedCategories.containsAll(allCategories)) {
                emptySet() // Nếu tất cả đã được chọn -> bỏ chọn tất cả
            } else {
                allCategories.toSet() // Ngược lại -> chọn tất cả
            }
            state.copy(selectedCategories = newSelected)
        }
    }

    //endregion

    //region 4. Dialog Visibility Handlers
    // ---------------------------------------------------------------------------------

    fun showStartDatePicker(show: Boolean) {
        _uiState.update { it.copy(showStartDatePicker = show) }
    }

    fun showEndDatePicker(show: Boolean) {
        _uiState.update { it.copy(showEndDatePicker = show) }
    }

    //endregion
}