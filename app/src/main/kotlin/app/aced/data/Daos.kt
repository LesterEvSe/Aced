package app.aced.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Upsert
import app.aced.core.learning.TaskInfo
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskDao {
    @Upsert
    suspend fun save(tasks: List<TaskRow>)

    @Query("SELECT COUNT(*) FROM tasks")
    suspend fun count(): Int

    @Query("SELECT COUNT(*) FROM tasks")
    fun watchCount(): Flow<Int>

    @Query("SELECT * FROM tasks WHERE id = :id")
    suspend fun find(id: String): TaskRow?

    /** Only what the choice of tasks needs, because there can be thousands of tasks. */
    @Query("SELECT id, module, topic, type FROM tasks WHERE module = :module ORDER BY id")
    suspend fun readInfos(module: String): List<TaskInfo>
}

@Dao
interface TheoryDao {
    @Upsert
    suspend fun save(pages: List<TheoryRow>)

    @Query("SELECT * FROM theory WHERE module = :module AND topic = :topic")
    suspend fun find(module: String, topic: String): TheoryRow?
}

/** Has no functions to change or delete an attempt, on purpose. */
@Dao
interface AttemptDao {
    @Insert
    suspend fun add(attempt: AttemptRow): Long

    @Query("SELECT * FROM attempts ORDER BY id")
    suspend fun readAll(): List<AttemptRow>
}
