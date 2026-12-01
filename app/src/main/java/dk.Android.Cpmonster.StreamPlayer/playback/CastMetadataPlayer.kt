package dk.Android.Cpmonster.StreamPlayer.playback

import androidx.media3.common.C
import androidx.media3.common.DeviceInfo
import androidx.media3.common.ForwardingSimpleBasePlayer
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.SettableFuture
import dk.Android.Cpmonster.StreamPlayer.util.StreamLog
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * Session-player wrapper used while Cast is available. While the remote (Cast) player is active it:
 *
 * - **Overlays live titles** ([setNowPlaying]): on the remote player `replaceMediaItem` is add + remove and
 *   would restart the stream, so MetadataManager hands polled metadata here instead. The phone-side
 *   session (notification, lock screen, Android Auto) shows live titles; the receiver queue is untouched.
 * - **Loads one station at a time** on the receiver (receivers ignore the queue start index), filled with
 *   the station's current track first ([CastNowPlaying]) because receivers only show load-time metadata.
 * - **Presents all stations** to the session ([stationItems]) so next/previous in the notification and
 *   Android Auto keep working; a seek to another station switches the receiver to it.
 *
 * Locally (not casting) everything is passed straight through.
 */
@UnstableApi
class CastMetadataPlayer(
    castPlayer: Player,
    /** Fills the item with now-playing data before a switch is loaded on the receiver (see [CastNowPlaying]). */
    private val enrichForReceiver: (suspend (MediaItem) -> MediaItem)? = null,
    private val scope: CoroutineScope? = null,
    /** All station items in station order (MediaItemFactory), for next/previous while casting. */
    private val stationItems: (() -> List<MediaItem>)? = null,
) : ForwardingSimpleBasePlayer(castPlayer) {

    private var overrideMediaId: String? = null
    private var overrideMetadata: MediaMetadata? = null

    val isRemote: Boolean
        get() = player.deviceInfo.playbackType == DeviceInfo.PLAYBACK_TYPE_REMOTE

    /** Sets the now-playing metadata for the item with [mediaId] while casting. */
    fun setNowPlaying(mediaId: String, metadata: MediaMetadata) {
        overrideMediaId = mediaId
        overrideMetadata = metadata
        invalidateState()
    }

    /** Station switch while casting (session → setMediaItems(all stations, index)): load only the selected one. */
    override fun handleSetMediaItems(
        mediaItems: List<MediaItem>,
        startIndex: Int,
        startPositionMs: Long
    ): ListenableFuture<*> {
        if (isRemote) {
            val trimmed = currentItemOnly(mediaItems, startIndex)
                ?: (if (mediaItems.size == 1) listOf(forCastReceiver(mediaItems[0])) to 0 else null)
            if (trimmed != null) return switchOnReceiver(trimmed.first[0])
        }
        return super.handleSetMediaItems(mediaItems, startIndex, startPositionMs)
    }

    /**
     * While casting, indices are in the presented station list (see [presentStations]). A seek to another
     * station (next/previous from the notification or Auto) switches the receiver; a seek within the current
     * station goes to the receiver's single item.
     */
    override fun handleSeek(mediaItemIndex: Int, positionMs: Long, seekCommand: Int): ListenableFuture<*> {
        val stations = stationItems?.invoke()
        if (isRemote && stations != null && player.mediaItemCount == 1) {
            val target = stations.getOrNull(mediaItemIndex)
            if (target != null && target.mediaId != player.currentMediaItem?.mediaId) {
                StreamLog.d("CastTransfer", "next/prev on Cast -> ${target.mediaId}")
                return switchOnReceiver(forCastReceiver(target))
            }
            return super.handleSeek(0, positionMs, seekCommand)
        }
        return super.handleSeek(mediaItemIndex, positionMs, seekCommand)
    }

    override fun getState(): State = presentStations(overlayNowPlaying(super.getState()))

    private fun overlayNowPlaying(state: State): State {
        val metadata = overrideMetadata ?: return state
        if (!isRemote) return state

        val index = state.currentMediaItemIndex
        if (index !in state.playlist.indices) return state
        val item = state.playlist[index]
        if (item.mediaItem.mediaId != overrideMediaId) return state

        val playlist = state.playlist.toMutableList()
        playlist[index] = item.buildUpon()
            .setMediaItem(item.mediaItem.buildUpon().setMediaMetadata(metadata).build())
            .setMediaMetadata(metadata)
            .build()
        return state.buildUpon().setPlaylist(playlist).build()
    }

    /**
     * While casting the receiver holds one station; show the session all stations (the real item at its
     * station position, placeholders around it) so next/previous are enabled and land in [handleSeek].
     */
    private fun presentStations(state: State): State {
        if (!isRemote || state.playlist.size != 1) return state
        val stations = stationItems?.invoke() ?: return state
        val current = state.playlist[0]
        val index = stations.indexOfFirst { it.mediaId == current.mediaItem.mediaId }
        if (index < 0) return state

        val playlist = stations.mapIndexed { i, item ->
            if (i == index) current else MediaItemData.Builder("station:${item.mediaId}").setMediaItem(item).build()
        }
        val commands = state.availableCommands.buildUpon()
            .addAll(
                Player.COMMAND_SEEK_TO_NEXT, Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM,
                Player.COMMAND_SEEK_TO_PREVIOUS, Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM,
                Player.COMMAND_SEEK_TO_MEDIA_ITEM,
            )
            .build()
        return state.buildUpon()
            .setPlaylist(playlist)
            .setCurrentMediaItemIndex(index)
            .setAvailableCommands(commands)
            .build()
    }

    /** Loads [item] alone on the receiver, after filling in the station's current track if possible. */
    private fun switchOnReceiver(item: MediaItem): ListenableFuture<*> {
        val enrich = enrichForReceiver
        if (enrich == null || scope == null) return loadOnReceiver(item)
        val result = SettableFuture.create<Any?>()
        scope.launch {
            val enriched = runCatching { enrich(item) }.getOrDefault(item)
            @Suppress("UNCHECKED_CAST")
            result.setFuture(loadOnReceiver(enriched) as ListenableFuture<Any?>)
        }
        return result
    }

    private fun loadOnReceiver(item: MediaItem): ListenableFuture<*> {
        val m = item.mediaMetadata
        StreamLog.d("CastTransfer", "switch on Cast: ${item.mediaId} title=${m.title} artist=${m.artist} art=${m.artworkUri} type=${m.mediaType}")
        return super.handleSetMediaItems(listOf(item), 0, C.TIME_UNSET)
    }
}
