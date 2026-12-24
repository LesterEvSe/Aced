package app.aced.core.content

import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray

class TheoryFileTest {
    private val sample = readSample("sample-theory.json")

    @Test
    fun `the sample page is read`() {
        val content = readContent(sample)
        val page = content.pages.single()
        val section = readSections(page.sections).single()

        assertEquals(emptyList(), content.rejected)
        assertEquals("verb-patterns", page.topic)
        assertEquals("example-book:12A", section.source)
        assertEquals(34, section.page)
        assertEquals(5, section.blocks.size)
        assertEquals(TheoryBlock.Words(listOf("enjoy", "finish", "avoid")), section.blocks[1])
        assertEquals(
            TheoryBlock.Table(listOf("-ing", "to"), listOf(listOf("stop talking", "stop to talk"))),
            section.blocks[4],
        )
    }

    @Test
    fun `an unknown kind of block rejects the page`() {
        val content = readContent(changeBlock(json("""{ "kind": "poem", "text": "Some text." }""")))

        val reason = "section 1: block 1: The kind \"poem\" is unknown"
        assertEquals(emptyList(), content.pages)
        assertEquals(listOf(Rejected("verb-patterns", reason)), content.rejected)
    }

    @Test
    fun `a broken block rejects the page`() {
        assertRejected("\"text\" is missing", changeBlock(json("""{ "kind": "text" }""")))
        assertRejected("\"items\" is empty", changeBlock(json("""{ "kind": "words", "items": [] }""")))
        assertRejected("This is not a JSON object", changeBlock(json("\"text\"")))
        assertRejected(
            "does not have 2 cells",
            changeBlock(json("""{ "kind": "table", "columns": ["a", "b"], "rows": [["c"]] }""")),
        )
    }

    @Test
    fun `a broken section rejects the page`() {
        for (field in listOf("title", "source", "page", "blocks")) {
            assertRejected("section 1: \"$field\" is missing", changeSection { it.without(field) })
        }

        assertRejected("The source \"page 34\"", changeSection { it.with("source", json("\"page 34\"")) })
        assertRejected("There is no section", sample.change("theory", 0) { it.with("sections", json("[]")) })
    }

    @Test
    fun `the notes in simple words are optional`() {
        val content = readContent(changeSection { it.without("simple").without("simple_uk") })

        assertEquals(1, content.pages.size)
    }

    @Test
    fun `an unknown topic rejects only its own page`() {
        val pages = sample.getValue("theory").jsonArray
        val changed = sample.change("theory", 0) { it.with("topic", json("\"cooking\"")) }
        val both = JsonArray(pages + changed.getValue("theory").jsonArray)
        val content = readContent(sample.with("theory", both))

        assertEquals(listOf("verb-patterns"), content.pages.map { it.topic })
        assertEquals(listOf(Rejected("cooking", "The topic \"cooking\" is unknown")), content.rejected)
    }

    private fun assertRejected(reason: String, file: JsonObject) {
        val content = readContent(file)

        assertEquals(emptyList(), content.pages)
        assertContains(content.rejected.single().reason, reason)
    }

    private fun changeSection(change: (JsonObject) -> JsonObject): JsonObject =
        sample.change("theory", 0) { page -> page.change("sections", 0, change) }

    private fun changeBlock(block: JsonElement): JsonObject =
        changeSection { it.with("blocks", JsonArray(listOf(block))) }
}
