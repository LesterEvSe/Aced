package app.aced.data

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context

/** The text on the clipboard. The prompts have text of the books, so nothing of it is logged. */
class ClipboardText(private val context: Context) {
    private val manager = context.getSystemService(ClipboardManager::class.java)

    fun copy(text: String) {
        manager.setPrimaryClip(ClipData.newPlainText("Aced", text))
    }

    /** Call it only after a tap of the user. Gives null if there is no text. */
    fun read(): String? {
        val clip = manager.primaryClip ?: return null

        return clip.getItemAt(0).text?.toString()
    }
}
