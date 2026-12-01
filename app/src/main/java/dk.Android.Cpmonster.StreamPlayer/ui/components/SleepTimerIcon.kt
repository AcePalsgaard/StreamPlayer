package dk.Android.Cpmonster.StreamPlayer.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Snooze
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import dk.Android.Cpmonster.StreamPlayer.ui.logic.MediaControllerManager

@Composable
fun SleepTimerIcon(
    mediaControllerManager: MediaControllerManager,
    modifier: Modifier = Modifier,
    activeColor: Color = MaterialTheme.colorScheme.primary,
    inactiveColor: Color = Color.White.copy(alpha = 0.7f),
) {
    var showDialog by remember { mutableStateOf(false) }
    val isActive by mediaControllerManager.isSleepTimerActive.collectAsState()
    val remainingMillis by mediaControllerManager.sleepTimerRemainingMillis.collectAsState()
    val isPlaying by mediaControllerManager.isPlaying.collectAsState()
    val isBuffering by mediaControllerManager.isBuffering.collectAsState()
    val isRetrying by mediaControllerManager.isRetrying.collectAsState()
    val currentMediaId by mediaControllerManager.currentMediaId.collectAsState()

    val isActionable = isPlaying || isBuffering || isRetrying
    val isConnected = currentMediaId != null

    // Pure White for maximum visibility, aligning with the brightest elements of the TimerWheel
    val highlightColor = Color.White

    // One full circle = 60 minutes
    val progress = (remainingMillis.toFloat() / (60 * 60 * 1000f)).coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = progress,
        label = "SleepTimerProgress"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.4f, // Narrower range for calmer breathing
        targetValue = 0.9f, // Less bright at the top
        animationSpec = infiniteRepeatable(
            animation = tween(2000, easing = FastOutSlowInEasing), // Slower, calmer cycle
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseAlpha"
    )

    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1f, // Start at normal size
        targetValue = 1.08f, // Slightly smaller expansion
        animationSpec = infiniteRepeatable(
            animation = tween(2000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseScale"
    )

    Box(
        modifier = modifier
            .size(44.dp)
            .clickable(enabled = isConnected || isActive) { showDialog = true },
        contentAlignment = Alignment.Center
    ) {
        // 1. Ready State: A solid white ring when player is active but timer isn't
        if (isActionable && !isActive) {
            CircularProgressIndicator(
                progress = { 1f },
                modifier = Modifier.matchParentSize().alpha(0.6f),
                color = highlightColor,
                strokeWidth = 2.dp
            )
        }

        // 2. Background Surface: Indicates the clickable area
        Surface(
            modifier = Modifier.size(if (isActive) 40.dp else 36.dp),
            shape = CircleShape,
            color = if (isActive) highlightColor.copy(alpha = 0.3f) else MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.5f),
            tonalElevation = if (isActive) 8.dp else 0.dp
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Default.Snooze,
                    contentDescription = "Sleep Timer",
                    modifier = Modifier.size(if (isActive) 24.dp else 20.dp),
                    tint = if (isActive || isActionable) highlightColor else inactiveColor.copy(alpha = 0.3f)
                )
            }
        }

        // 3. Active Timer: Thicker, pulsating white ring with scale vibration
        if (isActive) {
            CircularProgressIndicator(
                progress = { animatedProgress },
                modifier = Modifier
                    .matchParentSize()
                    .graphicsLayer {
                        scaleX = pulseScale
                        scaleY = pulseScale
                        alpha = pulseAlpha
                    },
                color = highlightColor,
                trackColor = highlightColor.copy(alpha = 0.1f),
                strokeWidth = 5.dp
            )
        }
    }

    if (showDialog) {
        SleepTimerDialog(
            isActive = isActive,
            onDismiss = { showDialog = false },
            onConfirm = { minutes ->
                mediaControllerManager.startSleepTimer(minutes)
                showDialog = false
            },
            onCancelTimer = {
                mediaControllerManager.cancelSleepTimer()
                showDialog = false
            }
        )
    }
}
