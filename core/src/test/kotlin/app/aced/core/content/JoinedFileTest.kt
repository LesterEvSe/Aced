package app.aced.core.content

import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlinx.serialization.json.JsonNull

/** One file with tasks and theory. */
class JoinedFileTest {
    private val tasks = readSample("sample-bank.json")
    private val theory = readSample("sample-theory.json")
    private val joined = tasks.with("theory", theory.getValue("theory"))

    @Test
    fun `both sides are read as from two files`() {
        val content = readContent(joined)

        assertEquals(6, content.tasks.size)
        assertEquals(readContent(tasks).tasks, content.tasks)
        assertEquals(readContent(theory).pages, content.pages)
        assertEquals(emptyList(), content.rejected)
    }

    @Test
    fun `a bad task and a bad page are rejected, and everything else stays`() {
        val badTask = joined.change("exercises", 1) { it.without("accepted") }
        val badPage = joined.change("theory", 0) { it.without("sections") }

        assertEquals(5, readContent(badTask).tasks.size)
        assertEquals(1, readContent(badTask).pages.size)
        assertEquals(listOf("sample-02"), readContent(badTask).rejected.map { it.name })

        assertEquals(6, readContent(badPage).tasks.size)
        assertEquals(0, readContent(badPage).pages.size)
        assertEquals(listOf("verb-patterns"), readContent(badPage).rejected.map { it.name })
    }

    @Test
    fun `a side that is wrong as a whole does not stop the other one`() {
        val badTheory = readContent(joined.with("theory", json("{}")))
        assertEquals(6, badTheory.tasks.size)
        assertEquals(listOf(Rejected("theory", "\"theory\" is not a list")), badTheory.rejected)

        for (file in listOf(joined.with("exercises", json("7")), joined.without("made_by"))) {
            val content = readContent(file)

            assertEquals(1, content.pages.size)
            assertEquals(0, content.tasks.size)
            assertEquals("exercises", content.rejected.single().name)
        }
    }

    @Test
    fun `a side that is null is missing`() {
        assertEquals(1, readContent(theory.with("exercises", JsonNull)).pages.size)
        assertEquals(6, readContent(tasks.with("theory", JsonNull)).tasks.size)
    }

    @Test
    fun `a file can take tasks out`() {
        assertEquals(emptySet(), readContent(joined).retired)
        assertEquals(setOf("old-1", "old-2"), readContent(joined.with("retired", json("""["old-1", "old-2"]"""))).retired)
    }

    @Test
    fun `a wrong list of retired tasks does not stop the other sides`() {
        for (list in listOf("7", "[7]", "[]")) {
            val content = readContent(joined.with("retired", json(list)))

            assertEquals(6, content.tasks.size)
            assertEquals(emptySet(), content.retired)
            assertEquals("retired", content.rejected.single().name)
        }
    }

    @Test
    fun `the schema and the exam count for the whole file`() {
        val schema = assertFailsWith<BadContentException> { readContent(joined.with("schema", json("2"))) }
        val exam = assertFailsWith<BadContentException> { readContent(joined.with("module", json("\"other\""))) }

        assertContains(schema.reason, "\"schema\" is not 1")
        assertContains(exam.reason, "The exam \"other\" is unknown")
    }
}
