package dk.Android.Cpmonster.StreamPlayer.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Autorenew
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp

@Composable
fun PlayButton(
    playWhenReady: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    isBuffering: Boolean = false,
    isRetrying: Boolean = false
) {
    if ((isBuffering || isRetrying) && playWhenReady) {
        val infiniteTransition = rememberInfiniteTransition(label = "loading")
        val rotation by infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(1000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "rotation"
        )

        ActionIconButton(
            onClick = onToggle,
            icon = Icons.Default.Autorenew,
            contentDescription = "Buffering",
            modifier = modifier.rotate(rotation),
            containerColor = MaterialTheme.colorScheme.tertiary,
            contentColor = MaterialTheme.colorScheme.onTertiary
        )
    } else {
        ActionIconButton(
            onClick = onToggle,
            icon = if (playWhenReady) Icons.Default.Stop else Icons.Default.PlayArrow,
            contentDescription = if (playWhenReady) "Stop" else "Play",
            modifier = modifier,
            containerColor = if (playWhenReady) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
            contentColor = if (playWhenReady) MaterialTheme.colorScheme.onError else MaterialTheme.colorScheme.onPrimary
        )
    }
}

@Composable
fun ActionIconButton(
    onClick: () -> Unit,
    icon: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    isSelected: Boolean = false,
    enabled: Boolean = true,
    containerColor: Color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
    contentColor: Color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
) {
    val size by animateDpAsState(targetValue = if (isSelected) 40.dp else 36.dp, label = "button_size")
    val iconSize by animateDpAsState(targetValue = if (isSelected) 24.dp else 20.dp, label = "icon_size")

    Box(
        modifier = modifier.size(44.dp), // Fixed container size to match TimerWheel and StationSelector
        contentAlignment = Alignment.Center
    ) {
        Surface(
            onClick = onClick,
            enabled = enabled,
            modifier = Modifier.size(size),
            shape = CircleShape,
            color = if (enabled) containerColor else containerColor.copy(alpha = 0.3f),
            contentColor = if (enabled) contentColor else contentColor.copy(alpha = 0.3f),
            border = if (isSelected) BorderStroke(2.dp, MaterialTheme.colorScheme.primaryContainer) else null,
            tonalElevation = if (isSelected) 4.dp else 0.dp
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = contentDescription,
                    modifier = Modifier.size(iconSize)
                )
            }
        }
    }
}
