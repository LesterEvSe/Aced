package app.aced.core.format

import app.aced.core.content.BadContentException
import app.aced.core.content.ExamModule
import app.aced.core.content.JsonFields
import app.aced.core.content.Task

/** Key word transformation: say the same with a given word that must not change. */
internal object KwtFormat : TaskFormat {
    override val id = "kwt"
    override val fields = setOf("keyword", "gap", "accepted")

    override fun check(task: Task, module: ExamModule) {
        if (task.textGap != null) {
            throw BadContentException("A \"kwt\" task cannot belong to a text")
        }

        val details = JsonFields(task.details)
        val keyword = details.text("keyword")
        checkNoMarks(task.prompt, "prompt")
        checkOneGap(details.text("gap"), "gap")

        if (splitWords(keyword).size != 1) {
            throw BadContentException("\"keyword\" must be one word")
        }

        for (answer in details.texts("accepted")) {
            checkAnswer(answer, keyword, module.kwtWords)
        }
    }

    private fun checkAnswer(answer: String, keyword: String, allowed: IntRange) {
        val words = countWords(answer)

        if (!hasWord(answer, keyword)) {
            throw BadContentException("The answer \"$answer\" does not have the key word \"$keyword\"")
        }

        if (words !in allowed) {
            val limits = "${allowed.first} to ${allowed.last}"
            throw BadContentException("The answer \"$answer\" has $words words, not $limits")
        }
    }
}
