package app.aced.ui

import kotlin.test.Test
import kotlin.test.assertEquals

class SolvedColorTest {
    @Test
    fun `every level of the calendar has its colour`() {
        assertEquals(Colors.noTasks, solvedColor(0))
        assertEquals(Colors.fewTasks, solvedColor(1))
        assertEquals(Colors.fewTasks, solvedColor(9))
        assertEquals(Colors.someTasks, solvedColor(10))
        assertEquals(Colors.someTasks, solvedColor(29))
        assertEquals(Colors.manyTasks, solvedColor(30))
        assertEquals(Colors.manyTasks, solvedColor(59))
        assertEquals(Colors.mostTasks, solvedColor(60))
    }
}
