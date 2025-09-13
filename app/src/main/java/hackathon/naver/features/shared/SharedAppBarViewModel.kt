package hackathon.naver.features.shared

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import hackathon.naver.data.repository.TaskRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.util.Calendar

/**
 * Lớp dữ liệu (data class) đại diện cho trạng thái của AppBar dùng chung.
 * Chứa các thông tin tóm tắt về công việc để hiển thị nhanh cho người dùng.
 *
 * @param remainingToday Số công việc có hạn chót trong hôm nay và chưa hoàn thành.
 * @param completedToday Số công việc đã được hoàn thành trong hôm nay.
 * @param overdue Số công việc đã quá hạn chót và chưa hoàn thành.
 */
data class AppBarUiState(
    val remainingToday: Int = 0,
    val completedToday: Int = 0,
    val overdue: Int = 0
)

/**
 * ViewModel chịu trách nhiệm cung cấp dữ liệu cho AppBar được chia sẻ trên nhiều màn hình.
 * Nó lắng nghe sự thay đổi của toàn bộ danh sách công việc và tính toán ra `AppBarUiState`.
 *
 * @param repository Nguồn cung cấp dữ liệu về các công việc.
 */
class SharedAppBarViewModel(repository: TaskRepository) : ViewModel() {

    /**
     * Một StateFlow chứa trạng thái UI cho AppBar.
     * Nó sẽ tự động cập nhật mỗi khi danh sách công việc trong repository thay đổi.
     */
    val appBarUiState: StateFlow<AppBarUiState> = repository.allTasks
        .map { allTasks ->
            // --- BƯỚC 1: TÍNH TOÁN MỐC THỜI GIAN "HÔM NAY" ---

            // Lấy thời điểm đầu ngày hôm nay (00:00:00).
            // Quan trọng: Calendar là đối tượng có thể thay đổi (mutable),
            // các lệnh set() sẽ thay đổi cùng một instance `now`.
            val now = Calendar.getInstance()
            val startOfDay = now.apply {
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis

            // Lấy thời điểm cuối ngày hôm nay (23:59:59.999).
            val endOfDay = now.apply {
                set(Calendar.HOUR_OF_DAY, 23)
                set(Calendar.MINUTE, 59)
                set(Calendar.SECOND, 59)
                set(Calendar.MILLISECOND, 999)
            }.timeInMillis


            // --- BƯỚC 2: PHÂN LOẠI CÔNG VIỆC ---

            val todoTasks = allTasks.filter { it.status == "TODO" }
            val doneTasks = allTasks.filter { it.status == "DONE" }


            // --- BƯỚC 3: TÍNH TOÁN CÁC CHỈ SỐ ---

            // Đếm số công việc chưa xong có deadline trong khoảng thời gian của hôm nay.
            val remainingToday = todoTasks.count {
                it.deadline in startOfDay..endOfDay
            }

            // Đếm số công việc đã xong có thời gian hoàn thành trong khoảng của hôm nay.
            val completedToday = doneTasks.count {
                it.completedAt != null && it.completedAt in startOfDay..endOfDay
            }

            // Đếm số công việc chưa xong có deadline trước thời điểm bắt đầu ngày hôm nay.
            val overdue = todoTasks.count {
                it.deadline < startOfDay
            }

            // --- BƯỚC 4: TẠO VÀ TRẢ VỀ TRẠNG THÁI UI MỚI ---
            AppBarUiState(remainingToday, completedToday, overdue)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = AppBarUiState() // Giá trị ban đầu khi chưa có dữ liệu
        )
}