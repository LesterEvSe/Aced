package app.aced.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import app.aced.R

/**
 * Marks theory as completed, and takes the mark back. With it a session starts with the tasks.
 * The whole row can be pressed.
 */
@Composable
fun CompletedCheckbox(
    isDone: Boolean,
    onChange: (Boolean) -> Unit,
    label: String = stringResource(R.string.completed),
    explanation: String? = stringResource(R.string.completed_note),
    /** In a part of a list: quiet and low, so that the buttons stay more important. */
    isSmall: Boolean = false,
) {
    val height = if (isSmall) Sizes.touch else Sizes.button
    val space = if (isSmall) 0.dp else 4.dp

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(value = isDone, role = Role.Checkbox, onValueChange = onChange)
            .heightIn(min = height)
            .padding(vertical = space),
    ) {
        // The row handles the press, so a screen reader finds one thing.
        Checkbox(checked = isDone, onCheckedChange = null)

        Column {
            if (isSmall) {
                Note(label)
            } else {
                Text(label)
            }

            explanation?.let { Note(it) }
        }
    }
}
