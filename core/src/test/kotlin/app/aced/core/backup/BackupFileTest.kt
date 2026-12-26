package app.aced.core.backup

import app.aced.core.content.BadContentException
import app.aced.core.content.bankModules
import app.aced.core.content.json
import app.aced.core.content.reader
import app.aced.core.content.without
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

class BackupFileTest {
    private val file = writeBackup(sampleRows)

    /** Written by the app before it had parts, with invented sentences. */
    private val oldFile = checkNotNull(BackupFileTest::class.java.getResource("/backup-version-1.json")).readBytes()

    private val oldCounts = JsonObject(tablesOf(1).associate { it.name to JsonPrimitive(1) }).toString()

    @Test
    fun `every value comes back exactly`() {
        val rows = readRows(file)

        assertEquals(sampleRows.map { it.table.name }, rows.map { it.table.name })
        assertEquals(sampleRows.map { it.values }, rows.map { it.values })
        assertEquals(BACKUP_TABLES, rows.map { it.table }.distinct())
    }

    @Test
    fun `the header has the time and the number of answers`() {
        val header = readBackup({ file.inputStream() }, bankModules)

        assertEquals(savedAt, header.savedAt)
        assertEquals(2, header.answers)
    }

    @Test
    fun `a backup of an empty app is good`() {
        assertEquals(emptyList(), readRows(writeBackup(emptyList())))
    }

    @Test
    fun `a file that another program formatted is still good`() {
        val formatted = file.decodeToString().replace("\n", " \r\n  ").encodeToByteArray()

        assertEquals(sampleRows.size, readRows(formatted).size)
    }

    @Test
    fun `a file cut at any place is refused`() {
        val end = file.decodeToString().trimEnd().encodeToByteArray().size

        for (length in 0..<end) {
            assertFailsWith<BadContentException>("cut to $length") { readRows(file.copyOf(length)) }
        }
    }

