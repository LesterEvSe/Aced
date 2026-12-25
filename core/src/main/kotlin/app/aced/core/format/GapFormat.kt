package app.aced.core.format

import app.aced.core.content.ExamModule
import app.aced.core.content.JsonFields
import app.aced.core.content.Task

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

    override fun correctAnswers(task: Task): List<String> = JsonFields(task.details).texts("accepted")
}
