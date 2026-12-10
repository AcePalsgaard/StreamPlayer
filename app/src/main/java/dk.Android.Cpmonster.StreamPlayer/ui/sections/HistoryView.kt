package dk.Android.Cpmonster.StreamPlayer.ui.sections

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.graphics.toColorInt
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import dk.Android.Cpmonster.StreamPlayer.data.RadioStation
import dk.Android.Cpmonster.StreamPlayer.data.QueueItem
import dk.Android.Cpmonster.StreamPlayer.ui.components.StationGradientCard
import dk.Android.Cpmonster.StreamPlayer.ui.logic.StationViewModel
import dk.Android.Cpmonster.StreamPlayer.ui.theme.MetadataLabelColor
import dk.Android.Cpmonster.StreamPlayer.ui.theme.MetadataValueColor

@Composable
fun HistoryView(
    station: RadioStation,
    modifier: Modifier = Modifier,
    viewModel: StationViewModel = viewModel()
) {
    val historyTracks by viewModel.history.collectAsState()
    val titleColor = Color(station.titleHex.toColorInt())

    StationGradientCard(
        stationColor = titleColor,
        modifier = modifier
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Text(
                text = "HISTORY",
                style = MaterialTheme.typography.labelMedium,
                color = MetadataLabelColor,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )

            LazyColumn(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(0.dp)
            ) {
                itemsIndexed(historyTracks) { index, track ->
                    val rowBackground = if (index % 2 == 0) {
                        titleColor.copy(alpha = 0.12f)
                    } else {
                        Color.Transparent
                    }

                    HistoryRow(
                        track = track,
                        backgroundColor = rowBackground
                    )
                }
            }
        }
    }
}

@Composable
private fun HistoryRow(
    track: QueueItem,
    backgroundColor: Color,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(backgroundColor)
            .padding(horizontal = 6.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Fixed width for duration so columns align
        Text(
            text = track.duration,
            style = MaterialTheme.typography.labelMedium,
            color = MetadataLabelColor,
            modifier = Modifier.width(44.dp)
        )

        AsyncImage(
            model = track.coverUrl,
            contentDescription = "Album cover for ${track.track}",
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(4.dp)),
            contentScale = ContentScale.Crop
        )

        Column(
            modifier = Modifier.weight(1f)
        ) {
            Text(
                text = track.artist.ifBlank { track.album },
                style = MaterialTheme.typography.bodyMedium,
                color = MetadataValueColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = track.track,
                style = MaterialTheme.typography.bodySmall,
                color = MetadataLabelColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}