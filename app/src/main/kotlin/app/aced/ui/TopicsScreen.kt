package app.aced.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.aced.AppParts
import app.aced.R
import app.aced.core.learning.ANSWERS_FOR_GRADE
import app.aced.core.learning.TopicGrade
import app.aced.core.learning.TopicStatus

@Composable
fun TopicsScreen(parts: AppParts, navigator: Navigator) {
    val reading = readWhenShown { parts.learning.readOverview().topics }
    val blocks = reading.value.orEmpty().groupBy { it.topic.block }.toSortedMap()

    // An empty list would forget the position that was saved before the screen was created again.
    if (reading.value == null && !reading.isFailed) return

    LazyColumn(
        contentPadding = PaddingValues(horizontal = Sizes.margin, vertical = 24.dp),
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(topInsets()),
    ) {
        item { Heading(stringResource(R.string.topics), style = Type.screenTitle) }

        if (reading.isFailed) {
            item { DatabaseProblem(reading::readAgain) }
        }

        for ((block, topics) in blocks) {
            item(key = "block $block") {
                Heading(
                    text = stringResource(R.string.block, block),
                    style = Type.note.copy(color = Colors.quietText),
                    modifier = Modifier.padding(top = 18.dp),
                )
            }

            items(topics, key = { it.topic.id }) { status ->
                TopicRow(
                    status = status,
                    onOpen = { navigator.open(Screen.Theory(status.topic.id)) },
                    onSwitch = { isOpen ->
                        reading.change { parts.learning.setTopicOpen(status.topic.id, isOpen) }
                    },
                )
                HorizontalDivider(color = Colors.line)
            }
        }
    }
}

@Composable
private fun TopicRow(status: TopicStatus, onOpen: () -> Unit, onSwitch: (Boolean) -> Unit) {
    val switchLabel = stringResource(R.string.use_in_daily, status.topic.name)

    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier
                .weight(1f)
                .clickable(onClickLabel = stringResource(R.string.open_theory), onClick = onOpen)
                .heightIn(min = Sizes.touch)
                .padding(vertical = 10.dp),
        ) {
            Text(status.topic.name, style = Type.cardTitle)
            Details(status)
        }

        Switch(
            checked = status.isOpen,
            onCheckedChange = onSwitch,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Colors.strongText,
                checkedTrackColor = Colors.switchOn,
                uncheckedThumbColor = Colors.strongText,
                uncheckedTrackColor = Colors.switchOff,
                uncheckedBorderColor = Color.Transparent,
            ),
            modifier = Modifier.semantics { contentDescription = switchLabel },
        )
    }
}

/** The grade or the way to it, the new tasks and the marks. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Details(status: TopicStatus) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        val grade = status.grade

        if (grade is TopicGrade.Graded) {
            val colors = gradeColors(grade.letter)

            Mark(stringResource(R.string.grade, grade.letter.text, grade.percent), colors.text, colors.back)
        }

        if (status.isFading) {
            Mark(stringResource(R.string.fading), Colors.attention, Colors.attentionBack)
        }

        val unseen = pluralStringResource(R.plurals.new_count, status.unseen, status.unseen)

        if (grade is TopicGrade.NotEnoughAnswers) {
            val answers = if (grade.answers == 0) {
                stringResource(R.string.not_started)
            } else {
                stringResource(R.string.answers_for_grade, grade.answers, ANSWERS_FOR_GRADE)
            }

            Note(stringResource(R.string.two_facts, answers, unseen))
        } else {
            Note(unseen)
        }

        if (status.needsNewTasks) {
            Mark(stringResource(R.string.needs_tasks), Colors.attention, Colors.attentionBack)
        }
    }
}
