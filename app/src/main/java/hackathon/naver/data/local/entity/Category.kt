package hackathon.naver.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Lớp Entity đại diện cho một bảng tên là "categories" trong cơ sở dữ liệu Room.
 * Mỗi đối tượng `Category` tương ứng với một hàng trong bảng này.
 *
 * @property name Tên của danh mục, đóng vai trò là khóa chính (Primary Key).
 *                Tên này phải là duy nhất.
 */
@Entity(tableName = "categories")
data class Category(
    @PrimaryKey
    val name: String
)