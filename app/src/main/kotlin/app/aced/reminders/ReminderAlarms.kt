package app.aced.reminders

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import app.aced.core.reminders.REMINDER_COUNT
import java.time.ZonedDateTime

const val ACTION_REMIND = "app.aced.REMIND"

/** The alarms of Android, one for each reminder. They are not exact, so no permission is needed. */
class ReminderAlarms(private val context: Context) {
    private val alarms = context.getSystemService(AlarmManager::class.java)

    /** Replaces all planned alarms. */
    fun plan(moments: List<ZonedDateTime>) {
        for (number in 0 until REMINDER_COUNT) {
            alarms.cancel(intent(number))
        }

        moments.forEachIndexed { number, moment ->
            val millis = moment.toInstant().toEpochMilli()

            // Also comes while the phone sleeps.
            alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, millis, intent(number))
        }
    }

    private fun intent(number: Int): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java).setAction(ACTION_REMIND)

        return PendingIntent.getBroadcast(context, number, intent, PendingIntent.FLAG_IMMUTABLE)
    }
}
