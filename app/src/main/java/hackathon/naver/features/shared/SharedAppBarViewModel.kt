package hackathon.naver.features.shared

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import hackathon.naver.data.repository.TaskRepository
import java.util.Calendar
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

// =================================================================================
// ĐỊNH NGHĨA STATE
// =================================================================================

/**
 * Lớp dữ liệu đại diện cho trạng thái của AppBar dùng chung.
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

// =================================================================================
// VIEWMODEL
// =================================================================================

/**
 * ViewModel chịu trách nhiệm cung cấp dữ liệu cho AppBar được chia sẻ trên nhiều màn hình.
 * Nó lắng nghe sự thay đổi của toàn bộ danh sách công việc và tính toán ra `AppBarUiState`.
 *
 * @param repository Nguồn cung cấp dữ liệu về các công việc.
 */
class SharedAppBarViewModel(repository: TaskRepository) : ViewModel() {

    /**
     * [Public UI Flow] Một StateFlow chứa trạng thái UI cho AppBar.
     * Nó sẽ tự động tính toán lại và phát ra giá trị mới mỗi khi danh sách
     * công việc trong repository có sự thay đổi.
     */
    val appBarUiState: StateFlow<AppBarUiState> = repository.allTasks
        .map { allTasks ->
            // --- Bước 1: Tính toán các mốc thời gian ---
            val now = System.currentTimeMillis()
            val startOfDay = getStartOfDayInMillis()
            val endOfDay = getEndOfDayInMillis()

            // --- Bước 2: Phân loại công việc để tối ưu hóa ---
            val (doneTasks, todoTasks) = allTasks.partition { it.status == "DONE" }

            // --- Bước 3: Tính toán các chỉ số ---
            val remainingToday = todoTasks.count { it.deadline in startOfDay..endOfDay }
            val completedToday = doneTasks.count { it.completedAt in startOfDay..endOfDay }
            val overdue = todoTasks.count { it.deadline < startOfDay }

            // --- Bước 4: Tạo và trả về trạng thái UI mới ---
            AppBarUiState(
                remainingToday = remainingToday,
                completedToday = completedToday,
                overdue = overdue
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = AppBarUiState() // Giá trị ban đầu khi chưa có dữ liệu
        )

    // --- Private Helper Functions ---

    /**
     * Trả về timestamp (milliseconds) của thời điểm bắt đầu ngày hôm nay (00:00:00.000).
     */
    private fun getStartOfDayInMillis(): Long {
        return Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    /**
     * Trả về timestamp (milliseconds) của thời điểm kết thúc ngày hôm nay (23:59:59.999).
     */
    private fun getEndOfDayInMillis(): Long {
        return Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }.timeInMillis
    }
}