package dk.Android.Cpmonster.StreamPlayer.ui.components

import android.annotation.SuppressLint
import androidx.appcompat.content.res.AppCompatResources
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.graphics.drawable.DrawableCompat
import androidx.mediarouter.app.MediaRouteButton
import com.google.android.gms.cast.framework.CastButtonFactory
import com.google.android.gms.cast.framework.CastContext
import dk.Android.Cpmonster.StreamPlayer.playback.CastSupport

/**
 * Cast (MediaRoute) button. Renders nothing when Cast is unavailable
 * (Android Automotive, no Play Services, or CastContext init failure).
 * Requires the hosting activity to be a FragmentActivity with an AppCompat theme.
 */
@Composable
fun CastButton(
    tint: Color,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val castContext: CastContext? by produceState<CastContext?>(initialValue = null, context) {
        value = CastSupport.get(context)
    }
    if (castContext == null) return

    AndroidView(
        modifier = modifier.size(44.dp),
        factory = { ctx ->
            // MainActivity uses an AppCompat theme (manifest); MediaRouteButton and its dialogs require it.
            MediaRouteButton(ctx).apply {
                CastButtonFactory.setUpMediaRouteButton(ctx, this)
                contentDescription = "Cast"
            }
        },
        update = { button ->
            // MediaRouteButton has no public tint setter; re-tint its stock (stateful) drawable.
            @SuppressLint("PrivateResource")
            val res = androidx.mediarouter.R.drawable.mr_button_dark
            AppCompatResources.getDrawable(button.context, res)
                ?.mutate()
                ?.let { drawable ->
                    DrawableCompat.setTint(drawable, tint.toArgb())
                    button.setRemoteIndicatorDrawable(drawable)
                }
        },
    )
}
