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
        topics = file.list("topics").map(::readTopic),
    )
    checkModule(module)

    return module
}

private fun readBook(json: JsonElement): Book {
    val book = JsonFields(asObject(json, "A book"))

    return Book(book.id("id"), book.text("title"), book.text("author"))
}

private fun readTopic(json: JsonElement): Topic {
    val topic = JsonFields(asObject(json, "A topic"))

    return Topic(
        id = topic.id("id"),
        name = topic.text("name"),
        block = topic.number("block"),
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
