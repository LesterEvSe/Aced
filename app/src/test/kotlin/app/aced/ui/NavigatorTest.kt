package app.aced.ui

import app.aced.core.learning.TestKind
import app.aced.core.practice.PracticeRequest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class NavigatorTest {
    @Test
    fun `every screen survives the end of the process`() {
        val screens = listOf(
            Screen.Today,
            Screen.Topics,
            Screen.Settings,
            Screen.Disputes,
            Screen.HiddenTasks,
            Screen.Import,
            Screen.Versions,
            Screen.NewTasks,
            Screen.Backup,
            Screen.Statistics,
            Screen.Theory("used-to"),
            Screen.Theory("prep-ing", "murphy5:60A", isFromPractice = true),
            Screen.Exercise(5, PracticeRequest.Daily(10, isEndless = true)),
            Screen.Exercise(6, PracticeRequest.OneTopic("prep-ing")),
            Screen.Exercise(7, PracticeRequest.OneTopic("prep-ing", "kwt")),
            Screen.Exercise(8, PracticeRequest.OneTopic("prep-ing", parts = setOf("murphy5:60A", "book:p34#2"))),
            Screen.Exercise(9, PracticeRequest.Learning),
            Screen.Exercise(10, PracticeRequest.LevelTest),
            Screen.Exercise(11, PracticeRequest.Test(TestKind.TOPIC, "prep-ing")),
            Screen.Exercise(12, PracticeRequest.Test(TestKind.GROUP, "ing-to")),
        )

        for (screen in screens) {
            assertEquals(screen, readScreen(screen.toText()))
        }
    }

    @Test
    fun `a series saved by an older app is still a series of the whole topic`() {
        val expected = Screen.Exercise(6, PracticeRequest.OneTopic("prep-ing", "kwt"))

        assertEquals(expected, readScreen("exercise|6|topic|prep-ing|kwt"))
    }

    @Test
    fun `back from a tab leads to Today, and from Today it leaves the app`() {
        val navigator = Navigator()

        navigator.openTab(Screen.Settings)
        navigator.open(Screen.Disputes)
        assertEquals(Screen.Disputes, Navigator(navigator.save()).current)

        navigator.back()
        navigator.back()

        assertEquals(Screen.Today, navigator.current)
        assertFalse(navigator.canGoBack)
    }
}
