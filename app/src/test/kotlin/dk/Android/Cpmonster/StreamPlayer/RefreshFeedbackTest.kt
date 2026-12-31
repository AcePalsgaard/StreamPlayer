package dk.Android.Cpmonster.StreamPlayer

import androidx.lifecycle.viewModelScope
import dk.Android.Cpmonster.StreamPlayer.data.*
import dk.Android.Cpmonster.StreamPlayer.ui.logic.RefreshStatus
import dk.Android.Cpmonster.StreamPlayer.ui.logic.StationViewModel
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.*
import org.junit.Assert.assertEquals
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class RefreshFeedbackTest {
    @Test
    fun unavailableThenRecoveredThenStale() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val settings = mockk<SettingsManager> {
            every { lastStationId } returns flowOf(null)
            every { lastTabIndex } returns flowOf(0)
        }
        val track = NowPlayingMetadata(artist = "Artist", track = "Track", album = "Album")
        val fresh = StationResponse(track, emptyList(), emptyList())
        val fetcher = mockk<StationDataFetcher>()
        var result = fresh.copy(nowPlaying = null)
        coEvery { fetcher.fetchMetadata(any(), any(), true) } coAnswers {
            delay(100)
            result
        }
        val vm = StationViewModel(settings, fetcher)
        try {
            advanceTimeBy(101)
            assertEquals(RefreshStatus.Failed, vm.refreshStatus.value)
            result = fresh
            vm.refreshManually()
            assertEquals(RefreshStatus.Loading, vm.refreshStatus.value)
            advanceTimeBy(101)
            assertEquals(RefreshStatus.Updated, vm.refreshStatus.value)
            advanceTimeBy(2000)
            assertEquals(RefreshStatus.Idle, vm.refreshStatus.value)
            result = fresh.copy(usingLastKnown = true)
            vm.refreshManually()
            advanceTimeBy(101)
            assertEquals(RefreshStatus.Stale, vm.refreshStatus.value)
            assertEquals("Track", vm.metadata.value?.track)
        } finally {
            vm.viewModelScope.cancel()
            Dispatchers.resetMain()
        }
    }
}
