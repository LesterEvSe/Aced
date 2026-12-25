package app.aced.core.backup

import app.aced.core.content.bankModules
import java.io.File
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private const val TASKS = 3_000
private const val ATTEMPTS_IN_FILE = 50_000
private const val MEGABYTE = 1024 * 1024

class BigBackupTest {
    private val file = File.createTempFile("aced", ".json")

    @AfterTest
    fun delete() {
        file.delete()
    }

    @Test
    fun `a long history is read without keeping it in memory`() {
        write()

        val before = measureMemory()
        var rows = 0
        var mostUsed = 0L

        readBackup({ file.inputStream() }, bankModules) {
            rows++

            if (rows % 10_000 == 0) {
                mostUsed = maxOf(mostUsed, measureMemory() - before)
            }
        }

        assertEquals(TASKS + ATTEMPTS_IN_FILE, rows)
        println("Big backup: ${file.length() / MEGABYTE} MB in the file, ${mostUsed / MEGABYTE} MB in memory")
        assertTrue(mostUsed < 20 * MEGABYTE, "It keeps $mostUsed bytes")
    }

    private fun write() = file.outputStream().use { output ->
        val writer = BackupWriter(output)
        val counts = BACKUP_TABLES.associate { it.name to 0 }
        val filled = counts + mapOf("tasks" to TASKS, ATTEMPTS to ATTEMPTS_IN_FILE)

        writer.start(BackupHeader(savedAt, filled))

        for (number in 1..TASKS) {
            writer.add(
                row("tasks", "t-$number", "b2-first", "verb-patterns", "gap", "He denied ____ (hide) key $number.",
                    null, null, null, null, "deny + -ing", "murphy5:53A", "generated", null, DETAILS),
            )
        }

        for (number in 1..ATTEMPTS_IN_FILE) {
            val taskId = "t-${number % TASKS + 1}"

            writer.add(
                row("attempts", number.toLong(), 1_800_000_000_000 + number, "2027-01-15", taskId, "b2-first",
                    "verb-patterns", "gap", "daily", "hiding $number", true, 9L),
            )
        }

        writer.finish()
    }

    /** What is really in use, without garbage. */
    private fun measureMemory(): Long {
        val runtime = Runtime.getRuntime()
        System.gc()

        return runtime.totalMemory() - runtime.freeMemory()
    }
}
