package app.aced.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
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

        AcceptedAnswers(result)

        RuleWithTheory(
            result = result,
            onOpenTheory = { navigator.open(Screen.Theory(result.topic, result.source, isFromPractice = true)) },
        )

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
fun reasonText(result: AnswerResult): String? {
    val question = result.question

    if (question !is Question.KeyWord) return null

    return when (result.wrongReason) {
        null -> null
        WrongReason.KEY_WORD_MISSING -> stringResource(R.string.reason_key_word)
        WrongReason.WRONG_LENGTH -> stringResource(R.string.reason_length, question.words.first, question.words.last)
        WrongReason.NO_MATCH -> stringResource(R.string.reason_no_match)
    }
}

/** "My answer is also correct" and "This task is broken". */
@Composable
private fun Decisions(result: AnswerResult, model: PracticeViewModel) {
    Column {
        DisputeOption(result, onDispute = model::dispute)

        if (result.isHidden) {
            Note(stringResource(R.string.hidden_saved))
        } else {
            LinkButton(stringResource(R.string.task_broken), onClick = model::hideTask)
        }
    }
}
