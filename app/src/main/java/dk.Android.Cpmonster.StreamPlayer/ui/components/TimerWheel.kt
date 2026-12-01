package dk.Android.Cpmonster.StreamPlayer.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dk.Android.Cpmonster.StreamPlayer.util.TimeUtils
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds

@Composable
fun TimerWheel(
    timeLeftStr: String,
    totalTimeStr: String,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    strokeWidth: Dp = 3.dp,
    color: Color = MaterialTheme.colorScheme.primary,
    trackColor: Color = MaterialTheme.colorScheme.surfaceVariant,
    onTimerFinish: () -> Unit = {}
) {
    val totalSeconds = remember(totalTimeStr) { TimeUtils.parseTimeToSeconds(totalTimeStr) }
    var currentSeconds by remember(timeLeftStr) { mutableIntStateOf(TimeUtils.parseTimeToSeconds(timeLeftStr)) }

    // Count down every second automatically while active
    LaunchedEffect(timeLeftStr, totalTimeStr) {
        currentSeconds = TimeUtils.parseTimeToSeconds(timeLeftStr)
        while (currentSeconds > 0) {
            delay(1000L.milliseconds)
            currentSeconds -= 1
        }
        if (totalSeconds > 0) {
            onTimerFinish()
        }
    }

    val progress = if (totalSeconds > 0) {
        (currentSeconds.toFloat() / totalSeconds.toFloat()).coerceIn(0f, 1f)
    } else 0f

    val animatedProgress by animateFloatAsState(
        targetValue = progress,
        label = "TimerProgress"
    )

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        CircularProgressIndicator(
            progress = { animatedProgress },
            modifier = Modifier.matchParentSize(),
            color = color,
            trackColor = trackColor,
            strokeWidth = strokeWidth
        )

        Text(
            text = TimeUtils.formatSeconds(currentSeconds),
            fontSize = (size.value * 0.25f).sp,
            fontWeight = FontWeight.Bold,
            color = color
        )
    }
}
