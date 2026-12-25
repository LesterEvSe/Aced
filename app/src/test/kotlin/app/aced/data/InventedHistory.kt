package app.aced.data

import androidx.room.withTransaction
import app.aced.core.backup.BACKUP_TABLES
import app.aced.core.learning.Dispute
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneOffset
import kotlin.random.Random

private val TOPICS = listOf("verb-patterns", "prep-ing", "used-to")

private const val SECTIONS = """[{"title":"Verb + -ing","source":"example-book:12A","page":34,""" +
    """"blocks":[{"kind":"text","text":"Some verbs take the -ing form."}]}]"""

private const val PARTS = """[{"title":"Verbs","sources":["example-book:12A"]}]"""

val LAST_DAY: LocalDate = LocalDate.parse("2027-03-01")

/** Tasks, theory, answers and decisions with invented sentences. The same [seed] gives the same data. */
class InventedHistory(seed: Int, private val taskCount: Int, private val answerCount: Int, private val days: Int) {
    private val random = Random(seed)

    suspend fun save(database: AcedDatabase) = database.withTransaction {
        val decisions = database.decisions()

        database.tasks().save(List(taskCount, ::makeTask))
        database.theory().save(TOPICS.map { TheoryRow("b2-first", it, SECTIONS, PARTS) })

        for (number in 0..<answerCount) {
            val id = database.attempts().add(makeAttempt(number))

            if (number % 40 == 0) {
                val state = Dispute.entries.random(random)
                decisions.addDispute(DisputeRow(id, state, random.nextLong(1_000_000_000_000)))
            }
        }

        decisions.hideTask(HiddenTaskRow("task-5", 1_800_000_000_007))
        decisions.saveSwitches(TOPICS.map { TopicSwitchRow("b2-first", it, it != "used-to") })
        decisions.saveDailyGoal(DailyGoalRow(LAST_DAY.minusDays(days.toLong()).toString(), 5))
        decisions.saveDailyGoal(DailyGoalRow(LAST_DAY.minusDays(3).toString(), 6))
        database.progress().saveReading(ReadingRow("b2-first", "prep-ing", "example-book:12A", 40))
        database.progress().addMixedSet(MixedSetRow("b2-first", "verb-patterns", 1_800_000_000_008))
        decisions.saveSetting(SettingRow("example", "value ${random.nextInt()}"))
    }

    private fun makeTask(number: Int): TaskRow {
        val isInText = number % 3 == 0

        return TaskRow(
            id = "task-$number",
            module = "b2-first",
            topic = TOPICS[number % TOPICS.size],
            type = "gap",
            prompt = if (isInText) "(hide)" else "My uncle ____ (hide) key number $number.",
            textGap = if (isInText) TextGapColumns("text-$number", null, "He {{1}} it.", 1) else null,
            rule = "rule $number",
            source = "murphy5:53A",
            origin = "generated",
            copiedFrom = null,
            details = """{"accepted":["hides $number"]}""",
        )
    }

    private fun makeAttempt(number: Int): AttemptRow {
        val day = LAST_DAY.minusDays(days - 1L - number.toLong() * days / answerCount)
        val taskNumber = random.nextInt(taskCount)

        return AttemptRow(
            time = LocalDateTime.of(day, LocalTime.NOON).toInstant(ZoneOffset.UTC).toEpochMilli() + number,
            localDate = day.toString(),
            taskId = "task-$taskNumber",
            module = "b2-first",
            topic = TOPICS[taskNumber % TOPICS.size],
            type = "gap",
            mode = if (random.nextBoolean()) "daily" else "series",
            answer = "my \"answer\" $number, хованка",
            correct = random.nextInt(4) > 0,
            seconds = random.nextInt(200),
        )
    }
}

/** Every row of every table. */
suspend fun AcedDatabase.readEverything(): Map<String, List<List<Any?>>> = withTransaction {
    BACKUP_TABLES.associate { table ->
        val rows = mutableListOf<List<Any?>>()
        openHelper.writableDatabase.readRows(table) { rows += it.values }

        table.name to rows
    }
}
