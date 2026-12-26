package app.aced.core.practice

import app.aced.core.content.ExamModule
import app.aced.core.content.Task
import app.aced.core.learning.SavedTest
import app.aced.core.learning.TestKind
import app.aced.core.learning.TestResult
import app.aced.core.learning.TestSubject
import app.aced.core.learning.chooseTest
import app.aced.core.learning.isFinished
import app.aced.core.learning.readTestResult
import app.aced.core.learning.testOf
import java.time.LocalDate
import java.time.ZonedDateTime
import kotlin.random.Random

/** One test of a topic or a group that the user starts by hand. */
internal class TestSets(
    request: PracticeRequest.Test,
    private val store: PracticeStore,
    private val now: () -> ZonedDateTime,
    private val random: Random,
) : PracticeSets {
    override val mode = PracticeMode.SERIES

    private val subject = findSubject(request, store.module)

    override suspend fun next(): Turn {
        val chosen = chooseTest(subject, store.readPool(), store.readProgress(), random)

        return solveOrNothing(store.readChosen(chosen))
    }

    override suspend fun finish(tasks: List<Task>, results: List<AnswerResult>): SetEnd {
        val result = store.finishTest(subject, results, isPlanned = isTurnOfGroup(), now().toLocalDate())

        return SetEnd(hasNextSet = false, test = result)
    }

    /** After all its topics the path would ask for this test anyway. A topic by hand never counts there. */
    private suspend fun isTurnOfGroup(): Boolean {
        val group = store.module.groups.find { it.id == subject.id }

        if (subject.kind != TestKind.GROUP || group == null) return false

        return isFinished(group, store.readPool(), store.readProgress())
    }
}

/** The ids come from the list of topics and groups, so an unknown one is a mistake in the code. */
private fun findSubject(request: PracticeRequest.Test, module: ExamModule): TestSubject = when (request.kind) {
    TestKind.TOPIC -> testOf(module.topics.first { it.id == request.id })
    TestKind.GROUP -> testOf(module.groups.first { it.id == request.id })
}

/** Can be called again after a dispute: the test is saved only once, and its result is calculated again. */
internal suspend fun PracticeStore.finishTest(
    subject: TestSubject,
    results: List<AnswerResult>,
    isPlanned: Boolean,
    date: LocalDate,
): TestResult {
    val test = SavedTest(subject.kind, subject.id, date, results.map { it.attemptId }, isPlanned)
    saveTest(test)

    return readTestResult(test, readPool())
}
