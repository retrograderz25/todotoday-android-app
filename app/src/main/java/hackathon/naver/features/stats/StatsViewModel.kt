package hackathon.naver.features.stats

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import hackathon.naver.data.repository.TaskRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.util.Calendar

// Data class để chứa toàn bộ dữ liệu đã được xử lý cho màn hình Stats
data class StatsUiState(
    val procrastinationCoefficient: Float = 0f,
    val goldenHourCounts: Map<GoldenHour, Int> = emptyMap(),
    val categoryCounts: Map<String, Int> = emptyMap(),
    val hasCompletedTasks: Boolean = false
)

// Enum để định nghĩa các khung giờ vàng
enum class GoldenHour {
    Morning, Afternoon, Evening, Night
}

class StatsViewModel(private val repository: TaskRepository) : ViewModel() {

    val statsUiState: StateFlow<StatsUiState> = repository.allTasks
        .map { allTasks ->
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

    private fun calculateProcrastinationCoefficient(tasks: List<hackathon.naver.data.local.entity.Task>): Float {
        val coefficientSum = tasks.sumOf { (it.actualTime!!.toFloat() / it.estimatedTime.toFloat()).toDouble() }
        return (coefficientSum / tasks.size).toFloat()
    }

    private fun calculateCategoryCounts(tasks: List<hackathon.naver.data.local.entity.Task>): Map<String, Int> {
        return tasks.groupBy { it.category }.mapValues { it.value.size }
    }

    private fun calculateGoldenHourCounts(tasks: List<hackathon.naver.data.local.entity.Task>): Map<GoldenHour, Int> {
        val calendar = Calendar.getInstance()
        return tasks.groupBy {
            calendar.timeInMillis = it.deadline // Giả sử deadline là thời điểm hoàn thành
            when (calendar.get(Calendar.HOUR_OF_DAY)) {
                in 6..11 -> GoldenHour.Morning
                in 12..17 -> GoldenHour.Afternoon
                in 18..21 -> GoldenHour.Evening
                else -> GoldenHour.Night
            }
        }.mapValues { it.value.size }
    }
}