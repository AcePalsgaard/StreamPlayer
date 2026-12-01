package dk.Android.Cpmonster.StreamPlayer.playback

import android.content.Context
import androidx.media3.common.MediaMetadata
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.DefaultMediaNotificationProvider

@UnstableApi
class StreamNotificationProvider(context: Context) : DefaultMediaNotificationProvider(context) {

    override fun getNotificationContentTitle(metadata: MediaMetadata): CharSequence? {
        return metadata.title ?: super.getNotificationContentTitle(metadata)
    }

    override fun getNotificationContentText(metadata: MediaMetadata): CharSequence? {
        val artist = metadata.artist
        val album = metadata.albumTitle
        return if (!artist.isNullOrEmpty() && !album.isNullOrEmpty()) {
            "$artist - $album"
        } else {
            artist ?: album ?: super.getNotificationContentText(metadata)
        }
    }
}
