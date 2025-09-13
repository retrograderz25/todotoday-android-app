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

@Dao
interface TaskDao {

    /**
     * Chèn một công việc mới vào cơ sở dữ liệu. Nếu công việc đã tồn tại, nó sẽ được thay thế.
     * @param task Đối tượng công việc cần chèn.
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTask(task: Task)

    /**
     * Cập nhật một công việc đã có trong cơ sở dữ liệu.
     * @param task Đối tượng công việc cần cập nhật.
     */
    @Update
    suspend fun updateTask(task: Task)

    /**
     * Xóa một công việc khỏi cơ sở dữ liệu.
     * @param task Đối tượng công việc cần xóa.
     */
    @Delete
    suspend fun deleteTask(task: Task)

    /**
     * Lấy tất cả các công việc từ cơ sở dữ liệu, sắp xếp theo hạn chót (deadline) tăng dần.
     * @return Một Flow chứa danh sách các đối tượng Task.
     */
    @Query("SELECT * FROM tasks ORDER BY deadline ASC")
    fun getAllTasks(): Flow<List<Task>>

    /**
     * Lấy một công việc cụ thể dựa vào ID.
     * @param id ID của công việc cần tìm.
     * @return Đối tượng Task nếu tìm thấy, ngược lại trả về null.
     */
    @Query("SELECT * from tasks WHERE id = :id")
    suspend fun getTaskById(id: Int): Task?

    /**
     * Tìm kiếm công việc bằng một truy vấn SQL thô (raw query).
     * Hữu ích cho các truy vấn tìm kiếm động và phức tạp.
     * @param query Đối tượng SupportSQLiteQuery chứa câu lệnh SQL và các tham số.
     * @return Danh sách các đối tượng Task khớp với điều kiện tìm kiếm.
     */
    @RawQuery
    suspend fun searchTasksRaw(query: SupportSQLiteQuery): List<Task>
}