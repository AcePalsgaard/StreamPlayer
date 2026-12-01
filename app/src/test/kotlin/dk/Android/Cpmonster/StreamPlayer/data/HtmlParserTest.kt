package dk.Android.Cpmonster.StreamPlayer.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class HtmlParserTest {

    private val sampleStation = RadioStation(
        id = 1,
        mediaId = "station_adagio",
        name = "Adagio.FM",
        streamUrl = "http://hi5.adagio.fm",
        siteUrl = "http://adagio.fm",
        bgHex = "#221100",
        titleHex = "#6B4C33",
        logoResId = 0
    )

    private val sampleHtml = """
        <div id="master-data-zone" data-remaining="120">
            <div class="info-table">
                <div style="font-size: 15px">
                    <a>Test Artist</a>
                    <span>Test Track</span>
                    <span class="dim-text">Test Album</span>
                </div>
                <span class="dim-text">/ 3:30</span>
            </div>
        </div>
        <div class="track-list">
            <div class="header-bar">QUEUE</div>
            <img src="/covers/test.jpg">
            <div style="padding: 10px">
                <div style="display: flex; gap: 8px">
                    <div style="text-align: center">
                        <span>1</span>
                        2:45
                    </div>
                    <div style="flex: 1">
                        <span style="font-weight: bold">Queue Artist</span>
                        <span>Queue Track</span>
                        <span class="dim-text">Queue Album</span>
                    </div>
                </div>
            </div>
        </div>
        <div class="track-list">
            <div class="header-bar">PLAYED HISTORY</div>
             <div style="padding: 10px">
                <div style="display: flex; gap: 8px">
                    <div style="text-align: center">
                        <span>-1</span>
                        3:15
                    </div>
                    <div style="flex: 1">
                        <span style="font-weight: bold">History Artist</span>
                        <span>History Track</span>
                        <span class="dim-text">History Album</span>
                    </div>
                </div>
            </div>
        </div>
    """.trimIndent()

    @Test
    fun `test parsing now playing`() {
        val response = HtmlParser.parse(sampleHtml, sampleStation)
        val nowPlaying = response.nowPlaying
        
        assertNotNull(nowPlaying)
        assertEquals("Test Artist", nowPlaying?.artist)
        assertEquals("Test Track", nowPlaying?.track)
        assertEquals("Test Album", nowPlaying?.album)
        assertEquals("120", nowPlaying?.timeLeft)
        assertEquals("3:30", nowPlaying?.totalTime)
        assertEquals("http://adagio.fm/covers/test.jpg".replace("/040/", "/500/"), nowPlaying?.coverUrl)
    }

    @Test
    fun `test parsing queue and history`() {
        val response = HtmlParser.parse(sampleHtml, sampleStation)
        
        assertEquals(1, response.queue.size)
        assertEquals("Queue Artist", response.queue[0].artist)
        assertEquals("Queue Track", response.queue[0].track)

        assertEquals(1, response.history.size)
        assertEquals("History Artist", response.history[0].artist)
        assertEquals("History Track", response.history[0].track)
    }

    @Test
    fun `test script fallback for timeLeft`() {
        val htmlWithScript = """
            <div id="master-data-zone" data-remaining="0">
                <div class="info-table">
                    <div style="font-size: 15px">
                        <a>Artist</a>
                        <span>Track</span>
                    </div>
                </div>
            </div>
            <script>
                var someVar = 1;
                var secs = 456;
                var otherVar = 2;
            </script>
        """.trimIndent()
        
        val response = HtmlParser.parse(htmlWithScript, sampleStation)
        assertEquals("456", response.nowPlaying?.timeLeft)
    }

    @Test
    fun `test parsing now playing from album art zone`() {
        val html = """
            <div id="album-art-zone">
                <a href="albuminfo.php?id=123">
                    <img src="/covers/correct_album.jpg">
                </a>
            </div>
            <div id="now-playing-zone">
                <img src="/icons/play.png">
                <span style="font-weight: bold">Track Name</span>
                <a>Artist Name</a>
            </div>
        """.trimIndent()
        
        val response = HtmlParser.parse(html, sampleStation)
        assertEquals("http://adagio.fm/covers/correct_album.jpg", response.nowPlaying?.coverUrl)
    }

    @Test
    fun `test parsing now playing from new zone with multiple images`() {
        val newHtml = """
            <div id="now-playing-zone">
                <img src="/icons/play.png">
                <img src="/covers/actual_cover.jpg">
                <span style="font-weight: bold">New Track</span>
                <a href="artistinfo.php?id=1">New Artist</a>
                <span> / 4:20 </span>
            </div>
        """.trimIndent()
        
        val response = HtmlParser.parse(newHtml, sampleStation)
        assertEquals("http://adagio.fm/covers/actual_cover.jpg", response.nowPlaying?.coverUrl)
    }
}
