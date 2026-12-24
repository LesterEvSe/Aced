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
    val topics: List<Topic>,
) {
    fun hasTopic(id: String): Boolean = topics.any { it.id == id }
}

data class Book(val id: String, val title: String, val author: String)

data class Topic(
    val id: String,
    val name: String,
    val block: Int,
    /** The starting value "s" in the formula of the strength. */
    val start: Double,
    val sources: List<String>,
)

fun interface ExamModules {
    fun find(id: String): ExamModule?
}
