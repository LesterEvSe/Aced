package app.aced.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import app.aced.AppParts
import app.aced.R
import app.aced.core.content.TheoryBlock
import app.aced.core.learning.Overview
import app.aced.core.learning.TopicStatus
import app.aced.core.practice.PracticeRequest
import app.aced.data.LearningStore
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import kotlinx.coroutines.flow.first

private const val SMALL_SET = 10
private const val BIG_SET = 30

/** With a larger goal the cells would be too thin, so one bar is shown. */
private const val MOST_CELLS = 20

private val dateFormat = DateTimeFormatter.ofPattern("EEEE d MMMM", Locale.ENGLISH)

private data class TodayData(
    val overview: Overview,
    val hasTasks: Boolean,
    /** An example from the theory of the weakest topic, if it has theory. */
    val example: String?,
)

private suspend fun readToday(learning: LearningStore, hasTasks: Boolean): TodayData {
    val overview = learning.readOverview()
    val sections = overview.weakestOpen?.let { learning.readTheory(it.topic.id).sections }.orEmpty()
    val blocks = sections.flatMap { it.blocks }
    val examples = blocks.filterIsInstance<TheoryBlock.Examples>()

    return TodayData(overview, hasTasks, examples.firstOrNull()?.items?.firstOrNull())
}

