package app.aced.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction

/** What the user has read and finished. */
@Dao
interface ProgressDao {
    /** A smaller percentage than the saved one changes nothing. */
    @Transaction
    suspend fun saveReading(reading: ReadingRow) {
        addReading(reading)
        raiseReading(reading.module, reading.topic, reading.part, reading.percent)
    }

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun addReading(reading: ReadingRow)

    @Query(
        """
        UPDATE reading SET percent = :percent
        WHERE module = :module AND topic = :topic AND part = :part AND percent < :percent
        """,
    )
    suspend fun raiseReading(module: String, topic: String, part: String, percent: Int)

    @Query("SELECT * FROM reading WHERE module = :module")
    suspend fun readReading(module: String): List<ReadingRow>

    /** The first time stays. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun addMixedSet(mixedSet: MixedSetRow)

    @Query("SELECT topic FROM mixed_sets WHERE module = :module")
    suspend fun readFinishedTopics(module: String): List<String>
}
