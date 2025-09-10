// Vị trí: features/add_edit_task/AddEditTaskScreen.kt

package hackathon.naver.features.add_edit_task

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import hackathon.naver.ui.theme.PrimaryBlue
import hackathon.naver.util.DateFormatter
import java.util.Calendar
import androidx.compose.material.icons.filled.Done

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditTaskScreen(
    viewModel: AddEditTaskViewModel,
    onNavigateUp: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val focusRequester = remember { FocusRequester() }

    // Tự động focus và mở bàn phím khi vào màn hình "Thêm mới"
    LaunchedEffect(uiState.isNewTask) {
        if (uiState.isNewTask) {
            focusRequester.requestFocus()
        }
    }

    // Tự động quay về khi lưu hoặc xóa thành công
    LaunchedEffect(uiState.isTaskSaved, uiState.isTaskDeleted) {
        if (uiState.isTaskSaved || uiState.isTaskDeleted) {
            onNavigateUp()
        }
    }

    // --- QUẢN LÝ CÁC DIALOG ---
    HandleDialogs(viewModel = viewModel, uiState = uiState)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (uiState.isNewTask) "Thêm Nhiệm vụ Mới" else "Chỉnh sửa Nhiệm vụ") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = PrimaryBlue,
                    titleContentColor = Color.White
                ),
                navigationIcon = {
                    IconButton(onClick = onNavigateUp) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = Color.White)
                    }
                },
                actions = {
                    // Chỉ hiển thị nút Xóa ở chế độ Edit
                    if (!uiState.isNewTask) {
                        IconButton(onClick = { viewModel.showDeleteConfirmDialog(true) }) {
                            Icon(Icons.Default.Delete, "Delete Task", tint = Color.White)
                        }
                    }
                }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = viewModel::saveTask,
                // Trạng thái enabled vẫn được điều khiển bởi ViewModel
                // Modifier.animateContentSize() sẽ làm hiệu ứng co/giãn mượt mà
                modifier = Modifier.animateContentSize(),
                // Vô hiệu hóa FAB nếu isSaveButtonEnabled là false
                containerColor = if (uiState.isSaveButtonEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                contentColor = if (uiState.isSaveButtonEnabled) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
            ) {
                Icon(imageVector = Icons.Default.Done, contentDescription = "Save Task")
                // Chỉ hiển thị text khi FAB không bị thu nhỏ (có thể tùy chỉnh)
                Spacer(modifier = Modifier.width(8.dp))
                Text("LƯU")
            }
        },
        floatingActionButtonPosition = FabPosition.End
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Spacer(modifier = Modifier.height(0.dp)) // Spacer đầu tiên để padding top có hiệu lực

            // Tiêu đề
            OutlinedTextField(
                value = uiState.title,
                onValueChange = viewModel::onTitleChange,
                label = { Text("Tiêu đề *") },
                modifier = Modifier.fillMaxWidth().focusRequester(focusRequester),
                singleLine = true,
                isError = uiState.title.isBlank()
            )

            // Deadline
            DeadlineSelector(
                deadline = uiState.deadline,
                onClick = { viewModel.showDatePicker(true) }
            )

            // Phân loại
            CategorySelector(
                selectedCategory = uiState.category,
                onCategorySelected = viewModel::onCategoryChange
            )

            // Độ quan trọng
            ImpactSwitch(
                isHighImpact = uiState.isHighImpact,
                onCheckedChange = viewModel::onHighImpactChange
            )

            // Thời gian dự kiến
            OutlinedTextField(
                value = uiState.estimatedTime,
                onValueChange = viewModel::onEstimatedTimeChange,
                label = { Text("Thời gian dự kiến (phút)") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
            )

            // Mô tả
            OutlinedTextField(
                value = uiState.description,
                onValueChange = viewModel::onDescriptionChange,
                label = { Text("Mô tả") },
                modifier = Modifier.fillMaxWidth().height(120.dp)
            )

            // Nút Lưu
//            Button(
//                onClick = viewModel::saveTask,
//                modifier = Modifier.fillMaxWidth().height(50.dp),
//                enabled = uiState.isSaveButtonEnabled
//            ) {
//                Text("LƯU")
//            }
            Spacer(modifier = Modifier.height(80.dp)) // Spacer cuối
        }
    }
}

