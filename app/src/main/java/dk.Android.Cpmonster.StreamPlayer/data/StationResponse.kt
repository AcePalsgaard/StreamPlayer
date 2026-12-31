package dk.Android.Cpmonster.StreamPlayer.data

data class StationResponse(
    val nowPlaying: NowPlayingMetadata?,
    val queue: List<QueueItem>,
    val history: List<QueueItem>,
    val usingLastKnown: Boolean = false
)
