package app.aced.core.format

import app.aced.core.content.ExamModule
import app.aced.core.content.JsonFields
import app.aced.core.content.Task
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray

/** Type the words for a gap, or the correct words instead of a marked mistake. */
internal object GapFormat : TaskFormat {
    override val id = "gap"
    override val fields = setOf("accepted")
    override val canDispute = true

    override fun check(task: Task, module: ExamModule) {
        if (task.textGap == null) {
            checkOneGapOrMistake(task.prompt, "prompt")
        } else {
            checkNoMarks(task.prompt, "prompt")
        }

        correctAnswers(task)
    }

    override fun question(task: Task, module: ExamModule) =
        Question.Gap(prompt = splitPrompt(task.prompt), text = questionText(task))

    override fun guide(module: ExamModule) = FormatGuide(
        makingRules = """
            - "prompt" is a sentence with exactly one ____, or with exactly one mistake marked like [[this]].
            - ____ is the gap. The student types the words for it.
            - [[...]] marks a mistake. The student types the words that replace the marked words.
            - Words in brackets are put into the right form: (break) becomes "breaking" or "to break". The student does not add a subject.
            - "accepted" lists all correct answers, the best one first. If this list has no end, write the verb in brackets.
        """.trimIndent(),
        solvingRules = """
            ____ is the gap. An answer has only the words for the gap.
            [[...]] marks a mistake. An answer has the words that replace the marked words.
            Words in brackets are a hint: put a verb in brackets into the right form and do not add a subject.
        """.trimIndent(),
        shownFields = emptySet(),
        example = buildJsonObject {
            put("prompt", "She admitted ____ (break) the window.")
            putJsonArray("accepted") {
                add("breaking")
                add("having broken")
            }
            put("rule", "admit + -ing")
        },
    )

    override fun correctAnswers(task: Task): List<String> = JsonFields(task.details).texts("accepted")
}
