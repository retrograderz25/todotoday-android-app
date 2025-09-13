package hackathon.naver.features.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import hackathon.naver.data.local.entity.Task
import hackathon.naver.data.repository.TaskRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

//region 1. UI STATE DEFINITION

/**
 * Lớp dữ liệu (data class) đại diện cho toàn bộ trạng thái của màn hình Tìm kiếm.
 *
 * @param keyword Từ khóa người dùng nhập để tìm kiếm.
 * @param startDate Mốc thời gian bắt đầu để lọc (dưới dạng timestamp).
 * @param endDate Mốc thời gian kết thúc để lọc (dưới dạng timestamp).
 * @param availableCategories Danh sách tất cả các phân loại có sẵn để hiển thị.
 * @param selectedCategories Tập hợp (Set) các phân loại đang được chọn để lọc.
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

//endregion


class SearchViewModel(private val repository: TaskRepository) : ViewModel() {

    //region 2. STATE & INITIALIZATION

    private val _uiState = MutableStateFlow(SearchUiState())
    val uiState: StateFlow<SearchUiState> = _uiState.asStateFlow()

    init {
        // Tải danh sách các phân loại có sẵn ngay khi ViewModel được khởi tạo.
        viewModelScope.launch {
            repository.allCategories.collect { categories ->
                _uiState.update { it.copy(availableCategories = categories.map { c -> c.name }) }
            }
        }
    }

    //endregion


    //region 3. FILTER UPDATE HANDLERS (Xử lý cập nhật bộ lọc)

    /** Cập nhật từ khóa tìm kiếm. */
    fun onKeywordChange(newKeyword: String) {
        _uiState.update { it.copy(keyword = newKeyword) }
    }

    /** Cập nhật ngày bắt đầu sau khi người dùng chọn từ DatePicker. */
    fun onStartDateSelected(dateMillis: Long?) {
        // Cập nhật ngày và tự động ẩn DatePicker.
        _uiState.update { it.copy(startDate = dateMillis, showStartDatePicker = false) }
    }

    /** Cập nhật ngày kết thúc sau khi người dùng chọn từ DatePicker. */
    fun onEndDateSelected(dateMillis: Long?) {
        // Cập nhật ngày và tự động ẩn DatePicker.
        _uiState.update { it.copy(endDate = dateMillis, showEndDatePicker = false) }
    }

    /** Xử lý việc chọn hoặc bỏ chọn một phân loại. */
    fun onCategorySelected(category: String) {
        val currentSelected = _uiState.value.selectedCategories.toMutableSet()
        if (currentSelected.contains(category)) {
            currentSelected.remove(category)
        } else {
            currentSelected.add(category)
        }
        _uiState.update { it.copy(selectedCategories = currentSelected) }
    }

    /**
     * Chọn hoặc bỏ chọn tất cả các phân loại.
     */
    fun onSelectAllCategories() {
        val allCategories = _uiState.value.availableCategories
        val currentSelected = _uiState.value.selectedCategories

        val areAllSelected = currentSelected.containsAll(allCategories)

        if (areAllSelected) {
            // Nếu tất cả đã được chọn -> bỏ chọn tất cả.
            _uiState.update { it.copy(selectedCategories = emptySet()) }
        } else {
            // Nếu chưa, hoặc chỉ một vài cái được chọn -> chọn tất cả.
            _uiState.update { it.copy(selectedCategories = allCategories.toSet()) }
        }
    }

    //endregion


    //region 4. DIALOG VISIBILITY HANDLERS

    /** Hiển thị hoặc ẩn dialog chọn ngày bắt đầu. */
    fun showStartDatePicker(show: Boolean) {
        _uiState.update { it.copy(showStartDatePicker = show) }
    }

    /** Hiển thị hoặc ẩn dialog chọn ngày kết thúc. */
    fun showEndDatePicker(show: Boolean) {
        _uiState.update { it.copy(showEndDatePicker = show) }
    }

    //endregion


    //region 5. CORE ACTIONS (Hành động chính)

    /**
     * Thực hiện truy vấn tìm kiếm tới repository với các bộ lọc hiện tại.
     */
    fun performSearch() {
        viewModelScope.launch {
            // Cập nhật trạng thái để UI hiển thị vòng xoay loading.
            _uiState.update { it.copy(isLoading = true, searchPerformed = true) }

            val state = _uiState.value
            val results = repository.searchTasks(
                keyword = state.keyword,
                startDate = state.startDate,
                endDate = state.endDate,
                categories = state.selectedCategories.toList()
            )

            // Cập nhật trạng thái với kết quả tìm kiếm và tắt loading.
            _uiState.update { it.copy(searchResults = results, isLoading = false) }
        }
    }

    /**
     * Xóa tất cả các bộ lọc đã chọn và đặt lại trạng thái tìm kiếm.
     */
    fun clearFilters() {
        _uiState.value = SearchUiState(
            // Giữ lại danh sách các phân loại có sẵn đã được tải từ trước.
            availableCategories = _uiState.value.availableCategories
        )
    }

    //endregion
}