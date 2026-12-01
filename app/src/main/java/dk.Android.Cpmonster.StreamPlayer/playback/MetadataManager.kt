package dk.Android.Cpmonster.StreamPlayer.playback

import dk.Android.Cpmonster.StreamPlayer.util.StreamLog
import android.content.Context
import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import androidx.core.net.toUri
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import coil.ImageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import dk.Android.Cpmonster.StreamPlayer.data.NowPlayingMetadata
import dk.Android.Cpmonster.StreamPlayer.data.QueueItem
import dk.Android.Cpmonster.StreamPlayer.data.RadioStation
import dk.Android.Cpmonster.StreamPlayer.data.StationDataFetcher
import dk.Android.Cpmonster.StreamPlayer.util.TimeUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.ByteArrayOutputStream
import kotlin.time.Duration.Companion.seconds

@UnstableApi // uses CastMetadataPlayer (ForwardingSimpleBasePlayer)
class MetadataManager(
    private val context: Context,
    private val scope: CoroutineScope,
    private val player: Player,
    private val fetcher: StationDataFetcher,
    private val onUpNextChanged: (List<QueueItem>) -> Unit
) {
    private var metadataPollingJob: Job? = null
    private var currentPollingStationId: Int? = null
    private var lastArtworkUri: String? = null
    private var lastArtworkBytes: ByteArray? = null

    fun startPolling(station: RadioStation) {
        if (currentPollingStationId == station.id && metadataPollingJob?.isActive == true) {
            return
        }
        
        metadataPollingJob?.cancel()
        currentPollingStationId = station.id
        
        metadataPollingJob = scope.launch {
            while (true) {
                try {
                    val response = fetcher.fetchMetadata(station, caller = "MetadataManager")
                    val meta = response.nowPlaying
                    if (meta != null) {
                        val artworkData = meta.coverUrl?.let { url ->
                            if (url == lastArtworkUri) {
                                lastArtworkBytes
                            } else {
                                fetchArtworkBytes(url).also {
                                    lastArtworkUri = url
                                    lastArtworkBytes = it
                                }
                            }
                        }
                        updateCurrentMetadata(station, meta, artworkData)
                    }
                    onUpNextChanged(response.queue)
                    
                    // Calculate next delay
                    val remainingSeconds = TimeUtils.parseTimeToSeconds(meta?.timeLeft)
                    val delaySeconds = if (remainingSeconds <= 0) 15 else (remainingSeconds + 5)
                    delay(delaySeconds.coerceIn(10, 300).seconds)
                } catch (e: Exception) {
                    StreamLog.w("MetadataManager", "Polling error: ${e.message}")
                    delay(15.seconds)
                }
            }
        }
    }

    fun stopPolling() {
        metadataPollingJob?.cancel()
        metadataPollingJob = null
    }

    private fun updateCurrentMetadata(station: RadioStation, meta: NowPlayingMetadata, artworkData: ByteArray?) {
        val currentIndex = player.currentMediaItemIndex
        val currentItem = player.currentMediaItem ?: return
        
        if (currentItem.mediaId != station.mediaId && currentItem.mediaId != station.streamUrl) return

        // Check if anything actually changed to avoid unnecessary notification flashes
        val newTitle = meta.track.ifEmpty { station.name }
        val newArtist = meta.artist.ifEmpty { "Radio" }
        val newAlbum = meta.album
        
        if (currentItem.mediaMetadata.title == newTitle && 
            currentItem.mediaMetadata.artist == newArtist &&
            currentItem.mediaMetadata.albumTitle == newAlbum &&
            artworkData?.contentEquals(lastArtworkBytes) == true) {
            return
        }

        val newMetadata = MediaMetadata.Builder()
            .setTitle(newTitle)
            .setArtist(newArtist)
            .setAlbumTitle(newAlbum)
            .setIsBrowsable(false)
            .setIsPlayable(true)
            .apply {
                if (artworkData != null) {
                    setArtworkData(artworkData, MediaMetadata.PICTURE_TYPE_FRONT_COVER)
                    // Also set Uri if we have one, as some systems (Android Auto/Lockscreen) prefer it
                    meta.coverUrl?.let { setArtworkUri(it.toUri()) }
                } else {
                    setArtworkUri("android.resource://${context.packageName}/${station.logoResId}".toUri())
                }
            }
            .build()

        // While casting, never replace the item: on the remote player that restarts the stream.
        if (player is CastMetadataPlayer && player.isRemote) {
            player.setNowPlaying(currentItem.mediaId, newMetadata)
            return
        }

        val updatedItem = currentItem.buildUpon()
            .setMediaMetadata(newMetadata)
            .build()
        
        player.replaceMediaItem(currentIndex, updatedItem)
        player.playlistMetadata = newMetadata
    }

    private suspend fun fetchArtworkBytes(url: String): ByteArray? {
        val loader = ImageLoader(context)
        val request = ImageRequest.Builder(context)
            .data(url)
            .size(500, 500)
            .allowHardware(false)
            .build()
        
        return try {
            val result = loader.execute(request)
            if (result is SuccessResult) {
                val bitmap = (result.drawable as? BitmapDrawable)?.bitmap
                bitmap?.let {
                    val stream = ByteArrayOutputStream()
                    it.compress(Bitmap.CompressFormat.JPEG, 85, stream)
                    stream.toByteArray()
                }
            } else null
        } catch (e: Exception) {
            StreamLog.w("MetadataManager", "Failed to fetch artwork: ${e.message}")
            null
        }
    }
}
