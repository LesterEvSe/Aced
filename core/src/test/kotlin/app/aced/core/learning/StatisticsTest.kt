package app.aced.core.learning

import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

// A Tuesday, so the calendar has 19 full weeks and two days.
private val NOW = LocalDate.of(2027, 3, 2)

class StatisticsTest {
    private val topics = listOf(topic("a"), topic("b", start = 1.5), topic("c"))

    private val tasks = tasks("a", 9) + tasks("b", 2, type = "kwt")

    private val goals = DailyGoals(mapOf(day(2, 1) to 1, day(2, 20) to 2))

    private val log = listOf(
        answer(1, day(1, 30), "a-4", correct = true),
        answer(2, day(1, 30), "a-5", correct = false),
        answer(3, day(2, 2), "a-6", correct = true),
        answer(4, day(2, 3), "a-7", correct = true),
        answer(5, day(2, 4), "a-8", correct = false),
        answer(6, day(2, 5), "a-9", correct = true),
        // Wrong, and solved on the next day, twice.
        answer(7, day(2, 27), "a-1", correct = false),
        answer(8, day(2, 27), "a-2", correct = true),
        answer(9, day(2, 28), "a-1", correct = true),
        answer(10, day(2, 28), "a-1", correct = true),
        // A disputed answer that was accepted, and a task that is hidden now.
        answer(11, day(3, 1), "b-1", correct = false),
        answer(12, day(3, 1), "a-3", correct = true),
        answer(13, day(3, 2), "b-2", correct = false),
    )

    private val statistics = read(log, mapOf(11L to Dispute.ACCEPTED), hidden = setOf("a-3"))

    @Test
    fun `the calendar starts on a Monday 20 weeks ago and ends today`() {
        assertEquals(LocalDate.of(2026, 10, 19), statistics.calendar.first().date)
        assertEquals(NOW, statistics.calendar.last().date)
        assertEquals(135, statistics.calendar.size)
    }

    @Test
    fun `every day has its solved tasks, answers and goal`() {
        val expected = listOf(
            CalendarDay(day(1, 30), solved = 1, answers = 2, goal = 10),
            CalendarDay(day(1, 31), solved = 0, answers = 0, goal = 10),
            CalendarDay(day(2, 1), solved = 0, answers = 0, goal = 1),
            CalendarDay(day(2, 4), solved = 0, answers = 1, goal = 1),
            CalendarDay(day(2, 28), solved = 1, answers = 2, goal = 2),
            CalendarDay(day(3, 1), solved = 1, answers = 2, goal = 2),
            CalendarDay(day(3, 2), solved = 0, answers = 1, goal = 2),
        )
        val byDate = statistics.calendar.associateBy { it.date }

        assertEquals(expected, expected.map { byDate.getValue(it.date) })
    }

    @Test
    fun `the streaks and the different tasks solved`() {
        assertEquals(3, statistics.streak)
        assertEquals(4, statistics.longestStreak)
        assertEquals(7, statistics.solvedTasks)
    }

    @Test
    fun `only started topics, with the strength now and 30 days ago`() {
        val changes = statistics.topics

        assertEquals(listOf("a", "b"), changes.map { it.topic.id })
        assertEquals(listOf(28, 50), changes.map { it.strengthBefore })
        assertEquals(listOf(45, 49), changes.map { it.strengthNow })
        assertEquals(TopicGrade.NotEnoughAnswers(8), changes.first().grade)
    }

    @Test
    fun `first attempts of the last 30 days by format`() {
        val expected = listOf(
            FormatResult("choice", correct = 0, all = 0),
            FormatResult("gap", correct = 4, all = 6),
            FormatResult("kwt", correct = 1, all = 2),
        )

        assertEquals(expected, statistics.formats)
        assertEquals(listOf(null, 66, 50), statistics.formats.map { it.percent })
    }

    @Test
    fun `an open dispute is not a first attempt and solves nothing`() {
        val result = read(listOf(answer(1, NOW, "a-1", correct = false)), mapOf(1L to Dispute.OPEN))

        assertEquals(0, result.solvedTasks)
        assertEquals(0, result.formats[1].all)
    }

    @Test
    fun `a fading topic comes first`() {
        val old = answer(1, NOW, "a-1", correct = true)
        val fading = answer(2, NOW.minusDays(17), "b-1", correct = true)
        val result = read(listOf(old, fading))

        assertEquals(listOf("b", "a"), result.topics.map { it.topic.id })
        assertEquals(listOf(true, false), result.topics.map { it.isFading })
    }

    @Test
    fun `on the first day of use`() {
        val result = read(listOf(answer(1, NOW, "a-1", correct = true)), goals = DailyGoals(mapOf(NOW to 1)))

        assertEquals(1, result.streak)
        assertEquals(1, result.longestStreak)
        assertEquals(1, result.solvedTasks)
        assertEquals(20, result.topics.single().strengthBefore)
        assertEquals(33, result.topics.single().strengthNow)
    }

    @Test
    fun `without answers everything is empty`() {
        val result = read(emptyList())

        assertFalse(result.hasAnswers)
        assertEquals(0, result.streak)
        assertEquals(0, result.longestStreak)
        assertEquals(0, result.solvedTasks)
        assertEquals(0, result.calendar.sumOf { it.answers })
        assertEquals(emptyList<TopicChange>(), result.topics)
        assertEquals(listOf(null, null, null), result.formats.map { it.percent })
    }

    private fun read(
        log: List<Attempt>,
        disputes: Map<Long, Dispute> = emptyMap(),
        hidden: Set<String> = emptySet(),
        goals: DailyGoals = this.goals,
    ): Statistics = readStatistics(pool(topics, tasks, log, disputes, hidden), goals, NOW)

    private fun day(month: Int, day: Int): LocalDate = LocalDate.of(2027, month, day)

    /** The id of a task starts with its topic. */
    private fun answer(id: Long, date: LocalDate, taskId: String, correct: Boolean): Attempt =
        attempt(id, correct, date, taskId).copy(topic = taskId.substringBefore('-'))
}
