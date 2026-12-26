package app.aced.ui

import app.aced.core.learning.TestKind
import app.aced.core.practice.PracticeRequest

private const val SEPARATOR = "|"

// A source like "murphy5:53A#2" never has a comma.
private const val PART_SEPARATOR = ","

/** The screens of the app. Each one can be written as text, to survive the end of the process. */
sealed interface Screen {
    data object Today : Screen
    data object Topics : Screen
    data object Statistics : Screen
    data object Settings : Screen
    data object Disputes : Screen
    data object HiddenTasks : Screen
    data object Import : Screen
    data object Versions : Screen
    data object NewTasks : Screen
    data object Backup : Screen

    /** The list of the parts of a topic. */
    data class Parts(val topic: String) : Screen

    /**
     * [source] is the section to scroll to. With a [part], only its sections are shown.
     * A page opened from a running practice has no button for a new series.
     */
    data class Theory(
        val topic: String,
        val source: String? = null,
        val isFromPractice: Boolean = false,
        val part: String? = null,
    ) : Screen

    /** [session] is different for every start, so an old practice is never shown again. */
    data class Exercise(val session: Long, val request: PracticeRequest) : Screen

    fun toText(): String = when (this) {
        Today -> "today"
        Topics -> "topics"
        Statistics -> "statistics"
        Settings -> "settings"
        Disputes -> "disputes"
        HiddenTasks -> "hidden"
        Import -> "import"
        Versions -> "versions"
        NewTasks -> "newtasks"
        Backup -> "backup"
        is Parts -> join("parts", topic)
        is Theory -> join("theory", topic, source.orEmpty(), isFromPractice.toString(), part.orEmpty())
        is Exercise -> join("exercise", session.toString(), request.toText())
    }
}

/** Gives null for a text that is not a screen, for example one of an older app. */
fun readScreen(text: String): Screen? {
    val parts = text.split(SEPARATOR)

    return when (parts[0]) {
        "today" -> Screen.Today
        "topics" -> Screen.Topics
        "statistics" -> Screen.Statistics
        "settings" -> Screen.Settings
        "disputes" -> Screen.Disputes
        "hidden" -> Screen.HiddenTasks
        "import" -> Screen.Import
        "versions" -> Screen.Versions
        "newtasks" -> Screen.NewTasks
        "backup" -> Screen.Backup
        "parts" -> Screen.Parts(parts[1])
        "theory" -> Screen.Theory(
            topic = parts[1],
            source = parts[2].ifEmpty { null },
            isFromPractice = parts[3].toBoolean(),
            // The text of an older app has no part.
            part = parts.getOrNull(4)?.ifEmpty { null },
        )
        "exercise" -> Screen.Exercise(parts[1].toLong(), readRequest(parts.drop(2)))
        else -> null
    }
}

private fun PracticeRequest.toText(): String = when (this) {
    is PracticeRequest.Daily -> join("daily", size.toString(), isEndless.toString())
    is PracticeRequest.OneTopic -> join("topic", topic, type.orEmpty(), parts.joinToString(PART_SEPARATOR))
    PracticeRequest.Learning -> "learning"
    PracticeRequest.LevelTest -> "leveltest"
    is PracticeRequest.Test -> join("test", kind.id, id)
}

private fun readRequest(parts: List<String>): PracticeRequest = when (parts[0]) {
    "daily" -> PracticeRequest.Daily(parts[1].toInt(), parts[2].toBoolean())
    "learning" -> PracticeRequest.Learning
    "leveltest" -> PracticeRequest.LevelTest
    "test" -> PracticeRequest.Test(TestKind.entries.first { it.id == parts[1] }, parts[2])
    else -> PracticeRequest.OneTopic(
        topic = parts[1],
        type = parts[2].ifEmpty { null },
        // The text of an older app has no parts of a topic.
        parts = parts.getOrElse(3) { "" }.split(PART_SEPARATOR).filter { it.isNotEmpty() }.toSet(),
    )
}

private fun join(vararg parts: String): String = parts.joinToString(SEPARATOR)
