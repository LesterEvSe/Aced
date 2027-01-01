package app.aced.core.content

import kotlinx.serialization.json.JsonArray

/**
 * The theory of one topic, written as in the file. [readSections] gives [sections] types,
 * and [readTopicParts] does the same for [parts]. Without a list of parts it is null.
 */
data class TheoryPage(
    val module: String,
    val topic: String,
    val sections: JsonArray,
    val parts: JsonArray?,
)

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

/** Everything that is written in this block. */
val TheoryBlock.texts: List<String>
    get() = when (this) {
        is TheoryBlock.Text -> listOf(text)
        is TheoryBlock.Words -> items
        is TheoryBlock.Examples -> items
        is TheoryBlock.Wrong -> items
        is TheoryBlock.Table -> columns + rows.flatten()
    }
