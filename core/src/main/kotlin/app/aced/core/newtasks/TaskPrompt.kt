package app.aced.core.newtasks

/** How many existing sentences a prompt names. */
const val MOST_SENTENCES_TO_AVOID = 50

private val RULES = """
    Rules for every task:
    - "source" names the part of the text that proves the answer.
    - "rule" is one line in your own words on why the answer is right.
    - Exactly one answer is correct, or "accepted" lists every correct one, with contractions and full forms.
    - The sentence itself must exclude other tenses and meanings.
    - In "choice", you can name the rule that each wrong option breaks.
    - The answer needs no grammar that the text does not explain.
    - B2 vocabulary, at most 20 words, no real people.
""".trimIndent()

private val SELF_TEST = """
    Before you answer, test yourself:
    1. Cover the answers and solve every task again as a student.
    2. For each gap, try at least three other forms. If one also fits, fix the task.
    3. Delete every task you are not completely sure about.

    Reply with one JSON file only, without any other text.
""".trimIndent()

/**
 * Prompt 1 of docs/task-guide.md. It has text of the books, so it goes only to the clipboard
 * and never into a log.
 */
fun writeTaskPrompt(order: TaskOrder, sentencesToAvoid: List<String>): String {
    val parts = listOf(
        writeStart(order),
        writeBooks(order),
        writeWish(order, sentencesToAvoid.take(MOST_SENTENCES_TO_AVOID)),
        writeSources(order),
        writeFormats(order),
        "This correct file shows only the format. Do not use its sentences:\n" + writeExample(order),
        RULES,
        SELF_TEST,
    )

    return parts.joinToString("\n\n")
}

private fun writeStart(order: TaskOrder): String = """
    You write grammar tasks for the exam ${order.module.name}. Accuracy matters more than quantity.

    The ONLY source of truth is the text between BOOK and END. Do not use any rule that is not in it.
    If the text is not enough for ${order.count} tasks, make fewer.
""".trimIndent()

private fun writeBooks(order: TaskOrder): String {
    val sections = order.topics.flatMap { it.sections }

    return sections.joinToString("\n\n") { section ->
        "BOOK ${section.source}\n${writeTheory(section)}\nEND"
    }
}

private fun writeWish(order: TaskOrder, sentencesToAvoid: List<String>): String {
    val topics = order.topics.joinToString(", ") { it.topic.id }
    val formats = order.types.joinToString(", ")

    val wish = """
        Make ${order.count} tasks. Topics: $topics. Formats: $formats.
        Use all these topics and formats about equally often.
    """.trimIndent()

    if (sentencesToAvoid.isEmpty()) {
        return "$wish\nWrite new sentences. Do not copy sentences from the text."
    }

    val sentences = sentencesToAvoid.joinToString("\n") { "- $it" }

    return "$wish\nWrite new sentences. Do not copy sentences from the text and do not repeat these:\n$sentences"
}

private fun writeSources(order: TaskOrder): String {
    val lines = order.topics.map { "- ${it.topic.id} (${it.topic.name}): ${it.sources.joinToString(", ")}" }

    return "The only allowed values of \"source\" for each topic:\n" + lines.joinToString("\n")
}

private fun writeFormats(order: TaskOrder): String {
    val formats = order.guides.map { (type, guide) -> "Format \"$type\":\n${guide.makingRules}" }

    return formats.joinToString("\n\n")
}
