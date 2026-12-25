package app.aced.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.OpenDocument
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import app.aced.R

// Other apps give JSON files different types, so the content decides and not the type.
const val ANY_FILE = "*/*"

/** Opens the file picker of the phone. */
@Composable
fun ImportButton(onImport: (Uri) -> Unit) {
    val chooseFile = rememberLauncherForActivityResult(OpenDocument()) { file ->
        file?.let(onImport)
    }

    MainButton(stringResource(R.string.import_file), onClick = { chooseFile.launch(arrayOf(ANY_FILE)) })
}

/** Something that only a file can bring, and the button that loads it. */
@Composable
fun MissingContent(text: Int, onImport: (Uri) -> Unit) {
    Card {
        Text(stringResource(text))
        ImportButton(onImport)
    }
}
