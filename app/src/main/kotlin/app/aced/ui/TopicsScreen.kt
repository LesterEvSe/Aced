package app.aced.ui

import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
fun TopicsScreen(parts: AppParts, navigator: Navigator, onImport: (Uri) -> Unit) {
    val reading = readWhenShown { parts.learning.readOverview().topics }
    val topics = reading.value.orEmpty()
    val blocks = topics.groupBy { it.topic.block }.toSortedMap()

    // While nothing is loaded, one message says it, and no topic is marked.
    val isEmpty = topics.none { it.hasTheory || it.hasTasks }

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

        if (reading.value != null) {
            item {
                if (isEmpty) {
                    Box(Modifier.padding(top = 16.dp)) {
                        MissingContent(R.string.empty_app, onImport)
                    }
                } else {
                    val needing = topics.count { it.needsNewTasks }

                    NewTasksCard(needing, onOpen = { navigator.open(Screen.NewTasks) })
                }
            }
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
                    hasMarks = !isEmpty,
                    onOpen = { navigator.open(Screen.Parts(status.topic.id)) },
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
private fun TopicRow(
    status: TopicStatus,
    hasMarks: Boolean,
    onOpen: () -> Unit,
    onSwitch: (Boolean) -> Unit,
) {
    val switchLabel = stringResource(R.string.use_in_daily, status.topic.name)

    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier
                .weight(1f)
                .clickable(onClickLabel = stringResource(R.string.open_parts), onClick = onOpen)
                .heightIn(min = Sizes.touch)
                .padding(vertical = 10.dp),
        ) {
            Text(status.topic.name, style = Type.cardTitle)
            Details(status, hasMarks)
        }

        Switch(
            checked = status.isOpen,
            onCheckedChange = onSwitch,
            colors = switchColors(),
            modifier = Modifier.semantics { contentDescription = switchLabel },
        )
    }
}

@Composable
private fun NewTasksCard(topicsNeedingTasks: Int, onOpen: () -> Unit) {
    val title = if (topicsNeedingTasks == 0) {
        stringResource(R.string.new_tasks_title)
    } else {
        pluralStringResource(R.plurals.topics_need_tasks, topicsNeedingTasks, topicsNeedingTasks)
    }

    Card(Modifier.padding(top = 16.dp)) {
        Heading(title, style = Type.cardTitle)
        Note(stringResource(R.string.new_tasks_card))
        MainButton(stringResource(R.string.make_new_tasks), onClick = onOpen)
    }
}

/** The grade or the way to it, the new tasks and the marks. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Details(status: TopicStatus, hasMarks: Boolean) {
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

        if (status.parts.size > 1) {
            Note(stringResource(R.string.parts_learned, status.learnedParts, status.parts.size))
        }

        if (hasMarks) {
            MissingMarks(status)
        }
    }
}
