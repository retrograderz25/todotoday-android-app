package hackathon.naver.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Lớp Entity đại diện cho một bảng tên là "tasks" trong cơ sở dữ liệu Room.
 * Mỗi đối tượng `Task` tương ứng với một công việc cần làm.
 *
 * @property id Khóa chính của công việc, được tự động tăng.
 * @property title Tiêu đề của công việc (bắt buộc).
 * @property description Mô tả chi tiết về công việc (không bắt buộc).
 * @property deadline Hạn chót của công việc, được lưu dưới dạng timestamp (Long).
 * @property estimatedTime Thời gian dự kiến để hoàn thành công việc, tính bằng phút.
 * @property actualTime Thời gian thực tế đã bỏ ra để hoàn thành công việc, tính bằng phút (không bắt buộc).
 * @property category Tên của danh mục mà công việc này thuộc về.
 * @property isHighImpact Cờ boolean để đánh dấu công việc có độ ưu tiên cao (quan trọng) hay không.
 * @property status Trạng thái hiện tại của công việc (ví dụ: "TODO", "IN_PROGRESS", "DONE").
 * @property createdAt Thời điểm công việc được tạo, lưu dưới dạng timestamp (Long).
 * @property reminderMinutesBefore Số phút thông báo trước deadline (không bắt buộc).
 * @property completedAt Thời điểm công việc được hoàn thành, lưu dưới dạng timestamp (Long) (không bắt buộc).
 */
@Entity(tableName = "tasks")
data class Task(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val title: String,
    val description: String?,
    val deadline: Long,
    val estimatedTime: Int,
    val actualTime: Int? = null,
    val category: String,
    val isHighImpact: Boolean,
    val status: String,
    val createdAt: Long,
    val reminderMinutesBefore: Int? = null,
    val completedAt: Long? = null
)