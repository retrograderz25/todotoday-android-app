package hackathon.naver.features.stats

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import hackathon.naver.data.local.entity.Task
import hackathon.naver.data.repository.TaskRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.util.Calendar

//region 1. ĐỊNH NGHĨA STATE VÀ ENUM (STATE & ENUM DEFINITIONS)

/**
 * Lớp dữ liệu (data class) đại diện cho toàn bộ trạng thái của màn hình Thống kê.
 *
 * @param procrastinationCoefficient Hệ số trì hoãn trung bình.
 * @param goldenHourCounts Bản đồ (Map) chứa số lượng công việc hoàn thành trong mỗi "khung giờ vàng".
 * @param categoryCounts Bản đồ (Map) chứa số lượng công việc hoàn thành cho mỗi phân loại.
 * @param hasCompletedTasks `true` nếu có ít nhất một công việc đã hoàn thành để tính toán thống kê.
 */
data class StatsUiState(
    val procrastinationCoefficient: Float = 0f,
    val goldenHourCounts: Map<GoldenHour, Int> = emptyMap(),
    val categoryCounts: Map<String, Int> = emptyMap(),
    val hasCompletedTasks: Boolean = false
)

/** Enum định nghĩa các "khung giờ vàng" trong ngày. */
enum class GoldenHour {
    Morning, Afternoon, Evening, Night
}

//endregion


class StatsViewModel(private val repository: TaskRepository) : ViewModel() {

    //region 2. UI STATE - KẾT HỢP DỮ LIỆU

    /**
     * [PUBLIC] StateFlow chính cho UI.
     * Lắng nghe sự thay đổi của danh sách công việc, sau đó tính toán tất cả các chỉ số
     * thống kê và tạo ra `StatsUiState` mới.
     */
    val statsUiState: StateFlow<StatsUiState> = repository.allTasks
        .map { allTasks ->
            // Lọc ra danh sách các công việc đã hoàn thành và có đủ dữ liệu để tính toán.
            val completedTasks = allTasks.filter { it.status == "DONE" && it.actualTime != null && it.estimatedTime > 0 }

            // Nếu không có công việc nào đã hoàn thành, trả về state rỗng.
            if (completedTasks.isEmpty()) {
                StatsUiState(hasCompletedTasks = false)
            } else {
                // Nếu có, tính toán các chỉ số và trả về state đầy đủ.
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


    //region 3. HÀM HỖ TRỢ TÍNH TOÁN (PRIVATE HELPERS)

    /**
     * Tính toán "Hệ số Trì hoãn" trung bình.
     * Công thức: (thời gian thực tế / thời gian dự kiến).
     */
    private fun calculateProcrastinationCoefficient(tasks: List<Task>): Float {
        val coefficientSum = tasks.sumOf { (it.actualTime!!.toFloat() / it.estimatedTime.toFloat()).toDouble() }
        return (coefficientSum / tasks.size).toFloat()
    }

    /**
     * Đếm số lượng công việc đã hoàn thành cho mỗi phân loại.
     * @return Một Map với key là tên phân loại và value là số lượng công việc.
     */
    private fun calculateCategoryCounts(tasks: List<Task>): Map<String, Int> {
        // Nhóm các công việc theo `category`, sau đó đếm số lượng trong mỗi nhóm.
        return tasks.groupBy { it.category }.mapValues { it.value.size }
    }

    /**
     * Đếm số lượng công việc hoàn thành trong mỗi "khung giờ vàng".
     * @return Một Map với key là `GoldenHour` và value là số lượng công việc.
     */
    private fun calculateGoldenHourCounts(tasks: List<Task>): Map<GoldenHour, Int> {
        return tasks.groupBy { task ->
            // Tạo một Calendar instance mới cho mỗi task.
            val calendar = Calendar.getInstance()
            calendar.timeInMillis = task.deadline
            when (calendar.get(Calendar.HOUR_OF_DAY)) {
                in 6..11 -> GoldenHour.Morning      // 6:00 - 11:59
                in 12..17 -> GoldenHour.Afternoon   // 12:00 - 17:59
                in 18..21 -> GoldenHour.Evening     // 18:00 - 21:59
                else -> GoldenHour.Night                  // Các giờ còn lại
            }
        }.mapValues { it.value.size }
    }

    //endregion
}