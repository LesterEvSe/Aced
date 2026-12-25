package app.aced.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import app.aced.R
import app.aced.core.format.Question
import app.aced.core.format.WrongReason
import app.aced.core.practice.AnswerResult
import app.aced.core.practice.PracticeState

@Composable
fun ColumnScope.Answered(
    state: PracticeState.Answered,
    isFailed: Boolean,
    model: PracticeViewModel,
    navigator: Navigator,
) {
    val result = state.result

    CloseBar(navigator, state.progress)

    // After a long text the verdict would be out of sight, so there it comes first.
    val isLong = result.question.text != null

    ScrollingPart {
        if (!isLong) {
            QuestionView(result.question, filled = result.correctAnswers.first())
        }

        Verdict(result)

        LabelledValue(stringResource(R.string.accepted)) {
            for (answer in result.correctAnswers) {
                Text(answer, style = Type.wordList)
            }
        }

        LabelledValue(stringResource(R.string.rule)) {
            BookText(result.rule, Type.note)
            LinkButton(
                text = stringResource(R.string.open_in_theory),
                color = Colors.accent,
                onClick = { navigator.open(Screen.Theory(result.topic, result.source, isFromPractice = true)) },
            )
        }

        Decisions(result, model)

        if (isLong) {
            QuestionView(result.question, filled = result.correctAnswers.first())
        }
    }

    Footer {
        if (isFailed) {
            Text(stringResource(R.string.not_saved), color = Colors.wrong, style = Type.note)
        }

        MainButton(stringResource(R.string.next), onClick = model::next)
    }
}

@Composable
private fun Verdict(result: AnswerResult) {
    val color = if (result.isCorrect) Colors.correct else Colors.wrong
    val back = if (result.isCorrect) Colors.correctBack else Colors.wrongBack
    val title = if (result.isCorrect) R.string.correct else R.string.wrong
    val decoration = if (result.isCorrect) TextDecoration.None else TextDecoration.LineThrough

    Column(
        verticalArrangement = Arrangement.spacedBy(2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .background(back, RoundedCornerShape(Sizes.buttonCorner))
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
    ) {
        Text(stringResource(title), color = color, style = Type.heading)
        Text(result.answer, color = color, style = Type.wordList, textDecoration = decoration)

        reasonText(result)?.let { Text(it, style = Type.note) }
    }
}

/** A wrong option or a wrong gap needs no explanation: the correct answer is shown. */
@Composable
private fun reasonText(result: AnswerResult): String? {
    val question = result.question

    if (question !is Question.KeyWord) return null

    return when (result.wrongReason) {
        null -> null
        WrongReason.KEY_WORD_MISSING -> stringResource(R.string.reason_key_word)
        WrongReason.WRONG_LENGTH -> stringResource(R.string.reason_length, question.words.first, question.words.last)
        WrongReason.NO_MATCH -> stringResource(R.string.reason_no_match)
    }
}

/** A label beside the value, or above it if the text of the system is large. */
@Composable
private fun LabelledValue(label: String, value: @Composable ColumnScope.() -> Unit) {
    if (LocalDensity.current.fontScale > LARGE_FONT) {
        Column {
            Note(label)
            Column(content = value)
        }

        return
    }

    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Note(label, Modifier.width(92.dp))
        Column(Modifier.weight(1f), content = value)
    }
}

/** "My answer is also correct" and "This task is broken". */
@Composable
private fun Decisions(result: AnswerResult, model: PracticeViewModel) {
    Column {
        if (result.canDispute) {
            LinkButton(stringResource(R.string.also_correct), onClick = model::dispute)
        }

        if (result.isDisputed && !result.isHidden) {
            Note(stringResource(R.string.disputed_saved))
        }

        if (result.isHidden) {
            Note(stringResource(R.string.hidden_saved))
        } else {
            LinkButton(stringResource(R.string.task_broken), onClick = model::hideTask)
        }
    }
}
