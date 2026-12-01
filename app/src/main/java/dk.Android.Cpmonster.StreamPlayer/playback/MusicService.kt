package dk.Android.Cpmonster.StreamPlayer.playback

import android.app.PendingIntent
import android.content.Intent
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.os.Bundle
import dk.Android.Cpmonster.StreamPlayer.util.StreamLog
import androidx.core.net.toUri
import androidx.media3.cast.Cast
import androidx.media3.cast.CastPlayer
import androidx.media3.common.C
import androidx.media3.common.DeviceInfo
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaLibraryService
import androidx.media3.session.MediaSession
import dk.Android.Cpmonster.StreamPlayer.data.QueueItem
import dk.Android.Cpmonster.StreamPlayer.data.StationDataFetcher
import dk.Android.Cpmonster.StreamPlayer.data.sampleStations
import dk.Android.Cpmonster.StreamPlayer.ui.MainActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.seconds

@UnstableApi
class MusicService : MediaLibraryService() {
    private var mediaSession: MediaLibrarySession? = null

    /**
     * The session player. When Cast is supported: [CastMetadataPlayer] → [CastPlayer] → local ExoPlayer
     * (CastPlayer switches local <-> remote and transfers state itself; CastMetadataPlayer overlays
     * now-playing titles while casting). Otherwise the ExoPlayer directly.
     */
    private lateinit var player: Player
    private lateinit var playerListener: PlayerEventListener

    /** True while playback is on a Cast device. */
    private val isCasting: Boolean
        get() = ::player.isInitialized && player.deviceInfo.playbackType == DeviceInfo.PLAYBACK_TYPE_REMOTE

    /** Local <-> remote switch: drop any local retry/watchdog state so it can't act on the other player. */
    private val castStateListener = object : Player.Listener {
        override fun onDeviceInfoChanged(deviceInfo: DeviceInfo) {
            StreamLog.i("MusicService", "Active player: ${if (isCasting) "Cast (remote)" else "local"}")
            stopWatchdog()
            if (::retryManager.isInitialized) retryManager.reset()
        }

        // Debug timing of Cast start-up (session -> buffering -> ready). StreamLog.d is debug-build only.
        override fun onPlaybackStateChanged(playbackState: Int) {
            if (!isCasting) return
            val name = when (playbackState) {
                Player.STATE_IDLE -> "IDLE"
                Player.STATE_BUFFERING -> "BUFFERING"
                Player.STATE_READY -> "READY"
                Player.STATE_ENDED -> "ENDED"
                else -> playbackState.toString()
            }
            StreamLog.d("MusicService", "Cast playback state: $name (playWhenReady=${player.playWhenReady})")
            if (playbackState == Player.STATE_READY) logReceiverMediaInfo()
        }

        override fun onIsPlayingChanged(isPlaying: Boolean) {
            if (isCasting) StreamLog.d("MusicService", "Cast isPlaying=$isPlaying")
        }
    }

    /** Debug: what the receiver itself reports as current media (to see whether our image arrives). */
    private fun logReceiverMediaInfo() {
        runCatching {
            val info = com.google.android.gms.cast.framework.CastContext.getSharedInstance()
                ?.sessionManager?.currentCastSession?.remoteMediaClient?.mediaInfo ?: return
            val m = info.metadata
            StreamLog.d(
                "CastTransfer",
                "receiver has: type=${m?.mediaType} title=${m?.getString(com.google.android.gms.cast.MediaMetadata.KEY_TITLE)} " +
                    "artist=${m?.getString(com.google.android.gms.cast.MediaMetadata.KEY_ARTIST)} " +
                    "images=${m?.images?.map { it.url }} contentType=${info.contentType} streamType=${info.streamType}"
            )
        }
    }

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    
    private lateinit var retryManager: RetryManager
    private lateinit var metadataManager: MetadataManager
    private lateinit var sleepTimerManager: SleepTimerManager
    private var currentUpNext: List<QueueItem> = emptyList()

    private var watchdogJob: Job? = null

    private fun updateSessionExtras() {
        val active = if (::sleepTimerManager.isInitialized) sleepTimerManager.isActive.value else false
        val remaining = if (::sleepTimerManager.isInitialized) sleepTimerManager.remainingTimeMillis.value else 0L
        
        StreamLog.d("MusicService", "Updating session extras: active=$active, remaining=$remaining")
        val extras = Bundle().apply {
            putBoolean("is_retrying", retryManager.isRetrying)
            putBoolean(EXTRA_SLEEP_TIMER_ACTIVE, active)
            putLong(EXTRA_SLEEP_TIMER_REMAINING, remaining)
        }
        mediaSession?.sessionExtras = extras
        
        if ((retryManager.isRetrying && (player.playbackState == Player.STATE_IDLE)) || sleepTimerManager.isActive.value) {
            mediaSession?.setCustomLayout(emptyList()) 
        }
    }

