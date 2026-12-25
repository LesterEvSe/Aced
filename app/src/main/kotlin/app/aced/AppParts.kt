package app.aced

import android.content.Context
import app.aced.core.content.ContentReader
import app.aced.core.practice.Practice
import app.aced.core.practice.PracticeRequest
import app.aced.data.AcedDatabase
import app.aced.data.AssetModules
import app.aced.data.BackupStore
import app.aced.data.BankLoader
import app.aced.data.ClipboardText
import app.aced.data.ContentSharing
import app.aced.data.Importer
import app.aced.data.LearningStore
import app.aced.data.NewTaskStore
import app.aced.data.PickedFiles
import app.aced.data.PreviousVersions
import app.aced.data.ReminderStore
import app.aced.reminders.Reminders
import java.time.Instant
import java.time.ZonedDateTime
import kotlin.random.Random
import kotlin.time.TimeSource

/** Creates the parts of the app and connects them. There is one object for the whole app. */
class AppParts(context: Context) {
    // Asked every time, because the user can travel to another time zone.
    private val now: () -> ZonedDateTime = { ZonedDateTime.now() }

    private val modules = AssetModules(context.assets)
    private val module = modules.findFirst()

    private val database = AcedDatabase.open(context)
    val files = PickedFiles(context.contentResolver)
    val clipboard = ClipboardText(context.applicationContext)
    val importer = Importer(ContentReader(modules), database)

    private val bank = BankLoader({ modules.readTaskFiles(module.id) }, importer, database)
    val learning = LearningStore(database, module, bank::load, now)
    val backups = BackupStore(database, modules, bank, now)
    val sharing = ContentSharing(context.applicationContext, database, module.id)
    val versions = PreviousVersions(context.filesDir.resolve("versions"), sharing, now = { Instant.now() })
    val newTasks = NewTaskStore(database, learning, Random.Default)
    val reminders = Reminders(context.applicationContext, ReminderStore(database), learning, now)

    /** Changes by itself after an import. */
    val taskCount = database.tasks().watchCount()

    fun newPractice(request: PracticeRequest) =
        Practice(request, learning, now, TimeSource.Monotonic, Random.Default)
}
