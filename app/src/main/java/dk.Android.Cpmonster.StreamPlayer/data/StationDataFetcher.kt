package dk.Android.Cpmonster.StreamPlayer.data

import dk.Android.Cpmonster.StreamPlayer.util.StreamLog
import dk.Android.Cpmonster.StreamPlayer.util.TimeUtils
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request

class StationDataFetcher(private val client: OkHttpClient = OkHttpClient()) {

    private val apiClient = ApiClient(client)

    companion object {
        private val mutex = Mutex()
        private val cache = mutableMapOf<Int, CachedResponse>()
        private val inFlightRequests = mutableMapOf<Int, Deferred<StationResponse>>()
        private const val MIN_REFRESH_INTERVAL_MS = 8000L

        /** Artist per (station, track, album). GetHistory always sends "Artist": null, so we
         *  remember artists from the queue, now playing and the studio page. */
        private val knownArtists = object : LinkedHashMap<String, String>(256, 0.75f, true) {
            override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, String>?) = size > 500
        }
        private fun artistKey(stationId: Int, track: String, album: String) =
            "$stationId|${track.trim().lowercase()}|${album.trim().lowercase()}"
    }

    private data class CachedResponse(
        val response: StationResponse,
        val timestamp: Long
    )

    suspend fun fetchMetadata(station: RadioStation, caller: String = "Unknown"): StationResponse =
        withContext(Dispatchers.IO) {
            // 1. Check Smart Cache
            checkCache(station, caller)?.let { return@withContext it }

            // 2. Check or Register In-Flight Request
            val deferred = mutex.withLock {
                inFlightRequests[station.id]?.let {
                    StreamLog.d("StationDataFetcher", "[$caller] Waiting for in-flight request for ${station.name}")
                    return@withLock it
                }
                
                // If not in-flight, start a new one
                val newDeferred = async {
                    val result = executeNetworkFetch(station, caller)
                    
                    mutex.withLock {
                        cache[station.id] = CachedResponse(result, System.currentTimeMillis())
                        inFlightRequests.remove(station.id)
                    }
                    result
                }
                inFlightRequests[station.id] = newDeferred
                newDeferred
            }

            deferred.await()
        }

    private suspend fun checkCache(station: RadioStation, caller: String): StationResponse? {
        val now = System.currentTimeMillis()
        return mutex.withLock {
            cache[station.id]?.let { cached ->
                val ageMs = now - cached.timestamp
                val originalRemainingSec = TimeUtils.parseTimeToSeconds(cached.response.nowPlaying?.timeLeft)
                
                if (ageMs < MIN_REFRESH_INTERVAL_MS || (originalRemainingSec > 5 && ageMs < (originalRemainingSec * 1000 - 5000L))) {
                    val adjustedRemainingSec = (originalRemainingSec - (ageMs / 1000)).coerceAtLeast(0).toInt()
                    StreamLog.d("StationDataFetcher", "[$caller] SmartCache Hit for ${station.name} (Age: ${ageMs}ms, Adjusted TimeLeft: ${adjustedRemainingSec}s)")
                    
                    val adjustedNowPlaying = cached.response.nowPlaying?.copy(
                        timeLeft = adjustedRemainingSec.toString()
                    )
                    cached.response.copy(nowPlaying = adjustedNowPlaying)
                } else null
            }
        }
    }

    private suspend fun executeNetworkFetch(station: RadioStation, caller: String): StationResponse = coroutineScope {
        StreamLog.i("StationDataFetcher", "[$caller] Starting fresh fetch for ${station.name} (Primary: API)")

        // 1. Fetch API data first
        val apiNpDeferred = async { apiClient.getCurrentlyPlaying(station) }
        val apiQDeferred = async { apiClient.getQueue(station) }
        val apiHDeferred = async { apiClient.getHistory(station) }

        val apiNp = runCatching { apiNpDeferred.await() }.getOrNull()
        val apiQ = runCatching { apiQDeferred.await() }.getOrNull() ?: emptyList()
        val apiH = runCatching { apiHDeferred.await() }.getOrNull() ?: emptyList()

        // 2. Evaluate API completeness
        val isMissingMetadata = apiNp == null || apiNp.artist.isBlank()
        val isMissingTime = apiNp != null && (apiNp.timeLeft.isBlank() || apiNp.timeLeft == "0")
        val isMissingCover = apiNp == null || apiNp.coverUrl.isNullOrBlank() || isGenericLogo(apiNp.coverUrl, station)
        val isQueueShort = apiQ.size <= 2

        val needsHtml = isMissingMetadata || isMissingTime || isMissingCover || isQueueShort

        val htmlResponse = if (needsHtml) {
            val reason = when {
                isMissingMetadata -> "Missing Metadata"
                isMissingTime -> "Missing TimeLeft"
                isMissingCover -> "Missing CoverUrl"
                isQueueShort -> "Short Queue (Size: ${apiQ.size})"
                else -> "Incomplete Data"
            }
            StreamLog.i("StationDataFetcher", "[$caller] API insufficient ($reason). Calling HTML fallback...")
            fetchHtml(station)
        } else {
            StreamLog.i("StationDataFetcher", "[$caller] API data sufficient (Q:${apiQ.size}). Skipping HTML fallback.")
            null
        }
        
        // 3. Merge Logic
        val finalNowPlaying = mergeMetadata(station, apiNp, htmlResponse?.nowPlaying, caller)
        val finalQueue = mergeLists(apiQ, htmlResponse?.queue ?: emptyList())
        var finalHistory = mergeLists(apiH, htmlResponse?.history ?: emptyList())

        // 4. GetHistory has no artists: fill them in from what we have seen before,
        //    and fetch the studio page once if some are still missing.
        rememberArtists(station, finalQueue + listOfNotNull(finalNowPlaying?.let {
            QueueItem(artist = it.artist, track = it.track, album = it.album)
        }) + (htmlResponse?.queue ?: emptyList()) + (htmlResponse?.history ?: emptyList()))
        finalHistory = fillArtists(station, finalHistory)
        if (htmlResponse == null && finalHistory.any { it.artist.isBlank() }) {
            fetchHtml(station)?.let { html ->
                rememberArtists(station, html.history + html.queue)
                finalHistory = fillArtists(station, finalHistory)
            }
        }

        StationResponse(finalNowPlaying, finalQueue, finalHistory)
    }

    private suspend fun rememberArtists(station: RadioStation, items: List<QueueItem>) = mutex.withLock {
        items.filter { it.artist.isNotBlank() && it.track.isNotBlank() }.forEach {
            knownArtists[artistKey(station.id, it.track, it.album)] = it.artist
        }
    }

    private suspend fun fillArtists(station: RadioStation, items: List<QueueItem>): List<QueueItem> =
        mutex.withLock {
            items.map { item ->
                if (item.artist.isNotBlank()) item
                else knownArtists[artistKey(station.id, item.track, item.album)]
                    ?.let { item.copy(artist = it) } ?: item
            }
        }

    private fun fetchHtml(station: RadioStation): StationResponse? {
        val url = station.studioUrl
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36")
            .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
            .build()

        return runCatching {
            client.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    val bytes = response.body?.bytes() ?: byteArrayOf()
                    if (bytes.isNotEmpty()) {
                        HtmlParser.parse(String(bytes, Charsets.UTF_8), station)
                    } else null
                } else null
            }
        }.getOrNull()
    }

    private suspend fun mergeMetadata(
        station: RadioStation,
        api: NowPlayingMetadata?,
        html: NowPlayingMetadata?,
        caller: String
    ): NowPlayingMetadata? {
        var merged = api

        if (merged == null || merged.artist.isBlank()) {
            merged = html
        } else {
            // Supplement SOAP with HTML data if SOAP is incomplete or has a generic logo
            if (merged.timeLeft.isBlank() || merged.timeLeft == "0") {
                val htmlTimeLeft = html?.timeLeft
                if (!htmlTimeLeft.isNullOrBlank()) {
                    merged = merged.copy(timeLeft = htmlTimeLeft)
                }
            }
            
            val htmlCover = html?.coverUrl
            if (!htmlCover.isNullOrBlank() && (merged.coverUrl.isNullOrBlank() || isGenericLogo(merged.coverUrl, station))) {
                merged = merged.copy(coverUrl = htmlCover)
            }
        }

        // Stability Fallback: If both sources failed, retain last known good
        if (merged == null || merged.artist.isBlank()) {
            val lastGood = mutex.withLock { cache[station.id]?.response?.nowPlaying }
            if (lastGood != null && lastGood.artist.isNotBlank()) {
                StreamLog.w("StationDataFetcher", "[$caller] Using last known good metadata fallback")
                return lastGood
            }
        }

        return merged
    }

    private fun isGenericLogo(url: String?, station: RadioStation): Boolean {
        if (url == null) return true
        val fileName = url.substringAfterLast("/").lowercase()
        return fileName.contains(station.stationPrefix.lowercase()) || 
               fileName.contains("logo") || 
               fileName == "afm.png" || 
               fileName == "efm.png" || 
               fileName == "80s.png" || 
               fileName == "dfm.png" || 
               fileName == "sst.png"
    }

    /** Prefer the API list (separate artist/title/album fields); HTML only when the API list is short. */
    private fun mergeLists(api: List<QueueItem>, html: List<QueueItem>): List<QueueItem> {
        return if (api.size > 2 || html.isEmpty()) api else html
    }
}
