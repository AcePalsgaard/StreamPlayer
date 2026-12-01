package dk.Android.Cpmonster.StreamPlayer.ui.main

import android.content.res.Configuration
import dk.Android.Cpmonster.StreamPlayer.util.StreamLog
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalConfiguration
import androidx.lifecycle.viewmodel.compose.viewModel
import dk.Android.Cpmonster.StreamPlayer.data.SettingsManager
import dk.Android.Cpmonster.StreamPlayer.data.sampleStations
import dk.Android.Cpmonster.StreamPlayer.ui.logic.MediaControllerManager
import dk.Android.Cpmonster.StreamPlayer.ui.logic.StationViewModel
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds

@Composable
fun MainScreen(
    settingsManager: SettingsManager,
    mediaControllerManager: MediaControllerManager,
) {
    val stationViewModel: StationViewModel = viewModel(
        factory = StationViewModel.provideFactory(settingsManager),
    )
    val metadata by stationViewModel.metadata.collectAsState()
    val selectedStation by stationViewModel.selectedStation.collectAsState()
    val isPlaying by mediaControllerManager.isPlaying.collectAsState()
    val currentMediaId by mediaControllerManager.currentMediaId.collectAsState()

    if (selectedStation == null) {
        return
    }
    
    val station = selectedStation!!

    // 0. Sync back from notification if changed externally
    LaunchedEffect(currentMediaId) {
        // Debounce: Wait for state to settle, especially on high-latency networks (5G)
        delay(500.milliseconds)

        if (mediaControllerManager.isIgnoringExternalChanges()) {
            StreamLog.d("MainScreen", "[SYNC] Ignoring external transition to $currentMediaId (App lock active)")
            return@LaunchedEffect
        }

        // The player's item id is the station mediaId (e.g. "station_sst"); a raw URL only briefly.
        val foundStation = sampleStations.find { it.mediaId == currentMediaId || it.streamUrl == currentMediaId }
        if (foundStation != null && (foundStation.id != station.id)) {
            StreamLog.d("MainScreen", "[SYNC] External transition detected: ${foundStation.name}. Updating App UI.")
            stationViewModel.selectStation(foundStation)
        }
    }

    // 2. Switch stream when station changes (Sync even if stopped to update notification).
    // The first sync after the screen opens follows the player instead of overwriting it: the saved
    // station may be stale if the station was switched from the notification while the app was closed.
    var isFirstSync by remember { mutableStateOf(true) }
    LaunchedEffect(station) {
        mediaControllerManager.setMediaItem(
            url = station.streamUrl,
            title = metadata?.track ?: station.name,
            artist = metadata?.artist ?: "",
            album = metadata?.album ?: "",
            artworkUri = metadata?.coverUrl,
            playImmediately = isPlaying,
            adoptPlayingStation = isFirstSync,
            onAdopt = { playing -> stationViewModel.selectStation(playing) },
        )
        isFirstSync = false
    }

    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE

    if (isLandscape) {
        LandscapeMainLayout(
            mediaControllerManager = mediaControllerManager,
            viewModel = stationViewModel,
            station = station
        )
    } else {
        PortraitMainLayout(
            mediaControllerManager = mediaControllerManager,
            viewModel = stationViewModel,
            station = station
        )
    }
}
