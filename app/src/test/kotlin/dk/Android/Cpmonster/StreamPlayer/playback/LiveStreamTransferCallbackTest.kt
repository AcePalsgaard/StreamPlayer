package dk.Android.Cpmonster.StreamPlayer.playback

import android.net.Uri
import androidx.media3.common.C
import androidx.media3.common.DeviceInfo
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.slot
import io.mockk.unmockkStatic
import io.mockk.verify
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Before
import org.junit.Test

@UnstableApi
class LiveStreamTransferCallbackTest {

    private val stations = listOf("station_adagio", "station_entranced", "station_1980s")
        .map { MediaItem.Builder().setMediaId(it).build() }

    private fun player(remote: Boolean) = mockk<Player>(relaxed = true) {
        every { deviceInfo } returns DeviceInfo.Builder(
            if (remote) DeviceInfo.PLAYBACK_TYPE_REMOTE else DeviceInfo.PLAYBACK_TYPE_LOCAL
        ).build()
    }

    // android.net.Uri is a JVM stub (parse() returns null); station items now get a parsed web logo.
    @Before
    fun stubUri() {
        mockkStatic(Uri::class)
        every { Uri.parse(any()) } answers { uri("https") }
    }

    @After
    fun unstubUri() = unmockkStatic(Uri::class)

    @Test
    fun `to Cast - only the current station, at the live edge`() {
        val target = player(remote = true)
        val sent = slot<List<MediaItem>>()

        // What PlayerTransferState.setToPlayer does: full list, current index, time listened.
        LiveEdgePlayer(target).setMediaItems(stations, 1, 120_000L)

        verify(exactly = 1) { target.setMediaItems(capture(sent), 0, C.TIME_UNSET) }
        assertEquals(listOf("station_entranced"), sent.captured.map { it.mediaId })
        verify(exactly = 0) { target.setMediaItems(stations, any(), any()) }
    }

    @Test
    fun `to local - single station from the receiver becomes the full station list again`() {
        val target = player(remote = false)
        val fromReceiver = MediaItem.Builder().setMediaId("station_1980s")
            .setMediaMetadata(MediaMetadata.Builder().setTitle("Take On Me").build()).build()
        val sent = slot<List<MediaItem>>()

        LiveEdgePlayer(target) { stations }.setMediaItems(listOf(fromReceiver), 0, 4_000L)

        verify(exactly = 1) { target.setMediaItems(capture(sent), 2, C.TIME_UNSET) }
        assertEquals(listOf("station_adagio", "station_entranced", "station_1980s"), sent.captured.map { it.mediaId })
        assertEquals("Take On Me", sent.captured[2].mediaMetadata.title) // current-track metadata kept
    }

    @Test
    fun `withAllStations - nothing to expand for lists, unknown items or no stations`() {
        assertNull(withAllStations(stations, 1, stations))
        assertNull(withAllStations(listOf(MediaItem.Builder().setMediaId("x").build()), 0, stations))
        assertNull(withAllStations(listOf(stations[0]), 0, emptyList()))
    }

    @Test
    fun `to local - full list and index kept, at the live edge`() {
        val target = player(remote = false)

        LiveEdgePlayer(target).setMediaItems(stations, 2, 5_000L)

        verify(exactly = 1) { target.setMediaItems(stations, 2, C.TIME_UNSET) }
    }

    @Test
    fun `currentItemOnly trims to the selected item`() {
        val (items, index) = currentItemOnly(stations, 2)!!
        assertEquals(listOf("station_1980s"), items.map { it.mediaId })
        assertEquals(0, index)
    }

    private fun uri(scheme: String) = mockk<Uri> { every { this@mockk.scheme } returns scheme }

    private fun stationItem(artwork: Uri) = MediaItem.Builder()
        .setMediaId("station_sst")
        .setMediaMetadata(
            MediaMetadata.Builder()
                .setTitle("StreamingSoundtracks.com")
                .setArtist("Radio")
                .setMediaType(MediaMetadata.MEDIA_TYPE_RADIO_STATION)
                .setArtworkUri(artwork)
                .build()
        )
        .build()

    @Test
    fun `forCastReceiver swaps radio type and resource logo for the station web logo, keeps titles`() {
        val webLogo = uri("https")
        every { Uri.parse("https://streamingsoundtracks.com/images/logos/logo_sst-300x300.png") } returns webLogo

        val result = forCastReceiver(stationItem(uri("android.resource")))

        assertNull(result.mediaMetadata.mediaType)
        assertSame(webLogo, result.mediaMetadata.artworkUri)
        assertEquals("StreamingSoundtracks.com", result.mediaMetadata.title)
        assertEquals("Radio", result.mediaMetadata.artist)
        assertEquals("station_sst", result.mediaId)
    }

    @Test
    fun `forCastReceiver keeps web artwork`() {
        val web = uri("https")
        val result = forCastReceiver(stationItem(web))

        assertSame(web, result.mediaMetadata.artworkUri)
        assertNull(result.mediaMetadata.mediaType)
    }

    @Test
    fun `currentItemOnly sends the receiver-safe item`() {
        val items = listOf(stations[0], stationItem(uri("https")))

        val (single, _) = currentItemOnly(items, 1)!!

        assertNull(single[0].mediaMetadata.mediaType)
        assertEquals("https", single[0].mediaMetadata.artworkUri?.scheme)
    }

    @Test
    fun `forCastReceiver leaves unknown items without a web image untouched except type`() {
        val item = MediaItem.Builder().setMediaId("http://example.com/stream")
            .setMediaMetadata(MediaMetadata.Builder().setTitle("X").build()).build()

        assertSame(item, forCastReceiver(item))
    }

    @Test
    fun `currentItemOnly leaves single items and unset index alone`() {
        assertNull(currentItemOnly(listOf(stations[0]), 0))
        assertNull(currentItemOnly(stations, C.INDEX_UNSET))
        assertNull(currentItemOnly(stations, 7))
    }
}
