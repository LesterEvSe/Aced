package app.aced.core.format

/** A piece of a prompt or of a text. A screen shows the pieces one after another. */
sealed interface PromptPart {
    data class Words(val text: String) : PromptPart

    /** The place for the answer. */
    data object Gap : PromptPart

    /** A gap of another task in the same text, shown as "(2) ____". */
    data class OtherGap(val number: Int) : PromptPart

    /** Marked words that the user must replace. */
    data class Mistake(val text: String) : PromptPart
}

private val PROMPT_MARK = Regex("""$GAP|\[\[(.+?)]]""")

/** Android needs the "\}": without it the app crashes, although the tests on the computer pass. */
private val TEXT_MARK = Regex("""\{\{(\d{1,9})\}\}""")

internal fun splitPrompt(prompt: String): List<PromptPart> = split(prompt, PROMPT_MARK) { mark ->
    if (mark.value == GAP) PromptPart.Gap else PromptPart.Mistake(mark.groupValues[1])
}

/** [current] is the number of the gap that the user fills now. */
internal fun splitText(text: String, current: Int): List<PromptPart> = split(text, TEXT_MARK) { mark ->
    val number = mark.groupValues[1].toInt()

    if (number == current) PromptPart.Gap else PromptPart.OtherGap(number)
}

private fun split(text: String, marks: Regex, read: (MatchResult) -> PromptPart): List<PromptPart> {
    val parts = mutableListOf<PromptPart>()
    var start = 0

    for (mark in marks.findAll(text)) {
        parts += PromptPart.Words(text.substring(start, mark.range.first))
        parts += read(mark)
        start = mark.range.last + 1
    }

    parts += PromptPart.Words(text.substring(start))

    return parts.filter { it != PromptPart.Words("") }
}
