package dk.Android.Cpmonster.StreamPlayer.ui.main

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import dk.Android.Cpmonster.StreamPlayer.data.RadioStation
import dk.Android.Cpmonster.StreamPlayer.ui.components.LandscapeNavigationTabs
import dk.Android.Cpmonster.StreamPlayer.ui.components.PlayButton
import dk.Android.Cpmonster.StreamPlayer.ui.components.SettingsMenu
import dk.Android.Cpmonster.StreamPlayer.ui.components.RefreshButton
import dk.Android.Cpmonster.StreamPlayer.ui.components.CastButton
import dk.Android.Cpmonster.StreamPlayer.ui.components.SleepTimerIcon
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
fun LandscapeMainLayout(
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

    Row(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundColor)
            // Outer frame/border effect
            .border(width = 6.dp, color = Color.Black.copy(alpha = 0.2f))
            .border(width = 1.dp, color = Color.White.copy(alpha = 0.05f))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(8.dp)
    ) {
        // --- LEFT TOOLBAR: MAIN CONTROLS ---
        StationGradientCard(
            stationColor = titleColor,
            modifier = Modifier
                .fillMaxHeight()
                .width(104.dp)
                .padding(end = 8.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 4.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Top: Station Selector
                StationSelector(
                    selectedStation = selectedStation,
                    isExpanded = isDropdownExpanded,
                    onToggle = { isDropdownExpanded = it },
                    onSelect = { station -> viewModel.selectStation(station) }
                )

                // Center: TimerWheel
                TimerWheel(
                    timeLeftStr = metadata?.timeLeft ?: "0:00",
                    totalTimeStr = metadata?.totalTime ?: "0:00",
                    color = MetadataValueColor,
                    trackColor = titleColor.copy(alpha = 0.2f),
                    onTimerFinish = viewModel::triggerRefresh
                )

                // Bottom: Play Button
                PlayButton(
                    playWhenReady = playWhenReady,
                    isBuffering = isBuffering,
                    isRetrying = isRetrying,
                    onToggle = {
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
                    }
                )

                playbackError?.let { error ->
                    Text(
                        text = "Error",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
        }

        // --- CENTER CONTENT AREA ---
        Row(
            modifier = Modifier
                .fillMaxHeight()
                .weight(1f)
        ) {
            // Album cover only on the Metadata tab: a full-height square that lines up with
            // the side panels. Queue and History use the whole width (rows have their own covers).
            if (selectedTabIndex == 0) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .aspectRatio(1f, matchHeightConstraintsFirst = true)
                        .padding(end = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    AlbumCoverView(station = selectedStation, modifier = Modifier.fillMaxSize())
                }
            }

            // Dynamic content gets all remaining width
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .weight(1f)
            ) {
                when (selectedTabIndex) {
                    0 -> MetadataView(station = selectedStation, modifier = Modifier.fillMaxSize())
                    1 -> QueueView(station = selectedStation, modifier = Modifier.fillMaxSize())
                    2 -> HistoryView(station = selectedStation, modifier = Modifier.fillMaxSize())
                }
            }
        }

        // --- RIGHT TOOLBAR: NAVIGATION & SETTINGS ---
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .width(52.dp)
                .padding(start = 4.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Top: Settings Menu
                SettingsMenu(
                    selectedStation = selectedStation,
                    iconColor = titleColor
                )

                // Center: Navigation Tabs (Vertical)
                LandscapeNavigationTabs(
                    selectedTabIndex = selectedTabIndex,
                    onTabSelected = { viewModel.saveTabIndex(it) }
                )

                RefreshButton(titleColor, viewModel)
                CastButton(tint = titleColor)

                SleepTimerIcon(
                    mediaControllerManager = mediaControllerManager,
                    activeColor = titleColor
                )
            }
        }
    }
}