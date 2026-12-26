package app.aced.ui

import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.aced.AppParts
import app.aced.R
import app.aced.core.learning.PartStatus
import app.aced.core.learning.TopicStatus
import app.aced.core.practice.PracticeRequest

private data class PartsData(
    val status: TopicStatus,
    /** The formats of the tasks of each part. */
    val types: Map<String, Set<String>>,
)

private suspend fun readParts(topic: String, parts: AppParts): PartsData {
    val status = parts.learning.readOverview().topics.first { it.topic.id == topic }
    val types = readTypesOfParts(parts.learning, status.parts.map { it.part })

    return PartsData(status, types)
}

/** A topic with its parts: read or practise one, choose several, or take the whole topic. */
@Composable
fun PartsScreen(
    screen: Screen.Parts,
    parts: AppParts,
    navigator: Navigator,
    onImport: (Uri) -> Unit,
) {
    val reading = readWhenShown(screen.topic) { readParts(screen.topic, parts) }
    val data = reading.value

    var type by rememberSaveable { mutableStateOf<String?>(null) }
    var chosen by rememberSaveable { mutableStateOf(listOf<String>()) }

    // An empty list would forget the position that was saved before the screen was created again.
    if (data == null && !reading.isFailed) return

    Column(
        Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        TopBar(data?.status?.topic?.name.orEmpty(), navigator)

        if (data == null) {
            Column { DatabaseProblem(reading::readAgain) }
            return@Column
        }

        val statuses = data.status.parts
        val hasSeveral = statuses.size > 1
        val hasTheory = data.status.hasTheory
        val hasAnyTask = data.status.hasTasks

        // An import can change the parts, so a choice of an old part is left out.
        val selected = chosen.filter { it in data.types }.toSet()

        val inSeries = if (selected.isEmpty()) data.types.keys else selected
        val available = inSeries.flatMap { data.types.getValue(it) }.toSet()
        val hasTasks = if (type == null) available.isNotEmpty() else type in available

        LazyColumn(
            contentPadding = PaddingValues(horizontal = Sizes.margin),
            modifier = Modifier.weight(1f),
        ) {
            item { Missing(data.status, onImport) }

            if (hasAnyTask) {
                item {
                    Note(stringResource(R.string.format_of_tasks))
                    FormatChips(parts.learning.module.types, chosen = type, onChoose = { type = it })
                }
            }

            if (hasSeveral && hasTheory) {
                item {
                    OutlineButton(
                        text = stringResource(R.string.read_whole_topic),
                        onClick = { navigator.open(Screen.Theory(screen.topic)) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            // Without theory and tasks there is nothing to list.
            if (!hasTheory && !hasAnyTask) return@LazyColumn

            items(statuses, key = { it.part.id }) { status ->
                val id = status.part.id

                PartRow(
                    status = status,
                    hasTitle = hasSeveral || status.part.title != data.status.topic.name,
                    isSelected = id in selected,
                    onSelect = { isSelected: Boolean ->
                        chosen = if (isSelected) chosen + id else chosen - id
                    }.takeIf { hasSeveral && hasAnyTask },
                    onRead = {
                        navigator.open(Screen.Theory(screen.topic, part = id))
                    }.takeIf { status.part.hasTheory },
                    onPractise = {
                        navigator.startPractice(PracticeRequest.OneTopic(screen.topic, type, setOf(id)))
                    }.takeIf { hasSeveral },
                )
                HorizontalDivider(color = Colors.line)
            }
        }

        // A series that cannot start is not offered.
        if (!hasAnyTask) return@Column

        Footer {
            if (!hasTasks) {
                val reason = if (available.isEmpty()) R.string.topic_has_no_tasks else R.string.format_has_no_tasks

                Note(stringResource(reason))
            }

            val marked = statuses.filter { it.part.hasTheory && (selected.isEmpty() || it.part.id in selected) }

            if (marked.isNotEmpty()) {
                TheoryDoneOfParts(marked, isWholeTopic = selected.isEmpty()) { isTheoryDone ->
                    val ids = marked.map { it.part.id }.toSet()

                    reading.change { parts.learning.setTheoryDone(screen.topic, ids, isTheoryDone) }
                }
            }

            val label = if (selected.isEmpty()) {
                stringResource(R.string.start_series)
            } else {
                pluralStringResource(R.plurals.practise_chosen, selected.size, selected.size)
            }

            MainButton(
                text = label,
                enabled = hasTasks,
                onClick = { navigator.startPractice(PracticeRequest.OneTopic(screen.topic, type, selected)) },
            )
        }
    }
}

/** Marks the theory of these parts as completed, or takes the mark back if all of them have it. */
@Composable
private fun TheoryDoneOfParts(statuses: List<PartStatus>, isWholeTopic: Boolean, onChange: (Boolean) -> Unit) {
    val isTheoryDone = statuses.all { it.isTheoryDone }
    val count = statuses.size

    val text = when {
        isWholeTopic && isTheoryDone -> stringResource(R.string.topic_not_completed)
        isWholeTopic -> stringResource(R.string.topic_completed)
        isTheoryDone -> pluralStringResource(R.plurals.chosen_not_completed, count, count)
        else -> pluralStringResource(R.plurals.chosen_completed, count, count)
    }

    LinkButton(text, onClick = { onChange(!isTheoryDone) }, color = Colors.accent)
}

/** What the topic lacks, and the button for a file if there is nothing at all of one kind. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Missing(status: TopicStatus, onImport: (Uri) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MissingMarks(status)
        }

        if (!status.hasTheory) {
            MissingContent(R.string.no_theory, onImport)
        } else if (!status.hasTasks) {
            MissingContent(R.string.topic_has_no_tasks, onImport)
        }
    }
}
