package app.aced.core.format

import app.aced.core.content.Task
import app.aced.core.content.bankModules
import app.aced.core.content.json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.serialization.json.jsonObject

class AnswerTest {
    private val module = checkNotNull(bankModules.find("b2-first"))

    private val forward = task(
        type = "kwt",
        details = """{"keyword": "FORWARD", "gap": "I am ____ you.", "accepted": ["looking forward to seeing"]}""",
    )

    @Test
    fun `the answers of the plan`() {
        assertCorrect(" Looking forward  to seeing.", "looking forward to seeing")
        assertWrong("looking foward to seeing", "looking forward to seeing")
        assertCorrect("did not mean to crash", "didn't mean to crash")
        assertCorrect("didn’t", "didn't")
        assertCorrect("can't stand", "cannot stand")
        assertWrong("I would rather stay", "I'd rather stay")
        assertCorrect("having broken", "breaking", "having broken")
    }

    @Test
    fun `every contraction of the plan has a full form`() {
        assertCorrect("will not go", "won't go")
        assertCorrect("can not go", "can't go")
        assertCorrect("shall not go", "shan't go")
        assertCorrect("they are", "they're")
        assertCorrect("we have seen", "we've seen")
        assertCorrect("she will", "she'll")
        assertCorrect("I am", "I'm")
    }

    @Test
    fun `an answer can begin with a short form`() {
        assertCorrect("will go", "'ll go")
        assertCorrect("’ve seen", "have seen")
    }

    @Test
    fun `short forms with two meanings stay short`() {
        assertWrong("it is", "it's")
        assertWrong("I had", "I'd")
    }

    @Test
    fun `only whole words are changed`() {
        assertEquals("scan not", normalise("scan not"))
        assertEquals("students' books", normalise("Students’ books"))
    }

    @Test
    fun `an apostrophe of a Ukrainian keyboard is an apostrophe`() {
        assertCorrect("didnʼt", "didn't")
        assertTrue(hasWord("I didnʼt go", "DIDN'T"))
    }

    @Test
    fun `an empty answer is wrong`() {
        assertWrong("", "to go")
        assertWrong(" . ", "to go")
    }

    @Test
    fun `a choice must be the same option`() {
        val task = task("choice", """{"options": ["to buy", "buying"], "answer": "to buy"}""")

        assertTrue(ChoiceFormat.isCorrect(task, "to buy"))
        assertFalse(ChoiceFormat.isCorrect(task, "buying"))
        assertEquals(listOf("to buy"), ChoiceFormat.correctAnswers(task))
        assertEquals(WrongReason.NO_MATCH, ChoiceFormat.explainWrong(task, "buying", module))
    }

    @Test
    fun `the first reason that applies is given for a key word task`() {
        assertTrue(KwtFormat.isCorrect(forward, "Looking forward to seeing"))
        assertEquals(WrongReason.KEY_WORD_MISSING, explain("excited to be seeing"))
        assertEquals(WrongReason.WRONG_LENGTH, explain("really looking forward to finally seeing"))
        assertEquals(WrongReason.NO_MATCH, explain("looking forward to see"))
    }

    @Test
    fun `a changed key word and a single word have a reason too`() {
        assertEquals(WrongReason.KEY_WORD_MISSING, explain("looking forwards to seeing"))
        assertEquals(WrongReason.WRONG_LENGTH, explain("forward"))
    }

    private fun explain(answer: String) = KwtFormat.explainWrong(forward, answer, module)

    private fun assertCorrect(answer: String, vararg accepted: String) {
        assertTrue(GapFormat.isCorrect(gapTask(accepted), answer), answer)
    }

    private fun assertWrong(answer: String, vararg accepted: String) {
        val task = gapTask(accepted)

        assertFalse(GapFormat.isCorrect(task, answer), answer)
        assertEquals(WrongReason.NO_MATCH, GapFormat.explainWrong(task, answer, module))
    }

    private fun gapTask(accepted: Array<out String>): Task {
        val answers = accepted.joinToString { "\"$it\"" }

        return task("gap", """{"accepted": [$answers]}""")
    }

    private fun task(type: String, details: String) = Task(
        id = "test-01",
        module = "b2-first",
        topic = "verb-patterns",
        type = type,
        prompt = "A test ____.",
        textGap = null,
        rule = "a rule",
        source = "murphy5:53A",
        origin = "manual",
        copiedFrom = null,
        details = json(details).jsonObject,
    )
}
