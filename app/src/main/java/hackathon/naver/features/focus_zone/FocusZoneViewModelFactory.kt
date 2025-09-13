package hackathon.naver.features.focus_zone

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import hackathon.naver.data.repository.TaskRepository

/**
 * Một lớp Factory (nhà máy) chịu trách nhiệm cho việc khởi tạo `FocusZoneViewModel`.
 *
 * Việc sử dụng Factory là cần thiết vì `FocusZoneViewModel` yêu cầu một `TaskRepository`
 * trong hàm khởi tạo (constructor), và chúng ta cần cung cấp thể hiện (instance) này
 * một cách thủ công cho hệ thống ViewModel của Android.
 *
 * @param repository Thể hiện của TaskRepository sẽ được inject vào FocusZoneViewModel.
 */
class FocusZoneViewModelFactory(private val repository: TaskRepository) : ViewModelProvider.Factory {

    /**
     * Phương thức này được hệ thống gọi khi một thể hiện của `FocusZoneViewModel` được yêu cầu.
     *
     * @param modelClass Lớp của ViewModel cần được tạo, trong trường hợp này phải là `FocusZoneViewModel::class.java`.
     * @return Một thể hiện mới của `FocusZoneViewModel`.
     * @throws IllegalArgumentException nếu `modelClass` không phải là `FocusZoneViewModel`.
     */
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        // Kiểm tra xem lớp ViewModel được yêu cầu có phải là FocusZoneViewModel hay không.
        if (modelClass.isAssignableFrom(FocusZoneViewModel::class.java)) {
            // Nếu đúng, tạo một thể hiện mới của FocusZoneViewModel, truyền repository vào,
            // và ép kiểu về kiểu T một cách an toàn.
            return FocusZoneViewModel(repository) as T
        }
        // Nếu không, ném ra một ngoại lệ để báo rằng Factory này không thể xử lý
        // việc tạo loại ViewModel được yêu cầu.
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}