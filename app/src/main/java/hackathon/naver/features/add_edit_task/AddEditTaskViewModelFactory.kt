package hackathon.naver.features.add_edit_task

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import hackathon.naver.data.repository.TaskRepository

/**
 * Một lớp Factory (nhà máy) chịu trách nhiệm cho việc khởi tạo `AddEditTaskViewModel`.
 *
 * Việc sử dụng Factory là cần thiết vì `AddEditTaskViewModel` yêu cầu các tham số phụ thuộc
 * (dependencies) là `TaskRepository` và `Context` trong hàm khởi tạo của nó.
 *
 * @param repository Thể hiện của TaskRepository sẽ được inject vào ViewModel.
 * @param context Context của ứng dụng, cần thiết để sử dụng WorkManager cho việc lên lịch thông báo.
 */
class AddEditTaskViewModelFactory(
    private val repository: TaskRepository,
    private val context: Context
) : ViewModelProvider.Factory {

    /**
     * Phương thức này được hệ thống gọi khi một thể hiện của `AddEditTaskViewModel` được yêu cầu.
     *
     * @param modelClass Lớp của ViewModel cần được tạo.
     * @return Một thể hiện mới của `AddEditTaskViewModel`.
     * @throws IllegalArgumentException nếu `modelClass` không phải là `AddEditTaskViewModel`.
     */
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(AddEditTaskViewModel::class.java)) {
            return AddEditTaskViewModel(repository, context) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}