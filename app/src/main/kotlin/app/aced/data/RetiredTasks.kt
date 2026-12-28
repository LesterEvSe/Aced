package app.aced.data

import app.aced.core.content.FileContent

/**
 * The tasks that a file has taken out, see section 4.3 of the plan. The user does not get them any more.
 * They stay in the table of tasks, because the old answers and a backup need them.
 */
internal class RetiredTasks(private val decisions: DecisionDao) {
    suspend fun read(module: String): Set<String> {
        val saved = decisions.readSetting(nameOf(module)).orEmpty()

        return saved.lines().filter { it.isNotEmpty() }.toSet()
    }

    /** Call it inside a transaction. A task that comes with a later file is back. */
    suspend fun addImported(content: FileContent) {
        val module = content.module ?: return
        val before = read(module)

        val imported = content.tasks.map { it.id }.toSet()
        val after = before - imported + content.retired

        if (after != before) {
            decisions.saveSetting(SettingRow(nameOf(module), after.joinToString("\n")))
        }
    }

    private fun nameOf(module: String) = "retired_tasks:$module"
}
