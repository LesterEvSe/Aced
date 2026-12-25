package app.aced.data

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Upsert
import app.aced.core.learning.Dispute

/** An answer that the user accepted after a dispute. */
data class AcceptedAnswer(@ColumnInfo(name = "task_id") val taskId: String, val answer: String)

/** Everything that the user decided: disputes, hidden tasks, open topics and settings. */
@Dao
interface DecisionDao {
    /** A dispute that exists stays as it is, because it may be decided already. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun addDispute(dispute: DisputeRow)

    @Query("UPDATE disputes SET state = :state WHERE attempt_id = :attemptId")
    suspend fun decideDispute(attemptId: Long, state: Dispute)

    @Query("SELECT * FROM disputes")
    suspend fun readDisputes(): List<DisputeRow>

    /** The oldest first, without the attempts at hidden tasks. */
    @Query(
        """
        SELECT attempts.* FROM attempts
        JOIN disputes ON disputes.attempt_id = attempts.id
        WHERE disputes.state = 'OPEN' AND attempts.task_id NOT IN (SELECT task_id FROM hidden_tasks)
        ORDER BY attempts.id
        """,
    )
    suspend fun readOpenDisputes(): List<AttemptRow>

    @Query(
        """
        SELECT attempts.task_id, attempts.answer FROM attempts
        JOIN disputes ON disputes.attempt_id = attempts.id
        WHERE disputes.state = 'ACCEPTED' AND attempts.task_id IN (:taskIds)
        ORDER BY attempts.id
        """,
    )
    suspend fun readAcceptedAnswers(taskIds: List<String>): List<AcceptedAnswer>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun hideTask(task: HiddenTaskRow)

    @Query("DELETE FROM hidden_tasks WHERE task_id = :taskId")
    suspend fun showTask(taskId: String)

    /** The newest first. */
    @Query("SELECT * FROM hidden_tasks ORDER BY time DESC, task_id")
    suspend fun readHiddenTasks(): List<HiddenTaskRow>

    @Upsert
    suspend fun saveSwitches(switches: List<TopicSwitchRow>)

    @Query("SELECT * FROM topic_switches WHERE module = :module")
    suspend fun readSwitches(module: String): List<TopicSwitchRow>

    /** A second goal on the same day replaces the first one. */
    @Upsert
    suspend fun saveDailyGoal(goal: DailyGoalRow)

    @Query("SELECT * FROM daily_goals")
    suspend fun readDailyGoals(): List<DailyGoalRow>

    @Upsert
    suspend fun saveSetting(setting: SettingRow)

    @Query("SELECT value FROM settings WHERE name = :name")
    suspend fun readSetting(name: String): String?
}
