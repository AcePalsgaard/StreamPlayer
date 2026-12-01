package dk.Android.Cpmonster.StreamPlayer.playback

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class RetryManagerTest {

    @Test
    fun `test exponential backoff timing and cap`() = runTest {
        var retryExecuted = false
        val manager = RetryManager(
            scope = this,
            onRetry = { retryExecuted = true },
            onStateChanged = {}
        )

        manager.scheduleRetry()
        assertTrue(manager.isRetrying)
        
        // Retry #1: 2^1 * 1000 = 2000ms
        advanceTimeBy(1900)
        assertFalse(retryExecuted)
        advanceTimeBy(101) // Total 2001ms
        assertTrue(retryExecuted)
        
        retryExecuted = false
        // Skip ahead to test capping (e.g., after 5 retries, 2^5 = 32s -> should cap at 30s)
        repeat(4) { manager.scheduleRetry() } 
        
        manager.scheduleRetry() // This should be retry #6, 2^6 = 64s -> capped at 30s
        
        advanceTimeBy(29000)
        assertFalse(retryExecuted)
        advanceTimeBy(1001) // Total 30001ms
        assertTrue(retryExecuted)
    }

    @Test
    fun `test triggerRetry executes immediately`() = runTest {
        var retryExecuted = false
        val manager = RetryManager(
            scope = this,
            onRetry = { retryExecuted = true },
            onStateChanged = {}
        )

        manager.scheduleRetry()
        assertFalse(retryExecuted)
        
        manager.triggerRetry()
        assertTrue(retryExecuted)
    }


    @Test
    fun `test reset stops retries`() = runTest {
        var retryExecuted = false
        val manager = RetryManager(
            scope = this,
            onRetry = { retryExecuted = true },
            onStateChanged = {}
        )

        manager.scheduleRetry()
        manager.reset()
        
        advanceTimeBy(10000)
        assertFalse(retryExecuted)
        assertFalse(manager.isRetrying)
    }
}
