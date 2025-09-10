// Vị trí: features/all_tasks/AllTasksViewModelFactory.kt

package hackathon.naver.features.all_tasks

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import hackathon.naver.data.repository.TaskRepository

class AllTasksViewModelFactory(private val repository: TaskRepository) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(AllTasksViewModel::class.java)) {
            return AllTasksViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}