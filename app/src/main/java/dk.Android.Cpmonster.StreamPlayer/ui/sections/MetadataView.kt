package dk.Android.Cpmonster.StreamPlayer.ui.sections

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.core.graphics.toColorInt
import androidx.lifecycle.viewmodel.compose.viewModel
import dk.Android.Cpmonster.StreamPlayer.data.RadioStation
import dk.Android.Cpmonster.StreamPlayer.ui.components.StationGradientCard
import dk.Android.Cpmonster.StreamPlayer.ui.logic.StationViewModel
import dk.Android.Cpmonster.StreamPlayer.ui.theme.MetadataLabelColor
import dk.Android.Cpmonster.StreamPlayer.ui.theme.MetadataValueColor

@Composable
fun MetadataView(
    station: RadioStation,
    modifier: Modifier = Modifier,
    viewModel: StationViewModel = viewModel()
) {
    val metadata by viewModel.metadata.collectAsState()
    val titleColor = Color(station.titleHex.toColorInt())

    StationGradientCard(
        stationColor = titleColor,
        modifier = modifier
    ) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.Start,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Track Title
            MetadataField(
                title = "Track",
                value = metadata?.track ?: "Unknown Track"
            )

            // Artist Name
            MetadataField(
                title = "Artist",
                value = metadata?.artist ?: "Unknown Artist",
            )

            // Album Name
            MetadataField(
                title = "Album",
                value = metadata?.album ?: "Unknown Album",
            )

            // Total Duration (excluding remaining time)
            MetadataField(
                title = "Duration",
                value = metadata?.totalTime ?: "--:--",
            )
        }
    }
}

@Composable
private fun MetadataField(
    title: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = title.uppercase(),
            style = MaterialTheme.typography.labelMedium,
            color = MetadataLabelColor
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            color = MetadataValueColor,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
    }
}