package dk.Android.Cpmonster.StreamPlayer.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import dk.Android.Cpmonster.StreamPlayer.data.QueueItem
import dk.Android.Cpmonster.StreamPlayer.ui.theme.MetadataLabelColor
import dk.Android.Cpmonster.StreamPlayer.ui.theme.MetadataValueColor

/**
 * Compact row for Queue and History: cover on the left, then up to three tight lines
 * (title + duration, artist, album). Blank fields are skipped, so the next line moves up.
 * Long texts are cut with an ellipsis; tapping the row shows them in full.
 */
@Composable
fun TrackRow(
    track: QueueItem,
    backgroundColor: Color,
    modifier: Modifier = Modifier
) {
    var expanded by remember(track) { mutableStateOf(false) }
    val maxLines = if (expanded) Int.MAX_VALUE else 1

    val titleStyle = MaterialTheme.typography.bodyMedium.tight(16)
    val smallStyle = MaterialTheme.typography.bodySmall.tight(14)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(backgroundColor)
            .clickable { expanded = !expanded }
            .padding(horizontal = 6.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        AsyncImage(
            model = track.coverUrl,
            contentDescription = "Album cover for ${track.track}",
            modifier = Modifier
                .size(46.dp)
                .clip(RoundedCornerShape(4.dp)),
            contentScale = ContentScale.Crop
        )

        Column(modifier = Modifier.weight(1f)) {
            // (text, isAlbum); blank fields are dropped so the following line moves up
            val lines = listOf(track.track to false, track.artist to false, track.album to true)
                .filter { it.first.isNotBlank() }
            Row(verticalAlignment = Alignment.Top) {
                Text(
                    text = lines.firstOrNull()?.first.orEmpty(),
                    style = titleStyle.copy(fontWeight = FontWeight.SemiBold),
                    color = MetadataValueColor,
                    maxLines = maxLines,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = track.duration,
                    style = MaterialTheme.typography.labelSmall,
                    color = MetadataLabelColor,
                    modifier = Modifier.padding(start = 6.dp)
                )
            }
            lines.drop(1).forEach { (text, isAlbum) ->
                Text(
                    text = text,
                    style = if (isAlbum) smallStyle.copy(fontStyle = FontStyle.Italic) else smallStyle,
                    color = if (isAlbum) MetadataLabelColor.copy(alpha = 0.75f) else MetadataLabelColor,
                    maxLines = maxLines,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

private fun TextStyle.tight(lineHeightSp: Int) = copy(lineHeight = lineHeightSp.sp)
