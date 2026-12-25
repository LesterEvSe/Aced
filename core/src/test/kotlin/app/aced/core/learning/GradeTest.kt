package app.aced.core.learning

import java.time.LocalDate
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class GradeTest {
    private val today = LocalDate.of(2027, 3, 31)

    @Test
    fun `fewer than 50 answers give no grade`() {
        assertEquals(TopicGrade.NotEnoughAnswers(49), grade(List(49) { true }))
        assertEquals(TopicGrade.NotEnoughAnswers(0), grade(emptyList()))
    }

    @Test
    fun `the grades of the plan`() {
        val expected = mapOf(
            50 to "A+ 100", 48 to "A+ 96",
            47 to "A 94", 45 to "A 90",
            44 to "B 88", 41 to "B 82",
            40 to "C 80", 37 to "C 74",
            36 to "D 72", 32 to "D 64",
            31 to "E 62", 30 to "E 60",
            29 to "FX 58", 18 to "FX 36",
            17 to "F 34", 0 to "F 0",
        )

        for ((correct, text) in expected) {
            assertEquals(text, show(grade(List(50) { it < correct })))
        }
    }

    @Test
    fun `only the last 50 answers count`() {
        assertEquals("A+ 100", show(grade(List(60) { it >= 10 })))
    }

    @Test
    fun `mastered starts at A`() {
        assertTrue(graded(45).isMastered)
        assertFalse(graded(44).isMastered)
    }

    @Test
    fun `a topic without practice is fading, and one correct answer brings the grade back`() {
        val answers = List(50) { it < 45 }

        assertEquals("A 90", show(gradeTopic(TopicHistory(answers, today.minusDays(16)), today)))
        assertEquals(TopicGrade.Fading, gradeTopic(TopicHistory(answers, today.minusDays(17)), today))
        assertEquals("A 90", show(gradeTopic(TopicHistory(answers + true, today), today)))
    }

    @Test
    fun `one more answer never moves the grade in the wrong direction`() {
        val random = Random(1)

        repeat(1_000) {
            val chance = random.nextDouble()
            val answers = List(random.nextInt(50, 120)) { random.nextDouble() < chance }
            val before = percentOf(answers)

            assertTrue(percentOf(answers + true) >= before)
            assertTrue(percentOf(answers + false) <= before)
        }
    }

    @Test
    fun `a disputed answer changes the grade only after it is accepted`() {
        val answers = firstAttempts(List(50) { it >= 6 }, today)
        val disputed = attempt(51, correct = false, date = today)

        val open = historyOf(answers + disputed, mapOf(51L to Dispute.OPEN))
        val accepted = historyOf(answers + disputed, mapOf(51L to Dispute.ACCEPTED))

        assertEquals("B 88", show(gradeTopic(historyOf(answers), today)))
        assertEquals("B 88", show(gradeTopic(open, today)))
        assertEquals("A 90", show(gradeTopic(accepted, today)))
    }

    @Test
    fun `percentages are rounded down`() {
        assertEquals(31, percent(319, 1_000))
        assertEquals(29, percent(29, 100))
        assertEquals(66, percent(2, 3))
    }

    private fun grade(answers: List<Boolean>) = gradeTopic(TopicHistory(answers, today), today)

    private fun graded(correct: Int) = grade(List(50) { it < correct }) as TopicGrade.Graded

    private fun percentOf(answers: List<Boolean>) = (grade(answers) as TopicGrade.Graded).percent

    private fun show(grade: TopicGrade): String {
        val graded = grade as TopicGrade.Graded

        return "${graded.letter.text} ${graded.percent}"
    }
}
