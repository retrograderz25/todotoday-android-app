package hackathon.naver.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.RawQuery
import androidx.room.Update
import androidx.sqlite.db.SupportSQLiteQuery
import hackathon.naver.data.local.entity.Task
import kotlinx.coroutines.flow.Flow

/**
 * Data Access Object (DAO) để quản lý các công việc (Task) trong cơ sở dữ liệu Room.
 */
@Dao
interface TaskDao {

    //region Query Operations

    /**
     * Lấy tất cả công việc từ cơ sở dữ liệu, sắp xếp theo hạn chót (deadline) tăng dần.
     * @return Một Flow chứa danh sách các đối tượng Task.
     */
    @Query("SELECT * FROM tasks ORDER BY deadline ASC")
    fun getAllTasks(): Flow<List<Task>>

    /**
     * Lấy một công việc cụ thể dựa vào ID của nó.
     * @param id ID của công việc cần truy vấn.
     * @return Đối tượng Task tương ứng hoặc null nếu không tìm thấy.
     */
    @Query("SELECT * from tasks WHERE id = :id")
    suspend fun getTaskById(id: Int): Task?

    /**
     * Tìm kiếm công việc bằng một truy vấn SQL động.
     * Hữu ích cho các kịch bản lọc và tìm kiếm phức tạp.
     * @param query Đối tượng SupportSQLiteQuery chứa câu lệnh SQL và các tham số ràng buộc.
     * @return Danh sách các Task thỏa mãn điều kiện truy vấn.
     */
    @RawQuery
    suspend fun searchTasksRaw(query: SupportSQLiteQuery): List<Task>

    //endregion

    //region Mutation Operations

    /**
     * Chèn một công việc mới vào cơ sở dữ liệu.
     * Nếu công việc đã tồn tại, nó sẽ được thay thế (REPLACE).
     * @param task Đối tượng công việc cần chèn.
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTask(task: Task)

    /**
     * Cập nhật một công việc đã tồn tại trong cơ sở dữ liệu.
     * @param task Đối tượng công việc với dữ liệu đã được cập nhật.
     */
    @Update
    suspend fun updateTask(task: Task)

    /**
     * Xóa một công việc khỏi cơ sở dữ liệu.
     * @param task Đối tượng công việc cần xóa.
     */
    @Delete
    suspend fun deleteTask(task: Task)

    //endregion
}