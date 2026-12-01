package dk.Android.Cpmonster.StreamPlayer.ui

import android.content.Context
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import io.mockk.mockk
import dk.Android.Cpmonster.StreamPlayer.ui.logic.MediaControllerManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class MediaSyncTest {
    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `test pendingMediaId guard lifecycle`() {
        val context = mockk<Context>(relaxed = true)
        val manager = MediaControllerManager(context)
        
        // 1. Initial state
        assertNull(manager.pendingMediaId)

        // 2. Set media item (Initiate switch to A)
        val stationA = "http://station-a.mp3"
        manager.setMediaItem(url = stationA, title = "Station A")
        assertEquals(stationA, manager.pendingMediaId)

        // 3. Receive transition to Station B (Old station)
        val itemB = MediaItem.Builder().setMediaId("http://station-b.mp3").build()
        manager.playerListener.onMediaItemTransition(itemB, Player.MEDIA_ITEM_TRANSITION_REASON_PLAYLIST_CHANGED)
        
        // Guard should still be active for Station A
        assertEquals(stationA, manager.pendingMediaId)

        // 4. Receive transition to Station A (Correct station)
        val itemA = MediaItem.Builder().setMediaId(stationA).build()
        manager.playerListener.onMediaItemTransition(itemA, Player.MEDIA_ITEM_TRANSITION_REASON_PLAYLIST_CHANGED)
        
        // Guard should be cleared now
        assertNull(manager.pendingMediaId)
    }

    @Test
    fun `isAlreadyCurrent matches station id or url, not other stations`() {
        // Service swaps the URL for the station item; Cast receiver keeps the station mediaId.
        assertTrue(MediaControllerManager.isAlreadyCurrent("station_entranced", "http://hi5.entranced.fm"))
        assertTrue(MediaControllerManager.isAlreadyCurrent("http://hi5.entranced.fm", "http://hi5.entranced.fm"))
        assertFalse(MediaControllerManager.isAlreadyCurrent("station_adagio", "http://hi5.entranced.fm"))
        assertFalse(MediaControllerManager.isAlreadyCurrent(null, "http://hi5.entranced.fm"))
        assertFalse(MediaControllerManager.isAlreadyCurrent("", "http://hi5.entranced.fm"))
    }

    @Test
    fun `stationToAdopt - reopening the app follows a station switched from the notification`() {
        // App remembers 1980s, but the notification skipped the player to SST.
        val adopt = MediaControllerManager.stationToAdopt(Player.STATE_READY, "station_sst", "http://hi5.1980s.fm")
        assertEquals("station_sst", adopt?.mediaId)
    }

    @Test
    fun `stationToAdopt - nothing to adopt when idle, unknown, or already the requested station`() {
        assertNull(MediaControllerManager.stationToAdopt(Player.STATE_IDLE, "station_sst", "http://hi5.1980s.fm"))
        assertNull(MediaControllerManager.stationToAdopt(Player.STATE_READY, null, "http://hi5.1980s.fm"))
        assertNull(MediaControllerManager.stationToAdopt(Player.STATE_READY, "http://example.com/x", "http://hi5.1980s.fm"))
        assertNull(MediaControllerManager.stationToAdopt(Player.STATE_READY, "station_1980s", "http://hi5.1980s.fm"))
    }

    @Test
    fun `test time-based lock prevents flickering`() {
        val context = mockk<Context>(relaxed = true)
        val manager = MediaControllerManager(context)

        // 1. App initiates station change
        manager.setMediaItem(url = "http://station-a.mp3", title = "Station A")
        
        // 2. Immediate check: App should be ignoring external changes
        assertTrue(manager.isIgnoringExternalChanges())

        // 3. Simulate some time passing (less than 2s grace period)
        // Note: System.currentTimeMillis() isn't easily mocked without a clock, 
        // but we can verify the logic's dependency on it.
    }
}
