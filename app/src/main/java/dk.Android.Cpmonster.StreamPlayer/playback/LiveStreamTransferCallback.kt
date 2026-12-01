package dk.Android.Cpmonster.StreamPlayer.playback

import androidx.core.net.toUri
import androidx.media3.cast.CastPlayer
import androidx.media3.common.C
import androidx.media3.common.DeviceInfo
import androidx.media3.common.ForwardingPlayer
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import dk.Android.Cpmonster.StreamPlayer.data.sampleStations
import dk.Android.Cpmonster.StreamPlayer.util.StreamLog

/**
 * Local <-> Cast transfer for live radio.
 *
 * 1. media3's default transfer copies the playback position. For an endless Icecast stream that
 *    position is just "time listened"; the receiver then tries to start that far into a non-seekable
 *    stream and sits in BUFFERING forever (Nest Hub, 23-11-2026). → always start at the live edge.
 * 2. Cast receivers ignore the queue start index: given [adagio, entranced, 1980s] with startIndex=1
 *    they start adagio, auto-advance to entranced and re-buffer (~4–8 s extra, seen on two devices
 *    23-11-2026). → send the receiver only the station being played.
 *
 * Everything else (playWhenReady, playable-item filtering, …) is media3's default behaviour.
 */
@UnstableApi
class LiveStreamTransferCallback(
    /** All station items in station order, to restore next/previous on the phone after casting. */
    private val stationItems: () -> List<MediaItem> = { emptyList() },
) : CastPlayer.TransferCallback {
    override fun transferState(source: Player, target: Player) {
        CastPlayer.TransferCallback.DEFAULT.transferState(source, LiveEdgePlayer(target, stationItems))
    }
}

/**
 * Forces `setMediaItems(items, index, position)` to start at the default (live) position and, when the
 * wrapped player is a Cast receiver, to load only the item at `index`.
 */
@UnstableApi
internal class LiveEdgePlayer(
    player: Player,
    private val stationItems: () -> List<MediaItem> = { emptyList() },
) : ForwardingPlayer(player) {
    override fun setMediaItems(mediaItems: List<MediaItem>, startIndex: Int, startPositionMs: Long) {
        val isRemote = wrappedPlayer.deviceInfo.playbackType == DeviceInfo.PLAYBACK_TYPE_REMOTE
        // Back to the phone: the receiver only had one station; restore the full list for next/previous.
        if (!isRemote) {
            withAllStations(mediaItems, startIndex, stationItems())?.let { (items, index) ->
                StreamLog.d("CastTransfer", "to local: all ${items.size} stations, start=$index (${items[index].mediaId}) -> live")
                super.setMediaItems(items, index, C.TIME_UNSET)
                return
            }
        }
        val single = if (isRemote) currentItemOnly(mediaItems, startIndex) else null
        StreamLog.d(
            "CastTransfer",
            "to ${if (isRemote) "Cast" else "local"}: ${single?.first?.map { it.mediaId } ?: mediaItems.map { it.mediaId }} " +
                "start=${single?.second ?: startIndex} (pos ${startPositionMs}ms -> live)"
        )
        if (single != null) {
            super.setMediaItems(single.first, single.second, C.TIME_UNSET)
        } else {
            super.setMediaItems(mediaItems, startIndex, C.TIME_UNSET)
        }
    }
}

/**
 * The single item at [startIndex] as a one-item list starting at 0, or null if there is nothing to trim
 * (one item already, or an unset/invalid index).
 */
/**
 * A single station item expanded to [allStations] (station order) with the index of that station, so
 * next/previous work again; the transferred item (with its current-track metadata) keeps its slot.
 * Null when there is nothing to expand (more than one item, empty list, or not a known station).
 */
internal fun withAllStations(items: List<MediaItem>, startIndex: Int, allStations: List<MediaItem>): Pair<List<MediaItem>, Int>? {
    if (items.size != 1 || allStations.isEmpty() || startIndex !in 0..0) return null
    val index = allStations.indexOfFirst { it.mediaId == items[0].mediaId }
    if (index < 0) return null
    return allStations.toMutableList().also { it[index] = items[0] } to index
}

internal fun currentItemOnly(items: List<MediaItem>, startIndex: Int): Pair<List<MediaItem>, Int>? =
    if (items.size > 1 && startIndex in items.indices) listOf(forCastReceiver(items[startIndex])) to 0 else null

/**
 * Metadata the Cast receiver can display. Station items from [MediaItemFactory] carry
 * MEDIA_TYPE_RADIO_STATION and an `android.resource://` logo; the receiver showed no metadata for
 * those (station switch while casting, 23-11-2026), while items already rewritten by MetadataManager
 * (no media type, web cover URL) displayed fine on connect. Dropping the type and the resource logo
 * alone was not enough – the receiver still showed nothing – so it also needs a web image: the
 * cover if there is one, else the station's HTTPS logo. Title/artist/album are kept.
 */
internal fun forCastReceiver(item: MediaItem): MediaItem {
    val metadata = item.mediaMetadata
    val webArtwork = metadata.artworkUri?.takeIf { it.scheme == "http" || it.scheme == "https" }
        ?: sampleStations.firstOrNull { it.mediaId == item.mediaId || it.streamUrl == item.mediaId }
            ?.webLogoUrl?.toUri()
    if (metadata.mediaType == null && webArtwork == metadata.artworkUri) return item
    return item.buildUpon()
        .setMediaMetadata(
            metadata.buildUpon()
                .setMediaType(null)
                .setArtworkUri(webArtwork)
                .build()
        )
        .build()
}
