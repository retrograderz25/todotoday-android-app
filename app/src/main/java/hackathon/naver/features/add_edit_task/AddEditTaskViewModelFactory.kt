package hackathon.naver.features.add_edit_task

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import hackathon.naver.data.repository.TaskRepository

/**
 * Lớp Factory (nhà máy) chịu trách nhiệm khởi tạo `AddEditTaskViewModel`.
 *
 * Việc sử dụng một Factory là bắt buộc khi ViewModel có các tham số phụ thuộc (dependencies)
 * trong hàm khởi tạo của nó. Android Framework cần một cách chuẩn hóa để tạo ra ViewModel
 * mà không cần biết chi tiết về các phụ thuộc đó.
 *
 * @param repository Thể hiện của `TaskRepository` sẽ được cung cấp (inject) vào ViewModel.
 * @param context `Context` của ứng dụng, cần thiết cho các tác vụ như lên lịch thông báo với WorkManager.
 */
class AddEditTaskViewModelFactory(
    private val repository: TaskRepository,
    private val context: Context
) : ViewModelProvider.Factory {

    /**
     * Phương thức này được hệ thống gọi khi một thể hiện của `AddEditTaskViewModel` được yêu cầu.
     * Nó sẽ tạo và trả về một instance mới của ViewModel với các phụ thuộc đã được cung cấp.
     *
     * @param modelClass Lớp của ViewModel cần được tạo.
     * @return Một thể hiện mới của `AddEditTaskViewModel`.
     * @throws IllegalArgumentException nếu `modelClass` không phải là `AddEditTaskViewModel::class.java`.
     */
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(AddEditTaskViewModel::class.java)) {
            // Nếu đúng là lớp ViewModel ta cần, khởi tạo nó với các phụ thuộc
            return AddEditTaskViewModel(repository, context) as T
        }
        // Nếu không, ném ra một ngoại lệ để báo lỗi
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}