package hackathon.naver.ui.components
//
//import androidx.compose.foundation.BorderStroke
//import androidx.compose.foundation.layout.*
//import androidx.compose.material3.*
//import androidx.compose.runtime.Composable
//import androidx.compose.ui.Alignment
//import androidx.compose.ui.Modifier
//import androidx.compose.ui.graphics.Color
//import androidx.compose.ui.unit.dp
//import hackathon.naver.features.shared.TaskDisplayInfo
//import hackathon.naver.util.DateFormatter
//
///**
// * Một Composable dạng thẻ (Card) đơn giản để hiển thị thông tin tóm tắt của một công việc.
// * Phiên bản này được thiết kế để hiển thị trong một danh sách tĩnh hoặc khi không cần
// * các cử chỉ phức tạp như vuốt hay mở rộng.
// *
// * @param displayInfo Đối tượng chứa tất cả dữ liệu đã được xử lý cần thiết để hiển thị,
// *                    bao gồm cả task gốc, icon ưu tiên và màu viền.
// * @param onClick     Callback sẽ được gọi khi người dùng nhấn vào thẻ.
// */
//@OptIn(ExperimentalMaterial3Api::class)
//@Composable
//fun TaskCard(
//    displayInfo: TaskDisplayInfo,
//    onClick: () -> Unit
//) {
//    // Trích xuất đối tượng task gốc để truy cập các thuộc tính.
//    val task = displayInfo.task
//
//    Card(
//        onClick = onClick,
//        modifier = Modifier
//            .fillMaxWidth()
//            .padding(vertical = 4.dp, horizontal = 8.dp),
//        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
//        // Thêm viền cho thẻ nếu `borderColor` được chỉ định.
//        // Điều này hữu ích để làm nổi bật các công việc sắp hết hạn hoặc quan trọng.
//        border = if (displayInfo.borderColor != Color.Transparent) BorderStroke(2.dp, displayInfo.borderColor) else null
//    ) {
//        Column(
//            modifier = Modifier.padding(16.dp),
//            verticalArrangement = Arrangement.spacedBy(4.dp)
//        ) {
//            Row(
//                verticalAlignment = Alignment.CenterVertically
//            ) {
//                // Chỉ hiển thị Icon nếu nó được cung cấp trong `displayInfo`.
//                displayInfo.priorityIcon?.let { icon ->
//                    Icon(
//                        imageVector = icon,
//                        contentDescription = "Priority Icon",
//                        modifier = Modifier.size(20.dp),
//                        // Tô màu cho icon: sử dụng màu viền nếu có, nếu không thì dùng màu primary.
//                        tint = if (displayInfo.borderColor == Color.Transparent) MaterialTheme.colorScheme.primary else displayInfo.borderColor
//                    )
//                    Spacer(modifier = Modifier.width(8.dp))
//                }
//                // Hiển thị tiêu đề của công việc.
//                Text(
//                    text = task.title,
//                    style = MaterialTheme.typography.titleMedium,
//                    color = MaterialTheme.colorScheme.onSurface
//                )
//            }
//            // Hiển thị hạn chót đã được định dạng.
//            Text(
//                text = "Deadline: ${DateFormatter.formatDate(task.deadline)}",
//                style = MaterialTheme.typography.bodySmall,
//                color = MaterialTheme.colorScheme.onSurfaceVariant
//            )
//        }
//    }
//}