package hackathon.naver.features.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import hackathon.naver.data.repository.TaskRepository

/**
 * Một lớp Factory (nhà máy) chịu trách nhiệm cho việc khởi tạo `SearchViewModel`.
 *
 * Việc sử dụng Factory là bắt buộc vì `SearchViewModel` có một tham số phụ thuộc (dependency)
 * là `TaskRepository` trong hàm khởi tạo (constructor), cần được cung cấp khi tạo ViewModel.
 *
 * @param repository Thể hiện của TaskRepository sẽ được inject vào SearchViewModel.
 */
class SearchViewModelFactory(private val repository: TaskRepository) : ViewModelProvider.Factory {

    /**
     * Phương thức này được hệ thống ViewModel của Android gọi khi cần tạo một thể hiện mới
     * của `SearchViewModel`.
     *
     * @param modelClass Lớp của ViewModel cần được tạo.
     * @return Một thể hiện mới của `SearchViewModel`.
     * @throws IllegalArgumentException nếu `modelClass` không phải là `SearchViewModel`.
     */
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        // Kiểm tra xem lớp ViewModel được yêu cầu có phải là SearchViewModel hay không.
        if (modelClass.isAssignableFrom(SearchViewModel::class.java)) {
            // Nếu đúng, tạo một thể hiện mới của SearchViewModel, truyền repository vào.
            return SearchViewModel(repository) as T
        }
        // Nếu không, ném ra ngoại lệ để báo hiệu rằng Factory này không thể tạo loại ViewModel được yêu cầu.
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}