package app.aced.core.content

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.serialization.json.jsonArray

class ContentWriterTest {
    private val tasks = readContent(readSample("sample-bank.json")).tasks
    private val pages = readContent(readSample("sample-theory.json")).pages

    private fun writeAndRead(tasks: List<Task>, pages: List<TheoryPage>): FileContent =
        reader.read(writeContent("b2-first", tasks, pages).encodeToByteArray())

    @Test
    fun `a written file is read without a loss`() {
        assertEquals(FileContent(tasks, pages), writeAndRead(tasks, pages))
        assertEquals(FileContent(tasks = tasks), writeAndRead(tasks, emptyList()))
        assertEquals(FileContent(pages = pages), writeAndRead(emptyList(), pages))
    }

    @Test
    fun `retired tasks stay retired`() {
        val retired = setOf("sample-01", "sample-02")
        val text = writeContent("b2-first", tasks, pages, retired)

        assertEquals(retired, reader.read(text.encodeToByteArray()).retired)
    }

    @Test
    fun `the parts of a page are kept`() {
        val parts = json("""[{"title": "One part", "sources": ["example-book:12A"]}]""").jsonArray
        val page = pages.single().copy(parts = parts)

        assertEquals(page, writeAndRead(emptyList(), listOf(page)).pages.single())
    }

    @Test
    fun `different texts with one id get different ids`() {
        val task = tasks.first { it.textGap != null }
        val gap = checkNotNull(task.textGap)

        // The third text already has the id that the second one would get.
        val texts = listOf(
            gap.text,
            gap.text.copy(text = "Another ${gap.text.text}"),
            gap.text.copy(id = "${gap.text.id}-2", text = "A third ${gap.text.text}"),
        )
        val same = texts.mapIndexed { index, text -> task.copy(id = "task-$index", textGap = gap.copy(text = text)) }

        val content = writeAndRead(same, emptyList())
        val read = content.tasks.mapNotNull { it.textGap?.text }

        assertEquals(emptyList(), content.rejected)
        assertEquals(texts.map { it.text }, read.map { it.text })
        assertEquals(3, read.map { it.id }.toSet().size)
    }
}
