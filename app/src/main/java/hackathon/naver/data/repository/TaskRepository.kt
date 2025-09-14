package hackathon.naver.data.repository

import androidx.sqlite.db.SimpleSQLiteQuery
import hackathon.naver.data.local.dao.CategoryDao
import hackathon.naver.data.local.dao.TaskDao
import hackathon.naver.data.local.entity.Category
import hackathon.naver.data.local.entity.Task
import kotlinx.coroutines.flow.Flow

/**
 * Repository quản lý việc truy cập dữ liệu cho Task và Category.
 * Lớp này trừu tượng hóa các nguồn dữ liệu (ở đây là Room database) và cung cấp
 * một API sạch sẽ, tập trung cho các tầng khác của ứng dụng (ví dụ: ViewModel).
 *
 * @property taskDao DAO để thực hiện các thao tác với bảng Task.
 * @property categoryDao DAO để thực hiện các thao tác với bảng Category.
 */
class TaskRepository(
    private val taskDao: TaskDao,
    private val categoryDao: CategoryDao
) {

    //region Public Data Flows

    /**
     * Một Flow cung cấp danh sách tất cả các công việc, tự động cập nhật khi có thay đổi.
     */
    val allTasks: Flow<List<Task>> = taskDao.getAllTasks()

    /**
     * Một Flow cung cấp danh sách tất cả các danh mục, tự động cập nhật khi có thay đổi.
     */
    val allCategories: Flow<List<Category>> = categoryDao.getAllCategories()

    //endregion

    //region Task Operations

    /**
     * Chèn một công việc mới vào cơ sở dữ liệu.
     * @param task Đối tượng Task cần chèn.
     */
    suspend fun insert(task: Task) {
        taskDao.insertTask(task)
    }

    /**
     * Cập nhật một công việc đã tồn tại.
     * @param task Đối tượng Task chứa dữ liệu đã được cập nhật.
     */
    suspend fun update(task: Task) {
        taskDao.updateTask(task)
    }

    /**
     * Xóa một công việc khỏi cơ sở dữ liệu.
     * @param task Đối tượng Task cần xóa.
     */
    suspend fun delete(task: Task) {
        taskDao.deleteTask(task)
    }

    /**
     * Lấy một công việc cụ thể dựa vào ID của nó.
     * @param id ID của công việc cần truy vấn.
     * @return Đối tượng Task nếu tìm thấy, ngược lại trả về null.
     */
    suspend fun getTaskById(id: Int): Task? {
        return taskDao.getTaskById(id)
    }

    /**
     * Cập nhật danh mục cho một danh sách các công việc.
     * Dùng để chuyển các công việc từ danh mục bị xóa sang một danh mục mặc định.
     * @param tasks Danh sách các công việc cần cập nhật.
     * @param newCategory Tên của danh mục mới.
     */
    suspend fun updateCategoryForTasks(tasks: List<Task>, newCategory: String) {
        tasks.forEach { task ->
            taskDao.updateTask(task.copy(category = newCategory))
        }
    }

    //endregion

    //region Category Operations

    /**
     * Chèn một danh mục mới vào cơ sở dữ liệu.
     * @param category Đối tượng Category cần chèn.
     */
    suspend fun insertCategory(category: Category) {
        categoryDao.insertCategory(category)
    }

    /**
     * Xóa một danh mục khỏi cơ sở dữ liệu.
     * @param category Đối tượng Category cần xóa.
     */
    suspend fun deleteCategory(category: Category) {
        categoryDao.deleteCategory(category)
    }

    //endregion

    //region Advanced Search

    /**
     * Tìm kiếm công việc dựa trên nhiều tiêu chí lọc một cách linh hoạt.
     * Phương thức này xây dựng một câu lệnh SQL động để truy vấn dữ liệu.
     *
     * @param keyword Từ khóa để tìm kiếm trong tiêu đề hoặc mô tả của công việc.
     * @param startDate Mốc thời gian bắt đầu (timestamp) để lọc theo hạn chót.
     * @param endDate Mốc thời gian kết thúc (timestamp) để lọc theo hạn chót.
     * @param categories Danh sách các tên danh mục cần lọc.
     * @return Danh sách các Task thỏa mãn tất cả các điều kiện tìm kiếm đã cung cấp.
     */
    suspend fun searchTasks(
        keyword: String?,
        startDate: Long?,
        endDate: Long?,
        categories: List<String>?
    ): List<Task> {
        // Bắt đầu câu truy vấn với điều kiện luôn đúng để dễ dàng nối các mệnh đề AND.
        val queryBuilder = StringBuilder("SELECT * FROM tasks WHERE 1=1")
        val args = mutableListOf<Any>()

        // Thêm điều kiện tìm kiếm theo từ khóa (nếu có)
        if (!keyword.isNullOrBlank()) {
            queryBuilder.append(" AND (title LIKE ? OR description LIKE ?)")
            args.add("%$keyword%")
            args.add("%$keyword%")
        }

        // Thêm điều kiện lọc theo ngày bắt đầu (nếu có)
        if (startDate != null) {
            queryBuilder.append(" AND deadline >= ?")
            args.add(startDate)
        }

        // Thêm điều kiện lọc theo ngày kết thúc (nếu có)
        if (endDate != null) {
            queryBuilder.append(" AND deadline <= ?")
            args.add(endDate)
        }

        // Thêm điều kiện lọc theo danh mục (nếu có)
        if (!categories.isNullOrEmpty()) {
            // Xây dựng chuỗi placeholder (?,?,?) một cách an toàn
            val placeholders = categories.joinToString(separator = ",") { "?" }
            queryBuilder.append(" AND category IN ($placeholders)")
            args.addAll(categories)
        }

        // Tạo và thực thi truy vấn SQL thô
        val query = SimpleSQLiteQuery(queryBuilder.toString(), args.toTypedArray())
        return taskDao.searchTasksRaw(query)
    }

    //endregion
}