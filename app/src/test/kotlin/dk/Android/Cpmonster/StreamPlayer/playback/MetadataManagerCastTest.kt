package dk.Android.Cpmonster.StreamPlayer.playback

import android.content.Context
import android.net.Uri
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import dk.Android.Cpmonster.StreamPlayer.data.NowPlayingMetadata
import dk.Android.Cpmonster.StreamPlayer.data.RadioStation
import dk.Android.Cpmonster.StreamPlayer.data.StationDataFetcher
import dk.Android.Cpmonster.StreamPlayer.data.StationResponse
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.slot
import io.mockk.unmockkStatic
import io.mockk.verify
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
@UnstableApi
class MetadataManagerCastTest {

    private val station = RadioStation(
        id = 1,
        mediaId = "station_adagio",
        name = "Adagio.FM",
        streamUrl = "http://hi5.adagio.fm",
        siteUrl = "http://adagio.fm",
        bgHex = "#221100",
        titleHex = "#6B4C33",
        logoResId = 0
    )

    private val currentItem = MediaItem.Builder()
        .setMediaId(station.mediaId)
        .setMediaMetadata(MediaMetadata.Builder().setTitle(station.name).build())
        .build()

    private val fetcher = mockk<StationDataFetcher> {
        coEvery { fetchMetadata(any(), any()) } returns StationResponse(
            nowPlaying = NowPlayingMetadata(artist = "Bach", track = "Air", album = "Suite 3"),
            queue = emptyList(),
            history = emptyList()
        )
    }

    @Before
    fun stubUri() {
        // android.net.Uri is a stub on the JVM (parse() returns null → Kotlin NPE in toUri()).
        mockkStatic(Uri::class)
        every { Uri.parse(any()) } returns mockk(relaxed = true)
    }

    @After
    fun unstubUri() = unmockkStatic(Uri::class)

    private fun TestScope.pollOnce(player: Player) {
        val manager = MetadataManager(
            context = mockk<Context>(relaxed = true),
            scope = this,
            player = player,
            fetcher = fetcher,
            onUpNextChanged = {}
        )
        manager.startPolling(station)
        runCurrent()
        manager.stopPolling()
    }

    @Test
    fun `while casting, titles go to the overlay and the item is not replaced`() = runTest {
        val player = mockk<CastMetadataPlayer>(relaxed = true) {
            every { isRemote } returns true
            every { currentMediaItem } returns currentItem
            every { currentMediaItemIndex } returns 0
        }
        val metadata = slot<MediaMetadata>()

        pollOnce(player)

        verify(exactly = 1) { player.setNowPlaying(station.mediaId, capture(metadata)) }
        verify(exactly = 0) { player.replaceMediaItem(any(), any()) }
        assertEquals("Air", metadata.captured.title)
        assertEquals("Bach", metadata.captured.artist)
    }

    @Test
    fun `local playback replaces the current item`() = runTest {
        val player = mockk<Player>(relaxed = true) {
            every { currentMediaItem } returns currentItem
            every { currentMediaItemIndex } returns 0
        }

        pollOnce(player)

        verify(exactly = 1) { player.replaceMediaItem(0, any()) }
    }

    @Test
    fun `CastMetadataPlayer when not remote still replaces the item`() = runTest {
        val player = mockk<CastMetadataPlayer>(relaxed = true) {
            every { isRemote } returns false
            every { currentMediaItem } returns currentItem
            every { currentMediaItemIndex } returns 0
        }

        pollOnce(player)

        verify(exactly = 1) { player.replaceMediaItem(0, any()) }
        verify(exactly = 0) { player.setNowPlaying(any(), any()) }
    }
}
