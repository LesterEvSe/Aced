package app.aced.core.format

import app.aced.core.content.Task

/**
 * Everything that a screen may show before the answer. It has no answers, rule, topic or source,
 * and no id of the task, because an id often has the name of the topic in it.
 */
sealed interface Question {
    /** The sentence with the gap. If there is a [text], it is only a short hint. */
    val prompt: List<PromptPart>

    /** Only if the gap is in a longer text. */
    val text: QuestionText?

    data class Choice(
        override val prompt: List<PromptPart>,
        val options: List<String>,
        override val text: QuestionText?,
    ) : Question

    data class Gap(
        override val prompt: List<PromptPart>,
        override val text: QuestionText?,
    ) : Question

    data class KeyWord(
        /** The first sentence. The second one is [prompt]. */
        val sentence: String,
        val keyWord: String,
        override val prompt: List<PromptPart>,
        /** How many words the answer may have. */
        val words: IntRange,
    ) : Question {
        override val text: QuestionText? = null
    }
}

data class QuestionText(val title: String?, val parts: List<PromptPart>)

internal fun questionText(task: Task): QuestionText? =
    task.textGap?.let { gap -> QuestionText(gap.text.title, splitText(gap.text.text, gap.number)) }
