package app.aced.data

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Upsert
import app.aced.core.learning.TaskInfo
import kotlinx.coroutines.flow.Flow

data class TaskSentence(val topic: String, @ColumnInfo(name = "prompt") val text: String)

@Dao
interface TaskDao {
    @Upsert
    suspend fun save(tasks: List<TaskRow>)

    /** Fails if an id exists, so a new task can never replace another one. */
    @Insert
    suspend fun add(tasks: List<TaskRow>)

    @Query("SELECT COUNT(*) FROM tasks")
    suspend fun count(): Int

    @Query("SELECT COUNT(*) FROM tasks")
    fun watchCount(): Flow<Int>

    @Query("SELECT * FROM tasks WHERE id = :id")
    suspend fun find(id: String): TaskRow?

    @Query("SELECT * FROM tasks WHERE module = :module ORDER BY id")
    suspend fun readAll(module: String): List<TaskRow>

    /** Only what the choice of tasks needs, because there can be thousands of tasks. */
    @Query("SELECT id, module, topic, type, source FROM tasks WHERE module = :module ORDER BY id")
    suspend fun readInfos(module: String): List<TaskInfo>

    @Query("SELECT DISTINCT topic FROM tasks WHERE module = :module")
    suspend fun readTopics(module: String): List<String>

    /** Without the tasks of a longer text, because their prompt is only a hint. */
    @Query("SELECT topic, prompt FROM tasks WHERE module = :module AND context_id IS NULL ORDER BY id")
    suspend fun readSentences(module: String): List<TaskSentence>
}

@Dao
interface TheoryDao {
    @Upsert
    suspend fun save(pages: List<TheoryRow>)

    @Query("SELECT * FROM theory WHERE module = :module AND topic = :topic")
    suspend fun find(module: String, topic: String): TheoryRow?

    @Query("SELECT * FROM theory WHERE module = :module")
    suspend fun readAll(module: String): List<TheoryRow>
}

/** Has no functions to change or delete an attempt, on purpose. Only [BackupStore] replaces the whole log. */
@Dao
interface AttemptDao {
    @Insert
    suspend fun add(attempt: AttemptRow): Long

    @Query("SELECT * FROM attempts ORDER BY id")
    suspend fun readAll(): List<AttemptRow>

    @Query("SELECT COUNT(*) FROM attempts")
    suspend fun count(): Int
}
