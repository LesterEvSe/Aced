package app.aced.ui

import android.util.Log
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.aced.core.content.BookPlace
import app.aced.core.content.TheorySection
import app.aced.core.content.TopicPart
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

// The header and the links to the sections stand before the first section.
private const val ITEMS_BEFORE_SECTIONS = 2

/** What a page shows and what it knows about the reading of it. */
data class TheoryContent(
    val sections: List<TheorySection>,
    /** The parts that have these sections. */
    val parts: List<TopicPart>,
    /** The saved percent of each part, by its id. */
    val saved: Map<String, Int>,
    /** The section to open at. Without it the page opens where the user stopped. */
    val source: String? = null,
)

private data class View(val position: Pair<Int, Int>, val shown: List<ShownItem>, val end: Int, val fits: Boolean)

/**
 * The sections of a topic or of a part, with the reading line above them. Only scrolling by hand
 * counts as reading, and a page that needs no scrolling is read at once.
 */
@Composable
fun TheoryPage(
    content: TheoryContent,
    findPlace: (String) -> BookPlace,
    onRead: suspend (partId: String, percent: Int) -> Unit,
    modifier: Modifier = Modifier,
    header: @Composable () -> Unit,
    ending: @Composable () -> Unit,
) {
    val sections = content.sections
    val weights = remember(sections) { sections.map(::readingWeight) }
    val texts = remember(content.parts, sections) { content.parts.map { findText(it, sections) } }
    val percents = remember(sections) { mutableStateMapOf<String, Int>().apply { putAll(content.saved) } }

    val list = rememberLazyListState()
    val links = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val save by rememberUpdatedState(onRead)

    var isOpened by rememberSaveable { mutableStateOf(false) }
    var isJumping by remember { mutableStateOf(false) }
    // The position after a jump. Nothing counts until the user moves away from it.
    var jumpedTo by remember { mutableStateOf<Pair<Int, Int>?>(null) }

    suspend fun jump(move: suspend LazyListState.() -> Unit) {
        isJumping = true
        list.move()
        jumpedTo = list.position()
        isJumping = false
    }

    LaunchedEffect(sections) {
        snapshotFlow { list.layoutInfo.totalItemsCount }.first { it > 0 }

        jump {
            if (!isOpened) {
                open(content, texts, weights)
            }
        }
        isOpened = true

        snapshotFlow {
            if (isJumping) {
                null
            } else {
                val fits = !list.canScrollForward && !list.canScrollBackward

                View(list.position(), list.shownItems(), list.viewportBottom(), fits)
            }
        }.collect { view ->
            if (view == null) return@collect

            if (!view.fits && view.position == jumpedTo) return@collect

            jumpedTo = null

            for (part in texts) {
                val percent = partPercent(part, view.shown, view.end, weights, ITEMS_BEFORE_SECTIONS) ?: continue

                if (percent > (percents[part.id] ?: 0)) {
                    percents[part.id] = percent
                    scope.launch { trySave { save(part.id, percent) } }
                }
            }
        }
    }

    val isAtTop by remember { derivedStateOf { list.firstVisibleItemIndex == 0 } }

    Column(modifier) {
        if (sections.isNotEmpty()) {
            ReadingProgressLine(pagePercent(texts, percents, weights))
        }

        LazyColumn(state = list, modifier = Modifier.weight(1f)) {
            item { header() }

            item {
                // Back at the top of the page, the links start with the first section again.
                LaunchedEffect(isAtTop) {
                    if (isAtTop) {
                        links.scrollToItem(0)
                    }
                }

                if (sections.size > 1) {
                    SectionLinks(
                        state = links,
                        titles = sections.map { it.title },
                        onOpen = { index ->
                            scope.launch { jump { scrollToItem(ITEMS_BEFORE_SECTIONS + index) } }
                        },
                    )
                }
            }

            for (section in sections) {
                item { Section(section, findPlace(section.source)) }
            }

            item { ending() }
        }
    }
}

private fun findText(part: TopicPart, sections: List<TheorySection>): PartText {
    val numbers = sections.indices.filter { sections[it].source in part.sources }

    return PartText(part.id, numbers)
}

private fun LazyListState.position(): Pair<Int, Int> = firstVisibleItemIndex to firstVisibleItemScrollOffset

private suspend fun LazyListState.open(content: TheoryContent, parts: List<PartText>, weights: List<Int>) {
    val source = content.sections.indexOfFirst { it.source == content.source }

    if (source >= 0) {
        scrollToItem(ITEMS_BEFORE_SECTIONS + source)
        return
    }

    if (content.source != null) return

    val place = stoppedAt(parts, content.saved, weights) ?: return

    scrollToPlace(place, ITEMS_BEFORE_SECTIONS)
}

/** A percentage that could not be saved is not worth a message: the next one is saved again. */
private suspend fun trySave(save: suspend () -> Unit) {
    try {
        save()
    } catch (error: CancellationException) {
        throw error
    } catch (error: Exception) {
        Log.w("Aced", "Database: ${error.javaClass.name}")
    }
}

/** One line that scrolls, because a page can have many sections and the text should be near the top. */
@Composable
private fun SectionLinks(state: LazyListState, titles: List<String>, onOpen: (Int) -> Unit) {
    LazyRow(
        state = state,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(start = Sizes.margin, end = Sizes.margin, top = Sizes.cardSpace),
    ) {
        itemsIndexed(titles) { index, title ->
            QuietButton(title, onClick = { onOpen(index) })
        }
    }
}
