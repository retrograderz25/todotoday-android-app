package hackathon.naver.features.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import hackathon.naver.data.repository.TaskRepository

/**
 * Lớp Factory (nhà máy) chịu trách nhiệm khởi tạo `SearchViewModel`.
 *
 * Việc sử dụng một Factory là bắt buộc khi ViewModel có các tham số phụ thuộc (dependencies)
 * trong hàm khởi tạo của nó. Android Framework cần một cách chuẩn hóa để tạo ra ViewModel
 * mà không cần biết chi tiết về các phụ thuộc đó.
 *
 * @param repository Thể hiện của `TaskRepository` sẽ được cung cấp (inject) vào ViewModel.
 */
class SearchViewModelFactory(
    private val repository: TaskRepository
) : ViewModelProvider.Factory {

    /**
     * Phương thức này được hệ thống gọi khi một thể hiện của `SearchViewModel` được yêu cầu.
     * Nó sẽ tạo và trả về một instance mới của ViewModel với các phụ thuộc đã được cung cấp.
     *
     * @param modelClass Lớp của ViewModel cần được tạo.
     * @return Một thể hiện mới của `SearchViewModel`.
     * @throws IllegalArgumentException nếu `modelClass` không phải là `SearchViewModel::class.java`.
     */
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(SearchViewModel::class.java)) {
            // Nếu đúng là lớp ViewModel ta cần, khởi tạo nó với phụ thuộc là repository
            return SearchViewModel(repository) as T
        }
        // Nếu không, ném ra một ngoại lệ để báo lỗi
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}