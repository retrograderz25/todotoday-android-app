package hackathon.naver.features.stats

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import hackathon.naver.data.local.entity.Task
import hackathon.naver.data.repository.TaskRepository
import java.util.Calendar
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

// =================================================================================
// ĐỊNH NGHĨA STATE VÀ ENUM
// =================================================================================

/**
 * Lớp dữ liệu đại diện cho toàn bộ trạng thái của màn hình Thống kê.
 *
 * @param procrastinationCoefficient Hệ số trì hoãn trung bình.
 * @param goldenHourCounts Bản đồ (Map) chứa số lượng công việc hoàn thành trong mỗi "khung giờ vàng".
 * @param categoryCounts Bản đồ (Map) chứa số lượng công việc hoàn thành cho mỗi danh mục.
 * @param hasCompletedTasks `true` nếu có ít nhất một công việc đã hoàn thành để tính toán thống kê.
 */
data class StatsUiState(
    val procrastinationCoefficient: Float = 0f,
    val goldenHourCounts: Map<GoldenHour, Int> = emptyMap(),
    val categoryCounts: Map<String, Int> = emptyMap(),
    val hasCompletedTasks: Boolean = false
)

/** Enum định nghĩa các "khung giờ vàng" trong ngày để phân tích hiệu suất. */
enum class GoldenHour {
    Morning, Afternoon, Evening, Night
}

// =================================================================================
// VIEWMODEL
// =================================================================================

class StatsViewModel(private val repository: TaskRepository) : ViewModel() {

    //region 1. Public UI State Flow
    // ---------------------------------------------------------------------------------

    /**
     * [PUBLIC] StateFlow chính cho UI.
     * Lắng nghe sự thay đổi của danh sách công việc, sau đó tính toán tất cả các chỉ số
     * thống kê và tạo ra `StatsUiState` mới.
     */
    val statsUiState: StateFlow<StatsUiState> = repository.allTasks
        .map { allTasks ->
            // Lọc ra danh sách các công việc đã hoàn thành và có đủ dữ liệu để tính toán.
            val completedTasks = allTasks.filter { it.status == "DONE" && it.actualTime != null && it.estimatedTime > 0 }

            if (completedTasks.isEmpty()) {
                StatsUiState(hasCompletedTasks = false)
            } else {
                StatsUiState(
                    procrastinationCoefficient = calculateProcrastinationCoefficient(completedTasks),
                    goldenHourCounts = calculateGoldenHourCounts(completedTasks),
                    categoryCounts = calculateCategoryCounts(completedTasks),
                    hasCompletedTasks = true
                )
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = StatsUiState()
        )

    //endregion

    //region 2. Private Helper Functions (Hàm hỗ trợ tính toán)
    // ---------------------------------------------------------------------------------

    /** Tính toán "Hệ số Trì hoãn" trung bình. */
    private fun calculateProcrastinationCoefficient(tasks: List<Task>): Float {
        val coefficientSum = tasks.sumOf { (it.actualTime!!.toFloat() / it.estimatedTime.toFloat()).toDouble() }
        return (coefficientSum / tasks.size).toFloat()
    }

    /** Đếm số lượng công việc đã hoàn thành cho mỗi danh mục. */
    private fun calculateCategoryCounts(tasks: List<Task>): Map<String, Int> {
        return tasks.groupBy { it.category }.mapValues { it.value.size }
    }

    /** Đếm số lượng công việc hoàn thành trong mỗi "khung giờ vàng". */
    private fun calculateGoldenHourCounts(tasks: List<Task>): Map<GoldenHour, Int> {
        return tasks.groupBy { task ->
            getGoldenHourForTask(task)
        }.mapValues { it.value.size }
    }

    /**
     * Xác định "khung giờ vàng" cho một công việc dựa trên thời gian hoàn thành của nó.
     * @param task Công việc đã hoàn thành.
     * @return `GoldenHour` tương ứng.
     */
    private fun getGoldenHourForTask(task: Task): GoldenHour {
        val calendar = Calendar.getInstance().apply {
            // Nên dựa vào thời gian hoàn thành thực tế (`completedAt`) nếu có.
            // Nếu không có, dùng `deadline` như một phương án dự phòng.
            timeInMillis = task.completedAt ?: task.deadline
        }
        return when (calendar.get(Calendar.HOUR_OF_DAY)) {
            in 6..11 -> GoldenHour.Morning      // 6:00 AM - 11:59 AM
            in 12..17 -> GoldenHour.Afternoon   // 12:00 PM - 5:59 PM
            in 18..21 -> GoldenHour.Evening     // 6:00 PM - 9:59 PM
            else -> GoldenHour.Night            // Các giờ còn lại
        }
    }

    //endregion
}