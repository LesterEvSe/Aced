package app.aced.ui

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import app.aced.R
import app.aced.core.practice.AnswerResult

/** A mistake in the set result: the same facts as on the answer screen. */
@Composable
fun MistakeCard(result: AnswerResult, onOpenTheory: () -> Unit, onDispute: (() -> Unit)?) {
    Card {
        QuestionView(
            question = result.question,
            filled = result.correctAnswers.first(),
            style = Type.wordList,
            isShort = true,
        )

        Text(stringResource(R.string.you_wrote, result.answer), color = Colors.wrong, style = Type.note)
        reasonText(result)?.let { Text(it, style = Type.note) }

        AcceptedAnswers(result)
        RuleWithTheory(result, onOpenTheory)
        DisputeOption(result, onDispute)
    }
}
