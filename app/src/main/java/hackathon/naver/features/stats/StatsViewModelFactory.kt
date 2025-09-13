package hackathon.naver.features.stats

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import hackathon.naver.data.repository.TaskRepository

/**
 * Một lớp Factory (nhà máy) chịu trách nhiệm cho việc khởi tạo `StatsViewModel`.
 *
 * Việc sử dụng Factory là cần thiết vì `StatsViewModel` yêu cầu một `TaskRepository`
 * trong hàm khởi tạo (constructor), và chúng ta cần cung cấp thể hiện (instance) này
 * một cách thủ công cho hệ thống ViewModel của Android.
 *
 * @param repository Thể hiện của TaskRepository sẽ được inject vào StatsViewModel.
 */
class StatsViewModelFactory(private val repository: TaskRepository) : ViewModelProvider.Factory {

    /**
     * Phương thức này được hệ thống gọi khi một thể hiện của `StatsViewModel` được yêu cầu.
     *
     * @param modelClass Lớp của ViewModel cần được tạo, trong trường hợp này phải là `StatsViewModel::class.java`.
     * @return Một thể hiện mới của `StatsViewModel`.
     * @throws IllegalArgumentException nếu `modelClass` không phải là `StatsViewModel`.
     */
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        // Kiểm tra xem lớp ViewModel được yêu cầu có phải là StatsViewModel hay không.
        if (modelClass.isAssignableFrom(StatsViewModel::class.java)) {
            // Nếu đúng, tạo một thể hiện mới của StatsViewModel, truyền repository vào,
            // và ép kiểu về kiểu T một cách an toàn.
            return StatsViewModel(repository) as T
        }
        // Nếu không, ném ra một ngoại lệ để báo rằng Factory này không thể xử lý
        // việc tạo loại ViewModel được yêu-cầu.
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}