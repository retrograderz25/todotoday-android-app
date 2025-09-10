package hackathon.naver.features.shared

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import hackathon.naver.data.local.entity.Task
import hackathon.naver.features.all_tasks.AllTasksViewModel
import hackathon.naver.ui.components.SwipeableTask
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.MaterialTheme
import hackathon.naver.features.shared.toDisplayInfo


@Composable
fun TaskListView(
    tasks: List<Task>,
    viewModel: AllTasksViewModel,
    onTaskClick: (Task) -> Unit
) {
    val warningColor = MaterialTheme.colorScheme.tertiary
    val errorColor = MaterialTheme.colorScheme.error
    val starIcon = Icons.Filled.Star
    val fireIcon = Icons.Filled.LocalFireDepartment

    LazyColumn(
        modifier = Modifier.padding(top = 8.dp, bottom = 8.dp)
    ) {
        items(
            items = tasks,
            key = { task -> task.id } // Cung cấp key để có animation mượt mà
        ) { task ->
            val displayInfo = task.toDisplayInfo(
                warningColor = warningColor,
                errorColor = errorColor,
                starIcon = starIcon,
                fireIcon = fireIcon
            )
            SwipeableTask(
                displayInfo = displayInfo,
                onSwipeToComplete = { viewModel.markTaskAsDone(it) },
                onSwipeToDelete = { viewModel.deleteTaskWithUndo(it) },
                onClick = { onTaskClick(it) }
            )
        }
    }
}