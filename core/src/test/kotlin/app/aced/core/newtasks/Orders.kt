package app.aced.core.newtasks

import app.aced.core.content.TheorySection
import app.aced.core.content.bankModules
import app.aced.core.content.readContent
import app.aced.core.content.readSample
import app.aced.core.content.readSections

internal val b2First = checkNotNull(bankModules.find("b2-first"))

/** The invented section of the theory guide, as if it stood at [source]. */
internal fun sampleSection(source: String): TheorySection {
    val page = readContent(readSample("sample-theory.json")).pages.single()

    return readSections(page.sections).single().copy(source = source)
}

internal fun topicText(topicId: String, vararg sources: String): TopicText {
    val topic = b2First.topics.first { it.id == topicId }

    return TopicText(topic, sources.map(::sampleSection))
}

/** Allows every topic and source of the sample tasks. */
internal fun sampleOrder(types: List<String> = b2First.types, count: Int = 20): TaskOrder {
    val topics = listOf(
        topicText("verb-patterns", "murphy5:53A", "murphy5:54A", "murphy5:62A"),
        topicText("wish-unreal", "murphy5:59D"),
        topicText("prep-ing", "murphy5:60C"),
    )

    return TaskOrder(b2First, topics, types, count)
}
