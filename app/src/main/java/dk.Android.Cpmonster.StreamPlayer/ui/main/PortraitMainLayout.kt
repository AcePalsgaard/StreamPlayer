package dk.Android.Cpmonster.StreamPlayer.ui.main

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.core.graphics.toColorInt
import dk.Android.Cpmonster.StreamPlayer.data.NowPlayingMetadata
import dk.Android.Cpmonster.StreamPlayer.data.RadioStation
import dk.Android.Cpmonster.StreamPlayer.ui.components.PlayButton
import dk.Android.Cpmonster.StreamPlayer.ui.components.SettingsMenu
import dk.Android.Cpmonster.StreamPlayer.ui.components.RefreshButton
import dk.Android.Cpmonster.StreamPlayer.ui.components.CastButton
import dk.Android.Cpmonster.StreamPlayer.ui.components.SleepTimerIcon
import dk.Android.Cpmonster.StreamPlayer.ui.components.SpreadNavigationTabs
import dk.Android.Cpmonster.StreamPlayer.ui.components.StationGradientCard
import dk.Android.Cpmonster.StreamPlayer.ui.components.StationSelector
import dk.Android.Cpmonster.StreamPlayer.ui.components.TimerWheel
import dk.Android.Cpmonster.StreamPlayer.ui.logic.MediaControllerManager
import dk.Android.Cpmonster.StreamPlayer.ui.logic.StationViewModel
import dk.Android.Cpmonster.StreamPlayer.ui.sections.AlbumCoverView
import dk.Android.Cpmonster.StreamPlayer.ui.sections.HistoryView
import dk.Android.Cpmonster.StreamPlayer.ui.sections.MetadataView
import dk.Android.Cpmonster.StreamPlayer.ui.sections.QueueView
import dk.Android.Cpmonster.StreamPlayer.ui.theme.MetadataValueColor

@Composable
fun PortraitMainLayout(
    mediaControllerManager: MediaControllerManager,
    viewModel: StationViewModel,
    station: RadioStation
) {
    val selectedStation = station
    val metadata by viewModel.metadata.collectAsState()
    val selectedTabIndex by viewModel.lastTabIndex.collectAsState()

    val isBuffering by mediaControllerManager.isBuffering.collectAsState()
    val playWhenReady by mediaControllerManager.playWhenReady.collectAsState()
    val isRetrying by mediaControllerManager.isRetrying.collectAsState()
    val playbackError by mediaControllerManager.playbackError.collectAsState()
    var isDropdownExpanded by remember { mutableStateOf(value = false) }

    val backgroundColor = Color(selectedStation.bgHex.toColorInt())
    val titleColor = Color(selectedStation.titleHex.toColorInt())

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundColor)
            // Outer frame/border effect
            .border(width = 6.dp, color = Color.Black.copy(alpha = 0.2f))
            .border(width = 1.dp, color = Color.White.copy(alpha = 0.05f))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 16.dp)
    ) {
        // Top Toolbar with Burger Menu and Navigation Tabs
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            SettingsMenu(
                selectedStation = selectedStation,
                iconColor = titleColor
            )

            SpreadNavigationTabs(
                selectedTabIndex = selectedTabIndex,
                onTabSelected = { viewModel.saveTabIndex(it) },
                modifier = Modifier.weight(1f)
            )

            RefreshButton(titleColor, viewModel)
            CastButton(tint = titleColor)

            SleepTimerIcon(
                mediaControllerManager = mediaControllerManager,
                activeColor = titleColor
            )
        }

        PortraitTopSection(
            station = selectedStation,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(vertical = 8.dp)
        )

        PortraitMiddleSection(
            station = selectedStation,
            selectedTabIndex = selectedTabIndex,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1.2f)
                .padding(vertical = 8.dp)
        )

        PortraitBottomToolbar(
            selectedStation = selectedStation,
            isDropdownExpanded = isDropdownExpanded,
            onToggleDropdown = { isDropdownExpanded = it },
            onSelectStation = { station -> viewModel.selectStation(station) },
            metadata = metadata,
            titleColor = titleColor,
            playWhenReady = playWhenReady,
            isBuffering = isBuffering,
            isRetrying = isRetrying,
            onTogglePlay = {
                if (playWhenReady || isRetrying || isBuffering) {
                    mediaControllerManager.togglePlayPause()
                } else {
                    mediaControllerManager.setMediaItem(
                        url = selectedStation.streamUrl,
                        title = metadata?.track ?: selectedStation.name,
                        artist = metadata?.artist ?: "",
                        album = metadata?.album ?: "",
                        artworkUri = metadata?.coverUrl
                    )
                }
            },
            onTimerFinish = { viewModel.triggerRefresh() },
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 16.dp)
        )

        playbackError?.let { error ->
            Text(
                text = error,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
        }
    }
}

@Composable
fun PortraitTopSection(station: RadioStation, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        AlbumCoverView(station = station)
    }
}

@Composable
fun PortraitMiddleSection(
    station: RadioStation,
    selectedTabIndex: Int,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier) {
        when (selectedTabIndex) {
            0 -> MetadataView(station = station, modifier = Modifier.fillMaxSize())
            1 -> QueueView(station = station, modifier = Modifier.fillMaxSize())
            2 -> HistoryView(station = station, modifier = Modifier.fillMaxSize())
        }
    }
}

@Composable
fun PortraitBottomToolbar(
    selectedStation: RadioStation,
    isDropdownExpanded: Boolean,
    onToggleDropdown: (Boolean) -> Unit,
    onSelectStation: (RadioStation) -> Unit,
    metadata: NowPlayingMetadata?,
    titleColor: Color,
    playWhenReady: Boolean,
    onTogglePlay: () -> Unit,
    onTimerFinish: () -> Unit,
    modifier: Modifier = Modifier,
    isBuffering: Boolean = false,
    isRetrying: Boolean = false
) {
    StationGradientCard(
        stationColor = titleColor,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            StationSelector(
                selectedStation = selectedStation,
                isExpanded = isDropdownExpanded,
                onToggle = onToggleDropdown,
                onSelect = onSelectStation
            )

            TimerWheel(
                timeLeftStr = metadata?.timeLeft ?: "0:00",
                totalTimeStr = metadata?.totalTime ?: "0:00",
                color = MetadataValueColor,
                trackColor = titleColor.copy(alpha = 0.2f),
                onTimerFinish = onTimerFinish
            )

            PlayButton(
                playWhenReady = playWhenReady,
                isBuffering = isBuffering,
                isRetrying = isRetrying,
                onToggle = onTogglePlay
            )
        }
    }
}