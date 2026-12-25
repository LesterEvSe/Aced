package app.aced.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.aced.R
import app.aced.core.learning.ANSWERS_FOR_GRADE
import app.aced.core.learning.DAYS_OF_CHANGE
import app.aced.core.learning.FormatResult
import app.aced.core.learning.TopicChange
import app.aced.core.learning.TopicGrade

/** The grade of every started topic, and its strength then and now. */
@Composable
fun TopicChanges(topics: List<TopicChange>) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Column {
            Heading(stringResource(R.string.change_title, DAYS_OF_CHANGE))
            Note(stringResource(R.string.change_note, DAYS_OF_CHANGE))
        }

        if (topics.isEmpty()) {
            Note(stringResource(R.string.no_started_topics))
        }

        for (change in topics) {
            TopicChangeView(change)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TopicChangeView(change: TopicChange) {
    val spoken = stringResource(
        R.string.strength_change_spoken,
        change.strengthBefore,
        DAYS_OF_CHANGE,
        change.strengthNow,
    )

    // A screen reader reads the whole topic at once.
    Column(
        verticalArrangement = Arrangement.spacedBy(5.dp),
        modifier = Modifier.semantics(mergeDescendants = true) {},
    ) {
        FlowRow(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Text(change.topic.name, style = Type.note)
            Text(
                text = stringResource(R.string.strength_change, change.strengthBefore, change.strengthNow),
                style = Type.note,
                softWrap = false,
                modifier = Modifier.clearAndSetSemantics { contentDescription = spoken },
            )
        }

        ChangeBar(change.strengthBefore, change.strengthNow)
        GradeLine(change)
    }
}

/** What stayed, then what was gained or, in the colour of attention, what was lost. */
@Composable
private fun ChangeBar(before: Int, now: Int) {
    val kept = minOf(before, now)
    val changed = maxOf(before, now) - kept
    val changeColor = if (now >= before) Colors.bright else Colors.attention

    Row(
        Modifier
            .fillMaxWidth()
            .height(8.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(Colors.noTasks),
    ) {
        BarPart(kept, Colors.keyBack)
        BarPart(changed, changeColor)
        BarPart(100 - kept - changed, Colors.noTasks)
    }
}

@Composable
private fun RowScope.BarPart(percent: Int, color: Color) {
    if (percent <= 0) return

    Box(
        Modifier
            .weight(percent.toFloat())
            .fillMaxHeight()
            .background(color),
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GradeLine(change: TopicChange) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        val grade = change.grade

        if (grade is TopicGrade.Graded) {
            val colors = gradeColors(grade.letter)

            Mark(stringResource(R.string.grade, grade.letter.text, grade.percent), colors.text, colors.back)
        }

        if (grade is TopicGrade.NotEnoughAnswers) {
            Note(stringResource(R.string.answers_for_grade, grade.answers, ANSWERS_FOR_GRADE))
        }

        if (change.isFading) {
            Mark(stringResource(R.string.fading), Colors.attention, Colors.attentionBack)
        }
    }
}

/** How often the first answer at a task was correct. */
@Composable
fun FormatResults(formats: List<FormatResult>) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Column {
            Heading(stringResource(R.string.first_try_title))
            Note(stringResource(R.string.first_try_note, DAYS_OF_CHANGE))
        }

        for (result in formats) {
            FormatResultView(result)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FormatResultView(result: FormatResult) {
    val percent = result.percent
    val value = if (percent == null) {
        stringResource(R.string.no_first_tries)
    } else {
        stringResource(R.string.first_try_value, percent, result.correct, result.all)
    }

    FlowRow(
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {},
    ) {
        Text(typeName(result.type), style = Type.note)
        Text(value, style = Type.note, color = if (percent == null) Colors.quietText else Colors.text)
    }
}