    private fun startWatchdog() {
        watchdogJob?.cancel()
        if (isCasting) return // Receiver buffering is not ours to restart.
        watchdogJob = serviceScope.launch {
            delay(15.seconds)
            if (!isCasting && (player.playbackState == Player.STATE_BUFFERING) && player.playWhenReady) {
                StreamLog.w("MusicService", "Buffering watchdog triggered. Restarting stream.")
                retryManager.triggerRetry()
            }
        }
    }

    private fun stopWatchdog() {
        watchdogJob?.cancel()
        watchdogJob = null
    }

    private lateinit var connectivityManager: ConnectivityManager
    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            serviceScope.launch {
                // The phone's network coming back says nothing about the Chromecast's stream.
                if (::player.isInitialized && !isCasting) {
                    if (player.playWhenReady && (retryManager.isRetrying || player.playerError != null || player.playbackState == Player.STATE_IDLE) && mediaSession != null) {
                        delay(2.seconds)
                        retryPlayback()
                    }
                }
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        StreamLog.i("MusicService", "onCreate")
        try {
            connectivityManager = getSystemService(CONNECTIVITY_SERVICE) as ConnectivityManager

            player = createSessionPlayer(ExoPlayerFactory.create(this))

            retryManager = RetryManager(
                scope = serviceScope,
                onRetry = ::retryPlayback,
                onStateChanged = { updateSessionExtras() },
            )

            sleepTimerManager = SleepTimerManager(serviceScope)
            serviceScope.launch {
                sleepTimerManager.isActive.collect { updateSessionExtras() }
            }
            serviceScope.launch {
                sleepTimerManager.remainingTimeMillis.collect { updateSessionExtras() }
            }

            metadataManager = MetadataManager(
                context = this,
                scope = serviceScope,
                player = player,
                fetcher = StationDataFetcher(),
                onUpNextChanged = { queue ->
                    currentUpNext = queue
                    mediaSession?.notifyChildrenChanged(AutomotiveUtils.UP_NEXT_ID, queue.size, null)
                }
            )

            playerListener = PlayerEventListener(
                player = player,
                retryManager = retryManager,
                metadataManager = metadataManager,
                stations = sampleStations,
                isCasting = { isCasting },
                onBufferingStarted = { startWatchdog() },
                onBufferingStopped = { stopWatchdog() },
                onPlayWhenReadyChanged = { playWhenReady ->
                    if (!playWhenReady && sleepTimerManager.isActive.value) {
                        StreamLog.d("MusicService", "Playback paused manually while sleep timer active. Canceling timer.")
                        sleepTimerManager.stopTimer()
                    }
                }
            )
            player.addListener(playerListener)
            player.addListener(castStateListener)

            val networkRequest = NetworkRequest.Builder()
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .build()
            
            // Safety check for permissions, though we added it to manifest
            runCatching {
                connectivityManager.registerNetworkCallback(networkRequest, networkCallback)
            }.onFailure { e ->
                StreamLog.e("MusicService", "Failed to register network callback", e)
            }

            setupMediaSession()
            updateSessionExtras()
            setMediaNotificationProvider(StreamNotificationProvider(this))
        } catch (e: Exception) {
            StreamLog.e("MusicService", "FATAL error during onCreate", e)
            throw e 
        }
    }

    /**
     * Wraps [localPlayer] in a [CastPlayer] when Cast is available. Falls back to the local player
     * (Automotive, no Play Services, or any Cast init failure) so playback never depends on Cast.
     */
    private fun createSessionPlayer(localPlayer: ExoPlayer): Player {
        if (!CastSupport.isSupported(this)) {
            StreamLog.i("MusicService", "Cast not supported; using local player only.")
            return localPlayer
        }
        return try {
            Cast.getSingletonInstance(this).initialize()
            // All stations in station order: for next/previous while casting and after casting ends.
            val stationItems = { sampleStations.map { MediaItemFactory.createStationMediaItem(it, packageName) } }
            val castPlayer = CastPlayer.Builder(this)
                .setLocalPlayer(localPlayer)
                .setTransferCallback(LiveStreamTransferCallback(stationItems)) // live edge, one station to Cast
                .build()
            StreamLog.i("MusicService", "CastPlayer created (local player wrapped).")
            val castNowPlaying = CastNowPlaying()
            CastMetadataPlayer(
                castPlayer,
                enrichForReceiver = castNowPlaying::enrich,
                scope = serviceScope,
                stationItems = stationItems,
            )
        } catch (e: Exception) {
            StreamLog.e("MusicService", "CastPlayer init failed; using local player only.", e)
            localPlayer
        }
    }

