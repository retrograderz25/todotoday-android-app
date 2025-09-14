package hackathon.naver.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import hackathon.naver.data.local.entity.Category
import kotlinx.coroutines.flow.Flow

/**
 * Data Access Object (DAO) cho việc quản lý các danh mục (Category) trong cơ sở dữ liệu Room.
 */
@Dao
interface CategoryDao {

    /**
     * Lấy tất cả các danh mục từ cơ sở dữ liệu, sắp xếp theo tên theo thứ tự alphabet.
     * @return Một Flow chứa danh sách các đối tượng Category.
     */
    @Query("SELECT * FROM categories ORDER BY name ASC")
    fun getAllCategories(): Flow<List<Category>>

    /**
     * Chèn một danh mục mới vào cơ sở dữ liệu.
     * Nếu danh mục đã tồn tại, thao tác sẽ được bỏ qua (IGNORE).
     * @param category Đối tượng danh mục cần chèn.
     */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertCategory(category: Category)

    /**
     * Xóa một danh mục khỏi cơ sở dữ liệu.
     * @param category Đối tượng danh mục cần xóa.
     */
    @Delete
    suspend fun deleteCategory(category: Category)
}