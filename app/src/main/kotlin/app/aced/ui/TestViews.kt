package app.aced.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import app.aced.R
import app.aced.core.learning.TestHistory
import app.aced.core.learning.TestResult
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val shortDate = DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH)
private val dateWithYear = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH)

/**
 * The last test of a topic or a group, and the best one if [showsBest].
 * Nothing is shown before the first test.
 */
@Composable
fun TestLines(history: TestHistory, isFading: Boolean, showsBest: Boolean) {
    val latest = history.latest ?: return

    TestLine(R.string.last_test, latest, isFading)

    val best = history.best ?: return

    if (showsBest) {
        TestLine(R.string.best_test, best, isFading = false)
    }
}

/** For example "Last test", the grade in its colour and the date. */
@Composable
private fun TestLine(label: Int, result: TestResult, isFading: Boolean) {
    MarkRow(Modifier.semantics(mergeDescendants = true) { }) {
        Note(stringResource(label))

        val grade = result.grade

        if (grade == null) {
            Note(stringResource(R.string.no_grade))
        } else {
            GradeMark(grade)
        }

        Note(testDate(result.date))

        if (isFading) {
            FadingMark()
        }
    }
}

/** The year is written only if it is not this one. */
private fun testDate(date: LocalDate): String {
    val format = if (date.year == LocalDate.now().year) shortDate else dateWithYear

    return date.format(format)
}
