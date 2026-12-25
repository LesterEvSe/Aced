package app.aced.data

import app.aced.core.content.ExamModule
import app.aced.core.content.TopicPart

/**
 * The parts of all theory pages. To read all pages takes longer than everything else on a screen,
 * so a page that has not changed since the last time is not read again.
 */
internal class PartsCache(private val module: ExamModule) {
    private class Known(val row: TheoryRow, val parts: List<TopicPart>)

    // Replaced as a whole, because two screens can read at the same time.
    @Volatile
    private var known: Map<String, Known> = emptyMap()

    fun readParts(rows: List<TheoryRow>): List<TopicPart> {
        val before = known
        val names = module.topics.associate { it.id to it.name }
        val inModule = rows.filter { it.topic in names }

        val current = inModule.associate { row ->
            val same = before[row.topic]?.takeIf { it.row == row }

            row.topic to (same ?: Known(row, row.readParts(names.getValue(row.topic))))
        }

        known = current

        return current.values.flatMap { it.parts }
    }
}
