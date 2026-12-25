package app.aced.ui

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Modifier
import app.aced.AppParts

/** The open screen, and the bottom bar below the tabs. */
@Composable
fun AcedScreens(
    parts: AppParts,
    navigator: Navigator,
    importModel: ImportViewModel,
    backupModel: BackupViewModel,
    practiceModel: PracticeViewModel,
    newTasksModel: NewTasksViewModel,
) {
    BackHandler(enabled = navigator.canGoBack, onBack = navigator::back)

    val screen = navigator.current
    val keys = navigator.keys

    // Every screen keeps its scroll position while another one is above it.
    val kept = rememberSaveableStateHolder()
    val shownBefore = remember { mutableStateOf(keys) }

    LaunchedEffect(keys) {
        val closed = shownBefore.value - keys.toSet()

        closed.forEach(kept::removeState)
        shownBefore.value = keys
    }

    val importFile: (Uri) -> Unit = { file ->
        importModel.import(file)
        navigator.open(Screen.Import)
    }

    Surface(Modifier.fillMaxSize(), color = Colors.ground, contentColor = Colors.text) {
        Column {
            Box(Modifier.weight(1f)) {
                kept.SaveableStateProvider(keys.last()) {
                    when (screen) {
                        Screen.Today -> TodayScreen(parts, navigator, importFile)
                        Screen.Topics -> TopicsScreen(parts, navigator, importFile)
                        Screen.Statistics -> StatisticsScreen(parts, navigator)
                        Screen.Settings -> SettingsScreen(
                            parts = parts,
                            navigator = navigator,
                            onImport = importFile,
                            onSaveBackup = { file ->
                                backupModel.save(file)
                                navigator.open(Screen.Backup)
                            },
                            onRestoreBackup = { file ->
                                backupModel.check(file)
                                navigator.open(Screen.Backup)
                            },
                        )
                        Screen.Disputes -> DisputesScreen(parts, navigator)
                        Screen.HiddenTasks -> HiddenTasksScreen(parts, navigator)
                        Screen.Import -> ImportScreen(importModel, navigator)
                        Screen.Versions -> VersionsScreen(
                            versions = parts.versions,
                            navigator = navigator,
                            onBringBack = { version ->
                                importModel.bringBack(version)
                                navigator.open(Screen.Import)
                            },
                        )
                        Screen.Backup -> BackupScreen(backupModel, navigator)
                        Screen.NewTasks -> NewTasksScreen(parts, newTasksModel, navigator)
                        is Screen.Parts -> PartsScreen(screen, parts, navigator, importFile)
                        is Screen.Theory -> TheoryScreen(screen, parts, navigator, importFile)
                        is Screen.Exercise -> ExerciseScreen(screen, practiceModel, navigator, parts)
                    }
                }
            }

            if (isTab(screen)) {
                BottomBar(screen, onOpen = navigator::openTab)
            }
        }
    }
}
