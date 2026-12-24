package app.aced.core.content

import java.io.File
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject

/** The folder bank/ of the project. Gradle gives its path. */
val bankFolder = File(System.getProperty("bank"))

val bankModules = ExamModules { id ->
    val file = bankFolder.resolve(id).resolve("module.json")

    if (file.exists()) readModule(file.readBytes()) else null
}

val reader = ContentReader(bankModules)

fun readSample(name: String): JsonObject {
    val file = checkNotNull(ContentReader::class.java.getResource("/$name"))

    return Json.parseToJsonElement(file.readText()).jsonObject
}

fun json(text: String): JsonElement = Json.parseToJsonElement(text)

fun readContent(file: JsonElement): FileContent = reader.read(file.toString().encodeToByteArray())

fun JsonObject.with(name: String, value: JsonElement) = JsonObject(this + (name to value))

fun JsonObject.without(name: String) = JsonObject(this - name)

/** The same list, with one object in it changed. */
fun JsonObject.change(list: String, index: Int, change: (JsonObject) -> JsonObject): JsonObject {
    val items = getValue(list).jsonArray.toMutableList()
    items[index] = change(items[index].jsonObject)

    return with(list, JsonArray(items))
}