@Composable
fun TodayScreen(parts: AppParts, navigator: Navigator) {
    val reading = readWhenShown { readToday(parts.learning, parts.taskCount.first() > 0) }
    val data = reading.value

    val scroll = rememberScrollState()

    // An empty screen would forget the position that was saved before it was created again.
    if (data == null && !reading.isFailed) return

    // Behind the status bar: the colour of the header while the top of the screen is shown.
    val isAtTop by remember { derivedStateOf { scroll.value == 0 } }
    val barColor = if (isAtTop) Colors.lagoon else Colors.ground

    Column(
        Modifier
            .fillMaxSize()
            .background(barColor)
            .windowInsetsPadding(topInsets())
            .background(Colors.ground)
            .verticalScroll(scroll),
    ) {
        Header(data?.overview)

        Column(
            verticalArrangement = Arrangement.spacedBy(Sizes.sectionSpace),
            modifier = Modifier.padding(Sizes.margin),
        ) {
            if (reading.isFailed) {
                DatabaseProblem(reading::readAgain)
            }

            if (data != null) {
                DailySession(data.hasTasks, navigator)
                WeakestTopic(data.overview.weakestOpen, data.example, navigator)
                Week(data.overview.solvedThisWeek)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Header(overview: Overview?) {
    Column(
        verticalArrangement = Arrangement.spacedBy(18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .background(Colors.lagoon)
            .padding(start = Sizes.margin, end = Sizes.margin, top = 24.dp, bottom = 26.dp),
    ) {
        FlowRow(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Heading(stringResource(R.string.today), style = Type.screenTitle.copy(color = Colors.strongText))
            Text(LocalDate.now().format(dateFormat), color = Colors.quietOnLagoon, style = Type.note)
        }

        if (overview == null) return@Column

        FlowRow(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            AnswersToday(overview)
            Streak(overview.streak, Modifier.align(Alignment.Bottom))
        }

        GoalCells(overview.answersToday, overview.dailyGoal)
    }
}

@Composable
private fun AnswersToday(overview: Overview) {
    val spoken = stringResource(R.string.answers_today_spoken, overview.answersToday, overview.dailyGoal)

    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.clearAndSetSemantics { contentDescription = spoken },
    ) {
        Text(
            text = overview.answersToday.toString(),
            style = Type.todayNumber,
            color = Colors.strongText,
            modifier = Modifier.alignByBaseline(),
        )
        Text(
            text = stringResource(R.string.of_goal, overview.dailyGoal),
            style = Type.todayGoal,
            color = Colors.quietOnLagoon,
            modifier = Modifier.alignByBaseline(),
        )
    }
}

@Composable
private fun Streak(days: Int, modifier: Modifier) {
    Column(horizontalAlignment = Alignment.End, modifier = modifier) {
        Text(pluralStringResource(R.plurals.days, days, days), style = Type.screenTitle, color = Colors.strongText)
        Text(stringResource(R.string.in_a_row), style = Type.note, color = Colors.quietOnLagoon)
    }
}

/** A picture of the numbers above, so a screen reader skips it. */
@Composable
private fun GoalCells(answers: Int, goal: Int) {
    val shape = RoundedCornerShape(4.dp)

    if (goal > MOST_CELLS) {
        val part = (answers.toFloat() / goal).coerceAtMost(1f)

        Box(
            Modifier
                .fillMaxWidth()
                .height(12.dp)
                .border(1.5.dp, Colors.emptyGoalCell, shape),
        ) {
            Box(
                Modifier
                    .fillMaxWidth(part)
                    .height(12.dp)
                    .background(Colors.bright, shape),
            )
        }

        return
    }

    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        repeat(goal) { index ->
            val isFilled = index < answers
            val border = if (isFilled) Colors.bright else Colors.emptyGoalCell
            val back = if (isFilled) Colors.bright else Colors.lagoon

            Box(
                Modifier
                    .weight(1f)
                    .height(26.dp)
                    .background(back, shape)
                    .border(1.5.dp, border, shape),
            )
        }
    }
}

@Composable
private fun DailySession(hasTasks: Boolean, navigator: Navigator) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Heading(stringResource(R.string.daily_session))

        if (!hasTasks) {
            Message(
                text = stringResource(R.string.no_tasks_in_app),
                button = stringResource(R.string.open_settings),
                onClick = { navigator.openTab(Screen.Settings) },
            )

            return@Column
        }

        MainButton(
            text = stringResource(R.string.start_tasks, SMALL_SET),
            onClick = { navigator.startPractice(PracticeRequest.Daily(SMALL_SET)) },
        )

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            QuietButton(
                text = stringResource(R.string.big_set, BIG_SET),
                onClick = { navigator.startPractice(PracticeRequest.Daily(BIG_SET)) },
                modifier = Modifier.weight(1f),
            )
            QuietButton(
                text = stringResource(R.string.no_limit),
                onClick = { navigator.startPractice(PracticeRequest.Daily(SMALL_SET, isEndless = true)) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun WeakestTopic(status: TopicStatus?, example: String?, navigator: Navigator) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Heading(stringResource(R.string.weakest_topic))

        if (status == null) {
            Message(
                text = stringResource(R.string.no_open_topic),
                button = stringResource(R.string.open_topics),
                onClick = { navigator.openTab(Screen.Topics) },
            )

            return@Column
        }

        Card {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(status.topic.name, style = Type.cardTitle, modifier = Modifier.weight(1f))
                Text(stringResource(R.string.percent, status.strengthPercent), style = Type.heading)
            }

            example?.let { BookText(it, Type.wordList) }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlineButton(
                    text = stringResource(R.string.read_rule),
                    onClick = { navigator.open(Screen.Theory(status.topic.id)) },
                    modifier = Modifier.weight(1f),
                )
                OutlineButton(
                    text = stringResource(R.string.series),
                    onClick = { navigator.startPractice(PracticeRequest.OneTopic(status.topic.id)) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

/** [solved] has the days from Monday to today. */
@Composable
private fun Week(solved: List<Int>) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Heading(stringResource(R.string.solved_this_week))

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            for (day in DayOfWeek.entries) {
                Day(day, solved.getOrNull(day.ordinal), Modifier.weight(1f))
            }
        }
    }
}

/** [solved] is null for a day that has not come yet. */
@Composable
private fun Day(day: DayOfWeek, solved: Int?, modifier: Modifier) {
    val fullName = day.getDisplayName(TextStyle.FULL, Locale.ENGLISH)
    val shortName = day.getDisplayName(TextStyle.SHORT, Locale.ENGLISH)
    val shape = RoundedCornerShape(Sizes.smallCorner)

    val spoken = if (solved == null) {
        stringResource(R.string.day_to_come, fullName)
    } else {
        pluralStringResource(R.plurals.day_solved, solved, fullName, solved)
    }

    val back = when {
        solved == null -> Colors.ground
        solved == 0 -> Colors.noTasks
        solved < 10 -> Colors.fewTasks
        solved < 30 -> Colors.someTasks
        else -> Colors.manyTasks
    }
    val textColor = if (solved != null && solved >= 10) Colors.ground else Colors.text
    val outline = if (solved == null) Modifier.border(1.dp, Colors.comingDay, shape) else Modifier

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp),
        modifier = modifier.clearAndSetSemantics { contentDescription = spoken },
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 40.dp)
                .background(back, shape)
                .then(outline),
        ) {
            Text(solved?.toString().orEmpty(), color = textColor, style = Type.smallMark, softWrap = false)
        }

        Text(shortName, color = Colors.quietText, style = Type.label, softWrap = false)
    }
}
