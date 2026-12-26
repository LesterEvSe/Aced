package app.aced.ui

import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.aced.core.content.BookPlace
import app.aced.core.content.TheoryBlock
import app.aced.core.content.TheorySection
import app.aced.core.content.Topic
import app.aced.core.content.TopicPart
import app.aced.core.format.PromptPart
import app.aced.core.format.Question
import app.aced.core.format.WrongReason
import app.aced.R
import app.aced.core.learning.LearningSession
import app.aced.core.learning.LevelTestState
import app.aced.core.learning.LevelTestStatus
import app.aced.core.learning.LevelTestTopic
import app.aced.core.learning.TestHistory
import app.aced.core.learning.TestKind
import app.aced.core.learning.TestResult
import app.aced.core.learning.TestSection
import app.aced.core.learning.TestSubject
import java.time.LocalDate
import app.aced.core.learning.PartStatus
import app.aced.core.learning.SessionStep
import app.aced.core.learning.TopicGrade
import app.aced.core.practice.AnswerResult
import kotlin.test.Test
import kotlin.test.assertEquals
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf

// Invented data, only to see that the pieces can be drawn.
private val longTitle = "An invented part with a very long name about small words"

private val mistake = AnswerResult(
    attemptId = 1,
    taskId = "invented",
    question = Question.KeyWord(
        sentence = "It isn't necessary for you to wait.",
        keyWord = "NEED",
        prompt = listOf(PromptPart.Words("You "), PromptPart.Gap, PromptPart.Words(" wait.")),
        words = 2..5,
    ),
    answer = "must not",
    wrongReason = WrongReason.KEY_WORD_MISSING,
    correctAnswers = listOf("don't need to", "do not need to"),
    rule = "**do not need to** + verb",
    topic = "invented",
    source = "invented:1",
    canDispute = true,
)

private val part = TopicPart("invented", "invented:0", longTitle, List(4) { "invented:$it" }, words = 600)

private val session = LearningSession(
    topic = Topic("invented", "An invented topic", "invented", start = 0.5, sources = emptyList()),
    opensTopic = true,
    steps = listOf(
        SessionStep.Repeat(5),
        SessionStep.Read(part),
        SessionStep.Practise(part, 10, fromEarlier = 3),
        SessionStep.Test(TestSubject(TestKind.GROUP, "invented", "An invented block"), 30),
        SessionStep.Weak(15),
    ),
)

private fun status(result: TopicGrade) =
    PartStatus(part, readPercent = 60, result = result, tasks = 1, unseen = 1)

private val levelTest = LevelTestStatus(
    state = LevelTestState.FINISHED,
    answered = 4,
    all = 4,
    topics = listOf(
        LevelTestTopic(session.topic!!, correct = 2, answered = 2, all = 2),
        LevelTestTopic(session.topic!!, correct = 1, answered = 2, all = 2),
    ),
)

private val testResult = TestResult(
    date = LocalDate.of(2026, 1, 2),
    correct = 16,
    all = 20,
    sections = listOf(
        TestSection("invented", part, longTitle, correct = 6, all = 10),
        TestSection("invented", part, "Another part", correct = 10, all = 10),
    ),
)

private fun section(source: String) = TheorySection(
    title = "An invented section",
    source = source,
    page = 1,
    blocks = listOf(TheoryBlock.Text("An invented text. ".repeat(20))),
    simple = null,
    simpleUk = null,
)

@RunWith(RobolectricTestRunner::class)
class ScreenPiecesTest {
    @Test
    fun `the pieces can be drawn with very large text`() {
        RuntimeEnvironment.setFontScale(2f)

        for (type in listOf("choice", "gap", "kwt")) {
            show { TaskGuide(type, kwtWords = 2..5, buttonText = "Start", onDone = {}) }
        }

        show {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                HelpAction(onClick = {})
                ReadingProgressLine(60)
                MistakeCard(mistake, onOpenTheory = {}, onDispute = {})
                MistakeCard(mistake.copy(canDispute = false, isDisputed = true), {}, onDispute = null)

                for (result in listOf(TopicGrade.NotEnoughAnswers(12, 20), TopicGrade.Fading)) {
                    PartRow(status(result), hasTitle = true, isSelected = true, {}, {}, {}, onTheoryDone = {})
                }

                for (state in listOf(LevelTestState.NOT_STARTED, LevelTestState.RUNNING)) {
                    LevelTestCard(levelTest.copy(state = state), onStart = {}, onDecline = {})
                }

                LevelTestSummary(levelTest)
                TestSummary(testResult, TestKind.TOPIC, next = R.string.next_second_test)
                TestSummary(testResult, TestKind.GROUP, next = R.string.next_after_block)
                TestLines(TestHistory(testResult, testResult), isFading = true, showsBest = true)
                NewMark()
                CompletedCheckbox(isDone = true, onChange = {})

                for (isTheoryDone in listOf(false, true)) {
                    SessionCard(session, isTheoryDone, onStart = {}, onTheoryDone = {}, onRead = {})
                    SessionCard(session.copy(steps = session.steps.drop(2)), isTheoryDone, {}, {}, {})
                }
            }
        }
    }

    @Test
    fun `a page opens where the user stopped and counts only what comes after that`() {
        val list = mutableListOf<Pair<String, Int>>()
        val content = TheoryContent(
            sections = List(4) { section("invented:$it") },
            parts = listOf(part),
            saved = mapOf(part.id to 50),
        )

        show {
            TheoryPage(
                content = content,
                findPlace = { BookPlace("An invented book", null, "1", null) },
                onRead = { id, percent -> list += id to percent },
                modifier = Modifier.height(300.dp),
                header = { Box(Modifier.height(100.dp)) },
                ending = { Box(Modifier.height(100.dp)) },
            )
        }

        // Opening is a jump, so nothing is saved by it.
        assertEquals(emptyList(), list)
    }

    @Test
    fun `the note names at most three open topics`() {
        val texts = mutableListOf<String>()

        show {
            texts += openTopicsText(emptyList())
            texts += openTopicsText(listOf("One"))
            texts += openTopicsText(listOf("One", "Two", "Three"))
            texts += openTopicsText(listOf("One", "Two", "Three", "Four", "Five"))
        }

        val expected = listOf(
            "No topic is open. Switch on a topic in Topics.",
            "From 1 topic: One",
            "From 3 topics: One · Two · Three",
            "From 5 topics: One · Two · Three and 2 more",
        )

        assertEquals(expected, texts.take(expected.size))
    }

    private fun show(content: @Composable () -> Unit) {
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()

        activity.setContent { AppTheme(content) }

        repeat(5) { shadowOf(Looper.getMainLooper()).idle() }
    }
}
