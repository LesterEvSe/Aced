package app.aced.ui

import android.net.Uri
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import app.aced.AppParts
import app.aced.R
import app.aced.core.content.TopicPart
import app.aced.core.learning.Overview
import app.aced.core.learning.TopicStatus
import app.aced.core.practice.PracticeRequest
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

/** So many names of open topics are shown, then only a number. */
private const val MOST_NAMES = 3

private val dateFormat = DateTimeFormatter.ofPattern("EEEE d MMMM", Locale.ENGLISH)

private data class TodayData(
    val overview: Overview,
    val hasTasks: Boolean,
) {
    val hasTheory: Boolean get() = overview.topics.any { it.hasTheory }
}

@Composable
fun TodayScreen(parts: AppParts, navigator: Navigator, onImport: (Uri) -> Unit) {
    val reading = readWhenShown { TodayData(parts.learning.readOverview(), parts.taskCount.first() > 0) }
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
                if (data.hasTasks && data.overview.levelTest.isOffered) {
                    LevelTestCard(
                        status = data.overview.levelTest,
                        onStart = { navigator.startPractice(PracticeRequest.LevelTest) },
                        onDecline = { reading.change { parts.learning.declineLevelTest() } },
                    )
                }

                Session(
                    data = data,
                    navigator = navigator,
                    onImport = onImport,
                    onTheoryDone = { part, isTheoryDone ->
                        reading.change { parts.learning.setTheoryDone(part.topic, setOf(part.id), isTheoryDone) }
                    },
                )

                if (data.hasTasks) {
                    OnlyTasks(data.overview.topics, navigator)
                }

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

/** The main button: the learning session, or why there is none. */
@Composable
private fun Session(
    data: TodayData,
    navigator: Navigator,
    onImport: (Uri) -> Unit,
    onTheoryDone: (TopicPart, Boolean) -> Unit,
) {
    val session = data.overview.nextSession
    val part = session.part

    when {
        !data.hasTasks && !data.hasTheory -> MissingContent(R.string.empty_app, onImport)

        // The theory can be read in Topics, but there is nothing to practise.
        !data.hasTasks -> MissingContent(R.string.no_tasks_yet, onImport)

        session.steps.isEmpty() -> Message(
            text = stringResource(R.string.no_open_topic),
            button = stringResource(R.string.open_topics),
            onClick = { navigator.openTab(Screen.Topics) },
        )

        else -> SessionCard(
            session = session,
            isTheoryDone = part != null && data.overview.isTheoryDone(part),
            onStart = { navigator.startPractice(PracticeRequest.Learning) },
            onTheoryDone = { isTheoryDone -> part?.let { onTheoryDone(it, isTheoryDone) } },
            onRead = { part?.let { navigator.open(Screen.Theory(it.topic, part = it.id)) } },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OnlyTasks(topics: List<TopicStatus>, navigator: Navigator) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Column {
            Heading(stringResource(R.string.only_tasks))
            Note(openTopicsText(topics.filter { it.isOpen }.map { it.topic.name }))

            LinkButton(
                text = stringResource(R.string.choose_topics),
                color = Colors.accent,
                onClick = { navigator.openTab(Screen.Topics) },
            )
        }

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            for (size in listOf(SMALL_SET, BIG_SET)) {
                QuietButton(
                    text = stringResource(R.string.big_set, size),
                    onClick = { navigator.startPractice(PracticeRequest.Daily(size)) },
                )
            }

            QuietButton(
                text = stringResource(R.string.no_limit),
                onClick = { navigator.startPractice(PracticeRequest.Daily(SMALL_SET, isEndless = true)) },
            )
        }
    }
}

/** Which topics the sets of only tasks use. A long list is cut, because this is one short note. */
@Composable
fun openTopicsText(names: List<String>): String {
    if (names.isEmpty()) return stringResource(R.string.no_open_topic)

    val shown = names.take(MOST_NAMES).joinToString(" · ")
    val more = names.size - MOST_NAMES
    val list = if (more > 0) stringResource(R.string.and_more, shown, more) else shown

    return pluralStringResource(R.plurals.from_topics, names.size, names.size, list)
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

    // Seven names of three letters do not fit side by side with very large text.
    val isLargeText = LocalDensity.current.fontScale >= LARGE_FONT
    val label = if (isLargeText) shortName.take(2) else shortName
    val shape = RoundedCornerShape(Sizes.smallCorner)

    val spoken = if (solved == null) {
        stringResource(R.string.day_to_come, fullName)
    } else {
        pluralStringResource(R.plurals.day_solved, solved, fullName, solved)
    }

    val back = if (solved == null) Colors.ground else solvedColor(solved)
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

        Text(label, color = Colors.quietText, style = Type.label, softWrap = false)
    }
}
