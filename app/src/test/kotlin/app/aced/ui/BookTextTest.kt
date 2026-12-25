package app.aced.ui

import kotlin.test.Test
import kotlin.test.assertEquals

class BookTextTest {
    @Test
    fun `text between two marks is the highlighted form`() {
        val expected = listOf(
            TextPiece("to sing", PieceKind.KEY),
            TextPiece(" is what I like"),
        )

        assertEquals(expected, splitMarks("**to sing** is what I like"))
    }

    @Test
    fun `a highlight has no place where a line can break`() {
        val kept = keepTogether("to be -ing")

        assertEquals("to\u00A0be\u00A0-\u2060ing", kept)
    }
}
