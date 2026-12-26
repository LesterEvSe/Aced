package app.aced.core.learning

import kotlin.random.Random

private const val TOPIC_TEST_SIZE = 20
private const val GROUP_TEST_SIZE = 30

private const val LEAST_OF_PART = 1
private const val LEAST_OF_TOPIC = 2

/** The number of tasks that [chooseTest] gives. */
internal fun countTestTasks(subject: TestSubject, pool: TaskPool): Int {
    val sections = findSections(subject, pool)

    val places = when (subject.kind) {
        TestKind.TOPIC -> maxOf(TOPIC_TEST_SIZE, LEAST_OF_PART * sections.size)
        TestKind.GROUP -> maxOf(GROUP_TEST_SIZE, LEAST_OF_TOPIC * sections.size)
    }

    return minOf(places, sections.sumOf { it.size })
}

/**
 * The tasks of a test, spread evenly over the parts of a topic or the topics of a group.
 * The tasks of the test before this one come only if nothing else is left.
 */
internal fun chooseTest(
    subject: TestSubject,
    pool: TaskPool,
    progress: LearningProgress,
    random: Random,
): List<TaskInfo> {
    val before = progress.tests.lastOrNull { it.isAbout(subject) }
    val asked = before?.attempts.orEmpty().mapNotNull { pool.findAttempt(it)?.attempt?.taskId }.toSet()

    val sections = findSections(subject, pool).map { tasks ->
        val (again, others) = pool.unseenFirst(tasks, random).partition { it.id in asked }

        others + again
    }

    return takeInTurn(countTestTasks(subject, pool), sections.shuffled(random)).shuffled(random)
}

/** The tasks of every part or topic. The tasks that belong to no part stand together. */
private fun findSections(subject: TestSubject, pool: TaskPool): List<List<TaskInfo>> = when (subject.kind) {
    TestKind.TOPIC -> pool.tasks.filter { it.topic == subject.id }.groupBy(pool::partOf).values.toList()

    TestKind.GROUP -> {
        val topics = pool.module.topicsOf(subject.id).map { it.id }.toSet()
        pool.tasks.filter { it.topic in topics }.groupBy { it.topic }.values.toList()
    }
}

/** Every list gives a task in turn. If one is empty, the others take its places. */
internal fun takeInTurn(places: Int, lists: List<List<TaskInfo>>): List<TaskInfo> {
    val left = lists.map(::ArrayDeque)
    val chosen = mutableListOf<TaskInfo>()

    while (chosen.size < places && left.any { it.isNotEmpty() }) {
        chosen += left.mapNotNull { it.removeFirstOrNull() }
    }

    return chosen.take(places)
}
