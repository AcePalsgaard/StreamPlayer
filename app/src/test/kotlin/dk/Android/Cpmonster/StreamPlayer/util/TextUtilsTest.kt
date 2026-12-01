package dk.Android.Cpmonster.StreamPlayer.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test

class TextUtilsTest {

    @Test
    fun `decodes numeric and named entities from the API`() {
        assertEquals("L'océan Encéphalique", "L&#039;océan Encéphalique".decodeHtmlEntities())
        assertEquals("Simon & Garfunkel", "Simon &amp; Garfunkel".decodeHtmlEntities())
        assertEquals("\"Heroes\"", "&quot;Heroes&quot;".decodeHtmlEntities())
    }

    @Test
    fun `plain text is returned unchanged`() {
        val plain = "Paradise City"
        assertSame(plain, plain.decodeHtmlEntities())
        assertEquals("AC/DC & friends", "AC/DC & friends".decodeHtmlEntities())
    }
}
