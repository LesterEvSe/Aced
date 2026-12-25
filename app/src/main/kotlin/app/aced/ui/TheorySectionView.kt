package app.aced.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.aced.R
import app.aced.core.content.BookPlace
import app.aced.core.content.TheoryBlock
import app.aced.core.content.TheorySection

/** One section: the exact text of the book, and below it our own simple words. */
@Composable
fun Section(section: TheorySection, place: BookPlace) {
    Column(
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.padding(start = Sizes.margin, end = Sizes.margin, top = Sizes.pageSectionSpace),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Heading(section.title, style = Type.sectionTitle)
            SectionSource(section, place)
        }

        for (block in section.blocks) {
            Block(block)
        }

        SimpleWords(section)
    }
}

/** The book, the unit and the page. */
@Composable
private fun SectionSource(section: TheorySection, place: BookPlace) {
    val book = listOfNotNull(place.title, place.author).joinToString(", ")
    val page = stringResource(R.string.page, section.page.toString())
    val unit = place.unit?.let { stringResource(R.string.unit, it) }
    val where = listOfNotNull(unit, page).joinToString(", ")

    Note(stringResource(R.string.two_facts, book, where))
}

@Composable
private fun Block(block: TheoryBlock) {
    when (block) {
        is TheoryBlock.Text -> BookText(block.text, Type.pageText)
        is TheoryBlock.Words -> Words(block.items)
        is TheoryBlock.Examples -> Examples(block.items)
        is TheoryBlock.Wrong -> Wrong(block.items)
        // Three or more columns are too narrow on a phone.
        is TheoryBlock.Table -> if (block.columns.size < 3) Table(block) else RowBlocks(block)
    }
}

@Composable
private fun Words(items: List<String>) {
    Column(
        Modifier
            .fillMaxWidth()
            .background(Colors.surface, RoundedCornerShape(10.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp),
    ) {
        WordList(items, Type.wordList)
    }
}

@Composable
private fun Examples(items: List<String>) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        for (item in items) {
            BookText(item, Type.example)
        }
    }
}

@Composable
private fun Wrong(items: List<String>) {
    val label = stringResource(R.string.typical_mistake)

    Column(
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, Colors.line, RoundedCornerShape(10.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .semantics(mergeDescendants = true) { contentDescription = label },
    ) {
        Text(label, color = Colors.wrong, style = Type.smallMark)

        for (item in items) {
            BookText(item, Type.wordList, color = Colors.wrong)
        }
    }
}

@Composable
private fun Table(table: TheoryBlock.Table) {
    Column {
        TableRow(table.columns, weight = FontWeight.SemiBold)

        for (row in table.rows) {
            HorizontalDivider(color = Colors.line)
            TableRow(row)
        }
    }
}

@Composable
private fun TableRow(cells: List<String>, weight: FontWeight = FontWeight.Normal) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .padding(vertical = 10.dp)
            .semantics(mergeDescendants = true) { },
    ) {
        for (cell in cells) {
            BookText(cell, Type.table.copy(fontWeight = weight), Modifier.weight(1f))
        }
    }
}

/** Every row of a table as a small block, with the first cell as its title. */
@Composable
private fun RowBlocks(table: TheoryBlock.Table) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        for (row in table.rows) {
            RowBlock(table.columns, row)
        }
    }
}

@Composable
private fun RowBlock(columns: List<String>, row: List<String>) {
    Column(
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, Colors.line, RoundedCornerShape(10.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .semantics(mergeDescendants = true) { },
    ) {
        BookText(row.first(), Type.wordList.copy(fontWeight = FontWeight.SemiBold))

        for (index in 1 until row.size) {
            if (row[index].isBlank()) continue

            Column {
                if (columns[index].isNotBlank()) {
                    // A quiet label, without the highlight of the header of a table.
                    Note(splitMarks(columns[index]).joinToString("") { it.text })
                }

                BookText(row[index], Type.table)
            }
        }
    }
}

/** Not from the book, so it looks different. */
@Composable
private fun SimpleWords(section: TheorySection) {
    if (section.simple == null && section.simpleUk == null) return

    Card {
        Text(stringResource(R.string.in_simple_words), color = Colors.accent, style = Type.smallMark)
        section.simple?.let { BookText(it, Type.text) }
        section.simpleUk?.let { BookText(it, Type.note, color = Colors.ukrainian) }
    }
}
