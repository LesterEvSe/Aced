package app.aced.core.newtasks

import app.aced.core.content.TheoryBlock
import app.aced.core.content.TheorySection

/** The exact text of the book as plain text. "In simple words" is not from the book, so it is left out. */
internal fun writeTheory(section: TheorySection): String {
    val blocks = section.blocks.map(::writeBlock)

    return (listOf(section.title) + blocks).joinToString("\n")
}

private fun writeBlock(block: TheoryBlock): String = when (block) {
    is TheoryBlock.Text -> block.text
    is TheoryBlock.Words -> block.items.joinToString(", ")
    is TheoryBlock.Examples -> writeLines(block.items, "- ")
    is TheoryBlock.Wrong -> writeLines(block.items, "- Wrong: ")
    is TheoryBlock.Table -> writeTable(block)
}

private fun writeLines(items: List<String>, start: String): String = items.joinToString("\n") { start + it }

private fun writeTable(table: TheoryBlock.Table): String {
    val rows = listOf(table.columns) + table.rows

    return rows.joinToString("\n") { cells -> cells.joinToString(" | ") }
}
