package hackathon.naver.features.shared

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import hackathon.naver.data.repository.TaskRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.util.Calendar

data class AppBarUiState(
    val remainingToday: Int = 0,
    val completedToday: Int = 0,
    val overdue: Int = 0
)

class SharedAppBarViewModel(repository: TaskRepository) : ViewModel() {

    val appBarUiState: StateFlow<AppBarUiState> = repository.allTasks
        .map { allTasks ->
            val now = Calendar.getInstance()
            val startOfDay = now.apply {
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis

            val endOfDay = now.apply {
                set(Calendar.HOUR_OF_DAY, 23)
                set(Calendar.MINUTE, 59)
                set(Calendar.SECOND, 59)
                set(Calendar.MILLISECOND, 999)
            }.timeInMillis

            val todoTasks = allTasks.filter { it.status == "TODO" }
            val doneTasks = allTasks.filter { it.status == "DONE" }

            val remainingToday = todoTasks.count {
                it.deadline in startOfDay..endOfDay
            }
            val completedToday = doneTasks.count {
                it.completedAt != null && it.completedAt in startOfDay..endOfDay
            }
            val overdue = todoTasks.count {
                it.deadline < startOfDay
            }

            AppBarUiState(remainingToday, completedToday, overdue)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = AppBarUiState()
        )
}