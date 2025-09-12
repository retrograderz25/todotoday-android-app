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
import androidx.compose.material.icons.filled.Info
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Surface
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties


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
                    TextButton(
                        onClick = viewModel::saveTask,
                        enabled = uiState.isSaveButtonEnabled
                    ) {
                        Text(
                            text = "LƯU",
                            color = if (uiState.isSaveButtonEnabled) Color.White else Color.White.copy(
                                alpha = 0.5f
                            )
                        )
                    }
                    // Chỉ hiển thị nút Xóa ở chế độ Edit
                    if (!uiState.isNewTask) {
                        IconButton(onClick = { viewModel.showDeleteConfirmDialog(true) }) {
                            Icon(Icons.Default.Delete, "Delete Task", tint = Color.White)
                        }
                    }
                }
            )
        },
//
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
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester),
                singleLine = true,
                isError = uiState.title.isBlank()
            )

            // Deadline
            DeadlineSelector(
                deadline = uiState.deadline,
                onClick = { viewModel.showDatePicker(true) }
            )

            // --- HIỂN THỊ CÓ ĐIỀU KIỆN ---
// Chỉ hiển thị phần cài đặt thông báo khi đã có deadline
            if (uiState.deadline != 0L) { // Giả sử deadline mặc định là 0 hoặc một giá trị hợp lệ
                // Thông báo trước
                ReminderSelector(
                    selectedMinutes = uiState.reminderMinutes,
                    options = viewModel.reminderOptions,
                    onReminderSelected = viewModel::onReminderChange
                )

                // Dòng chữ xác nhận
                if (uiState.reminderConfirmationText.isNotBlank()) {
                    Row(
                        modifier = Modifier.padding(top = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.Info,
                            contentDescription = "Info",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = uiState.reminderConfirmationText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Phân loại
            CategorySelector(
                selectedCategory = uiState.category,
                availableCategories = uiState.availableCategories,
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
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp)
            )


        }
    }
}

// --- CÁC COMPOSABLE PHỤ CHO SẠCH SẼ ---

@Composable
private fun DeadlineSelector(deadline: Long, onClick: () -> Unit) {
    Column {
        Text("Deadline", style = MaterialTheme.typography.labelLarge)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.DateRange, contentDescription = "Select Deadline")
            Spacer(modifier = Modifier.width(8.dp))
            Text(DateFormatter.formatDeadlineForDisplay(deadline))
        }
    }

}



@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CategorySelector(
    selectedCategory: String,
    availableCategories: List<String>,
    onCategorySelected: (String) -> Unit
) {
//    val categories = listOf("Học tập", "Dự án nhóm", "Việc làm thêm", "Cá nhân")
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
                modifier = Modifier
                    .fillMaxWidth()
                    .menuAnchor()
            )
            ExposedDropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false }
            ) {
                availableCategories.forEach { category ->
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
        initialHour = Calendar.getInstance().apply { timeInMillis = uiState.deadline }
            .get(Calendar.HOUR_OF_DAY),
        initialMinute = Calendar.getInstance().apply { timeInMillis = uiState.deadline }
            .get(Calendar.MINUTE)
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
        TimePickerDialog(
            onDismissRequest = { viewModel.onDeadlineTimeSelected(timePickerState.hour, timePickerState.minute) },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.onDeadlineTimeSelected(timePickerState.hour, timePickerState.minute)
                    }
                ) { Text("OK") }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        viewModel.onDeadlineTimeSelected(timePickerState.hour, timePickerState.minute)
                    }
                ) { Text("Hủy") }
            }
        ) {
            // Đặt TimePicker làm nội dung cho dialog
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReminderSelector(
    selectedMinutes: Int?,
    options: Map<String, Int?>,
    onReminderSelected: (Int?) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    // Tìm text hiển thị tương ứng với số phút đã chọn
    val selectedText = options.entries.find { it.value == selectedMinutes }?.key ?: "Không thông báo"

    Column(modifier = modifier) {
        Text("Thông báo trước", style = MaterialTheme.typography.labelLarge)
        ExposedDropdownMenuBox(
            expanded = expanded,
            onExpandedChange = { expanded = !expanded }
        ) {
            OutlinedTextField(
                value = selectedText,
                onValueChange = {},
                readOnly = true,
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                modifier = Modifier
                    .fillMaxWidth()
                    .menuAnchor()
            )
            ExposedDropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false }
            ) {
                options.forEach { (text, minutes) ->
                    DropdownMenuItem(
                        text = { Text(text) },
                        onClick = {
                            onReminderSelected(minutes)
                            expanded = false
                        }
                    )
                }
            }
        }
    }
}


/**
 * Một TimePickerDialog tùy chỉnh sử dụng các component của Material 3.
 *
 * @param title Tiêu đề của dialog.
 * @param onDismissRequest Callback được gọi khi người dùng muốn đóng dialog (ví dụ: nhấn ra ngoài).
 * @param confirmButton Composable cho nút xác nhận.
 * @param dismissButton Composable cho nút hủy (tùy chọn).
 * @param content Composable chứa TimePicker.
 */
@Composable
fun TimePickerDialog(
    title: String = "Chọn giờ",
    onDismissRequest: () -> Unit,
    confirmButton: @Composable () -> Unit,
    dismissButton: @Composable (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(
            usePlatformDefaultWidth = false // Cho phép chúng ta tùy chỉnh chiều rộng
        ),
    ) {
        Surface(
            shape = MaterialTheme.shapes.extraLarge,
            tonalElevation = 6.dp,
            modifier = Modifier
                .width(IntrinsicSize.Min) // Chiều rộng tự động co lại theo nội dung
                .height(IntrinsicSize.Min) // Chiều cao tự động co lại theo nội dung
                .background(
                    shape = MaterialTheme.shapes.extraLarge,
                    color = MaterialTheme.colorScheme.surface
                ),
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Tiêu đề
                Text(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 20.dp),
                    text = title,
                    style = MaterialTheme.typography.labelMedium
                )
                // Nội dung (TimePicker)
                content()
                // Các nút hành động
                Row(
                    modifier = Modifier
                        .height(40.dp)
                        .fillMaxWidth()
                ) {
                    Spacer(modifier = Modifier.weight(1f))
                    dismissButton?.invoke()
                    confirmButton()
                }
            }
        }
    }
}