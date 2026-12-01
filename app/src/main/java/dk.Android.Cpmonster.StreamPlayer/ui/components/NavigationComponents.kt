package dk.Android.Cpmonster.StreamPlayer.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.outlined.Info
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import dk.Android.Cpmonster.StreamPlayer.ui.components.ActionIconButton

enum class NavigationMode(
    val icon: ImageVector,
    val description: String
) {
    METADATA(Icons.Outlined.Info, "Metadata"),
    QUEUE(Icons.Default.KeyboardArrowUp, "Queue"),
    HISTORY(Icons.Default.KeyboardArrowDown, "History")
}

@Composable
fun ModeIconButton(
    mode: NavigationMode,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    ActionIconButton(
        onClick = onClick,
        icon = mode.icon,
        contentDescription = mode.description,
        isSelected = isSelected,
        modifier = modifier
    )
}

@Composable
fun SpreadNavigationTabs(
    selectedTabIndex: Int,
    onTabSelected: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        NavigationMode.entries.forEachIndexed { index, mode ->
            ModeIconButton(
                mode = mode,
                isSelected = selectedTabIndex == index,
                onClick = { onTabSelected(index) }
            )
        }
    }
}

@Composable
fun PortraitNavigationTabs(
    selectedTabIndex: Int,
    onTabSelected: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        NavigationMode.entries.forEachIndexed { index, mode ->
            ModeIconButton(
                mode = mode,
                isSelected = selectedTabIndex == index,
                onClick = { onTabSelected(index) }
            )
        }
    }
}

@Composable
fun LandscapeNavigationTabs(
    selectedTabIndex: Int,
    onTabSelected: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        NavigationMode.entries.forEachIndexed { index, mode ->
            ModeIconButton(
                mode = mode,
                isSelected = selectedTabIndex == index,
                onClick = { onTabSelected(index) }
            )
        }
    }
}
