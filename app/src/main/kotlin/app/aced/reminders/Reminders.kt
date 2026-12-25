package app.aced.reminders

import android.content.Context
import android.util.Log
import app.aced.core.reminders.ReminderSettings
import app.aced.core.reminders.nextReminders
import app.aced.data.LearningStore
import app.aced.data.ReminderStore
import java.time.ZonedDateTime
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Plans the alarms and shows the notification, see section 8.2 of the plan. */
class Reminders(
    context: Context,
    private val store: ReminderStore,
    private val learning: LearningStore,
    private val now: () -> ZonedDateTime,
) {
    private val alarms = ReminderAlarms(context)
    val notification = ReminderNotification(context)

    // Lives as long as the app, so a screen that closes does not stop the planning.
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val oneAtATime = Mutex()

    suspend fun read(): ReminderSettings = store.read()

    suspend fun save(settings: ReminderSettings) {
        store.save(settings)
        planLater()
    }

    /** Call it after everything that can change the goal of today or the times. */
    fun planLater(): Job = run { plan(isGoalMet()) }

    /** An alarm has fired: reminds if the goal is not met, and plans the next ones. */
    fun remind(): Job = run {
        val isGoalMet = isGoalMet()

        if (!isGoalMet && store.read().activeTimes.isNotEmpty()) {
            notification.show()
        }

        plan(isGoalMet)
    }

    private suspend fun plan(isGoalMet: Boolean) {
        val times = store.read().activeTimes

        alarms.plan(nextReminders(times, now(), isGoalMet))

        if (isGoalMet || times.isEmpty()) {
            notification.remove()
        }
    }

    private suspend fun isGoalMet(): Boolean {
        val overview = learning.readOverview()

        return overview.answersToday >= overview.dailyGoal
    }

    private fun run(action: suspend () -> Unit): Job = scope.launch {
        try {
            oneAtATime.withLock { action() }
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            Log.w("Reminders", "Failed: ${error.javaClass.name}")
        }
    }
}
