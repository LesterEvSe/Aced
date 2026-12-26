package app.aced.core.learning

import app.aced.core.content.Topic
import app.aced.core.content.TopicGroup
import java.time.LocalDate
import java.time.format.DateTimeParseException

private const val PLANNED = "planned"
private const val BY_HAND = "by-hand"

/** The [id] is saved with every test, so it must not change. */
enum class TestKind(val id: String) { TOPIC("topic"), GROUP("group") }

/** What a test asks about: one topic, or all topics of a group. */
data class TestSubject(val kind: TestKind, val id: String, val name: String)

fun testOf(topic: Topic) = TestSubject(TestKind.TOPIC, topic.id, topic.name)

fun testOf(group: TopicGroup) = TestSubject(TestKind.GROUP, group.id, group.name)

/** A test that was solved to the end. Its result is always calculated from the log. */
data class SavedTest(
    val kind: TestKind,
    /** Of the topic or the group. */
    val id: String,
    val date: LocalDate,
    /** The ids of its attempts, in the order of the answers. */
    val attempts: List<Long>,
    /** It was the turn of this test on the path. Other tests were started by hand. */
    val isPlanned: Boolean,
) {
    fun isAbout(subject: TestSubject): Boolean = kind == subject.kind && id == subject.id

    /** For example "topic articles 2027-01-31 planned 12,13,14". */
    fun toText(): String {
        val reason = if (isPlanned) PLANNED else BY_HAND

        return listOf(kind.id, id, date, reason, attempts.joinToString(",")).joinToString(" ")
    }
}

fun writeTests(tests: List<SavedTest>): String = tests.joinToString("\n") { it.toText() }

/** A damaged line is left out, so the app always starts. */
fun readTests(text: String?): List<SavedTest> = text.orEmpty().lines().mapNotNull(::readTest)

private fun readTest(line: String): SavedTest? {
    val fields = line.split(' ')

    if (fields.size != 5) return null

    val kind = TestKind.entries.find { it.id == fields[0] } ?: return null
    val date = readDate(fields[2]) ?: return null
    val attempts = fields[4].split(',').map { it.toLongOrNull() ?: return null }

    return SavedTest(kind, fields[1], date, attempts, isPlanned = fields[3] == PLANNED)
}

private fun readDate(text: String): LocalDate? =
    try {
        LocalDate.parse(text)
    } catch (_: DateTimeParseException) {
        null
    }
