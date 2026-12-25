package app.aced.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.aced.AppParts
import app.aced.R
import app.aced.core.learning.CALENDAR_WEEKS
import app.aced.core.learning.Statistics

@Composable
fun StatisticsScreen(parts: AppParts, navigator: Navigator) {
    val reading = readWhenShown { parts.learning.readStatistics() }
    val statistics = reading.value

    val scroll = rememberScrollState()

    // An empty screen would forget the position that was saved before it was created again.
    if (statistics == null && !reading.isFailed) return

    Column(
        verticalArrangement = Arrangement.spacedBy(Sizes.sectionSpace),
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(topInsets())
            .verticalScroll(scroll)
            .padding(horizontal = Sizes.margin, vertical = 24.dp),
    ) {
        Heading(stringResource(R.string.statistics), style = Type.screenTitle)

        if (reading.isFailed) {
            DatabaseProblem(reading::readAgain)
        }

        if (statistics != null) {
            Content(statistics, navigator)
        }
    }
}

@Composable
private fun Content(statistics: Statistics, navigator: Navigator) {
    // The day that the user chose, as a number of days since 1970. Null stands for today.
    var chosen by rememberSaveable { mutableStateOf<Long?>(null) }

    val days = statistics.calendar
    val found = days.indexOfFirst { it.date.toEpochDay() == chosen }
    val index = if (found < 0) days.lastIndex else found

    fun choose(newIndex: Int) {
        chosen = days[newIndex].date.toEpochDay()
    }

    Totals(statistics)

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Heading(stringResource(R.string.last_weeks, CALENDAR_WEEKS))
        ActivityCalendar(days, index, onChoose = ::choose)
    }

    DayDetails(
        day = days[index],
        isToday = index == days.lastIndex,
        onPrevious = { choose(index - 1) }.takeIf { index > 0 },
        onNext = { choose(index + 1) }.takeIf { index < days.lastIndex },
    )

    if (!statistics.hasAnswers) {
        Message(
            text = stringResource(R.string.no_statistics),
            button = stringResource(R.string.go_to_today),
            onClick = { navigator.openTab(Screen.Today) },
        )

        return
    }

    TopicChanges(statistics.topics)
    FormatResults(statistics.formats)
}

/** The numbers go to the next line if the text is large. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Totals(statistics: Statistics) {
    FlowRow(
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Total(statistics.streak, stringResource(R.string.days_in_a_row))
        Total(statistics.longestStreak, stringResource(R.string.longest_streak))
        Total(statistics.solvedTasks, stringResource(R.string.tasks_solved))
    }
}

/** A screen reader reads the number together with its name. */
@Composable
private fun Total(number: Int, name: String) {
    Column(Modifier.semantics(mergeDescendants = true) {}) {
        Text(number.toString(), style = Type.totalNumber, color = Colors.strongText)
        Note(name)
    }
}
