package app.aced.data

import android.util.Log
import app.aced.core.content.BadContentException
import java.security.MessageDigest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

private const val BANK_VERSION = "bank_version"

/** Imports the tasks that are built into the app: at the first start, and after an update that changed them. */
class BankLoader(
    /** The task files, always in the same order. */
    private val readFiles: () -> List<ByteArray>,
    private val importer: Importer,
    database: AcedDatabase,
) {
    private val decisions = database.decisions()
    private val lock = Mutex()
    private var isLoaded = false

    /** Does the work only once. If the app is closed in the middle, the next start does it again. */
    suspend fun load() = lock.withLock {
        if (!isLoaded) {
            importChanged()
            isLoaded = true
        }
    }

    /**
     * Runs [replace], which changes all data and also the saved version. After it [load] compares
     * the files again. The lock keeps an import of the files out of the way.
     */
    suspend fun <T> replaceData(replace: suspend () -> T): T = lock.withLock {
        isLoaded = false
        replace()
    }

    private suspend fun importChanged() {
        val files = withContext(Dispatchers.IO) { readFiles() }
        val version = calculateVersion(files)

        val savedVersion = decisions.readSetting(BANK_VERSION)

        if (savedVersion == version) {
            return
        }

        // At the first start everything is new, so nothing has a mark.
        files.forEach { import(it, hasMarks = savedVersion != null) }
        decisions.saveSetting(SettingRow(BANK_VERSION, version))
    }

    /** BankTest checks these files. If one is broken anyway, the app must still start. */
    private suspend fun import(file: ByteArray, hasMarks: Boolean) {
        try {
            importer.import(file, hasMarks)
        } catch (error: BadContentException) {
            Log.e("Bank", "A file of the app is broken: ${error.reason}")
        }
    }
}

/** Another text if any file is changed, added or removed. */
private fun calculateVersion(files: List<ByteArray>): String {
    val digest = MessageDigest.getInstance("SHA-256")

    for (file in files) {
        digest.update("${file.size}:".encodeToByteArray())
        digest.update(file)
    }

    return digest.digest().joinToString("") { byte -> "%02x".format(byte) }
}
