package app.aced.ui

// Where the user is in a theory page. A section counts by the length of its text.

/** An item of the lazy list that is on the screen. [offset] is from the top of the viewport, in pixels. */
data class ShownItem(val index: Int, val offset: Int, val size: Int)

/** A part of the topic on a page. [sections] are the numbers of its sections on this page, from 0. */
data class PartText(val id: String, val sections: List<Int>)

/** Where a page opens. With a [share], that much of the section stands above the bottom of the screen. */
data class ReadPlace(val section: Int, val share: Double? = null)

fun isOnScreen(part: PartText, shown: List<ShownItem>, viewportEnd: Int, firstSection: Int): Boolean =
    findVisible(shown, viewportEnd).any { it.index - firstSection in part.sections }

/**
 * The percent of a part above the bottom of the screen: 0 for a part below the screen, 100 only at the
 * end of its last section. Null if the part has no text or nothing is on the screen yet.
 * The sections are the items from [firstSection] on, one for each of the [weights].
 */
fun partPercent(
    part: PartText,
    shown: List<ShownItem>,
    viewportEnd: Int,
    weights: List<Int>,
    firstSection: Int,
): Int? {
    val last = findVisible(shown, viewportEnd).lastOrNull() ?: return null
    val total = part.sections.sumOf { weights[it] }

    if (total == 0) return null

    val edge = last.index - firstSection
    val height = (viewportEnd - last.offset).toDouble()
    val share = (height / last.size).coerceAtMost(1.0)

    var read = 0.0

    for (section in part.sections) {
        if (section < edge) {
            read += weights[section]
        }

        if (section == edge) {
            read += weights[section] * share
        }
    }

    return (read * 100 / total).toInt()
}

private fun findVisible(shown: List<ShownItem>, viewportEnd: Int): List<ShownItem> =
    shown.filter { it.offset < viewportEnd && it.offset + it.size > 0 }

/** Where the user stopped. Null if the page opens at the top: the user is at the start or the end. */
fun stoppedAt(parts: List<PartText>, percents: Map<String, Int>, weights: List<Int>): ReadPlace? {
    val unfinished = parts.indexOfFirst { it.sections.isNotEmpty() && (percents[it.id] ?: 0) < 100 }

    if (unfinished < 0) return null

    val part = parts[unfinished]
    val percent = percents[part.id] ?: 0

    // A part that is not started stands at the top of the screen.
    if (percent == 0) {
        return if (unfinished == 0) null else ReadPlace(part.sections.first())
    }

    val total = part.sections.sumOf { weights[it] }
    val target = total * percent / 100.0
    var before = 0

    for (section in part.sections) {
        val weight = weights[section]

        if (weight > 0 && before + weight >= target) {
            return ReadPlace(section, (target - before) / weight)
        }

        before += weight
    }

    return null
}
