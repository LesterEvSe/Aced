package app.aced.core.content

import kotlinx.serialization.json.JsonArray

/** The theory of one topic. [sections] are written as in the file, and [readSections] gives them types. */
data class TheoryPage(val module: String, val topic: String, val sections: JsonArray)

data class TheorySection(
    val title: String,
    val source: String,
    /** The number printed on the page of the book. */
    val page: Int,
    val blocks: List<TheoryBlock>,
    val simple: String?,
    val simpleUk: String?,
)

/** Exact text of a book. "**" marks the grammar form. */
sealed interface TheoryBlock {
    data class Text(val text: String) : TheoryBlock
    data class Words(val items: List<String>) : TheoryBlock
    data class Examples(val items: List<String>) : TheoryBlock
    data class Wrong(val items: List<String>) : TheoryBlock
    data class Table(val columns: List<String>, val rows: List<List<String>>) : TheoryBlock
}
