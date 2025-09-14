// Vị trí: features/add_edit_task/AddEditTaskScreen.kt

package hackathon.naver.features.add_edit_task

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Done
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import hackathon.naver.ui.theme.PrimaryBlue
import hackathon.naver.util.DateFormatter
import java.util.Calendar
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.ui.text.font.FontWeight
import hackathon.naver.ui.components.ManageCategoriesDialog
import hackathon.naver.ui.components.ManageCategoriesDialogState
import hackathon.naver.ui.theme.AccentYellow

//region 1. COMPOSABLE MÀN HÌNH CHÍNH (MAIN SCREEN COMPOSABLE)

/**
 * Composable chính cho màn hình Thêm mới hoặc Chỉnh sửa một công việc.
 *
 * @param viewModel ViewModel cung cấp trạng thái (UiState) và xử lý các hành động của người dùng.
 * @param onNavigateUp Callback để điều hướng quay lại màn hình trước đó.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditTaskScreen(
    viewModel: AddEditTaskViewModel,
    onNavigateUp: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val focusRequester = remember { FocusRequester() }

    // --- XỬ LÝ CÁC HIỆU ỨNG PHỤ (SIDE-EFFECTS) ---

    // Tự động focus vào trường tiêu đề khi vào màn hình "Thêm mới".
    LaunchedEffect(uiState.isNewTask) {
        if (uiState.isNewTask) {
            focusRequester.requestFocus()
        }
    }

    // Tự động điều hướng quay lại khi lưu hoặc xóa thành công.
    LaunchedEffect(uiState.isTaskSaved, uiState.isTaskDeleted) {
        if (uiState.isTaskSaved || uiState.isTaskDeleted) {
            onNavigateUp()
        }
    }

    // --- QUẢN LÝ VIỆC HIỂN THỊ CÁC DIALOG ---
    HandleDialogs(viewModel = viewModel, uiState = uiState)

    // <-- THÊM MỚI: Dialog chọn thông báo
    if (uiState.showReminderDialog) {
        ReminderSelectionDialog(
            options = viewModel.reminderOptions,
            onDismiss = { viewModel.showReminderDialog(false) },
            onReminderSelected = viewModel::onReminderChange,
            onCustomClick = { viewModel.showCustomReminderDialog(true) }
        )
    }

    // <-- THÊM MỚI: Dialog nhập thông báo tùy chỉnh
    if (uiState.showCustomReminderDialog) {
        CustomReminderDialog(
            value = uiState.customReminderValue,
            unit = uiState.customReminderUnit,
            onValueChange = viewModel::onCustomReminderValueChange,
            onUnitChange = viewModel::onCustomReminderUnitChange,
            onConfirm = viewModel::confirmCustomReminder,
            onDismiss = { viewModel.showCustomReminderDialog(false) }
        )
    }

    // <-- THÊM MỚI: Xử lý dialog quản lý category
    if (uiState.showManageCategoriesDialog) {
        val dialogState = ManageCategoriesDialogState(
            categories = uiState.availableCategories,
            newCategoryName = uiState.newCategoryName,
            newCategoryError = uiState.newCategoryError
        )
        ManageCategoriesDialog(
            state = dialogState,
            onDismiss = { viewModel.showManageCategoriesDialog(false) },
            onDeleteCategory = viewModel::deleteCategory,
            onNewCategoryNameChange = viewModel::onNewCategoryNameChange,
            onSaveNewCategory = viewModel::saveNewCategory
        )
    }


    // --- BỐ CỤC GIAO DIỆN CHÍNH (UI LAYOUT) ---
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
                    // Nút Lưu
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
                    // Nút Xóa (chỉ hiển thị ở chế độ chỉnh sửa)
                    if (!uiState.isNewTask) {
                        IconButton(onClick = { viewModel.showDeleteConfirmDialog(true) }) {
                            Icon(Icons.Default.Delete, "Delete Task", tint = Color.White)
                        }
                    }
                }
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp, alignment = Alignment.Top)
        ) {
            Spacer(modifier = Modifier.height(4.dp)) // Đảm bảo padding top từ Scaffold được áp dụng

            // Trường nhập Tiêu đề
            OutlinedTextField(
                value = uiState.title,
                onValueChange = viewModel::onTitleChange,
                label = { Text("Tiêu đề (bắt buộc)") },
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester),
                singleLine = true,
                isError = uiState.title.isBlank()
            )

            // Trường chọn Deadline
            DeadlineSelector(
                deadline = uiState.deadline,
                onClick = { viewModel.showDatePicker(true) }
            )

            // <-- THAY ĐỔI: Thêm IconButton vào `CategoryChipGroup`
            CategoryChipGroup(
                selectedCategory = uiState.category,
                availableCategories = uiState.availableCategories,
                onCategorySelected = viewModel::onCategoryChange,
                onManageClick = { viewModel.showManageCategoriesDialog(true) } // Mở dialog
            )

            // <-- THAY ĐỔI: Giao diện chọn Mức độ quan trọng mới
            PriorityChipGroup(
                selectedPriority = uiState.priority,
                onPrioritySelected = viewModel::onPriorityChange
            )

            // <-- THAY ĐỔI: Giao diện cài đặt Thông báo mới
            ReminderSelector(
                reminderMinutes = uiState.reminderMinutes,
                confirmationText = uiState.reminderConfirmationText,
                onClick = { viewModel.showReminderDialog(true) }
            )

            // Trường nhập Thời gian dự kiến
            OutlinedTextField(
                value = uiState.estimatedTime,
                onValueChange = viewModel::onEstimatedTimeChange,
                label = { Text("Thời gian dự kiến (phút)") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
            )

            // Trường nhập Mô tả
            OutlinedTextField(
                value = uiState.description,
                onValueChange = viewModel::onDescriptionChange,
                label = { Text("Mô tả") },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp)
            )

            Spacer(Modifier.height(320.dp))
        }
    }
}

//endregion


//region 2. CÁC COMPOSABLE CON (CHILD COMPOSABLES)

/** Composable hiển thị và cho phép chọn Deadline. */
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

