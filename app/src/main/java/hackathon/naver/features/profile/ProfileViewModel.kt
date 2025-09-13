package hackathon.naver.features.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import hackathon.naver.data.repository.TaskRepository
import hackathon.naver.data.local.entity.Task
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.util.Calendar

/**
 * Lớp dữ liệu (data class) đại diện cho trạng thái của màn hình Hồ sơ (Profile).
 *
 * @param procrastinationCoefficient Hệ số trì hoãn, một chỉ số đo lường mức độ hoàn thành công việc
 *                                   so với thời gian dự kiến.
 * @param tasksCompletedThisWeek Tổng số công việc đã được hoàn thành trong tuần này.
 */
data class ProfileUiState(
    val procrastinationCoefficient: Float = 0f,
    val tasksCompletedThisWeek: Int = 0
)

/**
 * ViewModel quản lý logic và trạng thái cho màn hình Hồ sơ.
 * Nó tính toán các số liệu thống kê dựa trên lịch sử công việc của người dùng.
 *
 * @param repository Nguồn cung cấp dữ liệu về các công việc.
 */
class ProfileViewModel(private val repository: TaskRepository) : ViewModel() {

    //region 1. HÀM HỖ TRỢ TÍNH TOÁN (PRIVATE HELPERS)

    /**
     * Tính toán "Hệ số Trì hoãn" trung bình.
     * Hệ số này được định nghĩa là (thời gian thực tế / thời gian dự kiến).
     * - Giá trị ~1.0: Hoàn thành đúng dự kiến.
     * - Giá trị > 1.0: Mất nhiều thời gian hơn dự kiến (trì hoãn).
     * - Giá trị < 1.0: Hoàn thành nhanh hơn dự kiến.
     *
     * @param tasks Danh sách các công việc đã hoàn thành.
     * @return Hệ số trì hoãn trung bình dưới dạng Float.
     */
    private fun calculateProcrastinationCoefficient(tasks: List<Task>): Float {
        // Chỉ xét các công việc có đủ dữ liệu: thời gian thực tế và thời gian dự kiến > 0.
        val validTasks = tasks.filter { it.actualTime != null && it.estimatedTime > 0 }
        if (validTasks.isEmpty()) return 0f

        // Tính tổng hệ số của tất cả các công việc hợp lệ.
        val coefficientSum = validTasks.sumOf { (it.actualTime!!.toFloat() / it.estimatedTime.toFloat()).toDouble() }

        // Trả về giá trị trung bình.
        return (coefficientSum / validTasks.size).toFloat()
    }

    /**
     * Đếm số lượng công việc được hoàn thành trong tuần hiện tại.
     *
     * @param tasks Danh sách các công việc đã hoàn thành.
     * @return Tổng số công việc.
     */
    private fun countTasksCompletedThisWeek(tasks: List<Task>): Int {
        val calendar = Calendar.getInstance()

        // Bước 1: Xác định thời điểm bắt đầu của tuần này.
        // `calendar.firstDayOfWeek` sẽ là Chủ Nhật hoặc Thứ Hai tùy theo cài đặt khu vực (Locale).
        calendar.set(Calendar.DAY_OF_WEEK, calendar.firstDayOfWeek)
        // Đặt thời gian về 00:00:00 của ngày đầu tuần đó.
        calendar.set(Calendar.HOUR_OF_DAY, 0)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)
        val startOfWeekMillis = calendar.timeInMillis

        // Bước 2: Đếm các công việc có thời điểm hoàn thành (ở đây đang dùng deadline)
        // nằm trong khoảng từ đầu tuần đến hiện tại.
        // Ghi chú: Logic này giả định 'deadline' là thời điểm hoàn thành.
        // Sẽ chính xác hơn nếu sử dụng một trường 'completedAt'.
        return tasks.count { task ->
            task.deadline >= startOfWeekMillis
        }
    }

    //endregion


    //region 2. UI STATE - KẾT HỢP DỮ LIỆU

    /**
     * [PUBLIC] StateFlow chính cho UI.
     * Lắng nghe sự thay đổi của danh sách công việc, lọc ra các công việc đã hoàn thành,
     * sau đó sử dụng các hàm hỗ trợ để tính toán và tạo ra `ProfileUiState` mới.
     */
    val uiState: StateFlow<ProfileUiState> = repository.allTasks
        .map { allTasks ->
            // Lọc ra danh sách các công việc đã hoàn thành để tính toán.
            val completedTasks = allTasks.filter { it.status == "DONE" }

            // Gọi các hàm tính toán và tạo state mới.
            ProfileUiState(
                procrastinationCoefficient = calculateProcrastinationCoefficient(completedTasks),
                tasksCompletedThisWeek = countTasksCompletedThisWeek(completedTasks)
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = ProfileUiState() // Cung cấp giá trị ban đầu
        )

    //endregion
}