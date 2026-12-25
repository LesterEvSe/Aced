package app.aced.core.newtasks

import app.aced.core.content.BadContentException
import app.aced.core.content.Rejected
import app.aced.core.content.change
import app.aced.core.content.json
import app.aced.core.content.readSample
import app.aced.core.content.with
import app.aced.core.content.without
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonArray

class TaskReplyTest {
    /** Four tasks without a longer text. Their sentences differ from the examples in the prompt. */
    private val file: JsonObject = readSample("sample-bank.json").let { sample ->
        val tasks = sample.getValue("exercises").jsonArray.take(4)
        val alone = sample.without("contexts").with("exercises", JsonArray(tasks))

        alone
            .setPrompt(0, "They can't afford ____ a boat.")
            .setPrompt(1, "He admitted ____ (hide) the keys.")
            .setPrompt(3, "We are excited about meeting them.")
    }

    @Test
    fun `everything around the JSON is ignored`() {
        val replies = listOf(
            "$file",
            "```json\n$file\n```",
            "Here are {4} tasks, as you [asked]:\n\n```json\n$file\n```\nI hope they help! :} ]",
            "A draft: ${file.with("exercises", json("[]"))}\nThe final file: $file",
            "{\"result\": $file}",
        )

        for (reply in replies) {
            val result = read(reply)

            assertEquals(emptyList(), result.rejected)
            assertEquals(listOf(1, 2, 3, 4), result.tasks.map { it.number })
            assertFalse(result.tasks.any { it.isRepeated })
        }
    }

    @Test
    fun `brackets and quotes inside a sentence do not end the JSON`() {
        val sentence = "She said \"no}\" and \\ ] admitted ____ (hide) it."
        val changed = file.change("exercises", 1) { it.with("prompt", JsonPrimitive(sentence)) }

        assertEquals(sentence, read("Done: $changed").tasks[1].task.prompt)
    }

    @Test
    fun `one broken task keeps the others`() {
        val broken = file.change("exercises", 1) { it.without("accepted") }
        val result = read("```json\n$broken\n```")

        assertEquals(3, result.tasks.size)
        assertEquals(listOf(Rejected("sample-02", "\"accepted\" is missing")), result.rejected)
    }

    @Test
    fun `a broken task without an id is named by its place`() {
        val items = JsonArray(file.getValue("exercises").jsonArray + json("7"))
        val changed = file.with("exercises", items).change("exercises", 0) { it.without("id").without("rule") }

        assertEquals(listOf("#1", "#5"), read("$changed").rejected.map { it.name })
    }

    @Test
    fun `a reply that cannot be used has a reason`() {
        val text = file.toString()

        assertEquals("There is no complete", explain("Sorry, I cannot do that.").take(20))
        assertEquals("There is no complete", explain("").take(20))
        assertEquals("There is no complete", explain(text.dropLast(20)).take(20))
        assertContains(explain(text.replaceFirst(":", " ")), "not valid JSON")
        assertContains(explain("${file.with("schema", json("2"))}"), "\"schema\" is not 1")
        assertContains(explain("${file.with("module", json("\"c1-advanced\""))}"), "is unknown")
        assertContains(explain("${file.with("exercises", json("null"))}"), "\"exercises\" is missing")
        assertContains(explain("${file.with("theory", json("[]"))}"), "both tasks and theory")
    }

    @Test
    fun `a reply can never bring theory`() {
        val theory = readSample("sample-theory.json").getValue("theory")
        val reply = file.with("theory", theory)

        assertContains(explain("$reply"), "both tasks and theory")
        assertContains(explain("${readSample("sample-theory.json")}"), "There is no complete")
    }

    @Test
    fun `every task gets a new id from the app and is always generated`() {
        val changed = file.change("exercises", 0) {
            it.with("id", json("\"sample-02\"")).with("origin", json("\"book\"")).without("copied_from")
        }.change("exercises", 2) { it.without("origin").with("copied_from", json("\"murphy5:53.2/4\"")) }

        val result = read("$changed")
        val ids = result.tasks.map { it.task.id }

        assertEquals(4, ids.toSet().size)
        assertTrue(ids.all { it.startsWith("generated-") })
        assertEquals(setOf("generated"), result.tasks.map { it.task.origin }.toSet())
        assertTrue(result.tasks.all { it.task.copiedFrom == null })
    }

    @Test
    fun `a task must have a topic, a format and a source from the prompt`() {
        val order = TaskOrder(
            b2First,
            listOf(topicText("verb-patterns", "murphy5:53A"), topicText("prep-ing", "murphy5:60C", "murphy5:54A")),
            types = listOf("choice", "gap"),
            count = 20,
        )
        val result = readTaskReply("$file", order, emptyList(), Random(1))
        val reasons = result.rejected.associate { it.name to it.reason }

        assertEquals("He admitted ____ (hide) the keys.", result.tasks.single().task.prompt)
        assertContains(reasons.getValue("sample-01"), "The source \"murphy5:54A\"")
        assertContains(reasons.getValue("sample-03"), "the topic \"wish-unreal\"")
        assertContains(reasons.getValue("sample-04"), "the format \"kwt\"")
    }

    @Test
    fun `a gap in a longer text is not asked for`() {
        val result = read("${readSample("sample-bank.json")}")

        assertEquals(listOf("sample-05", "sample-06"), result.rejected.map { it.name })
    }

    @Test
    fun `a sentence that exists is marked, also without the same capitals, spaces and punctuation`() {
        val existing = listOf("they cant  afford ____ a BOAT")
        val same = file.setPrompt(3, "I'd rather you DON'T tell anyone, yet")
        val result = readTaskReply("$same", sampleOrder(), existing, Random(1))

        assertEquals(listOf(true, false, false, true), result.tasks.map { it.isRepeated })
    }

    @Test
    fun `the prompt pasted instead of the reply gives only repeated tasks`() {
        val result = read(writeTaskPrompt(sampleOrder(), emptyList()))

        assertEquals(3, result.tasks.size)
        assertTrue(result.tasks.all { it.isRepeated })
    }

    private fun read(reply: String): TaskReply = readTaskReply(reply, sampleOrder(), emptyList(), Random(1))

    private fun explain(reply: String): String = assertFailsWith<BadContentException> { read(reply) }.reason

    private fun JsonObject.setPrompt(index: Int, prompt: String): JsonObject =
        change("exercises", index) { it.with("prompt", json("\"$prompt\"")) }
}
