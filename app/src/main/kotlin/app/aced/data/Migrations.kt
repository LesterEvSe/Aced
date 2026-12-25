package app.aced.data

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/** Adds the parts of a theory page, how much was read, and the finished mixed sets. It changes no old row. */
private val toVersion2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE theory ADD COLUMN parts TEXT")

        db.execSQL(
            """
            CREATE TABLE reading (
                module TEXT NOT NULL,
                topic TEXT NOT NULL,
                part TEXT NOT NULL,
                percent INTEGER NOT NULL,
                PRIMARY KEY(module, topic, part)
            )
            """,
        )

        db.execSQL(
            """
            CREATE TABLE mixed_sets (
                module TEXT NOT NULL,
                topic TEXT NOT NULL,
                time INTEGER NOT NULL,
                PRIMARY KEY(module, topic)
            )
            """,
        )
    }
}

/** Every step from an older version. Never remove one: a phone can still have that version. */
internal val MIGRATIONS = arrayOf<Migration>(toVersion2)
