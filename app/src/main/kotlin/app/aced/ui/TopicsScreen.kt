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
import app.aced.core.learning.GroupStatus
import app.aced.core.learning.TestKind
import app.aced.core.learning.TopicGrade
import app.aced.core.learning.TopicStatus
import app.aced.core.practice.PracticeRequest

@Composable
fun TopicsScreen(parts: AppParts, navigator: Navigator, onImport: (Uri) -> Unit) {
    val reading = readWhenShown { parts.learning.readOverview().groups }
    val groups = reading.value.orEmpty()
    val topics = groups.flatMap { it.topics }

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
        item { Heading(parts.learning.module.name, style = Type.screenTitle) }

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

        for (group in groups) {
            item(key = "group ${group.group.id}") {
                GroupHeader(group) {
                    navigator.startPractice(PracticeRequest.Test(TestKind.GROUP, group.group.id))
                }
            }

            items(group.topics, key = { it.topic.id }) { status ->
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

/** The name of a group, its last test and the link to a new one. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GroupHeader(group: GroupStatus, onTest: () -> Unit) {
    val fading = group.fadingTopics
    val hasTest = group.tests.latest != null

    Column(Modifier.padding(top = 28.dp, bottom = 4.dp)) {
        Heading(group.group.name)

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            TestLines(group.tests, isFading = hasTest && fading.isNotEmpty(), showsBest = group.hasBetterResult)

            if (group.topics.any { it.hasTasks }) {
                BlockTestLink(group.group.name, onTest)
            }
        }

        if (hasTest && fading.isNotEmpty()) {
            val names = fading.joinToString(", ") { it.topic.name }

            Note(stringResource(R.string.fading_topics, names))
        }
    }
}

/** A screen reader also says which block the test is of. */
@Composable
private fun BlockTestLink(groupName: String, onClick: () -> Unit) {
    val spoken = stringResource(R.string.block_test_spoken, groupName)

    LinkButton(
        text = stringResource(R.string.block_test),
        onClick = onClick,
        color = Colors.accent,
        modifier = Modifier.semantics { contentDescription = spoken },
    )
}

/** The best result is only worth a line if it is not the last one. */
private val GroupStatus.hasBetterResult: Boolean
    get() = (tests.best?.grade?.percent ?: 0) > (tests.latest?.grade?.percent ?: 0)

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
            TestLines(status.tests, status.isFading, showsBest = false)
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
        if (status.isNew) {
            NewMark()
        }

        val grade = status.grade

        if (grade is TopicGrade.Graded) {
            val colors = gradeColors(grade.letter)

            Mark(stringResource(R.string.grade, grade.letter.text, grade.percent), colors.text, colors.back)
        }

        // After a test the mark stands next to its result.
        if (status.isFading && status.tests.latest == null) {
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
