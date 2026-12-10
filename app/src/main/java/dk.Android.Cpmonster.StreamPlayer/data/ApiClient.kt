package dk.Android.Cpmonster.StreamPlayer.data

import dk.Android.Cpmonster.StreamPlayer.util.StreamLog
import dk.Android.Cpmonster.StreamPlayer.util.TimeUtils
import dk.Android.Cpmonster.StreamPlayer.util.decodeHtmlEntities
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.*

class ApiClient(private val client: OkHttpClient) {

    suspend fun getCurrentlyPlaying(station: RadioStation): NowPlayingMetadata? =
        withContext(Dispatchers.IO) {
            val response = callApi(station, "GetCurrentlyPlaying") ?: return@withContext null
            parseCurrentlyPlaying(response)
        }

    suspend fun getQueue(station: RadioStation, entries: Int = 10): List<QueueItem> =
        withContext(Dispatchers.IO) {
            val response = callApi(station, "GetQueue", entries) ?: return@withContext emptyList()
            parseList(response)
        }

    suspend fun getHistory(station: RadioStation, entries: Int = 10): List<QueueItem> =
        withContext(Dispatchers.IO) {
            val response = callApi(station, "GetHistory", entries) ?: return@withContext emptyList()
            parseList(response)
        }

    private fun callApi(station: RadioStation, action: String, entries: Int? = null): String? {
        var url = "${station.siteUrl}/soap/FM24sevenJSON.php?action=$action"
        if (entries != null) {
            url += "&NoOfEntries=$entries"
        }
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36")
            .build()

        return try {
            client.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    response.body?.string()
                } else null
            }
        } catch (e: Exception) {
            StreamLog.w("ApiClient", "API call ($action) failed for ${station.name}: ${e.message}")
            null
        }
    }

    private fun parseCurrentlyPlaying(jsonStr: String): NowPlayingMetadata {
        return try {
            val json = JSONObject(jsonStr)
            val album = json.optText("Album", "").decodeHtmlEntities()
            val track = json.optText("Track", "").decodeHtmlEntities()
            val artist = json.optText("Artist", "").decodeHtmlEntities()
            val lengthStr = json.optText("Length", "0")
            val length = lengthStr.toLongOrNull() ?: 0L
            val playStart = parseDate(json.optText("PlayStart", ""))
            val systemTime = parseDate(json.optText("SystemTime", ""))
            val coverUrl = json.optText("CoverLink", "").takeIf { it.isNotBlank() }

            val remainingMs = length - (systemTime - playStart)
            val remainingSec = (remainingMs / 1000).coerceAtLeast(0).toInt()
            val totalSec = (length / 1000).toInt()

            NowPlayingMetadata(
                artist = artist,
                track = track,
                album = album,
                timeLeft = remainingSec.toString(),
                totalTime = TimeUtils.formatSeconds(totalSec),
                coverUrl = coverUrl
            )
        } catch (e: Exception) {
            StreamLog.e("ApiClient", "Error parsing currently playing", e)
            NowPlayingMetadata()
        }
    }

    private fun parseList(jsonStr: String): List<QueueItem> {
        return try {
            val arr = JSONArray(jsonStr)
            val items = mutableListOf<QueueItem>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val lenStr = obj.optText("Length", "0")
                val len = lenStr.toIntOrNull() ?: 0
                items.add(QueueItem(
                    artist = obj.optText("Artist", "").decodeHtmlEntities(),
                    track = obj.optText("Track", "").decodeHtmlEntities(),
                    album = obj.optText("Album", "").decodeHtmlEntities(),
                    duration = TimeUtils.formatSeconds(len / 1000),
                    coverUrl = obj.optText("CoverLink", "").takeIf { it.isNotBlank() },
                    position = (i + 1).toString(),
                    requester = obj.optText("RequestedBy", "").takeIf { it != "None" }?.decodeHtmlEntities()
                ))
            }
            items
        } catch (e: Exception) {
            StreamLog.e("ApiClient", "Error parsing list", e)
            emptyList()
        }
    }

    private fun parseDate(dateStr: String): Long {
        if (dateStr.isEmpty()) return 0L
        return try {
            val format = if (dateStr.contains("T")) {
                if (dateStr.contains("+") || dateStr.endsWith("Z")) {
                    SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssXXX", Locale.US)
                } else {
                    SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US)
                }
            } else {
                SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)
            }
            format.parse(dateStr)?.time ?: 0L
        } catch (e: Exception) {
            0L
        }
    }
}

/**
 * Like [JSONObject.optString], but treats JSON null as missing.
 * org.json turns `"Artist": null` into the text "null" (seen in SST's GetHistory).
 */
internal fun JSONObject.optText(key: String, fallback: String = ""): String =
    if (isNull(key)) fallback else optString(key, fallback)
