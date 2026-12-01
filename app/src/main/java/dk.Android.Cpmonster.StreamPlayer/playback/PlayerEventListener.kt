package dk.Android.Cpmonster.StreamPlayer.playback

import dk.Android.Cpmonster.StreamPlayer.util.StreamLog
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.source.BehindLiveWindowException
import dk.Android.Cpmonster.StreamPlayer.data.RadioStation

/** Attached to the session player (CastPlayer or ExoPlayer); receives events from whichever is active. */
@UnstableApi
class PlayerEventListener(
    private val player: Player,
    private val retryManager: RetryManager,
    private val metadataManager: MetadataManager,
    private val stations: List<RadioStation>,
    /** True while the remote (Cast) player is active; the receiver handles its own reconnects. */
    private val isCasting: () -> Boolean = { false },
    private val onBufferingStarted: () -> Unit = {},
    private val onBufferingStopped: () -> Unit = {},
    private val onPlayWhenReadyChanged: (Boolean) -> Unit = {}
) : Player.Listener {

    override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
        onPlayWhenReadyChanged(playWhenReady)
        if (!playWhenReady) {
            retryManager.reset()
            onBufferingStopped()
        }
    }

    override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
        // Only start polling if transition happened because of a new selection or skip, 
        // to avoid double-triggering with onPlaybackStateChanged
        if (reason == Player.MEDIA_ITEM_TRANSITION_REASON_PLAYLIST_CHANGED || 
            reason == Player.MEDIA_ITEM_TRANSITION_REASON_SEEK) {
            mediaItem?.let { item ->
                stations.find { it.mediaId == item.mediaId || it.streamUrl == item.mediaId }?.let { station ->
                    metadataManager.startPolling(station)
                }
            }
        }
    }

    override fun onPlayerError(error: PlaybackException) {
        onBufferingStopped()
        if (isCasting()) {
            // Local OkHttp/ExoPlayer retry logic does not apply to the Cast receiver.
            StreamLog.w("PlayerEventListener", "Cast playback error (no local retry): ${error.errorCodeName} (${error.errorCode})")
            return
        }
        if (error.cause is BehindLiveWindowException) {
            player.seekToDefaultPosition()
            player.prepare()
            player.play()
        } else {
            // Log the error details for debugging
            StreamLog.e("PlayerEventListener", "Playback error: ${error.errorCodeName} (${error.errorCode})", error)
            retryManager.scheduleRetry()
        }
    }

    override fun onPlaybackStateChanged(playbackState: Int) {
        when (playbackState) {
            Player.STATE_READY -> {
                onBufferingStopped()
                retryManager.onPlaybackStarted()
                player.currentMediaItem?.let { item ->
                    stations.find { it.mediaId == item.mediaId || it.streamUrl == item.mediaId }?.let { station ->
                        metadataManager.startPolling(station)
                    }
                }
            }
            Player.STATE_BUFFERING -> {
                onBufferingStarted()
            }
            Player.STATE_ENDED, Player.STATE_IDLE -> {
                onBufferingStopped()
            }
        }
    }
}