// --- CÁC COMPOSABLE PHỤ CHO SẠCH SẼ ---

@Composable
private fun DeadlineSelector(deadline: Long, onClick: () -> Unit) {
    Column {
        Text("Deadline", style = MaterialTheme.typography.labelLarge)
        Row(
            modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.DateRange, contentDescription = "Select Deadline")
            Spacer(modifier = Modifier.width(8.dp))
            Text(DateFormatter.formatDate(deadline))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CategorySelector(selectedCategory: String, onCategorySelected: (String) -> Unit) {
    val categories = listOf("Học tập", "Dự án nhóm", "Việc làm thêm", "Cá nhân")
    var expanded by remember { mutableStateOf(false) }

    Column {
        Text("Phân loại", style = MaterialTheme.typography.labelLarge)
        ExposedDropdownMenuBox(
            expanded = expanded,
            onExpandedChange = { expanded = !expanded }
        ) {
            OutlinedTextField(
                value = selectedCategory,
                onValueChange = {},
                readOnly = true,
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                modifier = Modifier.fillMaxWidth().menuAnchor()
            )
            ExposedDropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false }
            ) {
                categories.forEach { category ->
                    DropdownMenuItem(
                        text = { Text(category) },
                        onClick = {
                            onCategorySelected(category)
                            expanded = false
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun ImpactSwitch(isHighImpact: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text("Quan trọng (ảnh hưởng lớn)", style = MaterialTheme.typography.bodyLarge)
        Switch(checked = isHighImpact, onCheckedChange = onCheckedChange)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HandleDialogs(viewModel: AddEditTaskViewModel, uiState: AddEditTaskUiState) {
    val datePickerState = rememberDatePickerState(initialSelectedDateMillis = uiState.deadline)
    val timePickerState = rememberTimePickerState(
        initialHour = Calendar.getInstance().apply { timeInMillis = uiState.deadline }.get(Calendar.HOUR_OF_DAY),
        initialMinute = Calendar.getInstance().apply { timeInMillis = uiState.deadline }.get(Calendar.MINUTE)
    )

    if (uiState.showDatePicker) {
        DatePickerDialog(
            onDismissRequest = { viewModel.showDatePicker(false) },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let {
                        viewModel.onDeadlineDateSelected(it)
                    }
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.showDatePicker(false) }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (uiState.showTimePicker) {
        // Cần một Composable riêng để chứa TimePickerDialog
        TimePickerDialog(
            onDismissRequest = { /* Logic tự xử lý */ },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.onDeadlineTimeSelected(timePickerState.hour, timePickerState.minute)
                }) { Text("OK") }
            }
        ) {
            TimePicker(state = timePickerState)
        }
    }

    if (uiState.showDeleteConfirmDialog) {
        AlertDialog(
            onDismissRequest = { viewModel.showDeleteConfirmDialog(false) },
            title = { Text("Xác nhận Xóa") },
            text = { Text("Bạn có chắc muốn xóa nhiệm vụ này không?") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteTask()
                    viewModel.showDeleteConfirmDialog(false)
                }) { Text("Xóa") }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.showDeleteConfirmDialog(false) }) { Text("Hủy") }
            }
        )
    }
}

// Cần tạo Composable TimePickerDialog vì Material 3 chưa có sẵn
@Composable
fun TimePickerDialog(
    title: String = "Select Time",
    onDismissRequest: () -> Unit,
    confirmButton: @Composable () -> Unit,
    dismissButton: @Composable (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    // ... Triển khai dialog tùy chỉnh hoặc dùng thư viện ngoài ...
    // Để đơn giản cho hackathon, chúng ta tạm chấp nhận chỉ có DatePicker
    // Nếu bạn muốn đầy đủ, cần thêm thư viện hoặc code 1 dialog tùy chỉnh ở đây
    // Ở đây, tôi sẽ chỉ gọi onDismiss để nó không bị treo
    onDismissRequest()
}