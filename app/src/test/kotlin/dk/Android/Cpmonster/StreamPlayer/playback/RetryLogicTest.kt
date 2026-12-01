package dk.Android.Cpmonster.StreamPlayer.playback

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class RetryLogicTest {

    @Test
    fun `test job cancellation stops further execution`() = runTest {
        var executionCount = 0
        var isRetrying = true
        
        val retryJob = launch {
            while (isRetrying) {
                delay(1000)
                executionCount++
            }
        }

        // Simulate wait
        delay(500)
        
        // User clicks stop
        retryJob.cancel()
        isRetrying = false
        
        // Wait more to see if it increments
        delay(2000)
        
        assertFalse("Job should be cancelled", retryJob.isActive)
        assertTrue("Execution should not have happened", executionCount == 0)
    }
}
