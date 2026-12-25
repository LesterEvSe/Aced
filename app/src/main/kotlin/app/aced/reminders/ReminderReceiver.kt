package app.aced.reminders

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import app.aced.AcedApp

/**
 * Gets the own alarms, and the events after which the alarms are gone or wrong:
 * a restart, an update of the app, a new time or time zone.
 */
class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val reminders = (context.applicationContext as AcedApp).parts.reminders

        // Android would stop the process before the database is read.
        val pending = goAsync()
        val job = if (intent.action == ACTION_REMIND) reminders.remind() else reminders.planLater()

        job.invokeOnCompletion { pending.finish() }
    }
}
