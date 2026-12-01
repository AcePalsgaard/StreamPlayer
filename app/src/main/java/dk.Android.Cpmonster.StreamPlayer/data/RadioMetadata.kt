package dk.Android.Cpmonster.StreamPlayer.data

data class NowPlayingMetadata(
    val artist: String = "",
    val track: String = "",
    val album: String = "",
    val timeLeft: String = "",
    val totalTime: String = "",
    val coverUrl: String? = null
)

data class QueueItem(
    val position: String = "",
    val duration: String = "",
    val artist: String = "",
    val track: String = "",
    val album: String = "",
    val coverUrl: String? = null,
    val requester: String? = null
)
