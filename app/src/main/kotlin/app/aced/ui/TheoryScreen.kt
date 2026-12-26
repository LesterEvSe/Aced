package app.aced.ui

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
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
import app.aced.core.content.TopicPart
import app.aced.core.content.findPlace
import app.aced.core.learning.PartStatus
import app.aced.core.learning.TopicStatus
import app.aced.core.practice.PracticeRequest
import app.aced.data.TopicTheory

private data class TheoryData(
    val theory: TopicTheory,
    val status: TopicStatus,
    /** The part of this page. Null for the whole topic. */
    val part: TopicPart?,
    /** The formats of the tasks that the page has. */
    val types: Set<String>,
) {
    /** The parts on this page. */
    val shown: List<PartStatus> get() = status.parts.filter { part == null || it.part.id == part.id }
}

private suspend fun readPage(screen: Screen.Theory, parts: AppParts): TheoryData {
    val status = parts.learning.readOverview().topics.first { it.topic.id == screen.topic }
    val theory = parts.learning.readTheory(screen.topic)

    // A part that is not there any more, after an import, gives the whole topic.
    val part = theory.parts.find { it.id == screen.part }

    val shown = if (part != null) listOf(part) else theory.parts

    // The page is open now, so what is on it is not new any more.
    parts.learning.markOpened(screen.topic, shown.map { it.id }.toSet())
    val types = readTypesOfParts(parts.learning, shown).values.flatten().toSet()

    return TheoryData(theory, status, part, types)
}

/** The theory of a topic or of one part of it. */
@Composable
fun TheoryScreen(
    screen: Screen.Theory,
    parts: AppParts,
    navigator: Navigator,
    onImport: (Uri) -> Unit,
) {
    val reading = readWhenShown(screen) { readPage(screen, parts) }
    val data = reading.value

    // An empty list would forget the position that was saved before the screen was created again.
    if (data == null && !reading.isFailed) return

    val page = Modifier
        .fillMaxSize()
        .background(Colors.ground)
        .windowInsetsPadding(WindowInsets.safeDrawing)

    if (data == null) {
        Column(page.padding(Sizes.margin)) {
            IconAction(R.drawable.ic_back, R.string.back, navigator::back)
            DatabaseProblem(reading::readAgain)
        }

        return
    }

    val theory = data.theory
    val part = data.part
    val sections = part?.findSections(theory.sections) ?: theory.sections

    val content = TheoryContent(
        sections = sections,
        parts = if (part != null) listOf(part) else theory.parts,
        saved = data.status.parts.associate { it.part.id to it.readPercent },
        source = screen.source,
    )

    TheoryPage(
        content = content,
        findPlace = parts.learning.module::findPlace,
        onRead = { partId, percent -> parts.learning.saveReading(screen.topic, partId, percent) },
        modifier = page,
        header = { Header(data, navigator) },
        ending = {
            Ending(
                data = data,
                screen = screen,
                parts = parts,
                navigator = navigator,
                onImport = onImport,
                onTheoryDone = { isDone ->
                    val ids = data.shown.map { it.part.id }.toSet()

                    reading.change { parts.learning.setTheoryDone(screen.topic, ids, isDone) }
                },
            )
        },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Header(data: TheoryData, navigator: Navigator) {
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

            if (data.part == null) {
                val strength = stringResource(R.string.percent, data.status.strengthPercent)
                val unseen = pluralStringResource(R.plurals.new_tasks_count, data.status.unseen, data.status.unseen)

                Text(
                    text = stringResource(R.string.two_facts, strength, unseen),
                    color = Colors.quietOnLagoon,
                    style = Type.note,
                )
            }
        }

        PageTitle(data.theory.topic.name, data.part)
    }
}

/** The name of the topic, or of the part with the topic above it. */
@Composable
fun PageTitle(topic: String, part: TopicPart?) {
    val hasOwnName = part != null && part.title != topic

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        if (hasOwnName) {
            Text(topic, color = Colors.quietOnLagoon, style = Type.note)
        }

        val title = if (part != null) part.title else topic
        val style = if (hasOwnName) Type.screenTitle else Type.pageTitle

        Heading(title, style = style.copy(color = Colors.strongText))
    }
}

/** What stands after the text: where the books explain the topic, and a series. */
@Composable
private fun Ending(
    data: TheoryData,
    screen: Screen.Theory,
    parts: AppParts,
    navigator: Navigator,
    onImport: (Uri) -> Unit,
    onTheoryDone: (Boolean) -> Unit,
) {
    var type by rememberSaveable { mutableStateOf<String?>(null) }

    Column(
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.padding(Sizes.margin),
    ) {
        if (data.theory.sections.isEmpty()) {
            MissingContent(R.string.no_theory, onImport)
        } else {
            CompletedCheckbox(isDone = data.shown.all { it.isTheoryDone }, onChange = onTheoryDone)
            Heading(stringResource(R.string.in_the_books))

            for (place in data.theory.places) {
                Place(place)
            }
        }

        if (screen.isFromPractice) return@Column

        // A series that cannot start is not offered.
        if (data.types.isEmpty()) {
            Note(stringResource(R.string.topic_has_no_tasks))
            return@Column
        }

        Heading(stringResource(R.string.series_title), Modifier.padding(top = Sizes.sectionSpace))
        FormatChips(parts.learning.module.types, chosen = type, onChoose = { type = it })

        val hasTasks = type == null || type in data.types

        if (!hasTasks) {
            Note(stringResource(R.string.format_has_no_tasks))
        }

        MainButton(
            enabled = hasTasks,
            text = stringResource(R.string.start_series),
            onClick = {
                val chosen = setOfNotNull(data.part?.id)

                navigator.startPractice(PracticeRequest.OneTopic(screen.topic, type, chosen))
            },
        )
    }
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
