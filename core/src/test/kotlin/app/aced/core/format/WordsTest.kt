package app.aced.core.format

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class WordsTest {
    @Test
    fun `the examples of the plan`() {
        assertEquals(5, countWords("didn't mean to crash"))
        assertEquals(2, countWords("can't stand"))
        assertEquals(2, countWords("Jim's room"))
        assertEquals(3, countWords("it's been"))
    }

    @Test
    fun `contractions are two words`() {
        assertEquals(2, countWords("won't"))
        assertEquals(2, countWords("I'd"))
        assertEquals(2, countWords("They're"))
        assertEquals(2, countWords("let's"))
        assertEquals(2, countWords("There's"))
        assertEquals(1, countWords("cannot"))
        assertEquals(1, countWords("CAN’T"))
    }

    @Test
    fun `spaces and punctuation are not words`() {
        assertEquals(0, countWords("  "))
        assertEquals(3, countWords("  used   to\u00A0go. "))
        assertEquals(2, countWords("yes - no"))
        assertEquals(3, countWords("it’s been"))
        assertEquals(2, countWords("students' books"))
    }

    @Test
    fun `the key word must be a whole word and unchanged`() {
        assertTrue(hasWord("Looking forward, to seeing", "FORWARD"))
        assertFalse(hasWord("looking forwards to seeing", "FORWARD"))
        assertFalse(hasWord("haven't seen", "HAVE"))
        assertFalse(hasWord("straightforward to see", "FORWARD"))
    }
}
