package app.aced.core.format

import app.aced.core.content.Task
import app.aced.core.content.bankModules
import app.aced.core.content.readContent
import app.aced.core.content.readSample
import app.aced.core.format.PromptPart.Gap
import app.aced.core.format.PromptPart.Mistake
import app.aced.core.format.PromptPart.OtherGap
import app.aced.core.format.PromptPart.Words
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull

class QuestionTest {
    private val module = checkNotNull(bankModules.find("b2-first"))
    private val tasks = readContent(readSample("sample-bank.json")).tasks.associateBy { it.id }

    @Test
    fun `a gap and a marked mistake are parts of the prompt`() {
        val gap = question("sample-02")
        val mistake = question("sample-03")

        assertEquals(listOf(Words("She admitted "), Gap, Words(" (break) the window.")), gap.prompt)
        assertEquals(listOf(Words("I'd rather you "), Mistake("don't"), Words(" tell anyone yet.")), mistake.prompt)
        assertNull(gap.text)
    }

    @Test
    fun `a key word transformation has two sentences and the limits of the exam`() {
        val question = assertIs<Question.KeyWord>(question("sample-04"))

        assertEquals("I am excited about seeing you soon.", question.sentence)
        assertEquals("FORWARD", question.keyWord)
        assertEquals(listOf(Words("I am "), Gap, Words(" you soon.")), question.prompt)
        assertEquals(2..5, question.words)
    }

    @Test
    fun `in a text only the current gap is the place for the answer`() {
        val first = checkNotNull(question("sample-05").text).parts
        val second = checkNotNull(question("sample-06").text).parts

        assertEquals(listOf(Gap, OtherGap(2)), first.filter { it !is Words })
        assertEquals(listOf(OtherGap(1), Gap), second.filter { it !is Words })
        assertEquals(listOf(Words("(postpone)")), question("sample-05").prompt)
    }

    @Test
    fun `a text can start and end with a gap`() {
        assertEquals(listOf(Gap, Words(" and "), OtherGap(2)), splitText("{{1}} and {{2}}", current = 1))
        assertEquals(listOf(Words("{{99999999999}}")), splitText("{{99999999999}}", current = 1))
    }

    @Test
    fun `a question has nothing that is a hint`() {
        for (task in tasks.values) {
            val shown = format(task).question(task, module).toString()

            assertFalse(task.id in shown)
            assertFalse(task.rule in shown)
            assertFalse(task.source in shown)
            assertFalse(task.topic in shown)
        }

        // The options of "choice" have the answer among them, so only the typed formats are checked.
        for (id in listOf("sample-02", "sample-03", "sample-04", "sample-05", "sample-06")) {
            val task = tasks.getValue(id)
            val shown = question(id).toString()

            assertFalse(format(task).correctAnswers(task).any { it in shown })
        }
    }

    @Test
    fun `an answer that the user accepted is correct, and the main one stays first`() {
        val task = tasks.getValue("sample-02")
        val main = format(task).correctAnswers(task)
        val changed = task.withUserAnswers(listOf(" to  have broken", "To have broken.", main.first()))

        assertFalse(format(task).isCorrect(task, "to have broken"))
        assertEquals(true, format(task).isCorrect(changed, "to have broken"))
        assertEquals(main + "to have broken", format(task).correctAnswers(changed))
    }

    @Test
    fun `a choice has no accepted answers of the user`() {
        val task = tasks.getValue("sample-01")

        assertEquals(task, task.withUserAnswers(listOf("something")))
        assertFalse(format(task).canDispute)
    }

    private fun question(id: String): Question {
        val task = tasks.getValue(id)

        return format(task).question(task, module)
    }

    private fun format(task: Task): TaskFormat = checkNotNull(findFormat(task.type))
}
