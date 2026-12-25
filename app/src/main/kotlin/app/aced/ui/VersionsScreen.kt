package app.aced.ui

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import app.aced.R
import app.aced.data.PreviousVersion
import app.aced.data.PreviousVersions
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val dateFormat = DateTimeFormatter.ofPattern("d MMMM yyyy, HH:mm", Locale.ENGLISH)

/** The copies of tasks and theory that the app made before an import. */
@Composable
fun VersionsScreen(versions: PreviousVersions, navigator: Navigator, onBringBack: (PreviousVersion) -> Unit) {
    val reading = readWhenShown { versions.readList() }
    val list = reading.value

    SubScreen(stringResource(R.string.previous_versions), navigator) {
        if (reading.isFailed) {
            item { DatabaseProblem(reading::readAgain) }
        }

        if (list == null) return@SubScreen

        if (list.isEmpty()) {
            item { Message(stringResource(R.string.no_versions)) }
            return@SubScreen
        }

        item { Note(stringResource(R.string.versions_note)) }

        items(list, key = { it.file.name }) { version ->
            VersionCard(version, onBringBack = { onBringBack(version) })
        }
    }
}

@Composable
private fun VersionCard(version: PreviousVersion, onBringBack: () -> Unit) {
    val time = version.time.atZone(ZoneId.systemDefault()).format(dateFormat)

    Card {
        Text(stringResource(R.string.version_until, time))
        Note(stringResource(R.string.version_content, version.tasks, version.pages))
        OutlineButton(stringResource(R.string.bring_back), onClick = onBringBack, modifier = Modifier.fillMaxWidth())
    }
}
