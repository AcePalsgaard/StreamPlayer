package dk.Android.Cpmonster.StreamPlayer.ui.logic

import dk.Android.Cpmonster.StreamPlayer.util.StreamLog
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dk.Android.Cpmonster.StreamPlayer.data.NowPlayingMetadata
import dk.Android.Cpmonster.StreamPlayer.data.QueueItem
import dk.Android.Cpmonster.StreamPlayer.data.RadioStation
import dk.Android.Cpmonster.StreamPlayer.data.SettingsManager
import dk.Android.Cpmonster.StreamPlayer.data.StationDataFetcher
import dk.Android.Cpmonster.StreamPlayer.data.sampleStations
import dk.Android.Cpmonster.StreamPlayer.util.TimeUtils
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.seconds

class StationViewModel(
    private val settingsManager: SettingsManager,
    private val fetcher: StationDataFetcher = StationDataFetcher(),
) : ViewModel() {

    private var pollingJob: Job? = null

    private val _selectedStation = MutableStateFlow<RadioStation?>(null)
    val selectedStation: StateFlow<RadioStation?> = _selectedStation.asStateFlow()

    private val _metadata = MutableStateFlow<NowPlayingMetadata?>(null)
    val metadata: StateFlow<NowPlayingMetadata?> = _metadata.asStateFlow()

    private val _queue = MutableStateFlow<List<QueueItem>>(emptyList())
    val queue: StateFlow<List<QueueItem>> = _queue.asStateFlow()

    private val _history = MutableStateFlow<List<QueueItem>>(emptyList())
    val history: StateFlow<List<QueueItem>> = _history.asStateFlow()

    val lastTabIndex: StateFlow<Int> = settingsManager.lastTabIndex
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    init {
        viewModelScope.launch {
            val savedId = settingsManager.lastStationId.first()
            val initialStation = if (savedId != null) {
                sampleStations.find { it.id == savedId } ?: sampleStations.first()
            } else {
                sampleStations.first()
            }
            _selectedStation.value = initialStation
            startDataPolling()
        }
    }

    fun selectStation(station: RadioStation) {
        _selectedStation.value = station
        _metadata.value = null // Clear old metadata immediately
        saveStationId(station.id)
        startDataPolling()
    }

    fun saveTabIndex(index: Int) {
        viewModelScope.launch {
            settingsManager.saveLastTabIndex(index)
        }
    }

    fun saveStationId(id: Int) {
        viewModelScope.launch {
            settingsManager.saveLastStationId(id)
        }
    }

    fun triggerRefresh() {
        startDataPolling()
    }

    private fun startDataPolling() {
        val station = _selectedStation.value ?: return
        pollingJob?.cancel()
        pollingJob = viewModelScope.launch {
            while (true) {
                val metadata = refreshData(station)
                
                // Calculate next delay based on track remaining time
                val remainingSeconds = TimeUtils.parseTimeToSeconds(metadata?.timeLeft)
                
                // If track is finished or data is missing, poll more frequently (5-10s)
                // Otherwise, wait for the track to finish + 5s buffer
                val delaySeconds = if (remainingSeconds <= 0) {
                    10 
                } else {
                    (remainingSeconds + 5)
                }.coerceIn(5, 600)
                
                delay(delaySeconds.seconds)
            }
        }
    }

    private suspend fun refreshData(station: RadioStation): NowPlayingMetadata? {
        return try {
            val response = fetcher.fetchMetadata(station, caller = "ViewModel")
            _metadata.value = response.nowPlaying
            _queue.value = response.queue
            _history.value = response.history
            response.nowPlaying
        } catch (e: Exception) {
            StreamLog.e("StationViewModel", "Error refreshing data", e)
            null
        }
    }

    companion object {
        fun provideFactory(settingsManager: SettingsManager): androidx.lifecycle.ViewModelProvider.Factory =
            object : androidx.lifecycle.ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return StationViewModel(settingsManager) as T
                }
            }
    }
}
