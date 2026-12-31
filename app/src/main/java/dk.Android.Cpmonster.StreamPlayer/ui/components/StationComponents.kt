package dk.Android.Cpmonster.StreamPlayer.ui.components

import android.widget.Toast
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import dk.Android.Cpmonster.StreamPlayer.ui.logic.RefreshStatus
import dk.Android.Cpmonster.StreamPlayer.ui.logic.StationViewModel
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dk.Android.Cpmonster.StreamPlayer.R
import dk.Android.Cpmonster.StreamPlayer.data.RadioStation
import dk.Android.Cpmonster.StreamPlayer.data.sampleStations
import dk.Android.Cpmonster.StreamPlayer.util.Constants

@Composable
fun RefreshButton(tint: Color, viewModel: StationViewModel) {
    val status by viewModel.refreshStatus.collectAsState()
    val label = stringResource(when (status) {
        RefreshStatus.Loading -> R.string.refresh_loading
        RefreshStatus.Updated -> R.string.refresh_updated
        RefreshStatus.Stale -> R.string.refresh_stale
        RefreshStatus.Failed -> R.string.refresh_failed
        RefreshStatus.Idle -> R.string.refresh_metadata
    })
    val context = LocalContext.current
    LaunchedEffect(status) {
        if (status == RefreshStatus.Stale || status == RefreshStatus.Failed) {
            Toast.makeText(context, label, Toast.LENGTH_SHORT).show()
        }
    }
    Box(
        modifier = Modifier.size(44.dp)
            .semantics { contentDescription = label }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button,
                enabled = status != RefreshStatus.Loading,
                onClick = viewModel::refreshManually
            ),
        contentAlignment = Alignment.Center
    ) {
        when (status) {
            RefreshStatus.Loading -> CircularProgressIndicator(Modifier.size(22.dp), color = tint, strokeWidth = 2.dp)
            RefreshStatus.Updated -> Icon(Icons.Default.Check, null, tint = tint)
            RefreshStatus.Stale -> Icon(Icons.Default.Warning, null, tint = Color(0xFFFFC107))
            RefreshStatus.Failed -> Icon(Icons.Default.Warning, null, tint = Color(0xFFFF5252))
            RefreshStatus.Idle -> Icon(Icons.Default.Refresh, null, tint = tint)
        }
    }
}

@Composable
fun SettingsMenu(
    selectedStation: RadioStation,
    modifier: Modifier = Modifier,
    iconColor: Color = MaterialTheme.colorScheme.primary
) {
    var expanded by remember { mutableStateOf(false) }
    var showAbout by remember { mutableStateOf(false) }
    val uriHandler = LocalUriHandler.current

    Box(modifier = modifier) {
        IconButton(
            onClick = { expanded = true },
            modifier = Modifier.size(44.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Menu,
                contentDescription = "Settings",
                tint = iconColor,
                modifier = Modifier.size(24.dp)
            )
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.goto_site)) },
                onClick = {
                    expanded = false
                    if (selectedStation.siteUrl.isNotEmpty()) {
                        uriHandler.openUri(selectedStation.siteUrl)
                    }
                }
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.launch_web_player)) },
                onClick = {
                    expanded = false
                    if (selectedStation.siteUrl.isNotEmpty()) {
                        uriHandler.openUri(selectedStation.webPlayerUrl)
                    }
                }
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.launch_studio)) },
                onClick = {
                    expanded = false
                    if (selectedStation.siteUrl.isNotEmpty()) {
                        uriHandler.openUri(selectedStation.studioUrl)
                    }
                }
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.goto_policy)) },
                onClick = {
                    expanded = false
                    uriHandler.openUri(Constants.POLICY_URL)
                }
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.about)) },
                onClick = {
                    expanded = false
                    showAbout = true
                }
            )
        }
        if (showAbout) {
            AboutDialog(station = selectedStation, onDismiss = { showAbout = false })
        }
    }
}

@Composable
fun StationSelector(
    selectedStation: RadioStation,
    isExpanded: Boolean,
    onToggle: (Boolean) -> Unit,
    onSelect: (RadioStation) -> Unit,
    modifier: Modifier = Modifier,
    logoSize: Dp = 40.dp
) {
    Box(modifier = modifier) {
        Surface(
            onClick = { onToggle(true) },
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.5f),
            tonalElevation = 4.dp,
            shadowElevation = 4.dp,
            modifier = Modifier
                .wrapContentSize()
                .height(44.dp) // Match ActionIconButton height
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
            ) {
                Image(
                    painter = painterResource(id = selectedStation.logoResId),
                    contentDescription = "Change Station",
                    modifier = Modifier
                        .size(logoSize - 16.dp),
                    contentScale = ContentScale.Crop
                )
                Icon(
                    imageVector = Icons.Default.ArrowDropDown,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }
        }
        DropdownMenu(
            expanded = isExpanded,
            onDismissRequest = { onToggle(false) }
        ) {
            sampleStations.forEach { station ->
                DropdownMenuItem(
                    text = { Text(station.name) },
                    leadingIcon = {
                        Image(
                            painter = painterResource(id = station.logoResId),
                            contentDescription = null,
                            modifier = Modifier
                                .size(20.dp)
                        )
                    },
                    onClick = {
                        onSelect(station)
                        onToggle(false)
                    }
                )
            }
        }
    }
}
