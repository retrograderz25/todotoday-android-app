package hackathon.naver.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/**
 * Một data class để đóng gói các trạng thái cần thiết cho ManageCategoriesDialog.
 * Giúp cho việc truyền tham số vào Composable trở nên gọn gàng hơn.
 *
 * @param categories Danh sách tên các phân loại hiện có để hiển thị.
 * @param newCategoryName Giá trị hiện tại của trường nhập liệu cho phân loại mới.
 * @param newCategoryError Thông báo lỗi (nếu có) khi nhập tên phân loại mới.
 */
data class ManageCategoriesDialogState(
    val categories: List<String> = emptyList(),
    val newCategoryName: String = "",
    val newCategoryError: String? = null,
)

/**
 * Một Dialog có thể tái sử dụng để quản lý (thêm và xóa) các phân loại.
 *
 * @param state Trạng thái hiện tại của dialog, chứa danh sách và thông tin nhập liệu.
 * @param onDismiss Callback được gọi khi người dùng muốn đóng dialog.
 * @param onDeleteCategory Callback được gọi khi người dùng nhấn nút xóa một phân loại.
 * @param onNewCategoryNameChange Callback được gọi khi giá trị của trường nhập liệu thay đổi.
 * @param onSaveNewCategory Callback được gọi khi người dùng nhấn nút lưu phân loại mới.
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
        title = { Text("Quản lý Phân loại") },
        text = {
            // Giới hạn chiều cao tối đa để dialog không quá dài trên màn hình nhỏ
            Column(Modifier.heightIn(max = 400.dp)) {

                // --- Phần Thêm Phân loại mới ---
                Text("Thêm phân loại mới", style = MaterialTheme.typography.titleSmall)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = state.newCategoryName,
                        onValueChange = onNewCategoryNameChange,
                        label = { Text("Tên phân loại") },
                        isError = state.newCategoryError != null,
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    Spacer(Modifier.width(8.dp))
                    IconButton(
                        onClick = onSaveNewCategory,
                        enabled = state.newCategoryName.isNotBlank() && state.newCategoryError == null
                    ) {
                        Icon(Icons.Default.Add, "Thêm")
                    }
                }
                if (state.newCategoryError != null) {
                    Text(
                        text = state.newCategoryError,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                Divider(Modifier.padding(vertical = 16.dp))

                // --- Phần Xóa Phân loại ---
                Text("Các phân loại hiện có", style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(8.dp))
                // Bọc LazyColumn trong Box để nó có kích thước xác định bên trong Column của AlertDialog
                Box(modifier = Modifier.weight(1f, fill = false)) {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        // Lọc ra các category có thể xóa (không bao gồm "Tất cả")
                        val deletableCategories = state.categories.filter { it != "Tất cả" }

                        if (deletableCategories.isEmpty()) {
                            item { Text("Chưa có phân loại nào.", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(vertical = 8.dp)) }
                        } else {
                            items(deletableCategories) { category ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(category, style = MaterialTheme.typography.bodyLarge)
                                    IconButton(onClick = { onDeleteCategory(category) }) {
                                        Icon(Icons.Default.Delete, "Xóa $category", tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Đóng")
            }
        }
    )
}