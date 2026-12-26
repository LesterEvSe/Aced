package app.aced.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.aced.R
import app.aced.core.learning.PartStatus
import app.aced.core.learning.TopicGrade

/**
 * A part that can be read, practised or chosen. In a topic with one part there is nothing
 * to choose, and the button below the list practises it: then [onSelect] and [onPractise] are null.
 * [onTheoryDone] is null for a part without theory. [explainsCompleted] adds the line about the checkbox.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PartRow(
    status: PartStatus,
    hasTitle: Boolean,
    isSelected: Boolean,
    onSelect: ((Boolean) -> Unit)?,
    onRead: (() -> Unit)?,
    onPractise: (() -> Unit)?,
    onTheoryDone: ((Boolean) -> Unit)?,
    explainsCompleted: Boolean = false,
) {
    val title = status.part.title

    Column(
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 10.dp, bottom = 2.dp),
    ) {
        if (hasTitle) {
            Text(title, style = Type.cardTitle)
        }

        Facts(status)

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            if (onRead != null) {
                PartButton(R.string.read_part, R.string.read_part_spoken, title, onRead)
            }

            if (status.tasks == 0) {
                Note(stringResource(R.string.part_without_tasks))
            } else if (onPractise != null) {
                PartButton(R.string.practise_part, R.string.practise_part_spoken, title, onPractise)
            }

            if (onSelect != null) {
                ChooseChip(title, isSelected, onSelect)
            }
        }

        if (onTheoryDone != null) {
            val note = stringResource(R.string.completed_note)

            CompletedCheckbox(
                isDone = status.isTheoryDone,
                onChange = onTheoryDone,
                explanation = note.takeIf { explainsCompleted },
                isSmall = true,
            )
        }
    }
}

/** Puts the part into the set of the button below the list. It is not a checkbox, so it differs from "Completed". */
@Composable
private fun ChooseChip(title: String, isSelected: Boolean, onSelect: (Boolean) -> Unit) {
    val text = if (isSelected) R.string.chosen_part else R.string.choose_part
    val spoken = stringResource(R.string.select_part, title)

    FilterChip(
        selected = isSelected,
        onClick = { onSelect(!isSelected) },
        label = { Text(stringResource(text)) },
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = Colors.keyBack,
            selectedLabelColor = Colors.strongText,
        ),
        modifier = Modifier
            .heightIn(min = Sizes.button)
            .semantics { contentDescription = spoken },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Facts(status: PartStatus) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        if (status.isNew) {
            NewMark()
        }

        if (status.isLearned) {
            Mark(stringResource(R.string.learned), Colors.correct, Colors.correctBack)
        }

        if (status.part.hasTheory) {
            val length = status.part.minutes
            val minutes = pluralStringResource(R.plurals.minutes_to_read, length, length)
            val read = stringResource(R.string.read_percent, status.readPercent)

            Note(stringResource(R.string.two_facts, minutes, read))
        }

        if (status.tasks > 0) {
            Result(status.result)

            val tasks = pluralStringResource(R.plurals.part_tasks, status.tasks, status.tasks)
            val unseen = pluralStringResource(R.plurals.new_count, status.unseen, status.unseen)

            Note(stringResource(R.string.two_facts, tasks, unseen))
        }
    }
}

@Composable
private fun Result(result: TopicGrade) {
    when (result) {
        is TopicGrade.NotEnoughAnswers ->
            Note(stringResource(R.string.part_answers, result.answers, result.needed))
        is TopicGrade.Graded -> Note(stringResource(R.string.part_result, result.percent))
        TopicGrade.Fading -> Mark(stringResource(R.string.fading), Colors.attention, Colors.attentionBack)
    }
}

/** A screen reader also says which part the button belongs to. */
@Composable
private fun PartButton(text: Int, spoken: Int, title: String, onClick: () -> Unit) {
    val label = stringResource(spoken, title)

    QuietButton(
        text = stringResource(text),
        onClick = onClick,
        modifier = Modifier.semantics { contentDescription = label },
    )
}
