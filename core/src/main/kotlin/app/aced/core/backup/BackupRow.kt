package app.aced.core.backup

import app.aced.core.content.BadContentException
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/** The field that names the table of a row. No column may have this name. */
internal const val TABLE = "table"

/** One row of the database. A value is a String, Long, Boolean or null, in the order of the columns. */
class BackupRow(val table: BackupTable, val values: List<Any?>) {
    /** The values that no other row of the table has. */
    val key: List<Any?> get() = table.key.map(::valueOf)

    fun valueOf(column: String): Any? = values[table.columns.indexOfFirst { it.name == column }]

    /** False for a column that came after the version of the file. */
    internal fun has(column: String): Boolean = table.columns.any { it.name == column }

    internal fun text(column: String): String = valueOf(column) as String

    internal fun number(column: String): Long = valueOf(column) as Long
}

internal fun BackupRow.toJson(): JsonObject {
    val fields = linkedMapOf<String, JsonElement>(TABLE to JsonPrimitive(table.name))

    for ((column, value) in table.columns.zip(values)) {
        fields[column.name] = writeValue(value)
    }

    return JsonObject(fields)
}

private fun writeValue(value: Any?): JsonElement = when (value) {
    null -> JsonNull
    is String -> JsonPrimitive(value)
    is Long -> JsonPrimitive(value)
    is Boolean -> JsonPrimitive(value)
    else -> error("A row cannot have a ${value.javaClass.name}")
}

/** Checks that every column is there and has the right type. */
internal fun readRow(table: BackupTable, json: JsonObject): BackupRow {
    val names = table.columns.map { it.name } + TABLE
    val unknown = json.keys.firstOrNull { it !in names }

    if (unknown != null) {
        throw BadContentException("\"$unknown\" is unknown")
    }

    return BackupRow(table, table.columns.map { readValue(it, json[it.name]) })
}

private fun readValue(column: BackupColumn, json: JsonElement?): Any? {
    val name = column.name

    if (json == null || (json is JsonNull && !column.isOptional)) {
        throw BadContentException("\"$name\" is missing")
    }

    if (json is JsonNull) return null

    val value = (json as? JsonPrimitive)?.let { readTyped(column.type, it) }

    if (value == null) {
        throw BadContentException("\"$name\" is not ${describe(column.type)}")
    }

    if (value is String && value.isBlank() && !column.mayBeBlank) {
        throw BadContentException("\"$name\" is empty")
    }

    return value
}

/** Gives null if the value has another type. */
private fun readTyped(type: ColumnType, json: JsonPrimitive): Any? {
    val isText = type == ColumnType.TEXT

    if (json.isString != isText) return null

    return when (type) {
        ColumnType.TEXT -> json.content
        ColumnType.NUMBER -> json.content.toIntOrNull()?.toLong()
        ColumnType.LONG_NUMBER -> json.content.toLongOrNull()
        ColumnType.YES_NO -> json.content.toBooleanStrictOrNull()
    }
}

private fun describe(type: ColumnType): String = when (type) {
    ColumnType.TEXT -> "text"
    ColumnType.NUMBER, ColumnType.LONG_NUMBER -> "a whole number"
    ColumnType.YES_NO -> "true or false"
}
