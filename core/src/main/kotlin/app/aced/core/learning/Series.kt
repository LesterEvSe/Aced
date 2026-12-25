package app.aced.core.learning

import kotlin.random.Random

internal const val SET_SIZE = 10
private const val FAILED_SETS_BEFORE_THEORY = 3

/** Sets of 10 tasks from one topic or some of its parts, until every answer in a set is correct. */
data class Series(
    val topic: String,
    /** Null means any format. */
    val type: String?,
    /** The ids of the parts. Empty means the whole topic. */
    val parts: Set<String> = emptySet(),
    /** The ids of the tasks that were not answered correctly in the last set. */
    val mistakes: Set<String> = emptySet(),
    val failedSets: Int = 0,
    val isComplete: Boolean = false,
) {
    val offersTheory: Boolean get() = failedSets >= FAILED_SETS_BEFORE_THEORY

    /** Mistakes first, then unseen tasks, then those seen longest ago. Empty if there are no tasks. */
    fun chooseSet(pool: TaskPool, random: Random): List<TaskInfo> {
        val tasks = findTasks(pool).filter { type == null || it.type == type }
        val (again, others) = tasks.partition { it.id in mistakes }

        return (again + pool.unseenFirst(others, random)).take(SET_SIZE)
    }

    /**
     * The series after the user has finished [set]. [answers] are the ids of the attempts in this set,
     * and [pool] already has them. A task without an answer counts as a mistake.
     *
     * A disputed answer is undecided. Like a hidden task it leaves the set: it is no mistake that must be
     * repeated, and it does not stop the series.
     */
    fun afterSet(set: List<TaskInfo>, answers: Set<Long>, pool: TaskPool): Series {
        val inSet = pool.attempts.filter { it.attempt.id in answers }
        val correct = findIds(inSet, Verdict.CORRECT)
        val undecided = findIds(inSet, Verdict.UNDECIDED)

        // The user can hide a broken task during the set.
        val counted = set.filter { it in pool.tasks && it.id !in undecided }

        if (counted.isEmpty()) return copy(mistakes = mistakes - undecided)

        val wrong = counted.map { it.id }.toSet() - correct

        if (wrong.isEmpty()) {
            return copy(mistakes = emptySet(), failedSets = 0, isComplete = true)
        }

        return copy(mistakes = wrong, failedSets = failedSets + 1)
    }

    private fun findTasks(pool: TaskPool): List<TaskInfo> {
        if (parts.isEmpty()) return pool.tasks.filter { it.topic == topic }

        return pool.partsOf(topic).filter { it.id in parts }.flatMap(pool::tasksOf)
    }

    private fun findIds(attempts: List<JudgedAttempt>, verdict: Verdict): Set<String> =
        attempts.filter { it.verdict == verdict }.map { it.attempt.taskId }.toSet()
}
