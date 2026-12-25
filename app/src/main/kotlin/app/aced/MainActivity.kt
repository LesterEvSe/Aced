package app.aced

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import app.aced.reminders.EXTRA_OPEN_TODAY
import app.aced.ui.AcedScreens
import app.aced.ui.AppTheme
import app.aced.ui.BackupViewModel
import app.aced.ui.ImportViewModel
import app.aced.ui.Navigator
import app.aced.ui.NewTasksViewModel
import app.aced.ui.PracticeViewModel
import app.aced.ui.Screen
import app.aced.ui.createViewModels

private const val OPEN_SCREENS = "screens"

class MainActivity : ComponentActivity() {
    private val parts by lazy { (application as AcedApp).parts }
    private val importModel: ImportViewModel by viewModels { createViewModels(parts) }
    private val backupModel: BackupViewModel by viewModels { createViewModels(parts) }
    private val practiceModel: PracticeViewModel by viewModels { createViewModels(parts) }
    private val newTasksModel: NewTasksViewModel by viewModels { createViewModels(parts) }

    private lateinit var navigator: Navigator

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // The app is always dark, also on a phone with a light theme.
        val bars = SystemBarStyle.dark(Color.TRANSPARENT)
        enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)

        navigator = Navigator(savedInstanceState?.getStringArrayList(OPEN_SCREENS).orEmpty())

        // Not after the screen is created again: the file is imported already.
        if (savedInstanceState == null) {
            importShared(intent)
            openFromReminder(intent)
        }

        setContent {
            AppTheme {
                AcedScreens(parts, navigator, importModel, backupModel, practiceModel, newTasksModel)
            }
        }
    }

    /** A file from another app while this one is open. */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)

        importShared(intent)
        openFromReminder(intent)
    }

    /** The goal may be met now, or the times may be new. */
    override fun onStop() {
        super.onStop()

        parts.reminders.planLater()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)

        outState.putStringArrayList(OPEN_SCREENS, navigator.save())
    }

    private fun openFromReminder(intent: Intent) {
        if (intent.getBooleanExtra(EXTRA_OPEN_TODAY, false)) {
            navigator.openTab(Screen.Today)
        }
    }

    private fun importShared(intent: Intent) {
        when (val file = readSharedFile(intent) ?: return) {
            is SharedFile.Found -> importModel.import(file.uri)
            SharedFile.Missing -> importModel.showNoFile()
        }

        navigator.open(Screen.Import)
    }
}
