package app.aced.core.backup

import app.aced.core.content.BadContentException
import app.aced.core.content.ExamModules

/** Checks the rows of one backup, on their own and together. */
internal class BackupCheck(tables: List<BackupTable>, modules: ExamModules) {
    private val rules = RowRules(modules)

    private val keys = tables.associate { it.name to HashSet<List<Any?>>() }
    private val pointers = findPointers(tables)

    /** The rows until now. */
    var count = 0
        private set

    fun add(row: BackupRow) {
        count++

        nameRow(count, row.table) {
            rules.check(row)

            if (!keys.getValue(row.table.name).add(row.key)) {
                throw BadContentException("This row is there twice")
            }
        }

        for (pointer in pointers) {
            if (pointer.table == row.table) {
                pointer.values += row.valueOf(pointer.column)
            }
        }
    }

    /** What can be known only at the end of the file. */
    fun finish(header: BackupHeader) {
        for ((table, expected) in header.counts) {
            val found = keys.getValue(table).size

            if (found != expected) {
                throw BadContentException("\"$table\" has $found rows, not $expected")
            }
        }

        pointers.forEach(::checkPointer)
    }

    private fun checkPointer(pointer: Pointer) {
        val existing = keys.getValue(pointer.target)
        val missing = pointer.values.firstOrNull { listOf(it) !in existing } ?: return

        throw BadContentException(
            "\"${pointer.table.name}\" needs \"$missing\", but it is not in \"${pointer.target}\"",
        )
    }
}

/** A column with the keys of another table, and the values that it has in this file. */
private class Pointer(val table: BackupTable, val column: String, val target: String) {
    val values = HashSet<Any?>()
}

private fun findPointers(tables: List<BackupTable>): List<Pointer> {
    val pointers = mutableListOf<Pointer>()

    for (table in tables) {
        for (column in table.columns) {
            val target = column.pointsTo ?: continue
            pointers += Pointer(table, column.name, target)
        }
    }

    return pointers
}

/** Puts the place of the mistake before its reason. */
internal fun <T> nameRow(number: Int, table: BackupTable, action: () -> T): T =
    try {
        action()
    } catch (error: BadContentException) {
        throw BadContentException("Row $number, \"${table.name}\": ${error.reason}")
    }
