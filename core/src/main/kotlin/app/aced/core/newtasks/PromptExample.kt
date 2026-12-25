package app.aced.core.newtasks

import app.aced.core.format.FormatGuide
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

private val readableJson = Json { prettyPrint = true }

/** A complete file with one correct task of every format. It passes the import check. */
internal fun writeExample(order: TaskOrder): String {
    val tasks = order.guides.entries.mapIndexed { index, (type, guide) ->
        exampleTask("task-${index + 1}", type, guide, order.topics.first())
    }

    val file = buildJsonObject {
        put("schema", 1)
        put("bank_id", "new-tasks")
        put("module", order.module.id)
        put("made_by", "model")
        put("checked_by", JsonArray(emptyList()))
        put("exercises", JsonArray(tasks))
    }

    return readableJson.encodeToString(JsonObject.serializer(), file)
}

private fun exampleTask(id: String, type: String, guide: FormatGuide, topic: TopicText): JsonObject {
    val start = mapOf(
        "id" to JsonPrimitive(id),
        "topic" to JsonPrimitive(topic.topic.id),
        "type" to JsonPrimitive(type),
    )

    val end = mapOf(
        "source" to JsonPrimitive(topic.sources.first()),
        "origin" to JsonPrimitive("generated"),
    )

    return JsonObject(start + guide.example + end)
}
