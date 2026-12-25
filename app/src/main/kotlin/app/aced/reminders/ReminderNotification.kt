package app.aced.reminders

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import app.aced.MainActivity
import app.aced.R

const val EXTRA_OPEN_TODAY = "app.aced.OPEN_TODAY"

private const val CHANNEL = "reminders"
private const val ID = 1

/** The one notification of the app. A new reminder replaces the old one. */
class ReminderNotification(private val context: Context) {
    private val manager = context.getSystemService(NotificationManager::class.java)

    /** False if the user or the phone does not let the app show notifications. */
    fun isAllowed(): Boolean = manager.areNotificationsEnabled()

    /** Android shows nothing if it is not allowed. */
    fun show() {
        createChannel()

        val open = Intent(context, MainActivity::class.java).putExtra(EXTRA_OPEN_TODAY, true)
        val flags = PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT

        val notification = Notification.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_today)
            .setContentTitle(context.getString(R.string.reminder_title))
            .setContentText(context.getString(R.string.reminder_text))
            .setContentIntent(PendingIntent.getActivity(context, 0, open, flags))
            .setAutoCancel(true)
            .build()

        manager.notify(ID, notification)
    }

    fun remove() = manager.cancel(ID)

    private fun createChannel() {
        val name = context.getString(R.string.reminders)
        val channel = NotificationChannel(CHANNEL, name, NotificationManager.IMPORTANCE_DEFAULT)

        manager.createNotificationChannel(channel)
    }
}
