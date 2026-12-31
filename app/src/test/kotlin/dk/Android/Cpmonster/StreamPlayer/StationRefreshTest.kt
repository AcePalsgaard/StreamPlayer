package dk.Android.Cpmonster.StreamPlayer

import dk.Android.Cpmonster.StreamPlayer.data.StationDataFetcher
import dk.Android.Cpmonster.StreamPlayer.data.sampleStations
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.concurrent.atomic.AtomicInteger

class StationRefreshTest {
    @Test
    fun forcedRefreshRequestsNowPlayingAgainEvenWithinCacheInterval() = runBlocking {
        val station = sampleStations.first().copy(id = -101)
        val requests = AtomicInteger()
        val fetcher = StationDataFetcher(OkHttpClient.Builder().addInterceptor { chain ->
            val request = chain.request()
            if (request.url.queryParameter("action") == "GetCurrentlyPlaying") {
                requests.incrementAndGet()
            }
            Response.Builder().request(request).protocol(Protocol.HTTP_1_1)
                .code(503).message("Unavailable").body("".toResponseBody()).build()
        }.build())

        fetcher.fetchMetadata(station, forceRefresh = true)
        fetcher.fetchMetadata(station)
        assertEquals(1, requests.get())
        fetcher.fetchMetadata(station, forceRefresh = true)
        assertEquals(2, requests.get())
    }
}
