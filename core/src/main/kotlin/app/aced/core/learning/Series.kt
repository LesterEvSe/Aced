package app.aced.core.learning

import kotlin.random.Random

private const val SET_SIZE = 10
private const val FAILED_SETS_BEFORE_THEORY = 3

/** Sets of 10 tasks from one topic, until every answer in a set is correct. */
data class Series(
    val topic: String,
    /** Null means any format. */
    val type: String?,
    /** The ids of the tasks that were not answered correctly in the last set. */
    val mistakes: Set<String> = emptySet(),
    val failedSets: Int = 0,
    val isComplete: Boolean = false,
) {
    val offersTheory: Boolean get() = failedSets >= FAILED_SETS_BEFORE_THEORY

    /** Mistakes first, then unseen tasks, then those seen longest ago. Empty if there are no tasks. */
    fun chooseSet(pool: TaskPool, random: Random): List<TaskInfo> {
        val tasks = pool.tasks.filter { it.topic == topic && (type == null || it.type == type) }
        val (again, others) = tasks.partition { it.id in mistakes }

        return (again + pool.unseenFirst(others, random)).take(SET_SIZE)
    }

    /**
     * The series after the user has finished [set]. [answers] are the ids of the attempts in this set,
     * and [pool] already has them. A task without an answer counts as a mistake.
     */
    fun afterSet(set: List<TaskInfo>, answers: Set<Long>, pool: TaskPool): Series {
        // The user can hide a broken task during the set.
        val counted = set.filter { it in pool.tasks }

        if (counted.isEmpty()) return this

        val inSet = pool.attempts.filter { it.attempt.id in answers }
        val correct = inSet.filter { it.verdict == Verdict.CORRECT }.map { it.attempt.taskId }
        val wrong = counted.map { it.id }.toSet() - correct.toSet()

        if (wrong.isEmpty()) {
            return copy(mistakes = emptySet(), failedSets = 0, isComplete = true)
        }

        return copy(mistakes = wrong, failedSets = failedSets + 1)
    }
}
