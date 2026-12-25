package app.aced.ui

import app.aced.R

/** One rule of a format with an invented example. */
data class GuideBlock(
    /** Null for the main rule of a format. */
    val title: Int?,
    val text: Int,
    /** "**" marks words that are marked in a task. */
    val example: Int,
    val answer: Int,
    /** What an example has besides its sentence: options, a hint or a second sentence. */
    val before: Int? = null,
    val after: Int? = null,
)

private val choiceInText = GuideBlock(
    title = R.string.guide_text_title,
    text = R.string.guide_text_choice,
    example = R.string.guide_text_choice_example,
    after = R.string.guide_text_choice_options,
    answer = R.string.guide_text_choice_answer,
)

private val choiceGuide = listOf(
    GuideBlock(
        title = null,
        text = R.string.guide_choice,
        example = R.string.guide_choice_example,
        after = R.string.guide_choice_options,
        answer = R.string.guide_choice_answer,
    ),
    choiceInText,
)

private val gapGuide = listOf(
    GuideBlock(
        title = null,
        text = R.string.guide_gap,
        example = R.string.guide_gap_example,
        answer = R.string.guide_gap_answer,
    ),
    GuideBlock(
        title = R.string.guide_brackets_title,
        text = R.string.guide_brackets,
        example = R.string.guide_brackets_example,
        answer = R.string.guide_brackets_answer,
    ),
    GuideBlock(
        title = R.string.title_mistake,
        text = R.string.guide_marked,
        example = R.string.guide_marked_example,
        answer = R.string.guide_marked_answer,
    ),
    GuideBlock(
        title = R.string.guide_text_title,
        text = R.string.guide_text_gap,
        example = R.string.guide_text_gap_example,
        after = R.string.guide_text_gap_hint,
        answer = R.string.guide_text_gap_answer,
    ),
)

private val keyWordGuide = listOf(
    GuideBlock(
        title = null,
        text = R.string.guide_kwt,
        before = R.string.guide_kwt_first,
        example = R.string.guide_kwt_example,
        answer = R.string.guide_kwt_answer,
    ),
)

/** Empty for a format that has no explanation. */
fun guideBlocks(type: String): List<GuideBlock> = when (type) {
    "choice" -> choiceGuide
    "gap" -> gapGuide
    "kwt" -> keyWordGuide
    else -> emptyList()
}