/** Composable hiển thị và cho phép chọn thời gian thông báo trước. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReminderSelector(
    reminderMinutes: Int?,
    confirmationText: String,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        val isEnabled = reminderMinutes != null
        val iconColor = if (isEnabled) AccentYellow else MaterialTheme.colorScheme.onSurfaceVariant

        Icon(Icons.Default.Notifications, "Reminder", tint = iconColor)
        Spacer(modifier = Modifier.width(8.dp))
        Column {
            Text("Thông báo", style = MaterialTheme.typography.bodyLarge)
            if (isEnabled) {
                Text(
                    text = confirmationText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/** Composable hiển thị và cho phép chọn Phân loại (Category). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CategorySelector(
    selectedCategory: String,
    availableCategories: List<String>,
    onCategorySelected: (String) -> Unit
) {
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CategoryChipGroup(
    selectedCategory: String,
    availableCategories: List<String>,
    onCategorySelected: (String) -> Unit,
    onManageClick: () -> Unit
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Phân loại", style = MaterialTheme.typography.labelLarge)
            IconButton(onClick = onManageClick, modifier = Modifier.size(24.dp)) {
                Icon(Icons.Rounded.Edit, "Quản lý Phân loại")
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(availableCategories) { category ->
                val isSelected = category == selectedCategory
                FilterChip(
                    selected = isSelected,
                    onClick = { onCategorySelected(category) },
                    label = { Text(category) },
                    leadingIcon = if (isSelected) {
                        { Icon(Icons.Default.Check, "Selected") }
                    } else null
                )
            }
        }
    }
}


@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PriorityChipGroup(
    selectedPriority: Priority?,
    onPrioritySelected: (Priority) -> Unit
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        // Chip Quan trọng
        FilterChip(
            selected = selectedPriority == Priority.IMPORTANT,
            onClick = { onPrioritySelected(Priority.IMPORTANT) },
            label = {
                // Sử dụng Row để căn giữa nội dung bên trong chip
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("🔥")
                    Spacer(Modifier.width(4.dp))
                    Text("Quan trọng")
                }
            },
            modifier = Modifier.weight(1f)
        )
        // Chip Sẽ làm
        FilterChip(
            selected = selectedPriority == Priority.NORMAL,
            onClick = { onPrioritySelected(Priority.NORMAL) },
            label = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("⭐")
                    Spacer(Modifier.width(4.dp))
                    Text("Sẽ làm")
                }
            },
            modifier = Modifier.weight(1f)
        )
    }
}



@Composable
private fun ReminderSelectionDialog(
    options: Map<String, Int?>,
    onDismiss: () -> Unit,
    onReminderSelected: (Int?) -> Unit,
    onCustomClick: () -> Unit // <-- THÊM MỚI
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Thông báo trước") },
        text = {
            LazyColumn {
                items(options.entries.toList()) { (text, minutes) ->
                    Text(
                        text = text,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onReminderSelected(minutes) }
                            .padding(vertical = 12.dp)
                    )
                }
                // <-- THÊM MỚI: Mục "Tùy chỉnh"
                item {
                    Text(
                        text = "Tùy chỉnh...",
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onCustomClick)
                            .padding(vertical = 12.dp),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Hủy") } }
    )
}

/**
 * CHỨC NĂNG MỚI: Dialog cho phép người dùng nhập thời gian thông báo tùy chỉnh.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CustomReminderDialog(
    value: String,
    unit: ReminderUnit,
    onValueChange: (String) -> Unit,
    onUnitChange: (ReminderUnit) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Thông báo tùy chỉnh") },
        text = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Trường nhập số
                OutlinedTextField(
                    value = value,
                    onValueChange = onValueChange,
                    modifier = Modifier.width(80.dp),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )

                // Dropdown chọn đơn vị
                var expanded by remember { mutableStateOf(false) }
                ExposedDropdownMenuBox(
                    expanded = expanded,
                    onExpandedChange = { expanded = !expanded },
                    modifier = Modifier.weight(1f)
                ) {
                    OutlinedTextField(
                        value = unit.name,
                        onValueChange = {},
                        readOnly = true,
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                        modifier = Modifier.menuAnchor()
                    )
                    ExposedDropdownMenu(
                        expanded = expanded,
                        onDismissRequest = { expanded = false }
                    ) {
                        ReminderUnit.entries.forEach { reminderUnit ->
                            DropdownMenuItem(
                                text = { Text(reminderUnit.name) },
                                onClick = {
                                    onUnitChange(reminderUnit)
                                    expanded = false
                                }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                enabled = value.isNotBlank() && value.toIntOrNull() != null
            ) {
                Text("OK")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Hủy") }
        }
    )
}

/** Composable hiển thị công tắc bật/tắt mức độ quan trọng (High Impact). */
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

