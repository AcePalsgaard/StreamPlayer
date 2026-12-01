package dk.Android.Cpmonster.StreamPlayer.playback

import android.net.Uri
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import dk.Android.Cpmonster.StreamPlayer.data.NowPlayingMetadata
import dk.Android.Cpmonster.StreamPlayer.data.StationDataFetcher
import dk.Android.Cpmonster.StreamPlayer.data.StationResponse
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Before
import org.junit.Test

class CastNowPlayingTest {

    private val coverUri = mockk<Uri> { every { scheme } returns "https" }

    private val stationItem = MediaItem.Builder()
        .setMediaId("station_1980s")
        .setMediaMetadata(MediaMetadata.Builder().setTitle("1980s.FM").setArtist("Radio").build())
        .build()

    @Before
    fun stubUri() {
        mockkStatic(Uri::class)
        every { Uri.parse(any()) } returns coverUri
    }

    @After
    fun unstubUri() = unmockkStatic(Uri::class)

    @Test
    fun `withNowPlaying puts track, artist, album and cover on the item`() {
        val np = NowPlayingMetadata(artist = "Guns N' Roses", track = "Paradise City", album = "Appetite", coverUrl = "https://x/c.jpg")

        val m = withNowPlaying(stationItem, np).mediaMetadata

        assertEquals("Paradise City", m.title)
        assertEquals("Guns N' Roses", m.artist)
        assertEquals("Appetite", m.albumTitle)
        assertSame(coverUri, m.artworkUri)
    }

    @Test
    fun `withNowPlaying falls back to station name and Radio, keeps item without data`() {
        val m = withNowPlaying(stationItem, NowPlayingMetadata()).mediaMetadata
        assertEquals("1980s.FM", m.title)
        assertEquals("Radio", m.artist)
        assertNull(m.albumTitle)

        assertSame(stationItem, withNowPlaying(stationItem, null))
    }

    @Test
    fun `enrich uses the fetcher`() = runTest {
        val fetcher = mockk<StationDataFetcher> {
            coEvery { fetchMetadata(any(), any()) } returns StationResponse(
                NowPlayingMetadata(artist = "A-ha", track = "Take On Me"), emptyList(), emptyList()
            )
        }

        val m = CastNowPlaying(fetcher).enrich(stationItem).mediaMetadata

        assertEquals("Take On Me", m.title)
        assertEquals("A-ha", m.artist)
    }

    @Test
    fun `enrich gives up after the timeout and keeps the station item`() = runTest {
        val fetcher = mockk<StationDataFetcher> {
            coEvery { fetchMetadata(any(), any()) } coAnswers { delay(10_000); error("too late") }
        }

        val result = CastNowPlaying(fetcher, timeoutMs = 2_500).enrich(stationItem)

        assertSame(stationItem, result)
    }
}
