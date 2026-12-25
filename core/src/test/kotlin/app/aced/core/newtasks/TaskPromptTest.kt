package app.aced.core.newtasks

import app.aced.core.content.bankModules
import app.aced.core.content.ContentReader
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse

class TaskPromptTest {
    @Test
    fun `for every format and for all together the prompt has everything that a model needs`() {
        val choices = b2First.types.map { listOf(it) } + listOf(b2First.types)

        for (types in choices) {
            for (count in TASK_COUNTS) {
                checkPrompt(sampleOrder(types, count))
            }
        }
    }

    private fun checkPrompt(order: TaskOrder) {
        val prompt = writeTaskPrompt(order, emptyList())

        assertContains(prompt, "the exam B2 First.")
        assertContains(prompt, "Make ${order.count} tasks. Topics: verb-patterns, wish-unreal, prep-ing.")
        assertContains(prompt, "Formats: ${order.types.joinToString(", ")}.")
        assertContains(prompt, "- verb-patterns (Verb + -ing / to): murphy5:53A, murphy5:54A, murphy5:62A\n")
        assertContains(prompt, "- prep-ing (Preposition + -ing): murphy5:60C\n")
        assertContains(prompt, "Cover the answers and solve every task again as a student.")

        for (type in b2First.types) {
            val rules = checkNotNull(sampleOrder().guides[type]).makingRules
            assertEquals(type in order.types, rules in prompt, "The rules of $type")
        }
    }

    @Test
    fun `the prompt has the exact text of the theory, but not the simple words`() {
        val prompt = writeTaskPrompt(sampleOrder(), emptyList())

        val expected = """
            BOOK murphy5:59D
            Verb + -ing
            Some verbs take the -ing form.
            enjoy, finish, avoid
            - My sister enjoys **painting** old chairs.
            - Have you finished **packing**?
            - Wrong: not enjoys to paint
            -ing | to
            stop talking | stop to talk
            END
        """.trimIndent()

        assertContains(prompt, expected)
        assertFalse("Learn these verbs together" in prompt)
        assertFalse("зупинитися" in prompt)
    }

    @Test
    fun `the example inside every prompt passes the import check`() {
        for (types in b2First.types.map { listOf(it) } + listOf(b2First.types)) {
            val prompt = writeTaskPrompt(sampleOrder(types), emptyList())
            val file = prompt.substring(prompt.indexOf("{\n"), prompt.lastIndexOf("}") + 1)

            val content = ContentReader(bankModules).read(file.encodeToByteArray())

            assertEquals(emptyList(), content.rejected)
            assertEquals(types, content.tasks.map { it.type })
        }
    }

    @Test
    fun `at most 50 existing sentences are named`() {
        val sentences = (1..60).map { "Invented sentence number $it is ____." }
        val prompt = writeTaskPrompt(sampleOrder(), sentences)

        assertContains(prompt, "do not repeat these:\n- Invented sentence number 1 is ____.\n")
        assertEquals(50, prompt.lines().count { it.startsWith("- Invented") })
        assertFalse("do not repeat these" in writeTaskPrompt(sampleOrder(), emptyList()))
    }

    @Test
    fun `there is no prompt without theory, formats or topics`() {
        val topic = b2First.topics.first()

        assertFailsWith<IllegalArgumentException> { TopicText(topic, emptyList()) }
        assertFailsWith<IllegalArgumentException> { sampleOrder(types = emptyList()) }
        assertFailsWith<IllegalArgumentException> { sampleOrder(types = listOf("poem")) }
        assertFailsWith<IllegalArgumentException> { TaskOrder(b2First, emptyList(), b2First.types, 20) }
    }
}
