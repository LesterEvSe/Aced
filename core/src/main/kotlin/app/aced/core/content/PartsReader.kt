package app.aced.core.content

import app.aced.core.format.splitWords
import kotlinx.serialization.json.JsonArray

private class ListedPart(val title: String, val sources: List<String>)

/**
 * The parts of a theory page. Without a list of [parts] the page is one part with the [name] of the topic.
 * Throws [BadContentException] if a section does not belong to exactly one part.
 */
fun readTopicParts(
    topic: String,
    name: String,
    sections: List<TheorySection>,
    parts: JsonArray?,
): List<TopicPart> {
    val sources = sections.map { it.source }

    // Such a page may repeat a source, because pages from the time before the parts do it.
    if (parts == null) {
        return listOf(makePart(topic, ListedPart(name, sources.distinct()), sections))
    }

    val listed = readList(parts, "part") { part -> ListedPart(part.text("title"), part.texts("sources")) }
    checkParts(listed, sources)

    return listed.map { makePart(topic, it, sections) }
}

private fun makePart(topic: String, part: ListedPart, sections: List<TheorySection>): TopicPart {
    val inPart = sections.filter { it.source in part.sources }

    return TopicPart(
        topic = topic,
        id = part.sources.first(),
        title = part.title,
        sources = part.sources,
        words = inPart.sumOf(::countSectionWords),
    )
}

private fun checkParts(parts: List<ListedPart>, sources: List<String>) {
    val inParts = parts.flatMap { it.sources }

    findTwice(sources)?.let { source ->
        throw BadContentException("Two sections have the source \"$source\". Write \"$source#2\" for the second one")
    }

    inParts.firstOrNull { it !in sources }?.let { source ->
        throw BadContentException("No section has the source \"$source\" of a part")
    }

    findTwice(inParts)?.let { source ->
        throw BadContentException("The section \"$source\" stands twice in the parts")
    }

    sources.firstOrNull { it !in inParts }?.let { source ->
        throw BadContentException("The section \"$source\" is in no part")
    }
}

private fun findTwice(sources: List<String>): String? {
    val seen = mutableSetOf<String>()

    return sources.firstOrNull { !seen.add(it) }
}

private fun countSectionWords(section: TheorySection): Int {
    val notes = listOfNotNull(section.simple, section.simpleUk)
    val texts = listOf(section.title) + section.blocks.flatMap(::findTexts) + notes

    return texts.sumOf { splitWords(it).size }
}

private fun findTexts(block: TheoryBlock): List<String> = when (block) {
    is TheoryBlock.Text -> listOf(block.text)
    is TheoryBlock.Words -> block.items
    is TheoryBlock.Examples -> block.items
    is TheoryBlock.Wrong -> block.items
    is TheoryBlock.Table -> block.columns + block.rows.flatten()
}
