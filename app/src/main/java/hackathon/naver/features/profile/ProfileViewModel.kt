package hackathon.naver.features.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import hackathon.naver.data.repository.TaskRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.util.Calendar

data class ProfileUiState(
    val procrastinationCoefficient: Float = 0f,
    val tasksCompletedThisWeek: Int = 0
)

class ProfileViewModel(private val repository: TaskRepository) : ViewModel() {

    val uiState: StateFlow<ProfileUiState> = repository.allTasks
        .map { allTasks ->
            val completedTasks = allTasks.filter { it.status == "DONE" }

            ProfileUiState(
                procrastinationCoefficient = calculateProcrastinationCoefficient(completedTasks),
                tasksCompletedThisWeek = countTasksCompletedThisWeek(completedTasks)
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = ProfileUiState()
        )

    private fun calculateProcrastinationCoefficient(tasks: List<hackathon.naver.data.local.entity.Task>): Float {
        val validTasks = tasks.filter { it.actualTime != null && it.estimatedTime > 0 }
        if (validTasks.isEmpty()) return 0f
        val coefficientSum = validTasks.sumOf { (it.actualTime!!.toFloat() / it.estimatedTime.toFloat()).toDouble() }
        return (coefficientSum / validTasks.size).toFloat()
    }

    private fun countTasksCompletedThisWeek(tasks: List<hackathon.naver.data.local.entity.Task>): Int {
        val calendar = Calendar.getInstance()
        // Đặt lịch về ngày đầu tiên của tuần (ví dụ: Chủ Nhật hoặc Thứ Hai tùy theo Locale)
        calendar.set(Calendar.DAY_OF_WEEK, calendar.firstDayOfWeek)
        calendar.set(Calendar.HOUR_OF_DAY, 0)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)
        val startOfWeekMillis = calendar.timeInMillis

        return tasks.count { task ->
            // Giả sử deadline là thời điểm hoàn thành, hoặc cần một cột 'completedAt'
            task.deadline >= startOfWeekMillis
        }
    }
}