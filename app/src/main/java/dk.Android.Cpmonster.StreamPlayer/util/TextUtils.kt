package dk.Android.Cpmonster.StreamPlayer.util

import org.jsoup.parser.Parser

/**
 * Decodes HTML entities in text from the 24seven JSON API, which sends e.g. `L&#039;océan`
 * or `Simon &amp; Garfunkel` (seen 23-11-2026 on Death.FM). Plain text is returned unchanged.
 */
fun String.decodeHtmlEntities(): String =
    if ('&' in this) Parser.unescapeEntities(this, false) else this
