package app.aced.core.content

import app.aced.core.format.findFormat
import kotlinx.serialization.json.JsonElement

/** Reads module.json. One mistake makes the whole file unusable, because every task depends on it. */
fun readModule(bytes: ByteArray): ExamModule {
    val file = readFile(bytes)
    val words = file.fields("kwt_words")

    val module = ExamModule(
        id = file.id("module"),
        name = file.text("name"),
        books = file.list("books").map(::readBook),
        types = file.texts("types"),
        kwtWords = words.number("min")..words.number("max"),
        openAtStart = file.texts("open_at_start"),
        groups = file.list("groups").map(::readGroup),
        topics = file.list("topics").map(::readTopic),
    )
    checkModule(module)

    return module
}

private fun readBook(json: JsonElement): Book {
    val book = JsonFields(asObject(json, "A book"))

    return Book(book.id("id"), book.text("title"), book.text("author"))
}

private fun readGroup(json: JsonElement): TopicGroup {
    val group = JsonFields(asObject(json, "A group"))

    return TopicGroup(group.id("id"), group.text("name"))
}

private fun readTopic(json: JsonElement): Topic {
    val topic = JsonFields(asObject(json, "A topic"))

    return Topic(
        id = topic.id("id"),
        name = topic.text("name"),
        group = topic.id("group"),
        start = topic.decimal("start"),
        sources = topic.texts("sources"),
    )
}

private fun checkModule(module: ExamModule) {
    val topicIds = module.topics.map { it.id }
    val bookIds = module.books.map { it.id }

    if (topicIds.toSet().size != topicIds.size) {
        throw BadContentException("A topic repeats")
    }

    checkGroups(module)

    for (type in module.types) {
        findFormat(type) ?: throw BadContentException("The format \"$type\" is unknown")
    }

    for (topic in module.openAtStart) {
        if (topic !in topicIds) {
            throw BadContentException("The open topic \"$topic\" is unknown")
        }
    }

    for (source in module.topics.flatMap { it.sources }) {
        checkSource(source)

        if (source.substringBefore(':') !in bookIds) {
            throw BadContentException("The book of the source \"$source\" is unknown")
        }
    }
}

/** The topics must follow the order of the groups, because this is the order of learning. */
private fun checkGroups(module: ExamModule) {
    val groupIds = module.groups.map { it.id }

    if (groupIds.toSet().size != groupIds.size) {
        throw BadContentException("A group repeats")
    }

    var current = 0

    for (topic in module.topics) {
        val place = groupIds.indexOf(topic.group)

        if (place < 0) {
            throw BadContentException("The group \"${topic.group}\" is unknown")
        }

        if (place < current) {
            throw BadContentException("The topic \"${topic.id}\" does not stand with its group \"${topic.group}\"")
        }

        current = place
    }
}
