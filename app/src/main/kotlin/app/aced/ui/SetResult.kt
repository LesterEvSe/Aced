package app.aced.ui

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import app.aced.R
import app.aced.core.practice.AnswerResult
import app.aced.core.practice.PracticeRequest
import app.aced.core.practice.PracticeState

@Composable
fun ColumnScope.SetResult(
    state: PracticeState.SetDone,
    request: PracticeRequest,
    isFailed: Boolean,
    model: PracticeViewModel,
    navigator: Navigator,
) {
    CloseBar(navigator)

    ScrollingPart {
        Heading(stringResource(R.string.set_result), style = Type.screenTitle)
        Score(state)

        if (state.offersTheory && request is PracticeRequest.OneTopic) {
            Message(
                text = stringResource(R.string.offer_theory),
                button = stringResource(R.string.read_theory),
                onClick = { navigator.open(Screen.Theory(request.topic, isFromPractice = true)) },
            )
        }

        if (state.mistakes.isNotEmpty()) {
            Heading(stringResource(R.string.mistakes))
        }

        for (mistake in state.mistakes) {
            Mistake(mistake)
        }
    }

    Footer {
        if (isFailed) {
            Text(stringResource(R.string.next_set_failed), color = Colors.wrong, style = Type.note)
        }

        if (state.hasNextSet) {
            MainButton(stringResource(R.string.next_set), onClick = model::startSet)
            QuietButton(stringResource(R.string.finish), navigator::back, Modifier.fillMaxWidth())
        } else {
            MainButton(stringResource(R.string.finish), onClick = navigator::back)
        }
    }
}

@Composable
private fun Score(state: PracticeState.SetDone) {
    // If all answers are disputed, there is no score, and the list below says why.
    when {
        state.all > 0 -> Text(stringResource(R.string.score, state.correct, state.all), style = Type.pageTitle)
        state.mistakes.isEmpty() -> Text(stringResource(R.string.all_hidden))
    }

    if (state.isSeriesComplete) {
        Text(stringResource(R.string.series_complete), color = Colors.correct)
    }
}

@Composable
private fun Mistake(result: AnswerResult) {
    Card {
        QuestionView(
            question = result.question,
            filled = result.correctAnswers.first(),
            style = Type.wordList,
            isShort = true,
        )
        Text(stringResource(R.string.you_wrote, result.answer), color = Colors.wrong, style = Type.note)
        BookText(result.rule, Type.note)

        if (result.isDisputed) {
            Note(stringResource(R.string.disputed_saved), Modifier.fillMaxWidth())
        }
    }
}
