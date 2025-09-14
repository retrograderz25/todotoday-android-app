package hackathon.naver.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

// =================================================================================
// TRẠNG THÁI (STATE)
// =================================================================================

/**
 * Data class đóng gói các trạng thái cần thiết cho `ManageCategoriesDialog`.
 * Việc sử dụng một lớp trạng thái riêng giúp việc truyền tham số vào Composable
 * trở nên gọn gàng và dễ quản lý hơn, thay vì truyền nhiều tham số riêng lẻ.
 *
 * @param categories Danh sách tên các danh mục hiện có để hiển thị.
 * @param newCategoryName Giá trị hiện tại của trường nhập liệu cho danh mục mới.
 * @param newCategoryError Thông báo lỗi (nếu có) khi xác thực tên danh mục mới.
 */
data class ManageCategoriesDialogState(
    val categories: List<String> = emptyList(),
    val newCategoryName: String = "",
    val newCategoryError: String? = null,
)

// =================================================================================
// COMPOSABLE CHÍNH
// =================================================================================

/**
 * Một Dialog có thể tái sử dụng để quản lý (thêm và xóa) các danh mục công việc.
 *
 * @param state Trạng thái hiện tại của dialog, chứa danh sách và thông tin nhập liệu.
 * @param onDismiss Callback được gọi khi người dùng yêu cầu đóng dialog (bằng cách nhấn nút Đóng hoặc bấm ra ngoài).
 * @param onDeleteCategory Callback được gọi khi người dùng nhấn nút xóa một danh mục.
 * @param onNewCategoryNameChange Callback được gọi khi giá trị của trường nhập liệu thay đổi.
 * @param onSaveNewCategory Callback được gọi khi người dùng nhấn nút lưu danh mục mới.
 */
@Composable
fun ManageCategoriesDialog(
    state: ManageCategoriesDialogState,
    onDismiss: () -> Unit,
    onDeleteCategory: (String) -> Unit,
    onNewCategoryNameChange: (String) -> Unit,
    onSaveNewCategory: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Quản lý Danh mục") },
        text = {
            // Giới hạn chiều cao tối đa để dialog không bị quá dài trên các màn hình nhỏ.
            Column(Modifier.heightIn(max = 400.dp)) {
                // --- Phần 1: Giao diện thêm danh mục mới ---
                CategoryCreationSection(
                    newCategoryName = state.newCategoryName,
                    newCategoryError = state.newCategoryError,
                    onNewCategoryNameChange = onNewCategoryNameChange,
                    onSaveNewCategory = onSaveNewCategory
                )

                HorizontalDivider(
                    Modifier.padding(vertical = 16.dp),
                    DividerDefaults.Thickness,
                    DividerDefaults.color
                )

                // --- Phần 2: Giao diện hiển thị và xóa các danh mục hiện có ---
                CategoryListSection(
                    categories = state.categories,
                    onDeleteCategory = onDeleteCategory
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Đóng")
            }
        }
    )
}

// =================================================================================
// CÁC COMPOSABLE PHỤ (Private)
// =================================================================================

/**
 * Composable con, chịu trách nhiệm cho phần giao diện "Thêm danh mục mới".
 */
@Composable
private fun CategoryCreationSection(
    newCategoryName: String,
    newCategoryError: String?,
    onNewCategoryNameChange: (String) -> Unit,
    onSaveNewCategory: () -> Unit
) {
    Text("Thêm danh mục mới", style = MaterialTheme.typography.titleSmall)
    Row(verticalAlignment = Alignment.CenterVertically) {
        OutlinedTextField(
            value = newCategoryName,
            onValueChange = onNewCategoryNameChange,
            label = { Text("Tên danh mục") },
            isError = newCategoryError != null,
            modifier = Modifier.weight(1f),
            singleLine = true
        )
        Spacer(Modifier.width(8.dp))
        IconButton(
            onClick = onSaveNewCategory,
            // Nút chỉ được bật khi có text và không có lỗi.
            enabled = newCategoryName.isNotBlank() && newCategoryError == null
        ) {
            Icon(Icons.Default.Add, contentDescription = "Thêm danh mục mới")
        }
    }

    // Hiển thị thông báo lỗi nếu có.
    if (newCategoryError != null) {
        Text(
            text = newCategoryError,
            color = MaterialTheme.colorScheme.error,
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(start = 16.dp) // Thêm padding để căn chỉnh với TextField
        )
    }
}

/**
 * Composable con, chịu trách nhiệm hiển thị danh sách các danh mục hiện có.
 */
@Composable
private fun ColumnScope.CategoryListSection(
    categories: List<String>,
    onDeleteCategory: (String) -> Unit
) {
    Text("Các danh mục hiện có", style = MaterialTheme.typography.titleSmall)
    Spacer(Modifier.height(8.dp))

    // Bọc LazyColumn trong Box để nó có kích thước xác định bên trong Column của AlertDialog.
    // Modifier.weight đảm bảo danh sách này sẽ lấp đầy không gian còn lại trong Column.
    Box(modifier = Modifier.weight(1f, fill = false)) {
        // Lọc ra các danh mục có thể xóa (ví dụ: không bao gồm danh mục mặc định "Tất cả").
        val deletableCategories = categories.filter { it != "Tất cả" }

        if (deletableCategories.isEmpty()) {
            Text(
                text = "Chưa có danh mục nào.",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(vertical = 8.dp)
            )
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                items(deletableCategories) { category ->
                    DeletableCategoryItem(
                        categoryName = category,
                        onDelete = { onDeleteCategory(category) }
                    )
                }
            }
        }
    }
}

/**
 * Composable con, đại diện cho một hàng trong danh sách các danh mục có thể xóa.
 */
@Composable
private fun DeletableCategoryItem(
    categoryName: String,
    onDelete: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(categoryName, style = MaterialTheme.typography.bodyLarge)
        IconButton(onClick = onDelete) {
            Icon(
                imageVector = Icons.Default.Delete,
                contentDescription = "Xóa danh mục $categoryName",
                tint = MaterialTheme.colorScheme.error
            )
        }
    }
}