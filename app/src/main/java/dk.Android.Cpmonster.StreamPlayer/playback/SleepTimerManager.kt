package dk.Android.Cpmonster.StreamPlayer.playback

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class SleepTimerManager(private val scope: CoroutineScope) {
    private var timerJob: Job? = null
    
    private val _remainingTimeMillis = MutableStateFlow(0L)
    val remainingTimeMillis = _remainingTimeMillis.asStateFlow()
    
    private val _isActive = MutableStateFlow(false)
    val isActive = _isActive.asStateFlow()

    fun startTimer(durationMillis: Long, onFinished: () -> Unit) {
        stopTimer()
        _isActive.value = true
        _remainingTimeMillis.value = durationMillis
        
        timerJob = scope.launch {
            var remaining = durationMillis
            while (remaining > 0) {
                delay(1000)
                remaining -= 1000
                _remainingTimeMillis.value = remaining.coerceAtLeast(0)
            }
            _isActive.value = false
            onFinished()
        }
    }

    fun stopTimer() {
        timerJob?.cancel()
        timerJob = null
        _isActive.value = false
        _remainingTimeMillis.value = 0
    }
}
