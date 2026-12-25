package app.aced.core.newtasks

import app.aced.core.content.ExamModule
import app.aced.core.content.TheorySection
import app.aced.core.content.Topic
import app.aced.core.format.FormatGuide
import app.aced.core.format.findFormat

val TASK_COUNTS = listOf(10, 20, 30)
const val DEFAULT_TASK_COUNT = 20

/** What a language model has to make. A reply may have only these topics, formats and sources. */
class TaskOrder(
    val module: ExamModule,
    val topics: List<TopicText>,
    val types: List<String>,
    val count: Int,
) {
    init {
        require(topics.isNotEmpty()) { "There is no topic" }
        require(types.isNotEmpty()) { "There is no format" }
        require(types.all { it in module.types }) { "A format is not in the exam" }
        require(count > 0) { "The number of tasks must be at least 1" }
    }

    internal val guides: Map<String, FormatGuide> = types.associateWith { type ->
        checkNotNull(findFormat(type)).guide(module)
    }

    internal fun allows(topic: String, source: String): Boolean =
        topics.any { it.topic.id == topic && source in it.sources }
}

/** A topic with its theory from the books. Without theory there can be no tasks. */
class TopicText(val topic: Topic, val sections: List<TheorySection>) {
    init {
        require(sections.isNotEmpty()) { "The topic has no theory" }
    }

    internal val sources: List<String> = sections.map { it.source }.distinct()
}
