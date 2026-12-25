package app.aced.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.aced.R
import app.aced.core.practice.AnswerResult

// What the answer screen and a mistake in the set result both show. Only after the answer.

@Composable
fun AcceptedAnswers(result: AnswerResult) {
    LabelledValue(stringResource(R.string.accepted)) {
        for (answer in result.correctAnswers) {
            Text(answer, style = Type.wordList)
        }
    }
}

@Composable
fun RuleWithTheory(result: AnswerResult, onOpenTheory: () -> Unit) {
    LabelledValue(stringResource(R.string.rule)) {
        BookText(result.rule, Type.note)
        LinkButton(stringResource(R.string.open_in_theory), color = Colors.accent, onClick = onOpenTheory)
    }
}

/** "My answer is also correct", and then that it is saved. Without [onDispute] there is no button. */
@Composable
fun DisputeOption(result: AnswerResult, onDispute: (() -> Unit)?) {
    if (result.canDispute && onDispute != null) {
        LinkButton(stringResource(R.string.also_correct), onClick = onDispute)
    }

    if (result.isDisputed && !result.isHidden) {
        Note(stringResource(R.string.disputed_saved))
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
