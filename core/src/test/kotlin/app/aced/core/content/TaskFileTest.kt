package app.aced.core.content

import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray

private const val CHOICE = 0
private const val GAP = 1
private const val MISTAKE = 2
private const val KWT = 3
private const val TEXT_GAP = 4

class TaskFileTest {
    private val sample = readSample("sample-bank.json")

    @Test
    fun `the sample file gives 6 tasks`() {
        val content = readContent(sample)

        assertEquals(6, content.tasks.size)
        assertEquals(emptyList(), content.rejected)
    }

    @Test
    fun `without accepted only sample-02 is rejected`() {
        val content = readContent(sample.change("exercises", GAP) { it.without("accepted") })

        assertEquals(5, content.tasks.size)
        assertEquals(listOf(Rejected("sample-02", "\"accepted\" is missing")), content.rejected)
    }

    @Test
    fun `a task keeps all its fields`() {
        val tasks = readContent(sample).tasks
        val kwt = tasks[KWT]
        val gapInText = checkNotNull(tasks[TEXT_GAP].textGap)

        assertEquals("b2-first", kwt.module)
        assertEquals("prep-ing", kwt.topic)
        assertEquals("kwt", kwt.type)
        assertEquals("murphy5:60C", kwt.source)
        assertEquals(setOf("keyword", "gap", "accepted"), kwt.details.keys)
        assertNull(kwt.textGap)

        assertEquals("sample-text-1", gapInText.text.id)
        assertEquals("Release day", gapInText.text.title)
        assertEquals(1, gapInText.number)
    }

    @Test
    fun `every required field is really required`() {
        val required = listOf("topic", "type", "prompt", "rule", "source", "origin")

        for (field in required) {
            assertRejected(GAP, "\"$field\" is missing") { it.without(field) }
        }

        for (field in listOf("options", "answer")) {
            assertRejected(CHOICE, "\"$field\" is missing") { it.without(field) }
        }

        for (field in listOf("keyword", "gap", "accepted")) {
            assertRejected(KWT, "\"$field\" is missing") { it.without(field) }
        }
    }

    @Test
    fun `a task without an id is named by its place`() {
        val content = readContent(sample.change("exercises", GAP) { it.without("id") })

        assertEquals(listOf(Rejected("#2", "\"id\" is missing")), content.rejected)
    }

    @Test
    fun `a task that is not an object does not stop the others`() {
        val exercises = sample.getValue("exercises").jsonArray + json("\"text\"") + json("null")
        val content = readContent(sample.with("exercises", JsonArray(exercises)))

        assertEquals(6, content.tasks.size)
        assertEquals(listOf("#7", "#8"), content.rejected.map { it.name })
    }

    @Test
    fun `tasks with the same id are rejected`() {
        val content = readContent(sample.change("exercises", GAP) { it.with("id", json("\"sample-01\"")) })

        assertEquals(4, content.tasks.size)
        assertEquals(listOf("sample-01", "sample-01"), content.rejected.map { it.name })
    }

    @Test
    fun `wrong values are rejected`() {
        assertRejected(GAP, "\"id\" may have only") { it.with("id", json("\"Sample 2\"")) }
        assertRejected(GAP, "The topic \"cooking\" is unknown") { it.with("topic", json("\"cooking\"")) }
        assertRejected(GAP, "The format \"essay\" is unknown") { it.with("type", json("\"essay\"")) }
        assertRejected(GAP, "The origin \"found\" is unknown") { it.with("origin", json("\"found\"")) }
        assertRejected(GAP, "\"copied_from\" is missing") { it.with("origin", json("\"book\"")) }
        assertRejected(GAP, "\"rule\" is empty") { it.with("rule", json("\" \"")) }
        assertRejected(GAP, "\"prompt\" is not text") { it.with("prompt", json("5")) }
        assertRejected(GAP, "\"accepted\" is empty") { it.with("accepted", json("[]")) }
        assertRejected(GAP, "\"accepted\" is empty") { it.with("accepted", json("[\"breaking\", \"\"]")) }
        assertRejected(GAP, "\"accepted\" is not a list") { it.with("accepted", json("\"breaking\"")) }
    }

