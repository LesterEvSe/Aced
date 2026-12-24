package app.aced

import android.content.Context
import app.aced.core.content.ContentReader
import app.aced.data.AcedDatabase
import app.aced.data.AssetModules
import app.aced.data.Importer
import app.aced.data.PickedFiles

/** Creates the parts of the app and connects them. There is one object for the whole app. */
class AppParts(context: Context) {
    val database = AcedDatabase.open(context)
    val files = PickedFiles(context.contentResolver)
    val importer = Importer(ContentReader(AssetModules(context.assets)), database)
}
