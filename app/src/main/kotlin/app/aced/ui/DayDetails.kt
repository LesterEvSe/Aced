package app.aced.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.aced.R
import app.aced.core.learning.CalendarDay
import java.time.format.DateTimeFormatter
import java.util.Locale

private val dateFormat = DateTimeFormatter.ofPattern("EEEE d MMMM", Locale.ENGLISH)

/** The numbers of one day. [onPrevious] and [onNext] are null at the ends of the calendar. */
@Composable
fun DayDetails(day: CalendarDay, isToday: Boolean, onPrevious: (() -> Unit)?, onNext: (() -> Unit)?) {
    val goal = when {
        day.isGoalMet -> R.string.goal_met
        isToday -> R.string.goal_not_met_yet
        else -> R.string.goal_not_met
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .background(Colors.surface, RoundedCornerShape(Sizes.cardCorner))
            .padding(10.dp),
    ) {
        Arrow(R.string.previous_day, onPrevious)

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .weight(1f)
                .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
        ) {
            Text(day.date.format(dateFormat), style = Type.button, textAlign = TextAlign.Center)
            Text(
                text = pluralStringResource(R.plurals.tasks_solved_on_day, day.solved, day.solved),
                style = Type.note,
                textAlign = TextAlign.Center,
            )
            Text(
                text = pluralStringResource(R.plurals.answers_on_day, day.answers, day.answers),
                style = Type.note,
                textAlign = TextAlign.Center,
            )
            Text(
                text = stringResource(goal, day.goal),
                style = Type.note,
                color = Colors.quietText,
                textAlign = TextAlign.Center,
            )
        }

        Arrow(R.string.next_day, onNext, isForward = true)
    }
}

@Composable
private fun Arrow(label: Int, onClick: (() -> Unit)?, isForward: Boolean = false) {
    IconButton(
        onClick = { onClick?.invoke() },
        enabled = onClick != null,
        shape = RoundedCornerShape(Sizes.smallCorner),
        colors = IconButtonDefaults.iconButtonColors(
            containerColor = Colors.line,
            contentColor = Colors.accent,
            disabledContainerColor = Colors.line.copy(alpha = 0.4f),
            disabledContentColor = Colors.accent.copy(alpha = 0.4f),
        ),
        modifier = Modifier.size(Sizes.touch),
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_back),
            contentDescription = stringResource(label),
            modifier = Modifier.rotate(if (isForward) 180f else 0f),
        )
    }
}
