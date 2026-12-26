package app.aced.core.format

import app.aced.core.content.BadContentException
import app.aced.core.content.ExamModule
import app.aced.core.content.JsonFields
import app.aced.core.content.Task
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray

/** Choose one of 2 to 5 options. */
internal object ChoiceFormat : TaskFormat {
    override val id = "choice"
    override val fields = setOf("options", "answer")

    override val canDispute = false
    override val canBeGuessed = true

    private val optionCount = 2..5

    override fun check(task: Task, module: ExamModule) {
        if (task.textGap == null) checkOneGap(task.prompt, "prompt") else checkNoMarks(task.prompt, "prompt")

        val details = JsonFields(task.details)
        val options = details.texts("options")
        val answer = details.text("answer")
        val different = options.map { it.trim() }.toSet()

        if (options.size !in optionCount) {
            throw BadContentException("\"options\" must have 2 to 5 options")
        }

        if (different.size != options.size) {
            throw BadContentException("An option repeats")
        }

        if (answer !in options) {
            throw BadContentException("\"answer\" is not one of the options")
        }
    }

    override fun question(task: Task, module: ExamModule) = Question.Choice(
        prompt = splitPrompt(task.prompt),
        options = JsonFields(task.details).texts("options"),
        text = questionText(task),
    )

    override fun guide(module: ExamModule) = FormatGuide(
        makingRules = """
            - "prompt" is a sentence with exactly one ____.
            - "options" has 2 to 5 different options, usually 4. "answer" is the exact text of one of them.
            - Every other option breaks a rule that you can name.
        """.trimIndent(),
        solvingRules = "An answer is the exact text of an option.",
        shownFields = setOf("options"),
        example = buildJsonObject {
            put("prompt", "We can't afford ____ another car this year.")
            putJsonArray("options") {
                add("to buy")
                add("buying")
                add("buy")
                add("to buying")
            }
            put("answer", "to buy")
            put("rule", "afford + to + infinitive")
        },
    )

    override fun correctAnswers(task: Task): List<String> = listOf(JsonFields(task.details).text("answer"))

    override fun isCorrect(task: Task, answer: String): Boolean = answer == correctAnswers(task).single()
}
