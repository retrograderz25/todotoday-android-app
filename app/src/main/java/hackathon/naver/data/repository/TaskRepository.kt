package hackathon.naver.data.repository

import androidx.sqlite.db.SimpleSQLiteQuery
import hackathon.naver.data.local.dao.CategoryDao
import hackathon.naver.data.local.dao.TaskDao
import hackathon.naver.data.local.entity.Category
import hackathon.naver.data.local.entity.Task
import kotlinx.coroutines.flow.Flow

/**
 * Repository quản lý việc truy cập dữ liệu cho Task và Category.
 * Lớp này trừu tượng hóa nguồn dữ liệu (trong trường hợp này là Room database)
 * và cung cấp một API sạch sẽ cho các tầng khác (như ViewModel) sử dụng.
 *
 * @param taskDao DAO cho các thao tác liên quan đến Task.
 * @param categoryDao DAO cho các thao tác liên quan đến Category.
 */
class TaskRepository(
    private val taskDao: TaskDao,
    private val categoryDao: CategoryDao
) {

    // --- Luồng dữ liệu (Data Flows) ---

    /** Một Flow chứa danh sách tất cả các công việc, tự động cập nhật khi có thay đổi. */
    val allTasks: Flow<List<Task>> = taskDao.getAllTasks()

    /** Một Flow chứa danh sách tất cả các danh mục, tự động cập nhật khi có thay đổi. */
    val allCategories: Flow<List<Category>> = categoryDao.getAllCategories()


    // --- Thao tác với Category ---

    /**
     * Chèn một danh mục mới vào cơ sở dữ liệu.
     * @param category Đối tượng Category cần chèn.
     */
    suspend fun insertCategory(category: Category) {
        categoryDao.insertCategory(category)
    }


    // --- Thao tác với Task (CRUD & Lấy theo ID) ---

    /**
     * Chèn một công việc mới vào cơ sở dữ liệu.
     * @param task Đối tượng Task cần chèn.
     */
    suspend fun insert(task: Task) {
        taskDao.insertTask(task)
    }

    /**
     * Cập nhật một công việc đã tồn tại.
     * @param task Đối tượng Task cần cập nhật.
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
     * Lấy một công việc cụ thể dựa vào ID.
     * @param id ID của công việc cần tìm.
     * @return Đối tượng Task nếu tìm thấy, ngược lại trả về null.
     */
    suspend fun getTaskById(id: Int): Task? {
        return taskDao.getTaskById(id)
    }


    // --- Logic tìm kiếm nâng cao ---

    /**
     * Tìm kiếm công việc dựa trên nhiều tiêu chí một cách linh hoạt.
     * Xây dựng một câu lệnh SQL động để truy vấn.
     *
     * @param keyword Từ khóa tìm kiếm trong tiêu đề hoặc mô tả.
     * @param startDate Ngày bắt đầu (dưới dạng Long/timestamp) để lọc theo hạn chót.
     * @param endDate Ngày kết thúc (dưới dạng Long/timestamp) để lọc theo hạn chót.
     * @param categories Danh sách các tên danh mục cần lọc.
     * @return Danh sách các Task thỏa mãn điều kiện tìm kiếm.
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

        // Thêm điều kiện tìm kiếm theo từ khóa
        if (!keyword.isNullOrBlank()) {
            queryBuilder.append(" AND (title LIKE ? OR description LIKE ?)")
            args.add("%$keyword%")
            args.add("%$keyword%")
        }

        // Thêm điều kiện lọc theo ngày bắt đầu
        if (startDate != null) {
            queryBuilder.append(" AND deadline >= ?")
            args.add(startDate)
        }

        // Thêm điều kiện lọc theo ngày kết thúc
        if (endDate != null) {
            queryBuilder.append(" AND deadline <= ?")
            args.add(endDate)
        }

        // Thêm điều kiện lọc theo danh mục
        if (!categories.isNullOrEmpty()) {
            queryBuilder.append(" AND category IN (")
            // Thêm các placeholder '?' cho mỗi danh mục một cách an toàn
            queryBuilder.append(categories.joinToString(separator = ",") { "?" })
            queryBuilder.append(")")
            args.addAll(categories)
        }

        val query = SimpleSQLiteQuery(queryBuilder.toString(), args.toTypedArray())
        return taskDao.searchTasksRaw(query)
    }

    /**
     * Xóa một phân loại.
     * @param category Đối tượng Category cần xóa.
     */
    suspend fun deleteCategory(category: Category) {
        categoryDao.deleteCategory(category)
    }

    /**
     * Cập nhật phân loại cho một danh sách các công việc.
     * Dùng để chuyển các công việc từ phân loại bị xóa sang một phân loại mặc định.
     * @param tasks Danh sách các công việc cần cập nhật.
     * @param newCategory Tên phân loại mới.
     */
    suspend fun updateCategoryForTasks(tasks: List<Task>, newCategory: String) {
        tasks.forEach { task ->
            taskDao.updateTask(task.copy(category = newCategory))
        }
    }
}