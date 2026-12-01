package dk.Android.Cpmonster.StreamPlayer.playback

import android.os.Bundle
import androidx.core.net.toUri
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import dk.Android.Cpmonster.StreamPlayer.data.RadioStation

object MediaItemFactory {
    /**
     * All 24seven.fm "hi5" streams are Icecast HE-AAC (server reports `audio/aacp`, checked 23-11-2026).
     * Cast receivers need a content type; `audio/aac` is the standard type for ADTS AAC/HE-AAC.
     * ExoPlayer still treats it as a progressive stream.
     */
    const val STATION_STREAM_MIME_TYPE = "audio/aac"

    fun createStationMediaItem(station: RadioStation, packageName: String): MediaItem {
        val extras = Bundle().apply {
            // Hint that this item should be displayed with its artwork in a list
            putInt(AutomotiveUtils.EXTRAS_KEY_CONTENT_STYLE_SINGLE_ITEM, AutomotiveUtils.CONTENT_STYLE_LIST)
        }

        return MediaItem.Builder()
            .setMediaId(station.mediaId)
            .setUri(station.streamUrl.toUri())
            .setMimeType(STATION_STREAM_MIME_TYPE)
            // Non-UNSET live config also makes the Cast converter send STREAM_TYPE_LIVE.
            .setLiveConfiguration(
                MediaItem.LiveConfiguration.Builder()
                    .setTargetOffsetMs(5000)
                    .build()
            )
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(station.name)
                    .setArtist("Radio")
                    .setIsBrowsable(false)
                    .setIsPlayable(true)
                    .setMediaType(MediaMetadata.MEDIA_TYPE_RADIO_STATION)
                    .setArtworkUri("android.resource://$packageName/${station.logoResId}".toUri())
                    .setExtras(extras)
                    .build()
            )
            .build()
    }
}
