package app.aced.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.CreateDocument
import androidx.activity.result.contract.ActivityResultContracts.OpenDocument
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.aced.AppParts
import app.aced.R
import app.aced.core.learning.LevelTestStatus
import app.aced.core.practice.PracticeRequest
import app.aced.data.ContentSharing
import java.time.LocalDate

private const val BACKUP_TYPE = "application/json"

private const val GOAL_STEP = 5
private const val LOWEST_GOAL = 5
private const val HIGHEST_GOAL = 100

private data class SettingsData(
    val dailyGoal: Int,
    val disputes: Int,
    val hidden: Int,
    val versions: Int,
    val levelTest: LevelTestStatus,
)

@Composable
fun SettingsScreen(
    parts: AppParts,
    navigator: Navigator,
    onImport: (Uri) -> Unit,
    onSaveBackup: (Uri) -> Unit,
    onRestoreBackup: (Uri) -> Unit,
) {
    val taskCount by parts.taskCount.collectAsState(initial = null)
    val reading = readWhenShown {
        SettingsData(
            dailyGoal = parts.learning.readDailyGoal(),
            disputes = parts.learning.readOpenDisputes().size,
            hidden = parts.learning.readHiddenTasks().size,
            versions = parts.versions.readList().size,
            levelTest = parts.learning.readOverview().levelTest,
        )
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(Sizes.sectionSpace),
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(topInsets())
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Sizes.margin, vertical = 24.dp),
    ) {
        Heading(stringResource(R.string.settings), style = Type.screenTitle)

        if (reading.isFailed) {
            DatabaseProblem(reading::readAgain)
        }

        Files(taskCount, onImport, parts.sharing)

        val data = reading.value ?: return@Column

        DailyGoal(data.dailyGoal, onChange = { goal -> reading.change { parts.learning.setDailyGoal(goal) } })

        RemindersSection(parts.reminders)

        // Without tasks there is nothing to test.
        if (data.levelTest.all > 0) {
            LevelTestAgain(data.levelTest) {
                reading.change {
                    parts.learning.restartLevelTest()
                    navigator.startPractice(PracticeRequest.LevelTest)
                }
            }
        }

        Column {
            ListRow(stringResource(R.string.disputed_answers), data.disputes) { navigator.open(Screen.Disputes) }
            HorizontalDivider(color = Colors.line)
            ListRow(stringResource(R.string.hidden_tasks), data.hidden) { navigator.open(Screen.HiddenTasks) }
            HorizontalDivider(color = Colors.line)
            ListRow(stringResource(R.string.previous_versions), data.versions) { navigator.open(Screen.Versions) }
        }

        Backup(onSaveBackup, onRestoreBackup)
    }
}

/** [taskCount] is null until the database is open. */
@Composable
private fun Files(taskCount: Int?, onImport: (Uri) -> Unit, sharing: ContentSharing) {
    Card {
        Text(taskCount?.let { pluralStringResource(R.plurals.tasks_in_app, it, it) }.orEmpty())
        Note(stringResource(R.string.import_note))
        ImportButton(onImport)

        if (taskCount != null && taskCount > 0) {
            ShareButton(sharing)
        }
    }
}

@Composable
private fun Backup(onSave: (Uri) -> Unit, onRestore: (Uri) -> Unit) {
    val createFile = rememberLauncherForActivityResult(CreateDocument(BACKUP_TYPE)) { file ->
        file?.let(onSave)
    }
    val chooseFile = rememberLauncherForActivityResult(OpenDocument()) { file ->
        file?.let(onRestore)
    }

    Card {
        Heading(stringResource(R.string.backup))
        Note(stringResource(R.string.backup_note))
        OutlineButton(
            text = stringResource(R.string.save_backup),
            onClick = { createFile.launch("aced-backup-${LocalDate.now()}.json") },
            modifier = Modifier.fillMaxWidth(),
        )
        OutlineButton(
            text = stringResource(R.string.restore_backup),
            onClick = { chooseFile.launch(arrayOf(ANY_FILE)) },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun DailyGoal(goal: Int, onChange: (Int) -> Unit) {
    val less = stringResource(R.string.goal_less)
    val more = stringResource(R.string.goal_more)

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Heading(stringResource(R.string.daily_goal))
        Note(stringResource(R.string.daily_goal_note))

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            QuietButton(
                text = "−",
                onClick = { onChange((goal - GOAL_STEP).coerceAtLeast(LOWEST_GOAL)) },
                modifier = Modifier.semantics { contentDescription = less },
            )
            Text(
                text = goal.toString(),
                style = Type.screenTitle,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(min = 56.dp),
            )
            QuietButton(
                text = "+",
                onClick = { onChange((goal + GOAL_STEP).coerceAtMost(HIGHEST_GOAL)) },
                modifier = Modifier.semantics { contentDescription = more },
            )
        }
    }
}

@Composable
private fun LevelTestAgain(status: LevelTestStatus, onStart: () -> Unit) {
    // "Not now" also leaves a test without an answer, and then nothing starts "again".
    val label = if (status.answered == 0) R.string.level_test_start_full else R.string.level_test_again

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Heading(stringResource(R.string.level_test))
        Note(stringResource(R.string.level_test_settings_note))
        QuietButton(stringResource(label), onStart, Modifier.fillMaxWidth())
    }
}

@Composable
private fun ListRow(name: String, count: Int, onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .heightIn(min = Sizes.mainButton)
            .padding(vertical = 8.dp),
    ) {
        Text(name, style = Type.cardTitle, modifier = Modifier.weight(1f))
        Text(count.toString(), color = Colors.quietText)
    }
}
