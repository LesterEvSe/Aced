package app.aced.core.practice

import app.aced.core.content.TopicPart
import app.aced.core.format.Question
import app.aced.core.format.WrongReason
import app.aced.core.learning.LevelTestStatus
import app.aced.core.learning.SessionStep
import app.aced.core.learning.TestKind
import app.aced.core.learning.TestResult

/** What the user started. */
sealed interface PracticeRequest {
    /** [isEndless] is "No limit": one set of [size] after another. */
    data class Daily(val size: Int, val isEndless: Boolean = false) : PracticeRequest

    /**
     * A series 10/10. If [type] is null, it has tasks of any format.
     * [parts] are ids of parts. Without them it has tasks of the whole topic.
     */
    data class OneTopic(
        val topic: String,
        val type: String? = null,
        val parts: Set<String> = emptySet(),
    ) : PracticeRequest

    /** Read a part, practise it, repeat old tasks. The app decides everything, see section 7.9 of the plan. */
    data object Learning : PracticeRequest

    /** Starts the level test, or goes on with it. A finished or declined one must be started again first. */
    data object LevelTest : PracticeRequest

    /** A test with a grade that the user starts by hand. [id] is a topic or a group. */
    data class Test(val kind: TestKind, val id: String) : PracticeRequest
}

/** What the screen shows. */
sealed interface PracticeState {
    data object Starting : PracticeState

    /** There is nothing to practise, for example because no topic is open. */
    data object NoTasks : PracticeState

    /** Only in a learning session: the screen shows the theory of this part. */
    data class Reading(
        val part: TopicPart,
        /** Null if the part has no tasks. Then the session ends with the reading. */
        val nextStep: SessionStep?,
    ) : PracticeState

    data class Asking(val question: Question, val progress: Progress) : PracticeState

    data class Answered(val result: AnswerResult, val progress: Progress) : PracticeState

    data class SetDone(
        val correct: Int,
        /** Without hidden tasks and disputed answers, because they do not count. */
        val all: Int,
        /** All wrong answers of the set, also the disputed ones. */
        val mistakes: List<AnswerResult>,
        /** In a learning session: there is another step. */
        val hasNextSet: Boolean,
        val isSeriesComplete: Boolean = false,
        /** Offer the theory page before the next set. */
        val offersTheory: Boolean = false,
        /** Only in a learning session: the step that is done now. */
        val step: SessionStep? = null,
        /** Only in a learning session: what [Practice.startSet] would start. */
        val nextStep: SessionStep? = null,
        /** Only after a test of a topic or a group: its grade and the result of every section. */
        val test: TestResult? = null,
        /** Only after the level test: the result of every topic. */
        val levelTest: LevelTestStatus? = null,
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
