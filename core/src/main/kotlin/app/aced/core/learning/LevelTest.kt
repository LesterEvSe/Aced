package app.aced.core.learning

import app.aced.core.content.Topic

internal const val LEVEL_TASKS_PER_TOPIC = 2

private const val STARTED = "started"
private const val DECLINED = "declined"

/** The saved level test, see section 7.10 of the plan. Its answers are in the log. */
data class LevelTest(
    /** The ids of its tasks, in the order of the path. Empty if it was declined at once. */
    val tasks: List<String>,
    /** The last attempt before the test, so an earlier test with the same task does not count. */
    val afterAttempt: Long,
    /** The user does not want to go on with it. The answers until then still count. */
    val isDeclined: Boolean = false,
) {
    /** The state and the attempt in the first line, then a line for every task. */
    fun toText(): String {
        val state = if (isDeclined) DECLINED else STARTED

        return (listOf("$state $afterAttempt") + tasks).joinToString("\n")
    }

    companion object {
        val DECLINED_AT_ONCE = LevelTest(tasks = emptyList(), afterAttempt = 0, isDeclined = true)
    }
}

/** Null if there is no test or the text is damaged. Then the app offers the test again. */
fun readLevelTest(text: String?): LevelTest? {
    val lines = text.orEmpty().lines().filter { it.isNotBlank() }
    val first = lines.firstOrNull()?.split(' ') ?: return null
    val afterAttempt = first.getOrNull(1)?.toLongOrNull() ?: return null

    return when (first[0]) {
        STARTED -> LevelTest(lines.drop(1), afterAttempt)
        DECLINED -> LevelTest(lines.drop(1), afterAttempt, isDeclined = true)
        else -> null
    }
}

enum class LevelTestState { NOT_STARTED, RUNNING, FINISHED, DECLINED }

/** For example "17 of 60". */
data class LevelTestStatus(
    val state: LevelTestState,
    val answered: Int,
    /** Before the start it is the number of tasks that the test would have. */
    val all: Int,
    /** The result of every topic in the test, in the order of the exam. */
    val topics: List<LevelTestTopic>,
) {
    /** Today offers the test until it is finished or declined. */
    val isOffered: Boolean
        get() = all > 0 && (state == LevelTestState.NOT_STARTED || state == LevelTestState.RUNNING)
}

data class LevelTestTopic(val topic: Topic, val correct: Int, val answered: Int, val all: Int) {
    /** The topic goes to the end of the path. One correct answer is never enough. */
    val isKnown: Boolean get() = correct == LEVEL_TASKS_PER_TOPIC
}

internal fun readLevelTestStatus(test: LevelTest?, pool: TaskPool): LevelTestStatus {
    val topics = if (test == null) emptyList() else readLevelTestTopics(test, pool)
    val answered = topics.sumOf { it.answered }

    val all = if (test == null || test.tasks.isEmpty()) countLevelTasks(pool) else topics.sumOf { it.all }

    val state = when {
        test == null -> LevelTestState.NOT_STARTED
        test.tasks.isNotEmpty() && answered == all -> LevelTestState.FINISHED
        test.isDeclined -> LevelTestState.DECLINED
        else -> LevelTestState.RUNNING
    }

    return LevelTestStatus(state, answered, all, topics)
}

/** Tasks that were hidden or do not exist any more are left out, so the test can always be finished. */
internal fun readLevelTestTopics(test: LevelTest, pool: TaskPool): List<LevelTestTopic> {
    val answers = readLevelAnswers(test, pool)
    val byTopic = findLevelTasks(test, pool).groupBy { it.topic }

    return pool.module.topics.filter { it.id in byTopic }.map { topic ->
        val tasks = byTopic.getValue(topic.id)
        val verdicts = tasks.mapNotNull { answers[it.id] }

        LevelTestTopic(
            topic = topic,
            correct = verdicts.count { it == Verdict.CORRECT },
            answered = verdicts.size,
            all = tasks.size,
        )
    }
}

/** The tasks that the user still has to answer, in the order of the test. */
internal fun findLevelTasksLeft(test: LevelTest, pool: TaskPool): List<TaskInfo> {
    val answers = readLevelAnswers(test, pool)

    return findLevelTasks(test, pool).filter { it.id !in answers }
}

private fun findLevelTasks(test: LevelTest, pool: TaskPool): List<TaskInfo> {
    val inTest = test.tasks.toSet()
    val tasks = pool.tasks.filter { it.id in inTest }.associateBy { it.id }

    return test.tasks.mapNotNull { tasks[it] }
}

/** The task and what its answer in this test is worth now, after the disputes. */
private fun readLevelAnswers(test: LevelTest, pool: TaskPool): Map<String, Verdict> {
    val inTest = pool.attempts.filter { it.attempt.isLevelTest && it.attempt.id > test.afterAttempt }

    return inTest.associate { it.attempt.taskId to it.verdict }
}
