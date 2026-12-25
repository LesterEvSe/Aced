package app.aced.core.newtasks

import app.aced.core.content.BadContentException
import app.aced.core.content.readContent
import app.aced.core.content.readSample
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CheckingTest {
    /** choice, gap with a verb, gap with a mistake and kwt. */
    private val tasks = readContent(readSample("sample-bank.json")).tasks.take(4).mapIndexed { index, task ->
        PastedTask(index + 1, task, isRepeated = false)
    }

    private val agreeing = """
        [
          {"id": "1", "answers": ["to buy"], "doubt": ""},
          {"id": 2, "answers": ["Having broken", "breaking."], "doubt": null},
          {"id": "3", "answers": ["did not"]},
          {"id": "4", "answers": ["looking forward to seeing"], "doubt": " "}
        ]
    """.trimIndent()

    @Test
    fun `the checking prompt does not give the answers away`() {
        val prompt = writeCheckingPrompt(b2First, tasks)

        for (field in listOf("answer", "accepted", "rule", "source", "topic", "origin")) {
            assertFalse("\"$field\"" in prompt, field)
        }

        for (pasted in tasks) {
            assertFalse(pasted.task.id in prompt)
            assertFalse(pasted.task.rule in prompt)
            assertFalse(pasted.task.source in prompt)
            assertFalse(pasted.task.topic in prompt)
        }

        assertFalse("looking forward to seeing" in prompt)
        assertFalse("having broken" in prompt)
    }

    @Test
    fun `the checking prompt has everything that a solver needs`() {
        val prompt = writeCheckingPrompt(b2First, tasks)

        assertContains(prompt, "She admitted ____ (break) the window.")
        assertContains(prompt, "\"to buying\"")
        assertContains(prompt, "\"keyword\": \"FORWARD\"")
        assertContains(prompt, "\"gap\": \"I am ____ you soon.\"")
        assertContains(prompt, "2 to 5 words")
        assertContains(prompt, "\"id\": \"4\"")
    }

    @Test
    fun `the number of a task stays when another one is removed`() {
        val prompt = writeCheckingPrompt(b2First, tasks.drop(1))

        assertFalse("\"id\": \"1\"" in prompt)
        assertContains(prompt, "\"id\": \"4\"")
        assertFalse("In a \"choice\" task" in prompt)
    }

    @Test
    fun `the same answers mark nothing, also with text around them`() {
        val replies = listOf(agreeing, "My answers [all 4]:\n```json\n$agreeing\n```\nDone.", "{\"tasks\": $agreeing}")

        for (reply in replies) {
            val checks = readCheckingReply(reply, tasks)

            assertEquals(setOf(1, 2, 3, 4), checks.keys)
            assertFalse(checks.values.any { it.isMarked })
        }
    }

    @Test
    fun `a different answer or a doubt marks the task`() {
        val reply = agreeing
            .replace("[\"to buy\"]", "[\"buying\"]")
            .replace("\"breaking.\"", "\"breaking\", \"to break\"")
            .replace("\"doubt\": \" \"", "\"doubt\": \"Two meanings.\"")
        val checks = readCheckingReply(reply, tasks)

        assertEquals(listOf(true, true, false, true), checks.values.map { it.isMarked })
        assertEquals(listOf("buying"), checks.getValue(1).otherAnswers)
        assertEquals(listOf("to break"), checks.getValue(2).otherAnswers)
        assertNull(checks.getValue(2).doubt)
        assertEquals("Two meanings.", checks.getValue(4).doubt)
    }

    @Test
    fun `a task without a usable answer is marked, and unknown numbers are ignored`() {
        val reply = """
            [
              {"id": "1", "answers": []},
              {"id": "2", "answers": "breaking"},
              {"id": "x"},
              5,
              {"id": "9", "answers": ["a"]}
            ]
        """.trimIndent()
        val checks = readCheckingReply(reply, tasks)

        assertEquals(setOf(1, 2, 3, 4), checks.keys)
        assertTrue(checks.values.all { it.isMarked && !it.isSolved })
    }

    @Test
    fun `a text without answers is refused`() {
        val prompt = writeCheckingPrompt(b2First, tasks)

        for (reply in listOf("", "All tasks are fine.", "[]", prompt, agreeing.dropLast(5))) {
            assertFailsWith<BadContentException>(reply) { readCheckingReply(reply, tasks) }
        }
    }
}
