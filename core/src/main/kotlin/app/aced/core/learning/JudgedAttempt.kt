package app.aced.core.learning

/** What the user decided about "My answer is also correct". */
enum class Dispute { OPEN, ACCEPTED, REJECTED }

enum class Verdict { CORRECT, WRONG, UNDECIDED }

/** An attempt with the result that counts after the disputes. */
data class JudgedAttempt(val attempt: Attempt, val verdict: Verdict)

/**
 * Leaves out the attempts at hidden tasks and applies the disputes.
 * [attempts] are in the order of the log, [disputes] have the id of an attempt as the key.
 */
fun judgeAttempts(
    attempts: List<Attempt>,
    disputes: Map<Long, Dispute>,
    hiddenTasks: Set<String>,
): List<JudgedAttempt> {
    val visible = attempts.filter { it.taskId !in hiddenTasks }

    return visible.map { attempt -> JudgedAttempt(attempt, judge(attempt, disputes[attempt.id])) }
}

private fun judge(attempt: Attempt, dispute: Dispute?): Verdict = when (dispute) {
    Dispute.OPEN -> Verdict.UNDECIDED
    Dispute.ACCEPTED -> Verdict.CORRECT
    Dispute.REJECTED -> Verdict.WRONG
    null -> if (attempt.correct) Verdict.CORRECT else Verdict.WRONG
}
