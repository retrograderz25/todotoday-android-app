package hackathon.naver.features.all_tasks

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import hackathon.naver.data.repository.TaskRepository

/**
 * Một lớp Factory (nhà máy) chịu trách nhiệm cho việc khởi tạo và cung cấp một thể hiện (instance)
 * của `AllTasksViewModel`.
 *
 * Mẫu thiết kế Factory là bắt buộc khi ViewModel có các tham số trong hàm khởi tạo (constructor),
 * trong trường hợp này là `TaskRepository`. Nó cho phép hệ thống Android biết cách tạo ViewModel
 * của bạn một cách chính xác.
 *
 * @param repository Thể hiện của TaskRepository cần được truyền vào cho AllTasksViewModel.
 */
class AllTasksViewModelFactory(private val repository: TaskRepository) : ViewModelProvider.Factory {

    /**
     * Phương thức này được hệ thống gọi khi cần tạo một ViewModel mới.
     *
     * @param modelClass Lớp của ViewModel cần được tạo.
     * @return Một thể hiện của ViewModel được yêu cầu.
     * @throws IllegalArgumentException nếu `modelClass` không phải là `AllTasksViewModel` hoặc lớp con của nó.
     */
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        // Kiểm tra xem lớp được yêu cầu có phải là AllTasksViewModel hay không.
        if (modelClass.isAssignableFrom(AllTasksViewModel::class.java)) {
            // Nếu đúng, tạo một AllTasksViewModel mới và truyền repository vào,
            // sau đó ép kiểu về kiểu T.
            return AllTasksViewModel(repository) as T
        }
        // Nếu không, ném ra một ngoại lệ để báo hiệu rằng Factory này không thể tạo
        // loại ViewModel được yêu cầu.
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}