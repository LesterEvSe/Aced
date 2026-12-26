package app.aced.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.aced.R
import app.aced.core.learning.CALENDAR_WEEKS
import app.aced.core.learning.CalendarDay
import java.time.DayOfWeek
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

private val gap = 3.dp
private val cellShape = RoundedCornerShape(3.dp)

/** The names of the days need more room with large text. */
private val dayNamesWidth = 32.dp
private const val MOST_NAME_SCALE = 2f

private val namedDays = listOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY)

private val dayFormat = DateTimeFormatter.ofPattern("EEEE d MMMM", Locale.ENGLISH)

/**
 * A column for every week, from Monday at the top. [days] start on a Monday.
 * The cells are small, so the arrows of [DayDetails] choose a day too.
 */
@Composable
fun ActivityCalendar(days: List<CalendarDay>, chosen: Int, onChoose: (Int) -> Unit) {
    val scale = LocalDensity.current.fontScale.coerceIn(1f, MOST_NAME_SCALE)
    val namesWidth = dayNamesWidth * scale

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        BoxWithConstraints {
            val cell = (maxWidth - namesWidth - gap * (CALENDAR_WEEKS - 1)) / CALENDAR_WEEKS

            Column(verticalArrangement = Arrangement.spacedBy(gap)) {
                MonthNames(days, start = namesWidth, step = cell + gap)

                Row {
                    DayNames(namesWidth, cell)
                    Cells(days, cell, chosen, onChoose)
                }
            }
        }

        Legend()
    }
}

@Composable
private fun Cells(days: List<CalendarDay>, size: Dp, chosen: Int, onChoose: (Int) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
        for ((week, weekDays) in days.chunked(DayOfWeek.entries.size).withIndex()) {
            Column(verticalArrangement = Arrangement.spacedBy(gap)) {
                for ((weekDay, day) in weekDays.withIndex()) {
                    val index = week * DayOfWeek.entries.size + weekDay

                    Cell(day, size, index == chosen, onClick = { onChoose(index) })
                }
            }
        }
    }
}

@Composable
private fun Cell(day: CalendarDay, size: Dp, isChosen: Boolean, onClick: () -> Unit) {
    val date = day.date.format(dayFormat)
    val spoken = stringResource(R.string.calendar_day, date, day.solved, day.answers)
    val outline = if (isChosen) Modifier.border(2.dp, Colors.strongText, cellShape) else Modifier

    Box(
        Modifier
            .size(size)
            .background(solvedColor(day.solved), cellShape)
            .then(outline)
            .clickable(onClick = onClick)
            .semantics {
                contentDescription = spoken
                selected = isChosen
            },
    )
}

/** A month is named above the first week whose Sunday is in it. A name without room is left out. */
@Composable
private fun MonthNames(days: List<CalendarDay>, start: Dp, step: Dp) {
    val columns = mutableListOf<Int>()
    val names = mutableListOf<String>()

    for ((column, week) in days.chunked(DayOfWeek.entries.size).withIndex()) {
        val sunday = week.first().date.plusDays(6)

        if (sunday.dayOfMonth <= DayOfWeek.entries.size) {
            columns += column
            names += sunday.month.getDisplayName(TextStyle.SHORT, Locale.ENGLISH)
        }
    }

    Layout(
        modifier = Modifier.clearAndSetSemantics { },
        content = {
            for (name in names) {
                Text(name, color = Colors.quietText, style = Type.label, softWrap = false)
            }
        },
    ) { measurables, constraints ->
        val texts = measurables.map { it.measure(Constraints()) }
        val height = texts.maxOfOrNull { it.height } ?: 0

        layout(constraints.maxWidth, height) {
            for ((number, text) in texts.withIndex()) {
                val x = (start + step * columns[number]).roundToPx()

                if (x + text.width <= constraints.maxWidth) {
                    text.place(x, 0)
                }
            }
        }
    }
}

/** Every second day is named. The text may be higher than a cell. */
@Composable
private fun DayNames(width: Dp, cell: Dp) {
    Column(
        verticalArrangement = Arrangement.spacedBy(gap),
        modifier = Modifier
            .width(width)
            .clearAndSetSemantics { },
    ) {
        for (day in DayOfWeek.entries) {
            Box(Modifier.height(cell), contentAlignment = Alignment.CenterStart) {
                if (day in namedDays) {
                    Text(
                        text = day.getDisplayName(TextStyle.SHORT, Locale.ENGLISH),
                        color = Colors.quietText,
                        style = Type.axis,
                        softWrap = false,
                        modifier = Modifier.wrapContentHeight(unbounded = true),
                    )
                }
            }
        }
    }
}

/** What the colours mean, in solved tasks per day. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Legend() {
    val levels = listOf(
        0 to R.string.level_none,
        1 to R.string.level_few,
        10 to R.string.level_some,
        30 to R.string.level_many,
        60 to R.string.level_most,
    )

    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        for ((solved, name) in levels) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Box(Modifier.size(12.dp).background(solvedColor(solved), cellShape))
                Text(stringResource(name), color = Colors.quietText, style = Type.label)
            }
        }

        Text(stringResource(R.string.level_unit), color = Colors.quietText, style = Type.label)
    }
}
