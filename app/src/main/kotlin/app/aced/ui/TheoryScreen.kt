package app.aced.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.aced.AppParts
import app.aced.R
import app.aced.core.content.BookPlace
import app.aced.core.content.ExamModule
import app.aced.core.content.findPlace
import app.aced.core.learning.TopicStatus
import app.aced.core.practice.PracticeRequest
import app.aced.data.TopicTheory
import kotlinx.coroutines.launch

// The header and the links to the sections stand before the first section.
private const val ITEMS_BEFORE_SECTIONS = 2

private data class TheoryData(
    val theory: TopicTheory,
    val status: TopicStatus,
    /** The formats of the tasks that this topic has. */
    val types: Set<String>,
)

@Composable
fun TheoryScreen(screen: Screen.Theory, parts: AppParts, navigator: Navigator) {
    val reading = readWhenShown(screen.topic) {
        val status = parts.learning.readOverview().topics.first { it.topic.id == screen.topic }

        val tasks = parts.learning.readPool().tasks.filter { it.topic == screen.topic }
        val types = tasks.map { it.type }.toSet()

        TheoryData(parts.learning.readTheory(screen.topic), status, types)
    }

    val list = rememberLazyListState()
    val links = rememberLazyListState()
    val scope = rememberCoroutineScope()
    var isAtSource by rememberSaveable { mutableStateOf(false) }
    val data = reading.value

    // Only once: later the user scrolls where they want.
    LaunchedEffect(data != null) {
        if (data == null || isAtSource) return@LaunchedEffect

        val section = data.theory.sections.indexOfFirst { it.source == screen.source }

        if (section >= 0) {
            list.scrollToItem(ITEMS_BEFORE_SECTIONS + section)
        }

        isAtSource = true
    }

    // Behind the status bar: the colour of the header while the top of the page is shown.
    val isAtTop by remember { derivedStateOf { list.firstVisibleItemIndex == 0 } }
    val barColor = if (isAtTop) Colors.lagoon else Colors.ground

    // An empty list would forget the position that was saved before the screen was created again.
    if (data == null && !reading.isFailed) return

    LazyColumn(
        state = list,
        modifier = Modifier
            .fillMaxSize()
            .background(Colors.ground)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .background(barColor)
            .windowInsetsPadding(topInsets())
            .background(Colors.ground),
    ) {
        item { Header(data, navigator) }

        if (reading.isFailed) {
            item {
                Column(Modifier.padding(Sizes.margin)) { DatabaseProblem(reading::readAgain) }
            }
        }

        if (data == null) return@LazyColumn

        val sections = data.theory.sections

        item {
            // Back at the top of the page, the links start with the first section again.
            LaunchedEffect(isAtTop) {
                if (isAtTop) {
                    links.scrollToItem(0)
                }
            }

            SectionLinks(
                state = links,
                titles = sections.map { it.title },
                onOpen = { index -> scope.launch { list.scrollToItem(ITEMS_BEFORE_SECTIONS + index) } },
            )
        }

        for (section in sections) {
            item { Section(section, parts.learning.module.findPlace(section.source)) }
        }

        item { Ending(data, parts.learning.module, screen, navigator) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Header(data: TheoryData?, navigator: Navigator) {
    Column(
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .background(Colors.lagoon)
            .padding(start = Sizes.margin, end = Sizes.margin, top = 10.dp, bottom = 20.dp),
    ) {
        FlowRow(
            horizontalArrangement = Arrangement.SpaceBetween,
            itemVerticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            IconAction(R.drawable.ic_back, R.string.back, navigator::back, tint = Colors.strongText)

            if (data != null) {
                val strength = stringResource(R.string.percent, data.status.strengthPercent)
                val unseen = pluralStringResource(R.plurals.new_tasks_count, data.status.unseen, data.status.unseen)

                Text(
                    text = stringResource(R.string.two_facts, strength, unseen),
                    color = Colors.quietOnLagoon,
                    style = Type.note,
                )
            }
        }

        if (data != null) {
            Heading(data.theory.topic.name, style = Type.pageTitle.copy(color = Colors.strongText))
        }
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

/** What stands after the text: where the books explain the topic, and a series. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Ending(data: TheoryData, module: ExamModule, screen: Screen.Theory, navigator: Navigator) {
    val theory = data.theory
    var type by rememberSaveable { mutableStateOf<String?>(null) }

    Column(
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.padding(Sizes.margin),
    ) {
        if (theory.sections.isEmpty()) {
            Text(stringResource(R.string.no_theory))
        }

        Heading(stringResource(R.string.in_the_books))

        for (place in theory.places) {
            Place(place)
        }

        if (screen.isFromPractice) return@Column

        Heading(stringResource(R.string.series_title), Modifier.padding(top = Sizes.sectionSpace))

        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (option in listOf(null) + module.types) {
                FilterChip(
                    selected = type == option,
                    onClick = { type = option },
                    label = { Text(typeName(option)) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = Colors.keyBack,
                        selectedLabelColor = Colors.strongText,
                    ),
                )
            }
        }

        val hasTasks = if (type == null) data.types.isNotEmpty() else type in data.types

        if (!hasTasks) {
            val reason = if (data.types.isEmpty()) R.string.topic_has_no_tasks else R.string.format_has_no_tasks

            Note(stringResource(reason))
        }

        MainButton(
            enabled = hasTasks,
            text = stringResource(R.string.start_series),
            onClick = { navigator.startPractice(PracticeRequest.OneTopic(screen.topic, type)) },
        )
    }
}

@Composable
private fun typeName(type: String?): String = when (type) {
    null -> stringResource(R.string.type_any)
    "choice" -> stringResource(R.string.type_choice)
    "gap" -> stringResource(R.string.type_gap)
    "kwt" -> stringResource(R.string.type_kwt)
    else -> type
}

@Composable
private fun Place(place: BookPlace) {
    val where = if (place.unit != null) {
        stringResource(R.string.unit, place.unit.orEmpty())
    } else {
        stringResource(R.string.page, place.page.orEmpty())
    }

    Column {
        Text(stringResource(R.string.two_facts, place.title, where), style = Type.note)
        place.author?.let { Note(it) }
    }
}
