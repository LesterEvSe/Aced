package app.aced.core.content

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive

/** Reads a theory file, see docs/theory-guide.md. A page is imported as a whole or not at all. */
internal fun readTheory(file: JsonFields, module: ExamModule): FileContent {
    val items = readEach(file.list(THEORY), "topic") { page ->
        val topic = page.topic(module)
        val sections = page.list("sections")
        val parts = if (page.has("parts")) page.list("parts") else null

        readTopicParts(topic, name = topic, readSections(sections), parts)

        TheoryPage(module.id, topic, sections, parts)
    }

    return FileContent(pages = items.good, rejected = items.rejected)
}

fun readSections(sections: JsonArray): List<TheorySection> =
    readList(sections, "section") { section ->
        TheorySection(
            title = section.text("title"),
            source = section.source(),
            page = section.number("page"),
            blocks = readList(section.list("blocks"), "block", ::readBlock),
            simple = section.optionalText("simple"),
            simpleUk = section.optionalText("simple_uk"),
        )
    }

private fun readBlock(block: JsonFields): TheoryBlock =
    when (val kind = block.text("kind")) {
        "text" -> TheoryBlock.Text(block.text("text"))
        "words" -> TheoryBlock.Words(block.texts("items"))
        "examples" -> TheoryBlock.Examples(block.texts("items"))
        "wrong" -> TheoryBlock.Wrong(block.texts("items"))
        "table" -> readTable(block)
        else -> throw BadContentException("The kind \"$kind\" is unknown")
    }

private fun readTable(block: JsonFields): TheoryBlock.Table {
    val columns = readCells(block.list("columns"))
    val rows = block.list("rows").map(::readCells)

    if (columns.isEmpty() || rows.isEmpty()) {
        throw BadContentException("The table is empty")
    }

    if (rows.any { it.size != columns.size }) {
        throw BadContentException("A row of the table does not have ${columns.size} cells")
    }

    return TheoryBlock.Table(columns, rows)
}

/** A cell may be empty, for example the corner of a table. */
private fun readCells(row: JsonElement): List<String> {
    val cells = row as? JsonArray ?: throw BadContentException("A row of the table is not a list")

    return cells.map { cell ->
        val text = cell as? JsonPrimitive

        if (text == null || !text.isString) {
            throw BadContentException("A cell of the table is not text")
        }

        text.content
    }
}

/** Reads all items of a list. The reason of a mistake says in which item it is. */
internal fun <T> readList(items: JsonArray, name: String, read: (JsonFields) -> T): List<T> {
    if (items.isEmpty()) {
        throw BadContentException("There is no $name")
    }

    return items.mapIndexed { index, item ->
        val place = "$name ${index + 1}"

        try {
            read(JsonFields(asObject(item, "This")))
        } catch (error: BadContentException) {
            throw BadContentException("$place: ${error.reason}")
        }
    }
}