//endregion


//region 3. LOGIC XỬ LÝ DIALOG (DIALOG HANDLING LOGIC)

/**
 * Một Composable quản lý việc hiển thị các dialog khác nhau trên màn hình
 * (DatePicker, TimePicker, AlertDialog).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HandleDialogs(viewModel: AddEditTaskViewModel, uiState: AddEditTaskUiState) {
    // --- State cho Date & Time Pickers ---
    val datePickerState = rememberDatePickerState(initialSelectedDateMillis = uiState.deadline)
    val timePickerState = rememberTimePickerState(
        initialHour = Calendar.getInstance().apply { timeInMillis = uiState.deadline }
            .get(Calendar.HOUR_OF_DAY),
        initialMinute = Calendar.getInstance().apply { timeInMillis = uiState.deadline }
            .get(Calendar.MINUTE)
    )

    // --- Hiển thị DatePickerDialog ---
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

    // --- Hiển thị TimePickerDialog ---
    if (uiState.showTimePicker) {
        TimePickerDialog(
            onDismissRequest = {
                viewModel.onDeadlineTimeSelected(
                    timePickerState.hour,
                    timePickerState.minute
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.onDeadlineTimeSelected(timePickerState.hour, timePickerState.minute)
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = {
                    // Khi hủy, vẫn đóng dialog nhưng không cập nhật thời gian
                    viewModel.showTimePicker(false)
                }) { Text("Hủy") }
            }
        ) {
            TimePicker(state = timePickerState)
        }
    }

    // --- Hiển thị Dialog xác nhận xóa ---
    if (uiState.showDeleteConfirmDialog) {
        AlertDialog(
            onDismissRequest = { viewModel.showDeleteConfirmDialog(false) },
            title = { Text("Xác nhận Xóa") },
            text = { Text("Bạn có chắc muốn xóa nhiệm vụ này không?") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteTask()
                    // Việc đóng dialog sẽ được xử lý bởi `isTaskDeleted` effect.
                }) { Text("Xóa") }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.showDeleteConfirmDialog(false) }) { Text("Hủy") }
            }
        )
    }
}

/**
 * Một TimePickerDialog tùy chỉnh sử dụng các component của Material 3,
 * được thiết kế để bao bọc TimePicker.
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
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = MaterialTheme.shapes.extraLarge,
            tonalElevation = 6.dp,
            modifier = Modifier
                .width(IntrinsicSize.Min)
                .height(IntrinsicSize.Min)
                .background(
                    shape = MaterialTheme.shapes.extraLarge,
                    color = MaterialTheme.colorScheme.surface
                ),
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 20.dp),
                    text = title,
                    style = MaterialTheme.typography.labelMedium
                )
                content() // Hiển thị TimePicker ở đây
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

//endregion