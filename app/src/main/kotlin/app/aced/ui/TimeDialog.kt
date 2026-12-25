package app.aced.ui

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.TimeInput
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import app.aced.R
import java.time.LocalTime

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimeDialog(time: LocalTime, onChoose: (LocalTime) -> Unit, onClose: () -> Unit) {
    val state = rememberTimePickerState(time.hour, time.minute, is24Hour = true)

    AlertDialog(
        onDismissRequest = onClose,
        containerColor = Colors.bar,
        title = { Text(stringResource(R.string.choose_time), style = Type.heading) },
        text = { TimeInput(state) },
        confirmButton = {
            QuietButton(stringResource(R.string.save_time), onClick = { onChoose(LocalTime.of(state.hour, state.minute)) })
        },
        dismissButton = {
            LinkButton(stringResource(R.string.keep_data), onClick = onClose)
        },
    )
}
