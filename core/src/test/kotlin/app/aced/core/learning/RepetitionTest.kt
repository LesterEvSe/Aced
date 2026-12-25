package app.aced.core.learning

import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

class RepetitionTest {
    private val wrongOnFirst = attempt(1, correct = false, date = march(1), taskId = "a")

    @Test
    fun `a task answered correctly on every due date is due on 2, 5, 12 and 26 March`() {
        val log = mutableListOf(wrongOnFirst)

        for (day in listOf(2, 5, 12, 26)) {
            assertEquals(march(day), dueDate(log))
            log += attempt(log.size + 1L, correct = true, date = march(day), taskId = "a")
        }

        assertEquals(null, dueDate(log))
    }

    @Test
    fun `a wrong answer starts from the first step again`() {
        val log = listOf(
            wrongOnFirst,
            attempt(2, correct = true, date = march(2), taskId = "a"),
            attempt(3, correct = false, date = march(3), taskId = "a"),
        )

        assertEquals(march(4), dueDate(log))
    }

    @Test
    fun `a correct answer that is not due changes nothing`() {
        val sameDay = attempt(2, correct = true, date = march(1), taskId = "a")

        assertEquals(march(2), dueDate(listOf(wrongOnFirst, sameDay)))
        assertEquals(null, dueDate(listOf(sameDay)))
    }

    @Test
    fun `a late correct answer counts from the day of the answer`() {
        val late = attempt(2, correct = true, date = march(10), taskId = "a")

        assertEquals(march(13), dueDate(listOf(wrongOnFirst, late)))
    }

    @Test
    fun `a disputed answer changes nothing until it is decided`() {
        val log = listOf(wrongOnFirst)

        assertEquals(null, dueDate(log, mapOf(1L to Dispute.OPEN)))
        assertEquals(null, dueDate(log, mapOf(1L to Dispute.ACCEPTED)))
        assertEquals(march(2), dueDate(log, mapOf(1L to Dispute.REJECTED)))
    }

    @Test
    fun `at most 30 of 80 due tasks are given in one day, the oldest first`() {
        val older = (1L..20L).map { attempt(it, correct = false, date = march(3)) }
        val oldest = (21L..80L).map { attempt(it, correct = false, date = march(1)) }
        val log = older + oldest
        val all = log.map { it.taskId }.toSet()

        val given = read(log, march(5)).tasksForToday(all)
        assertEquals((21..50).map { "task-$it" }, given)

        val tenDone = given.take(10).mapIndexed { index, taskId ->
            attempt(100L + index, correct = index % 2 == 0, date = march(5), taskId = taskId)
        }
        assertEquals(given.drop(10), read(log + tenDone, march(5)).tasksForToday(all))

        val allDone = given.mapIndexed { index, taskId ->
            attempt(100L + index, correct = true, date = march(5), taskId = taskId)
        }
        assertEquals(emptyList(), read(log + allDone, march(5)).tasksForToday(all))
        assertEquals(30, read(log + allDone, march(6)).tasksForToday(all).size)
    }

    @Test
    fun `a task that is not available takes no place in the limit`() {
        val gone = (1L..40L).map { attempt(it, correct = false, date = march(1)) }
        val existing = (41L..75L).map { attempt(it, correct = false, date = march(2)) }
        val available = existing.map { it.taskId }.toSet()

        val repetition = read(gone + existing, march(5))

        assertEquals((41..70).map { "task-$it" }, repetition.tasksForToday(available))
        assertEquals((71..75).map { "task-$it" }.toSet(), repetition.tasksOverLimit(available))
    }

    private fun march(day: Int): LocalDate = LocalDate.of(2027, 3, day)

    private fun read(log: List<Attempt>, today: LocalDate, disputes: Map<Long, Dispute> = emptyMap()) =
        readRepetition(judgeAttempts(log, disputes, hiddenTasks = emptySet()), today)

    private fun dueDate(log: List<Attempt>, disputes: Map<Long, Dispute> = emptyMap()): LocalDate? =
        read(log, march(31), disputes).dueDates["a"]
}
