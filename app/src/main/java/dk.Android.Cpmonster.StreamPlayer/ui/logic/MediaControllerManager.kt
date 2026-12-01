package dk.Android.Cpmonster.StreamPlayer.ui.logic

import dk.Android.Cpmonster.StreamPlayer.util.StreamLog
import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import android.util.Log
import androidx.annotation.OptIn
import androidx.core.net.toUri
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.MediaController
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionToken
import coil.ImageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.MoreExecutors
import dk.Android.Cpmonster.StreamPlayer.data.RadioStation
import dk.Android.Cpmonster.StreamPlayer.data.sampleStations
import dk.Android.Cpmonster.StreamPlayer.playback.MusicService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.ByteArrayOutputStream

@OptIn(UnstableApi::class)
class MediaControllerManager(private val context: Context) {
    companion object {
        /**
         * True if the player's current item already is the station for [requestedUrl]. The service
         * swaps a requested stream URL for the station item (mediaId like "station_entranced"),
         * and the Cast receiver keeps that mediaId, so both forms count as a match.
         */
        internal fun isAlreadyCurrent(currentMediaId: String?, requestedUrl: String): Boolean {
            if (currentMediaId.isNullOrEmpty()) return false
            if (currentMediaId == requestedUrl) return true
            return sampleStations.any { it.streamUrl == requestedUrl && it.mediaId == currentMediaId }
        }

        /**
         * The station the player is on, if it is active (not IDLE) and on a *different* station than
         * [requestedUrl]; null otherwise (then the requested station should be set as usual).
         */
        internal fun stationToAdopt(playbackState: Int, currentMediaId: String?, requestedUrl: String): RadioStation? {
            if (playbackState == Player.STATE_IDLE || currentMediaId.isNullOrEmpty()) return null
            if (isAlreadyCurrent(currentMediaId, requestedUrl)) return null
            return sampleStations.firstOrNull { it.mediaId == currentMediaId || it.streamUrl == currentMediaId }
        }
    }

    private val scope = CoroutineScope(Dispatchers.Main)
    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var controller: MediaController? = null

    private var setMediaItemJob: Job? = null

    private val _isPlaying = MutableStateFlow(value = false)
    val isPlaying = _isPlaying.asStateFlow()

    private val _playbackError = MutableStateFlow<String?>(null)
    val playbackError = _playbackError.asStateFlow()

    private val _isBuffering = MutableStateFlow(value = false)
    val isBuffering = _isBuffering.asStateFlow()

    private val _playWhenReady = MutableStateFlow(value = false)
    val playWhenReady = _playWhenReady.asStateFlow()

    private val _isRetrying = MutableStateFlow(value = false)
    val isRetrying = _isRetrying.asStateFlow()

    private val _sleepTimerRemainingMillis = MutableStateFlow(0L)
    val sleepTimerRemainingMillis = _sleepTimerRemainingMillis.asStateFlow()

    private val _isSleepTimerActive = MutableStateFlow(false)
    val isSleepTimerActive = _isSleepTimerActive.asStateFlow()

    private val _currentMediaId = MutableStateFlow<String?>(null)
    val currentMediaId = _currentMediaId.asStateFlow()

    var pendingMediaId: String? = null
        private set

    private var lastManualChangeTime: Long = 0

    fun isIgnoringExternalChanges(): Boolean {
        val now = System.currentTimeMillis()
        // Ignore external updates if we just changed station (2s grace period)
        // OR if the player hasn't reached our target station yet.
        return (now - lastManualChangeTime < 2000) || (pendingMediaId != null)
    }

    private var lastArtworkUri: String? = null
    private var lastArtworkBytes: ByteArray? = null
    private var lastMetadataHash: Int = 0

