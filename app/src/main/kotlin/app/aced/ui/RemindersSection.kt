package app.aced.ui

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.RequestPermission
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.aced.R
import app.aced.core.reminders.Reminder
import app.aced.core.reminders.ReminderSettings
import app.aced.reminders.Reminders

private data class ReminderData(val settings: ReminderSettings, val isAllowed: Boolean)

@Composable
fun RemindersSection(reminders: Reminders) {
    val reading = readWhenShown {
        ReminderData(reminders.read(), reminders.notification.isAllowed())
    }

    if (reading.isFailed) {
        DatabaseProblem(reading::readAgain)
    }

    val data = reading.value ?: return
    val settings = data.settings
    val save = { changed: ReminderSettings -> reading.change { reminders.save(changed) } }

    val askPermission = rememberLauncherForActivityResult(RequestPermission()) {
        reading.readAgain()
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SwitchRow(
            isOn = settings.isOn,
            onChange = { isOn ->
                save(settings.copy(isOn = isOn))

                if (isOn && !data.isAllowed && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    askPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            },
        ) {
            Heading(stringResource(R.string.reminders), Modifier.weight(1f))
        }
        Note(stringResource(R.string.reminders_note))

        if (!settings.isOn) return@Column

        if (!data.isAllowed) {
            NotAllowed()
        }

        settings.reminders.forEachIndexed { index, reminder ->
            ReminderRow(
                number = index + 1,
                reminder = reminder,
                onChange = { save(settings.change(index, it)) },
            )
        }

        BatteryNote()
    }
}

/** The whole row switches, so it is easy to hit and a screen reader reads the name with the state. */
@Composable
private fun SwitchRow(
    isOn: Boolean,
    onChange: (Boolean) -> Unit,
    content: @Composable RowScope.() -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(value = isOn, role = Role.Switch, onValueChange = onChange)
            .heightIn(min = Sizes.button),
    ) {
        content()
        Switch(checked = isOn, onCheckedChange = null, colors = switchColors())
    }
}

@Composable
private fun ReminderRow(number: Int, reminder: Reminder, onChange: (Reminder) -> Unit) {
    var isChoosing by rememberSaveable { mutableStateOf(false) }
    val time = reminder.time.toString()
    val timeLabel = stringResource(R.string.reminder_time, number, time)
    val switchLabel = stringResource(R.string.reminder_switch, number, time)

    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        QuietButton(
            text = time,
            onClick = { isChoosing = true },
            modifier = Modifier.semantics { contentDescription = timeLabel },
        )
        Spacer(Modifier.weight(1f))
        Switch(
            checked = reminder.isOn,
            onCheckedChange = { onChange(reminder.copy(isOn = it)) },
            colors = switchColors(),
            modifier = Modifier.semantics { contentDescription = switchLabel },
        )
    }

    if (isChoosing) {
        TimeDialog(
            time = reminder.time,
            onChoose = { chosen ->
                isChoosing = false
                onChange(reminder.copy(time = chosen))
            },
            onClose = { isChoosing = false },
        )
    }
}

@Composable
private fun NotAllowed() {
    val context = LocalContext.current

    Card {
        Text(stringResource(R.string.notifications_off), color = Colors.attention)
        OutlineButton(
            text = stringResource(R.string.open_notification_settings),
            onClick = {
                val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                    .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)

                openSettings(context, intent)
            },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun BatteryNote() {
    val context = LocalContext.current
    var isMissing by remember { mutableStateOf(false) }

    Note(stringResource(R.string.battery_note))
    LinkButton(
        text = stringResource(R.string.open_battery_settings),
        color = Colors.accent,
        onClick = {
            // The page of the app has its battery settings on every phone.
            val page = Uri.fromParts("package", context.packageName, null)
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, page)

            isMissing = !openSettings(context, intent)
        },
    )

    if (isMissing) {
        Note(stringResource(R.string.settings_not_opened))
    }
}

/** False if this phone has no such screen. */
private fun openSettings(context: Context, intent: Intent): Boolean =
    try {
        context.startActivity(intent)
        true
    } catch (error: ActivityNotFoundException) {
        false
    } catch (error: SecurityException) {
        false
    }
