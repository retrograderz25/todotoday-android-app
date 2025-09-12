package hackathon.naver.features.focus_zone

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.*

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

    val backgroundColor by animateColorAsState(
        targetValue = if (uiState.isShowingInbox) {
            // Màu nền "dịu mắt" khi đang ở chế độ xem Inbox.
            // surfaceVariant là một lựa chọn tốt từ theme, nó hơi khác so với nền chính.
            MaterialTheme.colorScheme.surfaceVariant
        } else {
            // Trở về màu nền mặc định của ứng dụng.
            MaterialTheme.colorScheme.background
        },
        label = "FocusZoneBackgroundColor"
    )


    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundColor)
    ) {
        // --- THÊM MỚI: Khu vực Inbox ---
        InboxCard(
            inboxTaskCount = uiState.inboxTasks.size,
            isSelected = uiState.isShowingInbox,
            onClick = {
                // Khi nhấn vào, chuyển đổi chế độ xem
                focusZoneViewModel.toggleInboxView(!uiState.isShowingInbox)
            }
        )

//        Spacer(modifier = Modifier.height(8.dp))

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
        // <<< LOGIC MỚI: Hiển thị danh sách phù hợp
        val tasksToShow = if (uiState.isShowingInbox) uiState.inboxTasks else uiState.focusTasks

        if (tasksToShow.isNotEmpty()) {
            TaskListView(
                taskDisplayInfos = tasksToShow,
                viewModel = allTasksViewModel,
                onTaskClick = onTaskClick
            )
        } else {
            // Xử lý Trạng thái Rỗng
            val emptyText = if (uiState.isShowingInbox) {
                "Hộp thư đến trống! Mọi thứ đã được sắp xếp."
            } else {
                "Tuyệt vời! Không có việc khẩn cấp nào trong mục này."
            }
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = emptyText,
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun InboxCard(
    inboxTaskCount: Int,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isSelected) 8.dp else 2.dp),
        border = if (isSelected) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null
    ) {
        Row(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text("Hộp thư đến", style = MaterialTheme.typography.titleMedium)
                Text(
                    text = "Nơi xử lý các ý tưởng mới",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = "$inboxTaskCount",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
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