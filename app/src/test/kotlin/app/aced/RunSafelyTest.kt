package app.aced

import java.io.IOException
import kotlin.test.Test
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class RunSafelyTest {
    @Test
    fun `it says if the action has worked`() = runBlocking<Unit> {
        assertTrue(runSafely("Test") {})
        assertFalse(runSafely("Test") { throw IOException("no space") })
    }

    @Test
    fun `a cancelled action is not a failure`() = runBlocking<Unit> {
        assertFailsWith<CancellationException> {
            runSafely("Test") { throw CancellationException("stopped") }
        }
    }
}
