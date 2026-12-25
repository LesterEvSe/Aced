package app.aced.core.format

import app.aced.core.content.BadContentException
import app.aced.core.content.ExamModule
import app.aced.core.content.JsonFields
import app.aced.core.content.Task
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray

/** Key word transformation: say the same with a given word that must not change. */
internal object KwtFormat : TaskFormat {
    override val id = "kwt"
    override val fields = setOf("keyword", "gap", "accepted")
    override val canDispute = true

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

        for (answer in correctAnswers(task)) {
            checkAnswer(answer, keyword, module.kwtWords)
        }
    }

    override fun question(task: Task, module: ExamModule): Question {
        val details = JsonFields(task.details)

        return Question.KeyWord(
            sentence = task.prompt,
            keyWord = details.text("keyword"),
            prompt = splitPrompt(details.text("gap")),
            words = module.kwtWords,
        )
    }

    override fun guide(module: ExamModule): FormatGuide {
        val words = "${module.kwtWords.first} to ${module.kwtWords.last} words"

        return FormatGuide(
            makingRules = """
                - "prompt" is the first sentence. "gap" is a second sentence with the same meaning and exactly one ____.
                - "keyword" is one word. The student must use it without changing it.
                - "accepted" lists all correct answers for the gap, the best one first.
                - Every accepted answer has the key word unchanged and is $words long. A contraction is two words, but "can't" is one.
                - Nothing is added or lost between the two sentences, including time, negation and who does it.
            """.trimIndent(),
            solvingRules = """
                Complete "gap" so that it means the same as "prompt". An answer has only the words for the gap.
                Use "keyword" unchanged and $words.
            """.trimIndent(),
            shownFields = setOf("keyword", "gap"),
            example = buildJsonObject {
                put("prompt", "I am excited about seeing you soon.")
                put("keyword", "FORWARD")
                put("gap", "I am ____ you soon.")
                putJsonArray("accepted") {
                    add("looking forward to seeing")
                }
                put("rule", "look forward to + -ing: here \"to\" is a preposition")
            },
        )
    }

    override fun correctAnswers(task: Task): List<String> = JsonFields(task.details).texts("accepted")

    override fun explainWrong(task: Task, answer: String, module: ExamModule): WrongReason {
        val keyword = JsonFields(task.details).text("keyword")

        return when {
            !hasWord(answer, keyword) -> WrongReason.KEY_WORD_MISSING
            countWords(answer) !in module.kwtWords -> WrongReason.WRONG_LENGTH
            else -> WrongReason.NO_MATCH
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
