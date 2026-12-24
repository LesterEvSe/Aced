package app.aced.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

/**
 * Tasks, theory and the history of answers.
 *
 * To change a table, increase the version and add a migration. Never use destructive migration:
 * it would delete the history.
 */
@Database(
    entities = [TaskRow::class, TheoryRow::class, AttemptRow::class],
    version = 1,
    exportSchema = true,
)
abstract class AcedDatabase : RoomDatabase() {
    abstract fun tasks(): TaskDao
    abstract fun theory(): TheoryDao
    abstract fun attempts(): AttemptDao

    companion object {
        fun open(context: Context): AcedDatabase =
            Room.databaseBuilder(context, AcedDatabase::class.java, "aced.db").build()
    }
}
