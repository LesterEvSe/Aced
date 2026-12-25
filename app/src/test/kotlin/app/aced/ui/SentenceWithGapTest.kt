package app.aced.ui

import app.aced.core.format.PromptPart
import app.aced.core.format.PromptPart.Gap
import app.aced.core.format.PromptPart.OtherGap
import app.aced.core.format.PromptPart.Words
import kotlin.test.Test
import kotlin.test.assertEquals

class SentenceWithGapTest {
    @Test
    fun `only the sentence with the gap stays`() {
        val text = listOf<PromptPart>(
            Words("The cat sat down. Then it tried "),
            OtherGap(1),
            Words(" and "),
            Gap,
            Words(" again. The dog slept."),
        )
        val expected = listOf(Words("Then it tried "), OtherGap(1), Words(" and "), Gap, Words(" again."))

        assertEquals(expected, sentenceWithGap(text))
    }

    @Test
    fun `a text of one sentence stays whole`() {
        val text = listOf(Words("I like "), Gap, Words(" tea"))

        assertEquals(text, sentenceWithGap(text))
    }
}
