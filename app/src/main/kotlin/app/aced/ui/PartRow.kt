package app.aced.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Checkbox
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
 * A part that can be read, practised or selected. In a topic with one part there is nothing
 * to select, and the button below the list practises it: then [onSelect] and [onPractise] are null.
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
) {
    val title = status.part.title
    val selectLabel = stringResource(R.string.select_part, title)

    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
    ) {
        if (onSelect != null) {
            Checkbox(
                checked = isSelected,
                onCheckedChange = onSelect,
                modifier = Modifier.semantics { contentDescription = selectLabel },
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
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
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Facts(status: PartStatus) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        if (status.isLearned) {
            Mark(stringResource(R.string.learned), Colors.correct, Colors.correctBack)
        }

        if (status.isTheoryDone) {
            Mark(stringResource(R.string.theory_done), Colors.keyText, Colors.keyBack)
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
