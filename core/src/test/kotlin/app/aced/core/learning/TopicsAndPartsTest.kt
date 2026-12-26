package app.aced.core.learning

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class TopicsAndPartsTest {
    private val saved = TopicsAndParts(setOf("a", "b"), setOf(PartKey("a", "book:p34#2"), PartKey("c", "book:1")))

    @Test
    fun `topics and parts are saved as lines`() {
        assertEquals("a\nb\na book:p34#2\nc book:1", saved.toText())
        assertEquals(saved, readTopicsAndParts(saved.toText()))
    }

    @Test
    fun `without a text there is nothing`() {
        assertTrue(readTopicsAndParts(null).isEmpty)
        assertTrue(readTopicsAndParts("\n").isEmpty)
    }
}
