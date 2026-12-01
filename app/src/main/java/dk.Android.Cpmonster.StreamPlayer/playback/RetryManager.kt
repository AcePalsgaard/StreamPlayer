package dk.Android.Cpmonster.StreamPlayer.playback

import dk.Android.Cpmonster.StreamPlayer.util.StreamLog
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.pow
import kotlin.time.Duration.Companion.milliseconds

class RetryManager(
    private val scope: CoroutineScope,
    private val onRetry: () -> Unit,
    private val onStateChanged: (Boolean) -> Unit
) {
    private var retryCount = 0
    private var retryJob: Job? = null
    
    var isRetrying: Boolean = false
        private set(value) {
            if (field != value) {
                field = value
                onStateChanged(value)
            }
        }

    fun scheduleRetry() {
        isRetrying = true
        retryCount++
        
        // Exponential backoff capped at 30 seconds
        val rawDelayMs = (2.0.pow(retryCount.toDouble()) * 1000).toLong()
        val delayMs = rawDelayMs.coerceAtMost(30000L)
        
        StreamLog.i("RetryManager", "Scheduling retry #$retryCount in ${delayMs}ms (capped at 30s)")

        retryJob?.cancel()
        retryJob = scope.launch {
            delay(delayMs.milliseconds)
            executeRetry()
        }
    }

    fun triggerRetry() {
        StreamLog.i("RetryManager", "Manual retry triggered.")
        retryJob?.cancel()
        executeRetry()
    }

    fun reset() {
        StreamLog.i("RetryManager", "Resetting retry state.")
        retryJob?.cancel()
        retryCount = 0
        isRetrying = false
    }

    private fun executeRetry() {
        StreamLog.i("RetryManager", "Executing retry.")
        onRetry()
    }
    
    fun onPlaybackStarted() {
        if (isRetrying) {
            StreamLog.i("RetryManager", "Playback started, resetting retries.")
            reset()
        }
    }
}
