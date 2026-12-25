package app.aced.core.practice

import app.aced.core.format.Question
import app.aced.core.format.WrongReason

/** What the user started. */
sealed interface PracticeRequest {
    /** [isEndless] is "No limit": one set of [size] after another. */
    data class Daily(val size: Int, val isEndless: Boolean = false) : PracticeRequest

    /** A series 10/10. If [type] is null, it has tasks of any format. */
    data class OneTopic(val topic: String, val type: String? = null) : PracticeRequest
}

/** What the screen shows. */
sealed interface PracticeState {
    data object Starting : PracticeState

    /** There is nothing to practise, for example because no topic is open. */
    data object NoTasks : PracticeState

    data class Asking(val question: Question, val progress: Progress) : PracticeState

    data class Answered(val result: AnswerResult, val progress: Progress) : PracticeState

    data class SetDone(
        val correct: Int,
        /** Without the tasks that were hidden during the set. */
        val all: Int,
        val mistakes: List<AnswerResult>,
        val hasNextSet: Boolean,
        val isSeriesComplete: Boolean = false,
        /** Offer the theory page before the next set. */
        val offersTheory: Boolean = false,
    ) : PracticeState
}

/** The task [number] of [all], from 1. */
data class Progress(val number: Int, val all: Int)

/** The attempt is saved before this exists. */
data class AnswerResult(
    val attemptId: Long,
    val taskId: String,
    val question: Question,
    val answer: String,
    /** Null if the answer is correct. */
    val wrongReason: WrongReason?,
    /** The main answer is the first one. */
    val correctAnswers: List<String>,
    val rule: String,
    val topic: String,
    /** The theory section with the same source proves the answer. */
    val source: String,
    /** True if "My answer is also correct" can be pressed. */
    val canDispute: Boolean,
    val isDisputed: Boolean = false,
    val isHidden: Boolean = false,
) {
    val isCorrect: Boolean get() = wrongReason == null
}
