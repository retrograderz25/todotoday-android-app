package hackathon.naver.features.focus_zone

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import hackathon.naver.data.local.entity.Task
import hackathon.naver.features.all_tasks.AllTasksViewModel
import hackathon.naver.features.shared.TaskListView
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton

@Composable
fun FocusZoneScreen(
    focusZoneViewModel: FocusZoneViewModel,
    allTasksViewModel: AllTasksViewModel, // Vẫn cần để thực hiện hành động (hoàn thành/xóa)
    onTaskClick: (Task) -> Unit
) {
    val uiState by focusZoneViewModel.uiState.collectAsState()

    // --- Xử lý Dialog Thêm Category ---
    if (uiState.showAddCategoryDialog) {
        AddCategoryDialog(
            newCategoryName = uiState.newCategoryName,
            error = uiState.newCategoryError,
            onNameChange = { focusZoneViewModel.onNewCategoryNameChange(it) },
            onConfirm = { focusZoneViewModel.saveNewCategory() },
            onDismiss = { focusZoneViewModel.showAddCategoryDialog(false) }
        )
    }


    Column(modifier = Modifier.fillMaxSize()) {
        // --- Khu vực Bộ lọc (Filter Chips) ---
        FilterChipGroup(
            categories = uiState.categories,
            selectedCategory = uiState.selectedCategory,
            onCategorySelected = { category ->
                focusZoneViewModel.selectCategory(category)
            },
            onAddNewCategoryClick = {
                // Mở dialog khi nhấn nút "Thêm"
                focusZoneViewModel.showAddCategoryDialog(true)
            }
        )

        // --- Khu vực Danh sách Task ---
        if (uiState.tasks.isNotEmpty()) {
            TaskListView(
                taskDisplayInfos = uiState.tasks, // Danh sách đã được lọc
                viewModel = allTasksViewModel, // Dùng ViewModel chung cho các hành động
                onTaskClick = onTaskClick
            )
        } else {
            // Xử lý Trạng thái Rỗng
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Tuyệt vời! Không có việc khẩn cấp nào trong mục này.",
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FilterChipGroup(
    categories: List<String>,
    selectedCategory: String,
    onCategorySelected: (String) -> Unit,
    onAddNewCategoryClick: () -> Unit
) {
    LazyRow(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(categories) { category ->
            val isSelected = category == selectedCategory
            FilterChip(
                selected = isSelected,
                onClick = { onCategorySelected(category) },
                label = { Text(category) },
                leadingIcon = if (isSelected) {
                    {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = "Selected",
                            modifier = Modifier.size(FilterChipDefaults.IconSize)
                        )
                    }
                } else {
                    null
                }
            )
        }
        item {
            InputChip(
                selected = false,
                onClick = onAddNewCategoryClick,
                label = { Text("Thêm phân loại") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Add Category",
                        modifier = Modifier.size(FilterChipDefaults.IconSize)
                    )
                }
            )
        }
    }
}

@Composable
private fun AddCategoryDialog(
    newCategoryName: String,
    error: String?,
    onNameChange: (String) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Tạo Phân loại Mới") },
        text = {
            Column {
                OutlinedTextField(
                    value = newCategoryName,
                    onValueChange = onNameChange,
                    label = { Text("Tên phân loại") },
                    singleLine = true,
                    isError = error != null
                )
                if (error != null) {
                    Text(
                        text = error,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                enabled = newCategoryName.isNotBlank() && error == null
            ) {
                Text("Lưu")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Hủy")
            }
        }
    )
}