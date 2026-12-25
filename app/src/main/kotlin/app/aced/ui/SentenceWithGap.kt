package app.aced.ui

import app.aced.core.format.PromptPart

// A full stop with what closes after it, or a new line.
private val SENTENCE_END = Regex("""[.!?…]["'’”)]*\s+|\n\s*""")

/** The sentence of a long text that has the current gap, for lists where the whole text is too much. */
fun sentenceWithGap(parts: List<PromptPart>): List<PromptPart> {
    val gap = parts.indexOf(PromptPart.Gap)

    if (gap < 0) return parts

    val before = sentenceStart(parts.subList(0, gap))
    val after = sentenceEnd(parts.subList(gap + 1, parts.size))

    return before + PromptPart.Gap + after
}

/** The end of [parts] from the last end of a sentence. */
private fun sentenceStart(parts: List<PromptPart>): List<PromptPart> {
    val kept = mutableListOf<PromptPart>()

    for (part in parts.asReversed()) {
        val end = (part as? PromptPart.Words)?.let { SENTENCE_END.findAll(it.text).lastOrNull() }

        if (end == null) {
            kept.add(0, part)
            continue
        }

        val rest = part.text.substring(end.range.last + 1)
        kept.add(0, PromptPart.Words(rest))
        break
    }

    return kept
}

/** The start of [parts] up to the first end of a sentence. */
private fun sentenceEnd(parts: List<PromptPart>): List<PromptPart> {
    val kept = mutableListOf<PromptPart>()

    for (part in parts) {
        val end = (part as? PromptPart.Words)?.let { SENTENCE_END.find(it.text) }

        if (end == null) {
            kept += part
            continue
        }

        val start = part.text.substring(0, end.range.last + 1)
        kept += PromptPart.Words(start.trimEnd())
        break
    }

    return kept
}
