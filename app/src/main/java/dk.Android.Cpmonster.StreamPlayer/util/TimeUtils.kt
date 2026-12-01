package dk.Android.Cpmonster.StreamPlayer.util

object TimeUtils {
    /**
     * Parses time strings like "M:SS", "H:MM:SS", or "S" into total seconds.
     */
    fun parseTimeToSeconds(timeStr: String?): Int {
        if (timeStr.isNullOrBlank()) return 0
        val parts = timeStr.split(":").mapNotNull { it.toIntOrNull() }
        return when (parts.size) {
            3 -> parts[0] * 3600 + parts[1] * 60 + parts[2]
            2 -> parts[0] * 60 + parts[1]
            1 -> parts[0]
            else -> 0
        }
    }

    /**
     * Formats seconds into "M:SS" or "SSs".
     */
    fun formatSeconds(seconds: Int): String {
        val m = seconds / 60
        val s = seconds % 60
        return if (m > 0) "%d:%02d".format(m, s) else "%ds".format(s)
    }
}
