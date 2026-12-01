package dk.Android.Cpmonster.StreamPlayer.data

import dk.Android.Cpmonster.StreamPlayer.util.StreamLog
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import org.jsoup.nodes.Element

object HtmlParser {

    fun parse(html: String, station: RadioStation): StationResponse {
        StreamLog.d("HtmlParser", "Parsing HTML content, length: ${html.length}")
        val doc = Jsoup.parse(html)
        
        val nowPlaying = parseNowPlaying(doc, station)
        val (queue, history) = parseLists(doc, station.siteUrl)

        return StationResponse(nowPlaying, queue, history)
    }

    private fun parseNowPlaying(doc: Document, station: RadioStation): NowPlayingMetadata? {
        val nowPlayingZone = doc.selectFirst("#now-playing-zone") ?: doc.selectFirst("#master-data-zone") ?: return null
        val trackListZone = doc.selectFirst(".track-list")

        // Try to find artist, track, and album using various possible selectors
        var artist = nowPlayingZone.selectFirst("a[href*='artistinfo']")?.text()?.trim()
            ?: nowPlayingZone.selectFirst(".artist")?.text()?.trim()
            ?: ""
        
        var track = nowPlayingZone.selectFirst("span[style*='font-weight: bold']")?.text()?.trim()
            ?: nowPlayingZone.selectFirst(".track")?.text()?.trim()
            ?: ""
            
        var album = nowPlayingZone.selectFirst("a[href*='albuminfo']")?.text()?.trim()
            ?: nowPlayingZone.selectFirst(".album")?.text()?.trim()
            ?: ""

        // Fallback to old info-table structure if the above didn't work
        if (artist.isEmpty() && track.isEmpty()) {
            val infoTable = nowPlayingZone.selectFirst(".info-table")
            val titleContainer = infoTable?.selectFirst("div[style*='font-size: 15px']")
            artist = titleContainer?.selectFirst("a")?.text()?.trim() ?: ""
            track = titleContainer?.selectFirst("span:not(.dim-text)")?.text()?.trim() ?: ""
            album = titleContainer?.selectFirst("span.dim-text")?.text()?.trim() ?: ""
        }

        // Final fallback: Look for any content if primary strategies failed
        if (artist.isEmpty() && track.isEmpty()) {
            val boldSpan = nowPlayingZone.selectFirst("span[style*='font-weight: bold']")
            track = boldSpan?.text()?.trim() ?: ""
            artist = nowPlayingZone.select("a").firstOrNull { it != boldSpan }?.text()?.trim() ?: ""
        }

        if (artist.isBlank() && track.isBlank()) return null

        // Time parsing
        val timeSpan = nowPlayingZone.selectFirst("span:contains(/)")
        val totalTime = timeSpan?.text()?.substringAfter("/")?.trim() ?: ""
        
        var remaining = nowPlayingZone.attr("data-remaining")
        if (remaining.isEmpty() || remaining == "0") {
            remaining = parseRemainingFromScript(doc) ?: remaining
        }

        val coverImg = doc.selectFirst("#album-art-zone > a > img") 
            ?: nowPlayingZone.select("img").firstOrNull { 
                val src = it.attr("src")
                src.contains("/covers/", ignoreCase = true) || src.contains("amazon.com", ignoreCase = true)
            } ?: nowPlayingZone.selectFirst("img") ?: trackListZone?.selectFirst("img")
        
        val coverUrl = coverImg?.attr("src")?.let {
            val full = if (it.startsWith("/")) "${station.siteUrl}$it" else it
            if (full.contains("/040/")) full.replace("/040/", "/500/") else full
        }

        return NowPlayingMetadata(
            artist = artist,
            track = track,
            album = album,
            timeLeft = remaining,
            totalTime = totalTime,
            coverUrl = coverUrl
        )
    }

    private fun parseLists(doc: Document, baseUrl: String): Pair<List<QueueItem>, List<QueueItem>> {
        val queueItems = mutableListOf<QueueItem>()
        val historyItems = mutableListOf<QueueItem>()

        val trackLists = doc.select(".track-list")
        trackLists.forEach { listContainer ->
            val header = listContainer.selectFirst(".header-bar")?.text() ?: ""
            val isHistory = header.contains("PLAYED", ignoreCase = true) || header.contains("HISTORY", ignoreCase = true)
            val isQueue = header.contains("QUEUE", ignoreCase = true)

            if (isHistory || isQueue) {
                val itemsContainer = listContainer.selectFirst("div[style*='padding: 10px']") ?: listContainer
                itemsContainer.select("div[style*='display: flex'][style*='gap: 8px']")
                    .forEach { element ->
                        val item = parseQueueItem(element, baseUrl)
                        if (item != null) {
                            if (isHistory) historyItems.add(item) else queueItems.add(item)
                        }
                    }
            }
        }
        return Pair(queueItems, historyItems)
    }

    private fun parseQueueItem(div: Element, baseUrl: String): QueueItem? {
        val posDurationDiv = div.selectFirst("div[style*='text-align: center']")
        val pos = posDurationDiv?.selectFirst("span")?.text() ?: ""
        val duration = posDurationDiv?.ownText()?.trim() ?: ""

        val coverImg = div.selectFirst("img")
        val coverUrl = coverImg?.attr("src")?.let {
            if (it.startsWith("/")) "$baseUrl$it" else it
        }

        val infoDiv = div.select("div[style*='flex: 1']").firstOrNull()
        val artist = infoDiv?.selectFirst("span[style*='font-weight: bold']")?.text() ?: ""
        val track = infoDiv?.select("span")?.getOrNull(1)?.text() ?: ""
        val album = infoDiv?.selectFirst("span.dim-text")?.text() ?: ""
        val requester = div.selectFirst("a[href*='userinfo']")?.text()

        return if (artist.isNotEmpty()) {
            QueueItem(
                position = pos,
                duration = duration,
                artist = artist,
                track = track,
                album = album,
                coverUrl = coverUrl,
                requester = requester
            )
        } else null
    }

    private fun parseRemainingFromScript(doc: Document): String? {
        val scripts = doc.select("script")
        for (script in scripts) {
            val content = script.data()
            if (content.contains("var secs =")) {
                val regex = """var secs\s*=\s*(\d+)""".toRegex()
                val match = regex.find(content)
                if (match != null) {
                    return match.groupValues[1]
                }
            }
        }
        return null
    }
}
