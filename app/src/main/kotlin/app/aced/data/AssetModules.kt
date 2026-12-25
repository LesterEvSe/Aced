package app.aced.data

import android.content.res.AssetManager
import app.aced.core.content.ExamModule
import app.aced.core.content.ExamModules
import app.aced.core.content.readModule
import java.io.FileNotFoundException

/** The exams that are built into the app. Gradle puts the folder bank/ into the assets. */
class AssetModules(private val assets: AssetManager) : ExamModules {
    /** The exam that the user learns for. Version 1 has only one, so there is no choice yet. */
    fun findFirst(): ExamModule {
        // Android gives the names of folders, but Robolectric gives whole paths here.
        val names = assets.list("").orEmpty()
        val folders = names.map { it.substringBefore("/") }.distinct().sorted()

        return folders.firstNotNullOf(::find)
    }

    override fun find(id: String): ExamModule? {
        val bytes = try {
            assets.open("$id/module.json").use { it.readBytes() }
        } catch (_: FileNotFoundException) {
            return null
        }

        return readModule(bytes)
    }
}
