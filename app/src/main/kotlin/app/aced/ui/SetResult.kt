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
        val title = if (state.step != null) R.string.step_done else R.string.set_result

        Heading(stringResource(title), style = Type.screenTitle)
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
            MistakeCard(
                result = mistake,
                onOpenTheory = {
                    navigator.open(Screen.Theory(mistake.topic, mistake.source, isFromPractice = true))
                },
                onDispute = { model.dispute(mistake.attemptId) },
            )
        }
    }

    Footer {
        if (isFailed) {
            Text(stringResource(R.string.not_saved), color = Colors.wrong, style = Type.note)
        }

        val next = state.nextStep

        if (next != null) {
            Note(stringResource(R.string.next_step, stepTitle(next)))
        }

        if (state.hasNextSet) {
            val label = if (next != null) R.string.go_on else R.string.next_set

            MainButton(stringResource(label), onClick = model::startSet)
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
