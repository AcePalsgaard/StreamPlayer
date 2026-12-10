package dk.Android.Cpmonster.StreamPlayer.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dk.Android.Cpmonster.StreamPlayer.BuildConfig
import dk.Android.Cpmonster.StreamPlayer.data.RadioStation
import dk.Android.Cpmonster.StreamPlayer.util.Constants

/** About box, modelled on the one in Cabin Comfort for MG. */
@Composable
fun AboutDialog(
    station: RadioStation,
    onDismiss: () -> Unit
) {
    val uriHandler = LocalUriHandler.current
    val link: @Composable (String, String) -> Unit = { label, url ->
        TextButton(onClick = { uriHandler.openUri(url) }, contentPadding = PaddingValues(0.dp)) {
            Text(label)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } },
        title = null,
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Image(
                        painter = painterResource(station.logoResId),
                        contentDescription = null,
                        modifier = Modifier.size(72.dp).clip(RoundedCornerShape(12.dp))
                    )
                    Text(
                        "24Seven StreamPlayer",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        "Version ${BuildConfig.VERSION_NAME} (release ${BuildConfig.VERSION_CODE})",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        "On Google Play since ${Constants.FIRST_RELEASE}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Text(
                    "Listen to Adagio.FM, Entranced.FM, 1980s.FM, Death.FM and StreamingSoundtracks.com, " +
                        "with now playing, queue and history for each station.",
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Made by ${Constants.DEVELOPER_NAME}", style = MaterialTheme.typography.titleSmall)
                Text(
                    "Thanks to the 24seven.fm crew for the music, and to the listeners who send ideas and bug reports.",
                    style = MaterialTheme.typography.bodyMedium
                )

                Column {
                    link("${station.name} website", station.siteUrl)
                    link("Developer website", Constants.DEVELOPER_URL)
                    link("Privacy policy", Constants.POLICY_URL)
                }

                Text(
                    "24Seven StreamPlayer is an independent app and is not the official 24seven.fm app.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    )
}
