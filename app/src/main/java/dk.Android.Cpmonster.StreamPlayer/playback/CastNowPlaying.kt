package dk.Android.Cpmonster.StreamPlayer.playback

import androidx.core.net.toUri
import androidx.media3.common.MediaItem
import dk.Android.Cpmonster.StreamPlayer.data.NowPlayingMetadata
import dk.Android.Cpmonster.StreamPlayer.data.StationDataFetcher
import dk.Android.Cpmonster.StreamPlayer.data.sampleStations
import dk.Android.Cpmonster.StreamPlayer.util.StreamLog
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Fills a station item with the station's current track before it is loaded on a Cast receiver.
 *
 * The Default Media Receiver only shows the metadata it gets at load time and ignores later updates
 * (tested 23-11-2026). On a station switch the app doesn't know the new station's track yet, so the
 * receiver showed just the station name. Fetching now-playing first (usually a SmartCache hit, capped
 * at [timeoutMs]) lets the receiver show track title, artist, album and the album cover.
 */
class CastNowPlaying(
    private val fetcher: StationDataFetcher = StationDataFetcher(),
    private val timeoutMs: Long = 2_500,
) {
    suspend fun enrich(item: MediaItem): MediaItem {
        val station = sampleStations.firstOrNull { it.mediaId == item.mediaId || it.streamUrl == item.mediaId }
            ?: return item
        val nowPlaying = withTimeoutOrNull(timeoutMs) {
            runCatching { fetcher.fetchMetadata(station, caller = "CastSwitch").nowPlaying }.getOrNull()
        }
        if (nowPlaying == null) StreamLog.d("CastTransfer", "no now-playing for ${station.name} within ${timeoutMs}ms")
        return withNowPlaying(item, nowPlaying)
    }
}

/**
 * [item] with title/artist/album from [nowPlaying] (same rules as MetadataManager) and the album cover
 * as artwork when it is a web URL. Without now-playing data the item is returned unchanged.
 */
internal fun withNowPlaying(item: MediaItem, nowPlaying: NowPlayingMetadata?): MediaItem {
    if (nowPlaying == null) return item
    val station = sampleStations.firstOrNull { it.mediaId == item.mediaId || it.streamUrl == item.mediaId }
    val cover = nowPlaying.coverUrl?.toUri()?.takeIf { it.scheme == "http" || it.scheme == "https" }
    val metadata = item.mediaMetadata.buildUpon()
        .setTitle(nowPlaying.track.ifEmpty { station?.name ?: item.mediaMetadata.title?.toString() })
        .setArtist(nowPlaying.artist.ifEmpty { "Radio" })
        .setAlbumTitle(nowPlaying.album.ifEmpty { null })
        .apply { if (cover != null) setArtworkUri(cover) }
        .build()
    return item.buildUpon().setMediaMetadata(metadata).build()
}