    internal val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _isPlaying.value = isPlaying
            if (isPlaying) {
                _playbackError.value = null
            }
        }

        override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
            _playWhenReady.value = playWhenReady
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            val newId = mediaItem?.mediaId
            StreamLog.d("MediaControllerManager", "[SYNC] onMediaItemTransition: player reached $newId (reason=$reason)")
            _currentMediaId.value = newId
            if (newId == pendingMediaId) {
                StreamLog.d("MediaControllerManager", "[SYNC] Target station reached. Clearing pending guard.")
                pendingMediaId = null
            }
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            _isBuffering.value = playbackState == Player.STATE_BUFFERING
            if (playbackState == Player.STATE_READY) {
                _playbackError.value = null
            }
        }

        override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
            _playbackError.value = "Playback error: ${error.errorCodeName}. Retrying..."
        }
    }

    private val controllerListener = object : MediaController.Listener {
        override fun onExtrasChanged(controller: MediaController, extras: android.os.Bundle) {
            _isRetrying.value = extras.getBoolean("is_retrying", false)
            _isSleepTimerActive.value = extras.getBoolean(MusicService.EXTRA_SLEEP_TIMER_ACTIVE, false)
            _sleepTimerRemainingMillis.value = extras.getLong(MusicService.EXTRA_SLEEP_TIMER_REMAINING, 0L)
        }
    }

    @OptIn(UnstableApi::class)
    fun connect() {
        if (controllerFuture != null) return

        val sessionToken = SessionToken(context, ComponentName(context, MusicService::class.java))
        controllerFuture = MediaController.Builder(context, sessionToken)
            .setListener(controllerListener)
            .buildAsync()
        controllerFuture?.addListener(
            {
                controller = controllerFuture?.get()
                controller?.addListener(playerListener)
                _isPlaying.value = controller?.isPlaying ?: false
                _playWhenReady.value = controller?.playWhenReady ?: false
                _isBuffering.value = controller?.playbackState == Player.STATE_BUFFERING
                _isRetrying.value = controller?.sessionExtras?.getBoolean("is_retrying", false) ?: false
                _isSleepTimerActive.value = controller?.sessionExtras?.getBoolean(MusicService.EXTRA_SLEEP_TIMER_ACTIVE, false) ?: false
                _sleepTimerRemainingMillis.value = controller?.sessionExtras?.getLong(MusicService.EXTRA_SLEEP_TIMER_REMAINING, 0L) ?: 0L
                _currentMediaId.value = controller?.currentMediaItem?.mediaId
            },
            MoreExecutors.directExecutor(),
        )
    }

    fun startSleepTimer(minutes: Int) {
        StreamLog.i("MediaControllerManager", "startSleepTimer: $minutes min. Controller connected: ${controller != null}")
        val args = android.os.Bundle().apply {
            putInt(MusicService.ARG_SLEEP_TIMER_MINUTES, minutes)
        }
        val command = SessionCommand(MusicService.COMMAND_START_SLEEP_TIMER, android.os.Bundle.EMPTY)
        controller?.sendCustomCommand(command, args)
    }

    fun cancelSleepTimer() {
        StreamLog.i("MediaControllerManager", "cancelSleepTimer. Controller connected: ${controller != null}")
        val command = SessionCommand(MusicService.COMMAND_CANCEL_SLEEP_TIMER, android.os.Bundle.EMPTY)
        controller?.sendCustomCommand(command, android.os.Bundle.EMPTY)
    }

    /**
     * @param adoptPlayingStation first sync after the screen (re)opens: if the player is already on another
     *   station (e.g. switched from the notification), don't overwrite it – report it via [onAdopt] so the UI
     *   can select that station instead.
     */
    fun setMediaItem(
        url: String,
        title: String,
        artist: String = "",
        album: String = "",
        artworkUri: String? = null,
        playImmediately: Boolean = true,
        adoptPlayingStation: Boolean = false,
        onAdopt: (RadioStation) -> Unit = {},
    ) {
        setMediaItemJob?.cancel()
        lastMetadataHash = listOf(title, artist, album, artworkUri).hashCode()
        lastArtworkUri = artworkUri
        pendingMediaId = url
        lastManualChangeTime = System.currentTimeMillis()

        StreamLog.d("MediaControllerManager", "[SYNC] setMediaItem: requesting $url")

        setMediaItemJob = scope.launch {
            val artworkData = artworkUri?.let { fetchArtworkBytes(it) }
            lastArtworkBytes = artworkData

            if (controller == null) {
                // Not connected yet: the request is dropped, so don't leave a guard that blocks the
                // "follow the player" sync in MainScreen forever.
                pendingMediaId = null
                return@launch
            }

            controller?.let { controller ->
                if (adoptPlayingStation) {
                    stationToAdopt(controller.playbackState, controller.currentMediaItem?.mediaId, url)?.let { playing ->
                        StreamLog.d("MediaControllerManager", "[SYNC] Player already on ${playing.mediaId}; adopting it instead of $url.")
                        pendingMediaId = null
                        lastManualChangeTime = 0
                        onAdopt(playing)
                        return@launch
                    }
                }

                // Re-creating the activity (e.g. rotation) re-requests the current station. Replacing the
                // item would restart the stream (and reload it on the Chromecast while casting), so don't.
                if (controller.playbackState != Player.STATE_IDLE &&
                    isAlreadyCurrent(controller.currentMediaItem?.mediaId, url)
                ) {
                    StreamLog.d("MediaControllerManager", "[SYNC] $url already current; not re-setting media item.")
                    pendingMediaId = null
                    if (playImmediately && !controller.playWhenReady) controller.play()
                    return@launch
                }

                val metadata = MediaMetadata.Builder()
                    .setTitle(title)
                    .setArtist(artist)
                    .setAlbumTitle(album)
                    .apply {
                        artworkData?.let { data ->
                            setArtworkData(data, MediaMetadata.PICTURE_TYPE_FRONT_COVER)
                        }
                        artworkUri?.let { setArtworkUri(it.toUri()) }
                    }
                    .build()

                val mediaItem = MediaItem.Builder()
                    .setMediaId(url)
                    .setUri(url)
                    .setMediaMetadata(metadata)
                    .build()

                controller.setMediaItem(mediaItem)
                controller.prepare()
                if (playImmediately) {
                    controller.play()
                }
            }
        }
    }

    fun togglePlayPause() {
        controller?.let {
            val isPlayingIntent = it.playWhenReady
            StreamLog.d("MediaControllerManager", "togglePlayPause: isPlayingIntent=$isPlayingIntent, state=${it.playbackState}")

            if (isPlayingIntent) {
                StreamLog.d("MediaControllerManager", "Calling controller.pause()")
                it.pause()
            } else {
                StreamLog.d("MediaControllerManager", "Calling controller.prepare() and play()")
                if (it.playbackState == Player.STATE_IDLE || it.playbackState == Player.STATE_ENDED) {
                    it.prepare()
                }
                it.play()
            }
        }
    }

    fun updateMetadata(title: String, artist: String, album: String = "", artworkUri: String? = null) {
        val currentHash = listOf(title, artist, album, artworkUri).hashCode()
        if (currentHash == lastMetadataHash) return
        lastMetadataHash = currentHash

        scope.launch {
            val artworkData = artworkUri?.let { uri ->
                if (uri == lastArtworkUri) {
                    lastArtworkBytes
                } else {
                    fetchArtworkBytes(uri).also { bytes ->
                        lastArtworkUri = uri
                        lastArtworkBytes = bytes
                    }
                }
            }

            controller?.let { controller ->
                val metadata = MediaMetadata.Builder()
                    .setTitle(title)
                    .setArtist(artist)
                    .setAlbumTitle(album)
                    .apply {
                        artworkData?.let { data ->
                            setArtworkData(data, MediaMetadata.PICTURE_TYPE_FRONT_COVER)
                        }
                        artworkUri?.let { setArtworkUri(it.toUri()) }
                    }
                    .build()

                // Update session metadata which is what the notification usually displays
                controller.playlistMetadata = metadata

                // Also update the current item's metadata if it exists
                controller.currentMediaItem?.let { currentItem ->
                    controller.replaceMediaItem(
                        controller.currentMediaItemIndex,
                        currentItem.buildUpon().setMediaMetadata(metadata).build(),
                    )
                }
            }
        }
    }

    private suspend fun fetchArtworkBytes(url: String): ByteArray? {
        val loader = ImageLoader(context)
        val request = ImageRequest.Builder(context)
            .data(url)
            .size(500, 500) // Reasonable size for notification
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
        } catch (_: Exception) {
            null
        }
    }

    fun release() {
        controller?.removeListener(playerListener)
        controllerFuture?.let { MediaController.releaseFuture(it) }
        controller = null
        controllerFuture = null
    }
}
