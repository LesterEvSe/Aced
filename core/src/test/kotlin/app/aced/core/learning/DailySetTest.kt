package app.aced.core.learning

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private const val SEEDS = 100

class DailySetTest {
    @Test
    fun `a set of 10 has 2 repetitions, 2 new and 6 weak tasks`() {
        checkParts(size = 10, repetitions = 2, new = 2, weak = 6)
    }

    @Test
    fun `a set of 30 has 6 repetitions, 6 new and 18 weak tasks`() {
        checkParts(size = 30, repetitions = 6, new = 6, weak = 18)
    }

    @Test
    fun `with nothing due it still has 10`() {
        val pool = pool(listOf(topic("a"), topic("b")), tasks("a", 20) + tasks("b", 20))

        forEachSeed { random ->
            val ids = choose(pool, setOf("a", "b"), random).map { it.id }

            assertEquals(10, ids.toSet().size)
            assertEquals(10, ids.size)
        }
    }

    @Test
    fun `the oldest repetitions come first`() {
        val log = listOf(
            attempt(1, correct = false, TODAY.minusDays(2), "a-1"),
            attempt(2, correct = false, TODAY.minusDays(9), "a-2"),
            attempt(3, correct = false, TODAY.minusDays(5), "a-3"),
        )
        val pool = pool(listOf(topic("a")), tasks("a", 30), log)

        forEachSeed { random ->
            val repeated = choose(pool, setOf("a"), random).filterNot(pool::isUnseen)

            assertEquals(setOf("a-2", "a-3"), repeated.map { it.id }.toSet())
        }
    }

    @Test
    fun `without tasks or open topics the set is empty`() {
        val topics = listOf(topic("a"))

        assertEquals(emptyList(), choose(pool(topics, emptyList()), setOf("a")))
        assertEquals(emptyList(), choose(pool(topics, tasks("a", 20)), emptySet()))
        assertEquals(emptyList(), choose(pool(topics, tasks("a", 20)), setOf("unknown")))
    }

    @Test
    fun `with fewer tasks than places all of them are used once`() {
        val wrong = attempt(1, correct = false, TODAY.minusDays(1), "a-1")
        val pool = pool(listOf(topic("a")), tasks("a", 4), listOf(wrong))

        assertEquals(tasks("a", 4).toSet(), choose(pool, setOf("a")).toSet())
        assertEquals(4, choose(pool, setOf("a")).size)
    }

    @Test
    fun `if all tasks were seen, those seen longest ago are used`() {
        val log = (1L..15L).map { attempt(it, correct = true, TODAY.minusDays(40 - it), "a-$it") }
        val again = attempt(16, correct = true, TODAY, "a-1")
        val pool = pool(listOf(topic("a")), tasks("a", 15), log + again)

        val ids = choose(pool, setOf("a")).map { it.id }

        assertEquals((2..11).map { "a-$it" }.toSet(), ids.toSet())
    }

    @Test
    fun `new tasks come from the last group with open topics that have unseen ones`() {
        val topics = listOf(topic("low", 1), topic("middle", 2), topic("seen", 3), topic("closed", 4))
        val tasks = tasks("low", 50) + tasks("middle", 2) + tasks("seen", 1) + tasks("closed", 50)
        val pool = pool(topics, tasks, listOf(attempt(1, correct = true, taskId = "seen-1")))

        forEachSeed { random ->
            val set = choose(pool, setOf("low", "middle", "seen"), random)

            assertTrue(set.containsAll(tasks("middle", 2)))
            assertTrue(set.none { it.topic == "closed" })
        }
    }

    @Test
    fun `a topic without unseen tasks is still practised`() {
        val log = (1L..5L).map { attempt(it, correct = true, TODAY.minusDays(90), "seen-$it").copy(topic = "seen") }
        val tasks = tasks("seen", 5) + tasks("fresh", 50)
        val pool = pool(listOf(topic("seen"), topic("fresh")), tasks, log)

        val sets = List(SEEDS) { seed -> choose(pool, setOf("seen", "fresh"), Random(seed)) }

        assertTrue(sets.any { set -> set.any { it.topic == "seen" } })
    }

    @Test
    fun `due tasks that are hidden, gone or in a closed topic take no place`() {
        val ids = listOf("a-1", "gone", "closed-1", "a-2", "a-3")
        val log = ids.mapIndexed { index, id ->
            attempt(index + 1L, correct = false, TODAY.minusDays(9L - index), id)
        }
        val topics = listOf(topic("a"), topic("closed"))
        val pool = pool(topics, tasks("a", 30) + tasks("closed", 5), log, hiddenTasks = setOf("a-1"))

        forEachSeed { random ->
            val set = choose(pool, setOf("a"), random)
            val repeated = set.filterNot(pool::isUnseen).map { it.id }

            assertEquals(10, set.size)
            assertEquals(setOf("a-2", "a-3"), repeated.toSet())
        }
    }

    @Test
    fun `with 80 tasks due, a whole day of sets gives at most 30 of them`() {
        val topics = listOf(topic("a"))
        val tasks = tasks("a", 80)
        val log = (1L..80L).map { attempt(it, correct = false, TODAY.minusDays(1), "a-$it") }.toMutableList()
        val given = mutableSetOf<String>()

        repeat(10) { round ->
            val set = choose(pool(topics, tasks, log), setOf("a"), Random(round))

            given += set.map { it.id }
            log += set.map { attempt(log.size + 1L, correct = true, taskId = it.id) }
        }

        assertEquals(30, given.size)
    }

    @Test
    fun `the set is shuffled, and the same random generator gives the same set`() {
        val log = (1L..5L).map { attempt(it, correct = false, TODAY.minusDays(1), "a-$it") }
        val pool = pool(listOf(topic("a")), tasks("a", 50), log)

        val sets = List(SEEDS) { seed -> choose(pool, setOf("a"), Random(seed)) }
        val startsWithRepetition = sets.count { set -> !pool.isUnseen(set.first()) }

        assertTrue(startsWithRepetition in 1..<SEEDS)
        assertEquals(sets.first(), choose(pool, setOf("a"), Random(0)))
    }

    /** The new topic has exactly as many tasks as the set needs, so all others are weak ones. */
    private fun checkParts(size: Int, repetitions: Int, new: Int, weak: Int) {
        val topics = listOf(topic("old"), topic("new", group = 2))
        val log = (1L..20L).map { attempt(it, correct = false, TODAY.minusDays(1), "old-$it") }
        val pool = pool(topics, tasks("old", 100) + tasks("new", new), log)

        forEachSeed { random ->
            val set = choose(pool, setOf("old", "new"), random, size)
            val (unseen, seen) = set.partition(pool::isUnseen)

            assertEquals(size, set.toSet().size)
            assertEquals(repetitions, seen.size)
            assertEquals(new, unseen.count { it.topic == "new" })
            assertEquals(weak, unseen.count { it.topic == "old" })
        }
    }

    private fun forEachSeed(check: (Random) -> Unit) = repeat(SEEDS) { seed -> check(Random(seed)) }

    private fun choose(
        pool: TaskPool,
        openTopics: Set<String>,
        random: Random = Random(1),
        size: Int = 10,
    ): List<TaskInfo> = chooseDailySet(size, pool, LearningProgress(openTopics), TODAY, random)
}
