package hackathon.naver.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import hackathon.naver.data.local.entity.Category
import kotlinx.coroutines.flow.Flow
import androidx.room.Delete

@Dao
interface CategoryDao {

    /**
     * Chèn một danh mục mới vào cơ sở dữ liệu. Nếu danh mục đã tồn tại, thao tác sẽ được bỏ qua.
     * @param category Đối tượng danh mục cần chèn.
     */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertCategory(category: Category)

    /**
     * Truy xuất tất cả các danh mục từ cơ sở dữ liệu, được sắp xếp theo thứ tự alphabet của tên.
     * @return Một Flow chứa danh sách các đối tượng Category.
     */
    @Query("SELECT * FROM categories ORDER BY name ASC")
    fun getAllCategories(): Flow<List<Category>>

    /**
     * Xóa một phân loại khỏi cơ sở dữ liệu.
     * @param category Đối tượng phân loại cần xóa.
     */
    @Delete
    suspend fun deleteCategory(category: Category)
}