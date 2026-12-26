package app.aced.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

/** What the user has read and finished. */
@Dao
interface ProgressDao {
    /** The new percentage takes the place of the saved one, also a smaller one. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveReading(reading: ReadingRow)

    @Query("SELECT * FROM reading WHERE module = :module")
    suspend fun readReading(module: String): List<ReadingRow>

    /** Only for tests, because newer versions of the app add no rows. The first time stays. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun addMixedSet(mixedSet: MixedSetRow)

    @Query("SELECT topic FROM mixed_sets WHERE module = :module")
    suspend fun readFinishedTopics(module: String): List<String>
}
