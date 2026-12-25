package app.aced.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.aced.R
import app.aced.core.content.TheoryBlock
import app.aced.core.content.TheorySection

/** The line at the top of a theory page. A screen reader reads the text. */
@Composable
fun ReadingProgressLine(percent: Int, modifier: Modifier = Modifier) {
    Column(
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = modifier
            .fillMaxWidth()
            .background(Colors.ground)
            .padding(horizontal = Sizes.margin, vertical = 6.dp)
            .semantics(mergeDescendants = true) { },
    ) {
        Text(stringResource(R.string.read_percent, percent), color = Colors.quietText, style = Type.label)

        Box(
            Modifier
                .fillMaxWidth()
                .height(3.dp)
                .background(Colors.surface),
        ) {
            Box(
                Modifier
                    .fillMaxWidth(percent / 100f)
                    .fillMaxHeight()
                    .background(Colors.accent),
            )
        }
    }
}

/** Opens the page at [place]. The sections are the items from [firstSection] on. */
suspend fun LazyListState.scrollToPlace(place: ReadPlace, firstSection: Int) {
    val index = firstSection + place.section

    // First to the section: only then its height is known.
    scrollToItem(index)

    val share = place.share ?: return
    val item = layoutInfo.visibleItemsInfo.firstOrNull { it.index == index } ?: return
    val distance = item.offset + item.size * share - viewportBottom()

    scrollBy(distance.toFloat())
}

fun LazyListState.shownItems(): List<ShownItem> =
    layoutInfo.visibleItemsInfo.map { ShownItem(it.index, it.offset, it.size) }

fun LazyListState.viewportBottom(): Int =
    layoutInfo.viewportEndOffset - layoutInfo.afterContentPadding

/** How long a section is, in letters of its text. */
fun readingWeight(section: TheorySection): Int {
    var letters = 0

    for (block in section.blocks) {
        val texts = when (block) {
            is TheoryBlock.Text -> listOf(block.text)
            is TheoryBlock.Words -> block.items
            is TheoryBlock.Examples -> block.items
            is TheoryBlock.Wrong -> block.items
            is TheoryBlock.Table -> block.columns + block.rows.flatten()
        }

        letters += texts.sumOf { it.length }
    }

    letters += section.simple?.length ?: 0
    letters += section.simpleUk?.length ?: 0

    return letters
}
