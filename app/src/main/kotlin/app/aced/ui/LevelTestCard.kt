package app.aced.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.aced.R
import app.aced.core.learning.LevelTestState
import app.aced.core.learning.LevelTestStatus

/**
 * The offer of the level test on Today, or how far the running one is.
 * Its buttons are quieter than the one of the learning session.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LevelTestCard(status: LevelTestStatus, onStart: () -> Unit, onDecline: () -> Unit) {
    val isRunning = status.state == LevelTestState.RUNNING

    Card {
        Heading(stringResource(R.string.level_test), style = Type.cardTitle)

        if (isRunning) {
            Note(stringResource(R.string.level_test_answered, status.answered, status.all))
        } else {
            Note(pluralStringResource(R.plurals.level_test_offer, status.all, status.all))
        }

        FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            val label = if (isRunning) R.string.level_test_continue else R.string.level_test_start
            val spoken = stringResource(
                if (isRunning) R.string.level_test_continue_spoken else R.string.level_test_start_spoken,
            )

            OutlineButton(
                text = stringResource(label),
                onClick = onStart,
                modifier = Modifier.semantics { contentDescription = spoken },
            )

            if (!isRunning) {
                QuietButton(stringResource(R.string.level_test_not_now), onClick = onDecline)
            }
        }
    }
}
