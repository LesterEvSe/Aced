package app.aced.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.stringResource
import app.aced.R
import app.aced.core.content.Topic
import app.aced.core.newtasks.TASK_COUNTS

// What the new tasks should be: the mode, the topics, the formats and the number.

@Composable
fun ModeChoice(ui: NewTasksUi, model: NewTasksViewModel) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Chips {
            ChoiceChip(stringResource(R.string.mode_auto), ui.isAuto) { model.setAuto(true) }
            ChoiceChip(stringResource(R.string.mode_mine), !ui.isAuto) { model.setAuto(false) }
        }

        val note = if (ui.isAuto) R.string.mode_auto_note else R.string.mode_mine_note

        Note(stringResource(note))
    }
}

@Composable
fun TopicChoice(topics: List<Topic>, chosen: Set<String>, onSwitch: (String) -> Unit) {
    val blocks = topics.groupBy { it.block }.toSortedMap()

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Heading(stringResource(R.string.topics))

        for ((block, inBlock) in blocks) {
            Note(stringResource(R.string.block, block))

            Chips {
                for (topic in inBlock) {
                    ChoiceChip(topic.name, topic.id in chosen) { onSwitch(topic.id) }
                }
            }
        }
    }
}

@Composable
fun FormatChoice(types: List<String>, chosen: Set<String>, onSwitch: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Heading(stringResource(R.string.formats))

        Chips {
            for (type in types) {
                ChoiceChip(typeName(type), type in chosen) { onSwitch(type) }
            }
        }
    }
}

@Composable
fun CountChoice(chosen: Int, onChoose: (Int) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Heading(stringResource(R.string.number_of_tasks))

        Chips {
            for (count in TASK_COUNTS) {
                ChoiceChip(count.toString(), count == chosen) { onChoose(count) }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Chips(content: @Composable () -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) { content() }
}