    @Test
    fun `source is written as in the guide`() {
        for (source in listOf("murphy5:53A", "destination-b2:17", "destination-b2:p198")) {
            val file = sample.change("exercises", GAP) { it.with("source", json("\"$source\"")) }
            assertEquals(source, readContent(file).tasks[GAP].source)
        }

        for (source in listOf("murphy5", "Murphy, unit 53", "murphy5:", "murphy5:A", "murphy5:53a", "murphy5:p")) {
            assertRejected(GAP, "The source \"$source\"") { it.with("source", json("\"$source\"")) }
        }
    }

    @Test
    fun `a prompt has exactly one place to answer`() {
        val wrongPrompts = listOf(
            "She admitted breaking it.",
            "She ____ (admit) ____ (break) it.",
            "She admitted _____ (break) it.",
            "She admitted ___ (break) it.",
            "She [[admit]] ____ (break) it.",
            "She [[admit]] [[break]] it.",
            "She admitted [[]] it.",
            "She admitted [[break it.",
        )

        for (prompt in wrongPrompts) {
            assertRejected(GAP, "\"prompt\" must have exactly one") { it.with("prompt", json("\"$prompt\"")) }
        }

        assertRejected(CHOICE, "\"prompt\" must have exactly one") { it.with("prompt", json("\"We [[buy]] it.\"")) }
        assertRejected(MISTAKE, "\"prompt\" must have exactly one") { it.with("prompt", json("\"No marks\"")) }
        assertRejected(KWT, "\"gap\" must have exactly one") { it.with("gap", json("\"I am you soon.\"")) }
        assertRejected(KWT, "\"prompt\" must not have") { it.with("prompt", json("\"I am ____.\"")) }
        assertRejected(TEXT_GAP, "\"prompt\" must not have") { it.with("prompt", json("\"____ (postpone)\"")) }
    }

    @Test
    fun `options are different and one of them is the answer`() {
        assertRejected(CHOICE, "\"options\" must have 2 to 5") { it.with("options", json("[\"to buy\"]")) }
        assertRejected(CHOICE, "\"options\" must have 2 to 5") {
            it.with("options", json("[\"to buy\", \"b\", \"c\", \"d\", \"e\", \"f\"]"))
        }
        assertRejected(CHOICE, "An option repeats") { it.with("options", json("[\"to buy\", \"to buy \"]")) }
        assertRejected(CHOICE, "\"answer\" is not one") { it.with("answer", json("\"To buy\"")) }
    }

    @Test
    fun `answers to a key word transformation have the key word and the right length`() {
        val wrongAnswers = mapOf(
            "excited to be seeing" to "does not have the key word",
            "looking forwards to seeing" to "does not have the key word",
            "really looking forward to finally seeing" to "has 6 words, not 2 to 5",
            "forward" to "has 1 words, not 2 to 5",
        )

        for ((answer, reason) in wrongAnswers) {
            val accepted = json("[\"looking forward to seeing\", \"$answer\"]")
            assertRejected(KWT, "The answer \"$answer\" $reason") { it.with("accepted", accepted) }
        }

        assertRejected(KWT, "\"keyword\" must be one word") { it.with("keyword", json("\"LOOK FORWARD\"")) }
    }

    @Test
    fun `a gap in a text needs its text and its marker`() {
        assertRejected(TEXT_GAP, "\"context_id\" and \"gap_no\"") { it.without("gap_no") }
        assertRejected(TEXT_GAP, "\"context_id\" and \"gap_no\"") { it.without("context_id") }
        assertRejected(TEXT_GAP, "The text \"other\" is unknown") { it.with("context_id", json("\"other\"")) }
        assertRejected(TEXT_GAP, "must have {{3}} once, but has it 0 times") { it.with("gap_no", json("3")) }
        assertRejected(TEXT_GAP, "\"gap_no\" is not a whole number") { it.with("gap_no", json("\"1\"")) }
    }

    @Test
    fun `a broken text rejects only its own tasks`() {
        val content = readContent(sample.change("contexts", 0) { it.without("text") })

        assertEquals(4, content.tasks.size)
        assertEquals(listOf("sample-05", "sample-06"), content.rejected.map { it.name })
        assertContains(content.rejected.first().reason, "The text \"sample-text-1\" is broken: \"text\" is missing")
    }

    private fun assertRejected(index: Int, reason: String, change: (JsonObject) -> JsonObject) {
        val content = readContent(sample.change("exercises", index, change))

        assertEquals(5, content.tasks.size, "Not rejected, expected: $reason")
        assertContains(content.rejected.single().reason, reason)
    }
}
