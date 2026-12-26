package app.aced.ui

import app.aced.core.format.formatIds
import kotlin.test.Test
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class TaskTypeTest {
    @Test
    fun `the screens know every format of the core`() {
        for (id in formatIds) {
            val type = assertNotNull(findTaskType(id), "Add \"$id\" to TaskType.kt")

            assertTrue(type.guide.isNotEmpty(), "\"$id\" has no explanation")
        }
    }
}
