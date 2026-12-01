package dk.Android.Cpmonster.StreamPlayer.playback

import androidx.media3.common.PlaybackException
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.BehindLiveWindowException
import io.mockk.mockk
import io.mockk.verify
import org.junit.Assert.assertFalse
import org.junit.Test

@UnstableApi
class PlayerEventListenerTest {

    private val player = mockk<ExoPlayer>(relaxed = true)
    private val retryManager = mockk<RetryManager>(relaxed = true)
    private val metadataManager = mockk<MetadataManager>(relaxed = true)

    private val listener = PlayerEventListener(
        player = player,
        retryManager = retryManager,
        metadataManager = metadataManager,
        stations = emptyList()
    )

    @Test
    fun `load error schedules retry`() {
        val error = PlaybackException(
            "timeout", java.io.IOException("read timeout"),
            PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT
        )

        listener.onPlayerError(error)

        verify(exactly = 1) { retryManager.scheduleRetry() }
        verify(exactly = 0) { player.seekToDefaultPosition() }
    }

    @Test
    fun `behind live window re-seeks without retry`() {
        val error = PlaybackException(
            "behind", BehindLiveWindowException(),
            PlaybackException.ERROR_CODE_BEHIND_LIVE_WINDOW
        )

        listener.onPlayerError(error)

        verify { player.seekToDefaultPosition() }
        verify { player.prepare() }
        verify { player.play() }
        verify(exactly = 0) { retryManager.scheduleRetry() }
    }

    @Test
    fun `load error while casting does not schedule local retry`() {
        var buffering = true
        val castingListener = PlayerEventListener(
            player = player,
            retryManager = retryManager,
            metadataManager = metadataManager,
            stations = emptyList(),
            isCasting = { true },
            onBufferingStopped = { buffering = false }
        )
        val error = PlaybackException(
            "timeout", java.io.IOException("read timeout"),
            PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT
        )

        castingListener.onPlayerError(error)

        verify(exactly = 0) { retryManager.scheduleRetry() }
        verify(exactly = 0) { player.prepare() }
        assertFalse("watchdog must be stopped", buffering)
    }

    @Test
    fun `behind live window while casting is not handled locally`() {
        val castingListener = PlayerEventListener(
            player = player,
            retryManager = retryManager,
            metadataManager = metadataManager,
            stations = emptyList(),
            isCasting = { true }
        )

        castingListener.onPlayerError(
            PlaybackException("behind", BehindLiveWindowException(), PlaybackException.ERROR_CODE_BEHIND_LIVE_WINDOW)
        )

        verify(exactly = 0) { player.seekToDefaultPosition() }
        verify(exactly = 0) { retryManager.scheduleRetry() }
    }

    @Test
    fun `pause resets retry state`() {
        listener.onPlayWhenReadyChanged(false, 0)

        verify { retryManager.reset() }
    }
}
