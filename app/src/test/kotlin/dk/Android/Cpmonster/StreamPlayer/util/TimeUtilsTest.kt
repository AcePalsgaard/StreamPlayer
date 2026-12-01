package dk.Android.Cpmonster.StreamPlayer.util

import org.junit.Assert.assertEquals
import org.junit.Test

class TimeUtilsTest {

    @Test
    fun `test parseTimeToSeconds with various formats`() {
        assertEquals(10, TimeUtils.parseTimeToSeconds("10"))
        assertEquals(70, TimeUtils.parseTimeToSeconds("1:10"))
        assertEquals(3661, TimeUtils.parseTimeToSeconds("1:01:01"))
        assertEquals(0, TimeUtils.parseTimeToSeconds(""))
        assertEquals(0, TimeUtils.parseTimeToSeconds(null))
        assertEquals(0, TimeUtils.parseTimeToSeconds("invalid"))
    }

    @Test
    fun `test formatSeconds`() {
        assertEquals("1:10", TimeUtils.formatSeconds(70))
        assertEquals("10s", TimeUtils.formatSeconds(10))
        assertEquals("0s", TimeUtils.formatSeconds(0))
        assertEquals("60:00", TimeUtils.formatSeconds(3600))
    }
}
