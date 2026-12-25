package app.aced.ui

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

private const val FIRST = 2
private const val SCREEN = 1000

/** Two sections with a very different length of text. */
private val weights = listOf(100, 300)

private val page = PartText("page", listOf(0, 1))
private val first = PartText("first", listOf(0))
private val second = PartText("second", listOf(1))

class ReadingProgressTest {
    @Test
    fun `nothing is known while only the header is shown`() {
        val shown = listOf(ShownItem(0, 0, 600), ShownItem(1, 600, 400))

        assertNull(percentOf(page, shown))
    }

    @Test
    fun `a section counts by the length of its text`() {
        val shown = listOf(ShownItem(2, 0, 500), ShownItem(3, 500, 1000))

        // The first section and half of the second one: 100 + 150 of 400.
        assertEquals(62, percentOf(page, shown))
        assertEquals(100, percentOf(first, shown))
        assertEquals(50, percentOf(second, shown))
    }

    @Test
    fun `the end of the last section is 100 percent`() {
        assertEquals(99, percentOf(page, listOf(ShownItem(3, -999, 2000))))
        assertEquals(100, percentOf(page, listOf(ShownItem(3, -1000, 2000))))
    }

    @Test
    fun `a page that fits on one screen is read at once`() {
        val shown = listOf(
            ShownItem(0, 0, 100),
            ShownItem(1, 100, 100),
            ShownItem(2, 200, 100),
            ShownItem(3, 300, 100),
            ShownItem(4, 400, 100),
        )

        assertEquals(100, percentOf(page, shown))
    }

    @Test
    fun `a part that is not on the screen is left as it is`() {
        val shown = listOf(ShownItem(3, 0, 2000))

        assertNull(percentOf(first, shown))
    }

    @Test
    fun `the page percent is made of the percents of its parts`() {
        val parts = listOf(first, second)

        assertEquals(25, pagePercent(parts, mapOf("first" to 100), weights))
        assertEquals(100, pagePercent(parts, mapOf("first" to 100, "second" to 100), weights))
        assertEquals(0, pagePercent(emptyList(), emptyMap(), weights))
    }

    @Test
    fun `the page opens where the user stopped`() {
        val parts = listOf(first, second)

        assertEquals(ReadPlace(0, 0.4), stoppedAt(parts, mapOf("first" to 40), weights))
        assertEquals(ReadPlace(1), stoppedAt(parts, mapOf("first" to 100), weights))
        assertEquals(ReadPlace(1, 0.5), stoppedAt(parts, mapOf("first" to 100, "second" to 50), weights))
    }

    @Test
    fun `a page that is new or finished opens at the top`() {
        val parts = listOf(first, second)

        assertNull(stoppedAt(parts, emptyMap(), weights))
        assertNull(stoppedAt(parts, mapOf("first" to 100, "second" to 100), weights))
    }

    private fun percentOf(part: PartText, shown: List<ShownItem>): Int? =
        partPercent(part, shown, SCREEN, weights, FIRST)
}
