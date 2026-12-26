package app.aced.ui

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import app.aced.AppParts
import app.aced.R
import app.aced.core.learning.SessionStep
import app.aced.core.learning.TestKind
import app.aced.core.practice.PracticeRequest
import app.aced.core.practice.PracticeState

@Composable
fun ColumnScope.SetResult(
    state: PracticeState.SetDone,
    request: PracticeRequest,
    isFailed: Boolean,
    model: PracticeViewModel,
    navigator: Navigator,
    parts: AppParts,
) {
    CloseBar(navigator)

    val kind = (state.step as? SessionStep.Test)?.subject?.kind ?: (request as? PracticeRequest.Test)?.kind
    val test = state.test
    val levelTest = state.levelTest

    ScrollingPart {
        val title = when {
            levelTest != null -> R.string.level_test
            kind == TestKind.TOPIC -> R.string.topic_test
            kind == TestKind.GROUP -> R.string.block_test
            state.step != null -> R.string.step_done
            else -> R.string.set_result
        }

        Heading(stringResource(title), style = Type.screenTitle)

        when {
            levelTest != null -> LevelTestSummary(levelTest)
            test != null && kind != null -> TestSummary(test, kind, readWhatComesNext(state, request, kind, parts))
            else -> Score(state)
        }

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

/** One sentence about what the result of a test changes. Null until the topic is read. */
@Composable
private fun readWhatComesNext(
    state: PracticeState.SetDone,
    request: PracticeRequest,
    kind: TestKind,
    parts: AppParts,
): Int? {
    if (kind == TestKind.GROUP) return R.string.next_after_block

    val test = state.test ?: return null
    val topic = test.sections.firstOrNull()?.topic ?: return null

    // Read again after a dispute, because it can change the result.
    val reading = readWhenShown(test) {
        parts.learning.readOverview().topics.first { it.topic.id == topic }.isFinished
    }
    val isFinished = reading.value ?: return null

    return when {
        test.isPassed -> R.string.next_passed
        isFinished -> R.string.next_finished
        request == PracticeRequest.Learning -> R.string.next_second_test
        else -> R.string.next_by_hand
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
