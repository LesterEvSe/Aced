package app.aced.data

import app.aced.core.content.FileContent
import app.aced.core.content.readSections
import app.aced.core.content.readTopicParts
import app.aced.core.learning.PartKey
import app.aced.core.learning.TopicsAndParts
import app.aced.core.learning.readTopicsAndParts

/**
 * The mark "New" of topics and parts that came with an import, see section 4.3 of the plan.
 * It also remembers everything that was ever in the app, so a page that comes back is not new.
 * All functions that change something must be called inside a transaction.
 */
internal class NewContent(private val database: AcedDatabase) {
    private val decisions = database.decisions()

    /** What has the mark now. */
    suspend fun read(module: String): TopicsAndParts = readTopicsAndParts(decisions.readSetting(newName(module)))

    suspend fun removeMarks(module: String, opened: TopicsAndParts) = saveNew(module, read(module) - opened)

    /** Call it before the content is saved. The first import into an empty app marks nothing. */
    suspend fun addImported(content: FileContent, hasMarks: Boolean) {
        val module = findModule(content) ?: return
        val known = readKnown(module)
        val imported = findTopicsAndParts(content)

        if (hasMarks && !known.isEmpty) {
            saveNew(module, read(module) + (imported - known))
        }

        decisions.saveSetting(SettingRow(knownName(module), (known + imported).toText()))
    }

    /** An app from before the marks has saved nothing, so everything that it has now is known. */
    private suspend fun readKnown(module: String): TopicsAndParts {
        val saved = decisions.readSetting(knownName(module))

        if (saved != null) return readTopicsAndParts(saved)

        val pages = database.theory().readAll(module)
        val topics = database.tasks().readTopics(module) + pages.map { it.topic }
        val parts = pages.flatMap { page -> page.readParts(page.topic) }

        return TopicsAndParts(topics.toSet(), parts.map { PartKey(it.topic, it.id) }.toSet())
    }

    private suspend fun saveNew(module: String, marks: TopicsAndParts) =
        decisions.saveSetting(SettingRow(newName(module), marks.toText()))

    private fun newName(module: String) = "new_content:$module"

    private fun knownName(module: String) = "known_content:$module"
}

/** A file belongs to one exam. */
private fun findModule(content: FileContent): String? =
    content.tasks.firstOrNull()?.module ?: content.pages.firstOrNull()?.module

private fun findTopicsAndParts(content: FileContent): TopicsAndParts {
    val topics = content.tasks.map { it.topic } + content.pages.map { it.topic }

    val parts = content.pages.flatMap { page ->
        readTopicParts(page.topic, name = page.topic, readSections(page.sections), page.parts)
    }

    return TopicsAndParts(topics.toSet(), parts.map { PartKey(it.topic, it.id) }.toSet())
}
