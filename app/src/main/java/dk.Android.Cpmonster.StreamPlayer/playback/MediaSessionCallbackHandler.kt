package dk.Android.Cpmonster.StreamPlayer.playback

import dk.Android.Cpmonster.StreamPlayer.util.StreamLog
import android.os.Bundle
import androidx.annotation.OptIn
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.LibraryResult
import androidx.media3.session.MediaLibraryService
import androidx.media3.session.MediaSession
import androidx.media3.session.SessionError
import com.google.common.collect.ImmutableList
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionResult
import dk.Android.Cpmonster.StreamPlayer.data.QueueItem
import dk.Android.Cpmonster.StreamPlayer.data.RadioStation
import dk.Android.Cpmonster.StreamPlayer.playback.MusicService.Companion.ARG_SLEEP_TIMER_MINUTES
import dk.Android.Cpmonster.StreamPlayer.playback.MusicService.Companion.COMMAND_CANCEL_SLEEP_TIMER
import dk.Android.Cpmonster.StreamPlayer.playback.MusicService.Companion.COMMAND_START_SLEEP_TIMER

@OptIn(UnstableApi::class)
class MediaSessionCallbackHandler(
    private val packageName: String,
    private val stations: List<RadioStation>,
    private val isRetryingProvider: () -> Boolean,
    private val sleepTimerActiveProvider: () -> Boolean,
    private val sleepTimerRemainingProvider: () -> Long,
    private val upNextProvider: () -> List<QueueItem>,
    private val onSleepTimerStart: (Int) -> Unit,
    private val onSleepTimerCancel: () -> Unit
) : MediaLibraryService.MediaLibrarySession.Callback {

    override fun onConnect(
        session: MediaSession,
        controller: MediaSession.ControllerInfo
    ): MediaSession.ConnectionResult {
        StreamLog.i("MediaSessionCallback", "onConnect attempt from: ${controller.packageName}")
        
        val sessionExtras = Bundle()
        sessionExtras.putBoolean("is_retrying", isRetryingProvider())
        sessionExtras.putBoolean(MusicService.EXTRA_SLEEP_TIMER_ACTIVE, sleepTimerActiveProvider())
        sessionExtras.putLong(MusicService.EXTRA_SLEEP_TIMER_REMAINING, sleepTimerRemainingProvider())
        
        // For MediaLibrarySession, the AcceptedResultBuilder defaults to ALL library commands.
        // We start with this full set to ensure Android Auto can browse.
        val builder = MediaSession.ConnectionResult.AcceptedResultBuilder(session)
            .setSessionExtras(sessionExtras)

        // Get the default session commands (which for LibrarySession includes browsing)
        // and append our custom ones.
        val availableSessionCommands = builder.build().availableSessionCommands.buildUpon()
            .add(SessionCommand(COMMAND_START_SLEEP_TIMER, Bundle.EMPTY))
            .add(SessionCommand(COMMAND_CANCEL_SLEEP_TIMER, Bundle.EMPTY))
            .build()
        
        builder.setAvailableSessionCommands(availableSessionCommands)

        StreamLog.i("MediaSessionCallback", "onConnect ACCEPTED for: ${controller.packageName}")
        return builder.build()
    }

    override fun onCustomCommand(
        session: MediaSession,
        controller: MediaSession.ControllerInfo,
        customCommand: SessionCommand,
        args: Bundle
    ): ListenableFuture<SessionResult> {
        val action = customCommand.customAction
        val code = customCommand.commandCode
        StreamLog.i("MediaSessionCallback", "onCustomCommand: action=$action, code=$code")

        when (action) {
            COMMAND_START_SLEEP_TIMER -> {
                val minutes = args.getInt(ARG_SLEEP_TIMER_MINUTES, 0)
                StreamLog.i("MediaSessionCallback", "Start sleep timer: $minutes min")
                onSleepTimerStart(minutes)
            }
            COMMAND_CANCEL_SLEEP_TIMER -> {
                StreamLog.i("MediaSessionCallback", "Cancel sleep timer")
                onSleepTimerCancel()
            }
        }
        return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
    }

    override fun onGetLibraryRoot(
        session: MediaLibraryService.MediaLibrarySession,
        browser: MediaSession.ControllerInfo,
        params: MediaLibraryService.LibraryParams?
    ): ListenableFuture<LibraryResult<MediaItem>> {
        StreamLog.i("MediaSessionCallback", "onGetLibraryRoot requested by: ${browser.packageName}")
        
        val rootExtras = Bundle()
        AutomotiveUtils.applyListStyleHints(rootExtras)

        val rootItem = MediaItem.Builder()
            .setMediaId(AutomotiveUtils.ROOT_ID)
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle("Stations")
                    .setIsBrowsable(true)
                    .setIsPlayable(false)
                    .setExtras(rootExtras)
                    .build()
            )
            .build()
            
        StreamLog.i("MediaSessionCallback", "Returning root: ${AutomotiveUtils.ROOT_ID}")
        return Futures.immediateFuture(LibraryResult.ofItem(rootItem, params))
    }

    override fun onGetChildren(
        session: MediaLibraryService.MediaLibrarySession,
        browser: MediaSession.ControllerInfo,
        parentId: String,
        page: Int,
        pageSize: Int,
        params: MediaLibraryService.LibraryParams?
    ): ListenableFuture<LibraryResult<ImmutableList<MediaItem>>> {
        StreamLog.i("MediaSessionCallback", "onGetChildren: parentId=$parentId, from=${browser.packageName}")
        val items = mutableListOf<MediaItem>()
        when (parentId) {
            AutomotiveUtils.ROOT_ID -> {
                // Flatten: Show all stations directly at the root
                stations.forEach { station ->
                    items.add(MediaItemFactory.createStationMediaItem(station, packageName))
                }
                // Also add "Up Next" as a browsable folder if there are items
                if (upNextProvider().isNotEmpty()) {
                    items.add(createFolderItem(AutomotiveUtils.UP_NEXT_ID, "Up Next"))
                }
            }
            AutomotiveUtils.UP_NEXT_ID -> {
                upNextProvider().forEachIndexed { index, queueItem ->
                    items.add(
                        MediaItem.Builder()
                            .setMediaId("queue_$index")
                            .setMediaMetadata(
                                MediaMetadata.Builder()
                                    .setTitle(queueItem.track)
                                    .setArtist(queueItem.artist)
                                    .setAlbumTitle(queueItem.album)
                                    .setIsBrowsable(false)
                                    .setIsPlayable(true)
                                    .build()
                            )
                            .build()
                    )
                }
            }
        }
        StreamLog.i("MediaSessionCallback", "Returning ${items.size} children for $parentId")
        return Futures.immediateFuture(LibraryResult.ofItemList(ImmutableList.copyOf(items), params))
    }

    override fun onGetItem(
        session: MediaLibraryService.MediaLibrarySession,
        browser: MediaSession.ControllerInfo,
        mediaId: String
    ): ListenableFuture<LibraryResult<MediaItem>> {
        StreamLog.i("MediaSessionCallback", "onGetItem: mediaId=$mediaId from ${browser.packageName}")
        val station = stations.find { it.mediaId == mediaId || it.streamUrl == mediaId }
        val item = station?.let { MediaItemFactory.createStationMediaItem(it, packageName) }

        return if (item != null) {
            Futures.immediateFuture(LibraryResult.ofItem(item, null))
        } else {
            Futures.immediateFuture(LibraryResult.ofError(SessionError.ERROR_BAD_VALUE))
        }
    }

    override fun onAddMediaItems(
        mediaSession: MediaSession,
        controller: MediaSession.ControllerInfo,
        mediaItems: List<MediaItem>
    ): ListenableFuture<List<MediaItem>> {
        StreamLog.i("MediaSessionCallback", "onAddMediaItems: ${mediaItems.size} items from ${controller.packageName}")
        val updatedItems = mediaItems.map { item ->
            val station = stations.find { it.mediaId == item.mediaId || it.streamUrl == item.mediaId }
            if (station != null) {
                MediaItemFactory.createStationMediaItem(station, packageName)
            } else {
                item
            }
        }
        return Futures.immediateFuture(updatedItems)
    }

    override fun onSetMediaItems(
        mediaSession: MediaSession,
        controller: MediaSession.ControllerInfo,
        mediaItems: List<MediaItem>,
        startIndex: Int,
        startPositionMs: Long
    ): ListenableFuture<MediaSession.MediaItemsWithStartPosition> {
        StreamLog.i("MediaSessionCallback", "onSetMediaItems: ${mediaItems.size} items, index=$startIndex from ${controller.packageName}")
        if (mediaItems.size == 1) {
            val requestedId = mediaItems[0].mediaId
            val index = stations.indexOfFirst { it.mediaId == requestedId || it.streamUrl == requestedId }
            if (index != -1) {
                val fullPlaylist = stations.map { MediaItemFactory.createStationMediaItem(it, packageName) }
                return Futures.immediateFuture(
                    MediaSession.MediaItemsWithStartPosition(ImmutableList.copyOf(fullPlaylist), index, startPositionMs)
                )
            }
        }
        return Futures.immediateFuture(
            MediaSession.MediaItemsWithStartPosition(ImmutableList.copyOf(mediaItems), startIndex, startPositionMs)
        )
    }

    private fun createFolderItem(id: String, title: String): MediaItem {
        return MediaItem.Builder()
            .setMediaId(id)
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(title)
                    .setIsBrowsable(true)
                    .setIsPlayable(false)
                    .build()
            )
            .build()
    }
}
