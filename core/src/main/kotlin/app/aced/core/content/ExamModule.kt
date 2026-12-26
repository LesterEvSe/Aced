package app.aced.core.content

/** One exam. It comes from bank/<module>/module.json, see section 4.1 of the plan. */
data class ExamModule(
    val id: String,
    val name: String,
    val books: List<Book>,
    val types: List<String>,
    /** How many words an answer to a key word transformation may have. */
    val kwtWords: IntRange,
    val openAtStart: List<String>,
    /** From basic to hard. */
    val groups: List<TopicGroup>,
    /** In the order of learning. The topics of one group stand together. */
    val topics: List<Topic>,
) {
    fun hasTopic(id: String): Boolean = topics.any { it.id == id }

    fun topicsOf(group: String): List<Topic> = topics.filter { it.group == group }
}

data class Book(val id: String, val title: String, val author: String)

/** Topics that belong together, for example everything about the future. */
data class TopicGroup(val id: String, val name: String)

data class Topic(
    val id: String,
    val name: String,
    /** The id of its [TopicGroup]. */
    val group: String,
    /** The starting value "s" in the formula of the strength. */
    val start: Double,
    val sources: List<String>,
)

fun interface ExamModules {
    fun find(id: String): ExamModule?
}
