package app.aced.core.content

import kotlin.test.Test
import kotlin.test.assertEquals

class BookPlaceTest {
    private val module = checkNotNull(bankModules.find("b2-first"))

    @Test
    fun `a source names the book and the unit or the page`() {
        val unit = BookPlace("English Grammar in Use, 5th edition", "Raymond Murphy", unit = "53A", page = null)
        val page = module.findPlace("destination-b2:p198")

        assertEquals(unit, module.findPlace("murphy5:53A"))
        assertEquals("198", page.page)
        assertEquals(null, page.unit)
    }

    @Test
    fun `the number of a section is not shown`() {
        assertEquals(module.findPlace("murphy5:53A"), module.findPlace("murphy5:53A#2"))
        assertEquals(module.findPlace("destination-b2:p198"), module.findPlace("destination-b2:p198#3"))
    }

    @Test
    fun `an unknown book is shown by its id`() {
        assertEquals(BookPlace("other-book", null, unit = "7", page = null), module.findPlace("other-book:7"))
    }
}