    private fun setupMediaSession() {
        StreamLog.i("MusicService", "setupMediaSession")
        val sessionActivityPendingIntent = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE,
        )

        val callback = MediaSessionCallbackHandler(
            packageName = packageName,
            stations = sampleStations,
            isRetryingProvider = { retryManager.isRetrying },
            sleepTimerActiveProvider = { sleepTimerManager.isActive.value },
            sleepTimerRemainingProvider = { sleepTimerManager.remainingTimeMillis.value },
            upNextProvider = { currentUpNext },
            onSleepTimerStart = { minutes ->
                val durationMillis = if (minutes == -1) 10000L else minutes * 60 * 1000L
                StreamLog.d("MusicService", "Starting sleep timer for ${if (minutes == -1) "10 seconds" else "$minutes minutes"}")
                sleepTimerManager.startTimer(durationMillis) {
                    StreamLog.d("MusicService", "Sleep timer expired. Pausing playback.")
                    player.pause()
                }
            },
            onSleepTimerCancel = {
                StreamLog.d("MusicService", "Canceling sleep timer")
                sleepTimerManager.stopTimer()
            }
        )

        mediaSession = MediaLibrarySession.Builder(this, player, callback)
            .setSessionActivity(sessionActivityPendingIntent)
            .build()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaLibrarySession? {
        StreamLog.i("MusicService", "onGetSession from ${controllerInfo.packageName}")
        return mediaSession
    }

    override fun onDestroy() {
        StreamLog.i("MusicService", "onDestroy")
        if (::connectivityManager.isInitialized) {
            runCatching { connectivityManager.unregisterNetworkCallback(networkCallback) }
        }
        if (::metadataManager.isInitialized) metadataManager.stopPolling()
        if (::retryManager.isInitialized) retryManager.reset()
        if (::player.isInitialized) {
            if (::playerListener.isInitialized) player.removeListener(playerListener)
            player.removeListener(castStateListener)
            player.release() // Wrapper chain releases CastPlayer, which releases remote + local ExoPlayer.
        }
        mediaSession?.release()
        mediaSession = null
        super.onDestroy()
    }

    private fun retryPlayback() {
        if (!player.playWhenReady || isCasting) {
            retryManager.reset()
            return
        }
        if (player.playbackState == Player.STATE_IDLE || player.playerError != null) {
            player.prepare()
        }
        player.play()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        intent?.let {
            val url = it.getStringExtra(EXTRA_URL)
            val title = it.getStringExtra(EXTRA_TITLE)
            val artist = it.getStringExtra(EXTRA_ARTIST)
            val album = it.getStringExtra(EXTRA_ALBUM)
            val artworkUri = it.getStringExtra(EXTRA_ARTWORK_URI)

            url?.let { streamUrl ->
                playStream(streamUrl, title, artist, album, artworkUri)
            }
        }
        return super.onStartCommand(intent, flags, startId)
    }

    private fun playStream(url: String, title: String?, artist: String?, album: String?, artworkUri: String?) {
        retryManager.reset()

        val index = sampleStations.indexOfFirst { it.mediaId == url || it.streamUrl == url }
        if (index != -1) {
            val station = sampleStations[index]
            val fullPlaylist = sampleStations.map { MediaItemFactory.createStationMediaItem(it, packageName) }
            player.setMediaItems(fullPlaylist, index, C.TIME_UNSET)
            metadataManager.startPolling(station)
        } else {
            val metadata = MediaMetadata.Builder()
                .setTitle(title ?: "StreamPlayer")
                .setArtist(artist ?: "")
                .setAlbumTitle(album ?: "")
                .apply { artworkUri?.let { setArtworkUri(it.toUri()) } }
                .build()

            val mediaItem = MediaItem.Builder()
                .setMediaId(url)
                .setUri(url)
                .setMediaMetadata(metadata)
                .build()

            player.setMediaItem(mediaItem)
        }
        player.prepare()
        player.play()
    }

    companion object {
        const val EXTRA_URL = "extra_stream_url"
        const val EXTRA_TITLE = "extra_stream_title"
        const val EXTRA_ARTIST = "extra_stream_artist"
        const val EXTRA_ALBUM = "extra_stream_album"
        const val EXTRA_ARTWORK_URI = "extra_stream_artwork_uri"

        const val COMMAND_START_SLEEP_TIMER = "start_sleep_timer"
        const val COMMAND_CANCEL_SLEEP_TIMER = "cancel_sleep_timer"
        const val ARG_SLEEP_TIMER_MINUTES = "arg_sleep_timer_minutes"
        const val EXTRA_SLEEP_TIMER_ACTIVE = "sleep_timer_active"
        const val EXTRA_SLEEP_TIMER_REMAINING = "sleep_timer_remaining"
    }
}
