package dk.Android.Cpmonster.StreamPlayer.playback

import android.os.Bundle

/**
 * Utility class to centralize Android Auto (Automotive) specific logic and constants.
 */
object AutomotiveUtils {
    // Standard MediaBrowserService / Media3 Session Extras for Android Auto
    const val EXTRAS_KEY_CONTENT_STYLE_BROWSABLE = "android.media.browse.CONTENT_STYLE_BROWSABLE_HINT"
    const val EXTRAS_KEY_CONTENT_STYLE_PLAYABLE = "android.media.browse.CONTENT_STYLE_PLAYABLE_HINT"
    const val EXTRAS_KEY_CONTENT_STYLE_SINGLE_ITEM = "android.media.browse.CONTENT_STYLE_SINGLE_ITEM_HINT"

    const val CONTENT_STYLE_LIST = 1
    const val CONTENT_STYLE_GRID = 2

    const val ROOT_ID = "root"
    const val UP_NEXT_ID = "up_next"

    /**
     * Applies standard Android Auto list hints to a bundle.
     */
    fun applyListStyleHints(bundle: Bundle) {
        bundle.putInt(EXTRAS_KEY_CONTENT_STYLE_BROWSABLE, CONTENT_STYLE_LIST)
        bundle.putInt(EXTRAS_KEY_CONTENT_STYLE_PLAYABLE, CONTENT_STYLE_LIST)
    }
}
