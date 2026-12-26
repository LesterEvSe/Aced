package app.aced.core.content

import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray

class TopicPartsTest {
    private val sample = readSample("sample-theory.json")

    @Test
    fun `the parts are read in their order, and the first source is the id`() {
        val page = pageWith(
            sources = listOf("book:p34", "book:p34#2", "book:p35"),
            parts = """[
                { "title": "Second page", "sources": ["book:p35"] },
                { "title": "First page", "sources": ["book:p34", "book:p34#2"] }
            ]""",
        )
        val (first, second) = readParts(page)

        assertEquals(listOf("book:p35", "book:p34"), listOf(first.id, second.id))
        assertEquals("Second page", first.title)
        assertEquals(listOf("book:p34", "book:p34#2"), second.sources)
        assertEquals(first.words * 2, second.words)
    }

    @Test
    fun `a page without parts is one part, also if it repeats a source`() {
        val page = pageWith(listOf("book:p34", "book:p34"), parts = null)
        val part = readParts(page).single()

        assertEquals("The topic", part.title)
        assertEquals("book:p34", part.id)
        assertEquals(listOf("book:p34"), part.sources)

        // Both sections are read, not only the first one.
        val one = readParts(pageWith(listOf("book:p34"), parts = null)).single()
        assertEquals(one.words * 2, part.words)
        assertEquals(2, part.findSections(readSections(page.sections)).size)
    }

    @Test
    fun `parts that are null are missing`() {
        val file = sample.change("theory", 0) { it.with("parts", JsonNull) }

        assertEquals(null, readContent(file).pages.single().parts)
    }

    @Test
    fun `every section must be in exactly one part`() {
        val sources = listOf("book:1", "book:2")

        assertRejected("\"book:2\" is in no part", sources, """[{ "title": "A", "sources": ["book:1"] }]""")
        assertRejected(
            "\"book:1\" stands twice",
            sources,
            """[{ "title": "A", "sources": ["book:1", "book:2"] }, { "title": "B", "sources": ["book:1"] }]""",
        )
        assertRejected("\"book:1\" stands twice", sources, """[{ "title": "A", "sources": ["book:1", "book:1"] }]""")
        assertRejected(
            "No section has the source \"book:3\"",
            sources,
            """[{ "title": "A", "sources": ["book:1", "book:2", "book:3"] }]""",
        )
    }

    @Test
    fun `a page with parts may not repeat a source`() {
        val parts = """[{ "title": "A", "sources": ["book:1"] }]"""

        assertRejected("Write \"book:1#2\"", listOf("book:1", "book:1"), parts)
    }

    @Test
    fun `a broken part rejects the page`() {
        val sources = listOf("book:1")

        assertRejected("There is no part", sources, "[]")
        assertRejected("\"parts\" is not a list", sources, "{}")
        assertRejected("part 1: This is not a JSON object", sources, "[1]")
        assertRejected("part 1: \"title\" is missing", sources, """[{ "sources": ["book:1"] }]""")
        assertRejected("part 1: \"sources\" is empty", sources, """[{ "title": "A", "sources": [] }]""")
        assertRejected("part 1: \"sources\" is not text", sources, """[{ "title": "A", "sources": [1] }]""")
    }

    @Test
    fun `the minutes are rounded up`() {
        val part = TopicPart("a", "book:1", "A", listOf("book:1"), words = 600)

        assertEquals(5, part.minutes)
        assertEquals(6, part.copy(words = 601).minutes)
        assertEquals(1, part.copy(words = 1).minutes)
    }

    @Test
    fun `a topic without theory is one part with nothing to read`() {
        val topic = Topic("prep-ing", "Prepositions", group = "ing-to", start = 0.0, sources = emptyList())
        val part = partWithoutTheory(topic)

        assertEquals("Prepositions", part.title)
        assertEquals(0, part.minutes)
        assertFalse(part.hasTheory)
    }

    @Test
    fun `only the second and later sections have a number`() {
        for (source in listOf("book:p34#2", "book:12A#3", "book:12#10")) {
            checkSource(source)
        }

        for (source in listOf("book:p34#1", "book:p34#0", "book:p34#", "book:p34#a", "book:p34#2#3", "book#2:p34")) {
            assertFailsWith<BadContentException>(source) { checkSource(source) }
        }
    }

    private fun readParts(page: TheoryPage): List<TopicPart> =
        readTopicParts(page.topic, "The topic", readSections(page.sections), page.parts)

    private fun assertRejected(reason: String, sources: List<String>, parts: String) {
        val content = readContent(fileWith(sources, parts))

        assertEquals(emptyList(), content.pages)
        assertContains(content.rejected.single().reason, reason)
    }

    private fun pageWith(sources: List<String>, parts: String?): TheoryPage =
        readContent(fileWith(sources, parts)).pages.single()

    /** The sample page with its section repeated at other sources. */
    private fun fileWith(sources: List<String>, parts: String?): JsonObject = sample.change("theory", 0) { page ->
        val section = page.getValue("sections").jsonArray.first() as JsonObject
        val sections = JsonArray(sources.map { section.with("source", json("\"$it\"")) })
        val changed = page.with("sections", sections)

        if (parts == null) changed else changed.with("parts", json(parts))
    }
}
