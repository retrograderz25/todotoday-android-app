package hackathon.naver.features.focus_zone

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import hackathon.naver.data.local.entity.Task
import hackathon.naver.features.all_tasks.AllTasksViewModel
import hackathon.naver.features.shared.TaskListView
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Delete
import androidx.compose.foundation.lazy.LazyColumn
import hackathon.naver.ui.components.ManageCategoriesDialog
import hackathon.naver.ui.components.ManageCategoriesDialogState

//region 1. COMPOSABLE MÀN HÌNH CHÍNH (MAIN SCREEN COMPOSABLE)

/**
 * Composable chính cho màn hình Focus Zone.
 * Màn hình này cho phép người dùng xem các công việc khẩn cấp (Focus Zone)
 * hoặc xử lý các công việc mới (Inbox), và lọc chúng theo phân loại.
 *
 * @param focusZoneViewModel ViewModel quản lý trạng thái và logic riêng của màn hình này.
 * @param allTasksViewModel ViewModel chung, được sử dụng để các component con (như TaskListView)
 *                          thực hiện các hành động chung như xóa/hoàn thành task.
 * @param onTaskClick Callback để điều hướng đến màn hình chỉnh sửa khi người dùng chọn một công việc.
 */
@Composable
fun FocusZoneScreen(
    focusZoneViewModel: FocusZoneViewModel,
    allTasksViewModel: AllTasksViewModel,
    onTaskClick: (Task) -> Unit
) {
    val uiState by focusZoneViewModel.uiState.collectAsState()

    // --- XỬ LÝ DIALOG ---
    // --- Xử lý Dialog Quản lý Phân loại ---
    if (uiState.showManageCategoriesDialog) {
        val dialogState = ManageCategoriesDialogState(
            categories = uiState.categories,
            newCategoryName = uiState.newCategoryName,
            newCategoryError = uiState.newCategoryError
        )
        ManageCategoriesDialog(
            state = dialogState,
            onDismiss = { focusZoneViewModel.showManageCategoriesDialog(false) },
            onDeleteCategory = { category -> focusZoneViewModel.deleteCategory(category) },
            onNewCategoryNameChange = { name -> focusZoneViewModel.onNewCategoryNameChange(name) },
            onSaveNewCategory = { focusZoneViewModel.saveNewCategory() }
        )
    }

    // --- ANIMATION NỀN ---
    // Animate màu nền khi chuyển đổi giữa chế độ xem Inbox và Focus Zone.
    val backgroundColor by animateColorAsState(
        targetValue = if (uiState.isShowingInbox) MaterialTheme.colorScheme.surfaceVariant
        else MaterialTheme.colorScheme.background,
        label = "FocusZoneBackgroundColor"
    )

    // --- BỐ CỤC GIAO DIỆN ---
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundColor)
    ) {
        // Component thẻ Inbox
        InboxCard(
            inboxTaskCount = uiState.inboxTasks.size,
            isSelected = uiState.isShowingInbox,
            onClick = { focusZoneViewModel.toggleInboxView(!uiState.isShowingInbox) }
        )

        // Component nhóm Filter Chip
        FilterChipGroup(
            categories = uiState.categories,
            selectedCategory = uiState.selectedCategory,
            onCategorySelected = focusZoneViewModel::selectCategory,
            onManageCategoriesClick = {
                focusZoneViewModel.showManageCategoriesDialog(true)
            }
        )

        // Component danh sách công việc
        // Hiển thị danh sách INBOX hoặc FOCUS tùy thuộc vào trạng thái `isShowingInbox`.
        val tasksToShow = if (uiState.isShowingInbox) uiState.inboxTasks else uiState.focusTasks

        if (tasksToShow.isNotEmpty()) {
            TaskListView(
                taskDisplayInfos = tasksToShow,
                viewModel = allTasksViewModel, // Sử dụng ViewModel chung cho các hành động
                onTaskClick = onTaskClick
            )
        } else {
            // Hiển thị thông báo khi danh sách rỗng.
            val emptyText = if (uiState.isShowingInbox) "Hộp thư đến trống! Mọi thứ đã được sắp xếp."
            else "Tuyệt vời! Không có việc khẩn cấp nào trong mục này."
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

//endregion


//region 2. CÁC COMPOSABLE CON (CHILD COMPOSABLES)

/**
 * Composable hiển thị thẻ "Hộp thư đến" (Inbox).
 *
 * @param inboxTaskCount Số lượng công việc trong inbox.
 * @param isSelected `true` nếu thẻ này đang được chọn (chế độ xem Inbox đang hoạt động).
 * @param onClick Callback được gọi khi người dùng nhấn vào thẻ.
 */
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

/**
 * Composable hiển thị một nhóm các Filter Chip để lọc theo phân loại.
 *
 * @param categories Danh sách các tên phân loại để hiển thị.
 * @param selectedCategory Phân loại hiện đang được chọn.
 * @param onCategorySelected Callback được gọi khi một phân loại được chọn.
 * @param onAddNewCategoryClick Callback được gọi khi nhấn nút "Thêm phân loại".
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FilterChipGroup(
    categories: List<String>,
    selectedCategory: String,
    onCategorySelected: (String) -> Unit,
    onManageCategoriesClick: () -> Unit
) {
    LazyRow(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(categories) { category ->
            val isSelected = category == selectedCategory
            FilterChip(
                selected = isSelected,
                onClick = { onCategorySelected(category) },
                label = { Text(category) },
                leadingIcon = if (isSelected) { { Icon(Icons.Filled.Check, "Selected", Modifier.size(FilterChipDefaults.IconSize)) } } else null
            )
        }
        // Nút chip để thêm phân loại mới
        item {
            InputChip(
                selected = false,
                onClick = onManageCategoriesClick,
                label = { Text("Sửa") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Sửa phân loại",
                        modifier = Modifier.size(FilterChipDefaults.IconSize)
                    )
                }
            )
        }
    }
}

/**
 * Composable hiển thị Dialog để người dùng nhập tên cho phân loại mới.
 *
 * @param newCategoryName Giá trị hiện tại của trường nhập liệu.
 * @param error Thông báo lỗi (nếu có).
 * @param onNameChange Callback khi giá trị trường nhập liệu thay đổi.
 * @param onConfirm Callback khi nhấn nút "Lưu".
 * @param onDismiss Callback khi người dùng muốn đóng dialog.
 */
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
            ) { Text("Lưu") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Hủy") }
        }
    )
}

//endregion

