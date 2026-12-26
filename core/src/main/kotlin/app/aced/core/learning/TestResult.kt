package app.aced.core.learning

import app.aced.core.content.TopicPart
import java.time.LocalDate

/** The result of one test of a topic or a group, see section 7.11 of the plan. */
data class TestResult(
    val date: LocalDate,
    /** Without hidden tasks and disputed answers, because they do not count. */
    val correct: Int,
    val all: Int,
    /** The parts of the topic, or the topics of the group, in the order of learning. */
    val sections: List<TestSection>,
) {
    /** Null if no answer counts. */
    val grade: TopicGrade.Graded? get() = if (all == 0) null else gradeOf(correct, all)

    /** With an A, like a learned part. */
    val isPassed: Boolean get() = grade?.isMastered == true
}

/** For example "3 of 4" in one part. */
data class TestSection(
    val topic: String,
    /** Null in the test of a group. */
    val part: TopicPart?,
    val title: String,
    val correct: Int,
    val all: Int,
)

/** The [latest] and the [best] result. Both are null if there was no test. */
data class TestHistory(val latest: TestResult?, val best: TestResult?)

internal fun readTestResult(test: SavedTest, pool: TaskPool): TestResult {
    val judged = test.attempts.mapNotNull(pool::findAttempt)
    val counted = judged.filter { it.verdict != Verdict.UNDECIDED }

    return TestResult(
        date = test.date,
        correct = countCorrect(counted),
        all = counted.size,
        sections = if (test.kind == TestKind.TOPIC) readParts(test, counted, pool) else readTopics(counted, pool),
    )
}

internal fun readTestHistory(subject: TestSubject, pool: TaskPool, progress: LearningProgress): TestHistory {
    val results = progress.tests.filter { it.isAbout(subject) }.map { readTestResult(it, pool) }

    // From two equal results the newer one is the best.
    val best = results.reversed().maxByOrNull { it.grade?.percent ?: -1 }

    return TestHistory(latest = results.lastOrNull(), best = best)
}

private fun readParts(test: SavedTest, answers: List<JudgedAttempt>, pool: TaskPool): List<TestSection> {
    val byPart = answers.groupBy { pool.partOf(it.attempt.taskId) }

    return pool.partsOf(test.id).filter { it in byPart }.map { part ->
        val inPart = byPart.getValue(part)

        TestSection(part.topic, part, part.title, countCorrect(inPart), inPart.size)
    }
}

private fun readTopics(answers: List<JudgedAttempt>, pool: TaskPool): List<TestSection> {
    val byTopic = answers.groupBy { it.attempt.topic }

    return pool.module.topics.filter { it.id in byTopic }.map { topic ->
        val inTopic = byTopic.getValue(topic.id)

        TestSection(topic.id, part = null, topic.name, countCorrect(inTopic), inTopic.size)
    }
}

private fun countCorrect(answers: List<JudgedAttempt>): Int = answers.count { it.verdict == Verdict.CORRECT }
