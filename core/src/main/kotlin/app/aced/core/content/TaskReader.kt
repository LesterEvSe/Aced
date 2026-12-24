package app.aced.core.content

import app.aced.core.format.TaskFormat
import app.aced.core.format.findFormat

private val ORIGINS = setOf("book", "generated", "manual")

/** Reads a task file, see docs/task-guide.md. */
internal fun readTasks(file: JsonFields, module: ExamModule): FileContent {
    checkFileFields(file)

    val reader = TaskReader(module, TaskTexts(file.optionalList("contexts")))
    val items = readEach(file.list("exercises"), "id", reader::read)

    return FileContent(tasks = items.good, rejected = items.rejected)
}

private fun checkFileFields(file: JsonFields) {
    file.id("bank_id")
    file.text("made_by")

    // An empty list is allowed: it says that nobody checked the tasks.
    file.list("checked_by")
}

private class TaskReader(private val module: ExamModule, private val texts: TaskTexts) {
    fun read(fields: JsonFields): Task {
        val id = fields.id("id")
        val format = readFormat(fields)

        val task = Task(
            id = id,
            module = module.id,
            topic = fields.topic(module),
            type = format.id,
            prompt = fields.text("prompt"),
            textGap = texts.findGap(fields),
            rule = fields.text("rule"),
            source = fields.source(),
            origin = readOrigin(fields),
            copiedFrom = fields.optionalText("copied_from"),
            details = fields.only(format.fields),
        )

        if (task.origin == "book" && task.copiedFrom == null) {
            throw BadContentException("\"copied_from\" is missing")
        }

        format.check(task, module)

        return task
    }

    private fun readFormat(fields: JsonFields): TaskFormat {
        val type = fields.text("type")
        val format = findFormat(type)

        if (format == null || type !in module.types) {
            throw BadContentException("The format \"$type\" is unknown")
        }

        return format
    }

    private fun readOrigin(fields: JsonFields): String {
        val origin = fields.text("origin")

        if (origin !in ORIGINS) {
            throw BadContentException("The origin \"$origin\" is unknown")
        }

        return origin
    }
}

internal fun JsonFields.topic(module: ExamModule): String {
    val topic = text("topic")

    if (!module.hasTopic(topic)) {
        throw BadContentException("The topic \"$topic\" is unknown")
    }

    return topic
}
