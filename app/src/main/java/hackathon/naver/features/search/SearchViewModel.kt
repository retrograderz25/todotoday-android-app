package hackathon.naver.features.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import hackathon.naver.data.local.entity.Task
import hackathon.naver.data.repository.TaskRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class SearchUiState(
    // Trạng thái các bộ lọc
    val keyword: String = "",
    val startDate: Long? = null,
    val endDate: Long? = null,
    val availableCategories: List<String> = emptyList(),
    val selectedCategories: Set<String> = emptySet(),

    // Trạng thái kết quả
    val searchResults: List<Task> = emptyList(),
    val isLoading: Boolean = false,
    val searchPerformed: Boolean = false, // Để biết đã thực hiện tìm kiếm lần nào chưa

    // Trạng thái dialog
    val showStartDatePicker: Boolean = false,
    val showEndDatePicker: Boolean = false
)

class SearchViewModel(private val repository: TaskRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(SearchUiState())
    val uiState: StateFlow<SearchUiState> = _uiState.asStateFlow()

    init {
        // Lấy danh sách các category có sẵn khi ViewModel được tạo
        viewModelScope.launch {
            repository.allCategories.collect { categories ->
                _uiState.update { it.copy(availableCategories = categories.map { c -> c.name }) }
            }
        }
    }

    // --- Các hàm cập nhật bộ lọc ---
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
        val currentSelected = _uiState.value.selectedCategories.toMutableSet()
        if (currentSelected.contains(category)) {
            currentSelected.remove(category)
        } else {
            currentSelected.add(category)
        }
        _uiState.update { it.copy(selectedCategories = currentSelected) }
    }

    fun showStartDatePicker(show: Boolean) {
        _uiState.update { it.copy(showStartDatePicker = show) }
    }

    fun showEndDatePicker(show: Boolean) {
        _uiState.update { it.copy(showEndDatePicker = show) }
    }

    // --- Các hành động chính ---
    fun performSearch() {
        viewModelScope.launch {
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
    }

    fun clearFilters() {
        _uiState.value = SearchUiState(
            availableCategories = _uiState.value.availableCategories // Giữ lại danh sách category
        )
    }
}