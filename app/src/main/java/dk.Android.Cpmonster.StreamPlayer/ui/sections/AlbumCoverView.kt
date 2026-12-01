package dk.Android.Cpmonster.StreamPlayer.ui.sections

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.core.graphics.toColorInt
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import dk.Android.Cpmonster.StreamPlayer.data.RadioStation
import dk.Android.Cpmonster.StreamPlayer.ui.components.StationGradientCard
import dk.Android.Cpmonster.StreamPlayer.ui.logic.StationViewModel

@Composable
fun AlbumCoverView(
    station: RadioStation,
    modifier: Modifier = Modifier,
    viewModel: StationViewModel = viewModel()
) {
    val titleColor = Color(station.titleHex.toColorInt())
    val metadata by viewModel.metadata.collectAsState()

    StationGradientCard(
        stationColor = titleColor,
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            if (metadata?.coverUrl != null) {
                AsyncImage(
                    model = metadata?.coverUrl,
                    contentDescription = "${station.name} Cover",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(2.dp)
                )
            } else {
                Image(
                    painter = painterResource(id = station.logoResId),
                    contentDescription = "${station.name} Logo",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize(0.9f)
                )
            }
        }
    }
}