    @Test
    fun `another file is refused`() {
        val others = listOf("", " ", "[", "[]", "{}", "[1]", "[{}]", "null", "<html></html>", "{\"schema\": 1}")

        for (text in others) {
            assertRefused("not a backup of Aced", text.encodeToByteArray())
        }

        assertRefused("not a backup of Aced", byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte()))
    }

    @Test
    fun `text after the end is refused`() {
        assertRefused("damaged", file + "{}".encodeToByteArray())
        assertRefused("damaged", file + file)
    }

    @Test
    fun `a broken letter is refused`() {
        val place = file.decodeToString().substringBefore("хованка").encodeToByteArray().size
        val broken = file.copyOf()
        broken[place] = 0x20

        assertRefused("damaged", broken)
    }

    @Test
    fun `a newer version is refused with its own reason, also if everything else is different`() {
        assertRefused("newer version of Aced", changeHeader("version", json("4")))
        assertRefused("newer version of Aced", "[{\"file\":\"aced-backup\",\"version\":4}]".encodeToByteArray())
        assertRefused("version 0", changeHeader("version", json("0")))
        assertRefused("\"version\" is not a whole number", changeHeader("version", json("\"1\"")))
        assertRefused("\"version\" is missing", changeHeader("version", JsonNull))
    }

    @Test
    fun `a backup of version 2 has the same rows`() {
        val rows = readRows(changeHeader("version", json("2")))

        assertEquals(sampleRows.map { it.values }, rows.map { it.values })
    }

    @Test
    fun `an answer of the level test comes back`() {
        val rows = sampleRows + row("attempts", 8L, 1_800_000_099_999, "2027-01-16", "t-1", "b2-first", "verb-patterns",
            "gap", "level_test", "hiding", true, 4L)

        assertEquals(rows.last().values, readRows(writeBackup(rows)).last().values)
    }

    @Test
    fun `a backup of version 1 has no parts and no reading`() {
        val rows = readRows(oldFile)

        assertEquals(tablesOf(1), rows.map { it.table }.distinct())
        assertEquals(listOf("module", "topic", "sections"), rows.first { it.table.name == "theory" }.table.columns.map { it.name })
        assertEquals(60, readBackup({ oldFile.inputStream() }, bankModules).answers)
    }

    @Test
    fun `a backup of version 1 with something of version 2 is refused`() {
        val text = oldFile.decodeToString()

        val withPart = text.replaceFirst("\"table\":\"theory\",", "\"table\":\"theory\",\"parts\":null,")
        assertRefused("\"parts\" is unknown", withPart.encodeToByteArray())

        val row = "{\"table\":\"reading\",\"module\":\"b2-first\",\"topic\":\"a\",\"part\":\"b\",\"percent\":1}"
        val withReading = text.trimEnd().removeSuffix("]").trimEnd() + ",\n$row\n]"
        assertRefused("belongs to no known table", withReading.encodeToByteArray())
    }

    @Test
    fun `the header must be complete`() {
        assertRefused("\"saved_at\" is missing", changeHeader("saved_at", JsonNull))
        assertRefused("\"saved_at\" is not a date", changeHeader("saved_at", json("\"yesterday\"")))
        assertRefused("\"counts\" is missing", changeHeader("counts", JsonNull))
        assertRefused("\"reading\" is missing", changeHeader("counts", json(oldCounts)))
        assertRefused("\"tasks\" is missing", changeHeader("counts", json("{}")))
    }

    @Test
    fun `a missing row is noticed`() {
        for (index in 1..sampleRows.size) {
            val parts = sampleParts().filterIndexed { place, _ -> place != index }

            assertRefused("", parts.toString().encodeToByteArray())
        }

        val withoutGoal = sampleParts().filter { it[TABLE] != json("\"daily_goals\"") }
        assertRefused("\"daily_goals\" has 0 rows, not 1", withoutGoal.toString().encodeToByteArray())
    }

    @Test
    fun `every column is required and has its type`() {
        for (table in BACKUP_TABLES) {
            for (column in table.columns) {
                val name = column.name
                val wrong = if (column.type == ColumnType.TEXT) "5" else "\"5\""

                assertRefused("\"$name\" is missing", changeRow(table.name) { it.without(name) })
                assertRefused("\"$name\" is not", changeValue(table.name, name, wrong))
                assertRefused("\"$name\" is not", changeValue(table.name, name, "[]"))

                if (!column.isOptional) {
                    assertRefused("\"$name\" is missing", changeValue(table.name, name, "null"))
                }
            }
        }
    }

    @Test
    fun `an unknown field or table is refused, because its data would be lost`() {
        assertRefused("\"note\" is unknown", changeValue("attempts", "note", "\"x\""))
        assertRefused("Row 1 belongs to no known table", changeValue("tasks", TABLE, "\"plans\""))
        assertRefused("Row 1 belongs to no known table", changeRow("tasks") { it.without(TABLE) })
    }

    @Test
    fun `values out of range are refused`() {
        assertRefused("Row 4, \"attempts\": \"id\"", changeValue("attempts", "id", "0"))
        assertRefused("\"id\" is too big", changeValue("attempts", "id", "9223372036854775807"))
        assertRefused("\"id\" is not a whole number", changeValue("attempts", "id", "9223372036854775808"))
        assertRefused("\"time\"", changeValue("attempts", "time", "-1"))
        assertRefused("\"seconds\"", changeValue("attempts", "seconds", "-1"))
        assertRefused("\"seconds\" is not", changeValue("attempts", "seconds", "3000000000"))
        assertRefused("\"seconds\" is not", changeValue("attempts", "seconds", "1.5"))
        assertRefused("\"answer\" is empty", changeValue("attempts", "answer", "\" \""))
        assertRefused("The mode \"exam\" is unknown", changeValue("attempts", "mode", "\"exam\""))
        assertRefused("The state \"LATER\" is unknown", changeValue("disputes", "state", "\"LATER\""))
        assertRefused("\"goal\" must be at least 1", changeValue("daily_goals", "goal", "0"))
        assertRefused("\"time\"", changeValue("hidden_tasks", "time", "-5"))
        assertRefused("\"time\"", changeValue("mixed_sets", "time", "-5"))
        assertRefused("\"percent\" must be at least 0", changeValue("reading", "percent", "-1"))
        assertRefused("\"percent\" must be at most 100", changeValue("reading", "percent", "101"))
    }

    @Test
    fun `a date must exist`() {
        for (date in listOf("2027-02-30", "2027-1-15", "15.01.2027", "+12027-01-15", "today")) {
            assertRefused("\"local_date\" is not a date", changeValue("attempts", "local_date", "\"$date\""))
            assertRefused("\"from_date\" is not a date", changeValue("daily_goals", "from_date", "\"$date\""))
        }
    }

    @Test
    fun `rows that point to nothing are refused`() {
        val attempt = changeValue("attempts", "task_id", "\"t-9\"")
        assertRefused("\"attempts\" needs \"t-9\", but it is not in \"tasks\"", attempt)

        val dispute = changeValue("disputes", "attempt_id", "4")
        assertRefused("\"disputes\" needs \"4\", but it is not in \"attempts\"", dispute)

        val hidden = changeValue("hidden_tasks", "task_id", "\"t-9\"")
        assertRefused("\"hidden_tasks\" needs \"t-9\", but it is not in \"tasks\"", hidden)
    }

    @Test
    fun `a row that is there twice is refused`() {
        for (row in sampleRows) {
            assertRefused("This row is there twice", writeBackup(sampleRows + row))
        }
    }

    @Test
    fun `a task that the app could not show is refused`() {
        assertRefused("The format \"essay\" is unknown", changeValue("tasks", "type", "\"essay\""))
        assertRefused("The exam \"c1-advanced\" is unknown", changeValue("tasks", "module", "\"c1-advanced\""))
        assertRefused("\"details\" is not valid JSON", changeValue("tasks", "details", "\"{\""))
        assertRefused("\"details\" is not a JSON object", changeValue("tasks", "details", "\"[]\""))
        assertRefused("\"accepted\" is missing", changeValue("tasks", "details", "\"{}\""))
        assertRefused("\"context_text\" is missing", changeValue("tasks", "context_text", "null", index = 1))
        assertRefused("\"gap_no\" is missing", changeValue("tasks", "gap_no", "null", index = 1))
    }

    @Test
    fun `a theory page that the app could not show is refused`() {
        assertRefused("\"sections\" is not valid JSON", changeValue("theory", "sections", "\"[\""))
        assertRefused("\"sections\" is not a list", changeValue("theory", "sections", "\"{}\""))
        assertRefused("section 1: \"title\" is missing", changeValue("theory", "sections", "\"[{}]\""))
        assertRefused("\"parts\" is not a list", changeValue("theory", "parts", "\"{}\""))

        val otherSource = "[{\\\"title\\\": \\\"Verbs\\\", \\\"sources\\\": [\\\"example-book:12B\\\"]}]"
        assertRefused("No section has the source", changeValue("theory", "parts", "\"$otherSource\""))
    }

    @Test
    fun `an old task that breaks a rule of the import is still accepted`() {
        val twoGaps = changeValue("tasks", "prompt", "\"He denied ____ it and ____ it.\"")

        assertEquals(sampleRows.size, readRows(twoGaps).size)
    }

    @Test
    fun `a reason never has the text of a task or an answer`() {
        val broken = file.decodeToString().replaceFirst("He denied", "He \u0000\"denied")
        val error = assertFailsWith<BadContentException> { readRows(broken.encodeToByteArray()) }

        assertTrue("denied" !in error.reason)
    }

    @Test
    fun `the import says what to do with a backup`() {
        val error = assertFailsWith<BadContentException> { reader.read(file) }

        assertContains(error.reason, "This is a backup")
    }

    private fun assertRefused(reason: String, bytes: ByteArray) {
        val error = assertFailsWith<BadContentException> { readRows(bytes) }

        assertContains(error.reason, reason)
    }
}
