package app.aced.ui

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import app.aced.AppParts
import app.aced.R
import app.aced.data.OpenDispute

@Composable
fun DisputesScreen(parts: AppParts, navigator: Navigator) {
    val reading = readWhenShown { parts.learning.readOpenDisputes() }
    val disputes = reading.value

    SubScreen(stringResource(R.string.disputed_answers), navigator) {
        if (reading.isFailed) {
            item { DatabaseProblem(reading::readAgain) }
        }

        if (disputes == null) return@SubScreen

        if (disputes.isEmpty()) {
            item { Message(stringResource(R.string.no_disputes)) }
        }

        items(disputes, key = { it.attemptId }) { dispute ->
            Dispute(
                dispute = dispute,
                onAccept = { reading.change { parts.learning.acceptDispute(dispute.attemptId) } },
                onReject = { reading.change { parts.learning.rejectDispute(dispute.attemptId) } },
            )
        }
    }
}

@Composable
private fun Dispute(dispute: OpenDispute, onAccept: () -> Unit, onReject: () -> Unit) {
    Card {
        QuestionView(dispute.question, filled = null, style = Type.wordList, isShort = true)

        Text(stringResource(R.string.you_wrote, dispute.answer), style = Type.note)
        Note(stringResource(R.string.accepted_answers, dispute.correctAnswers.joinToString(" / ")))
        BookText(dispute.rule, Type.note)

        OutlineButton(stringResource(R.string.accept), onAccept, Modifier.fillMaxWidth())
        OutlineButton(stringResource(R.string.reject), onReject, Modifier.fillMaxWidth())
    }
}
