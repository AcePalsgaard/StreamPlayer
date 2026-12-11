package dk.Android.Cpmonster.StreamPlayer.data

import androidx.annotation.DrawableRes
import dk.Android.Cpmonster.StreamPlayer.R

data class RadioStation(
    val id: Int,
    val mediaId: String,
    val name: String,
    val streamUrl: String,
    val siteUrl: String,
    val bgHex: String,
    val titleHex: String,
    val stationPrefix : String = "",
    @DrawableRes val logoResId: Int,
    /** HTTPS logo for screens that can't load app resources (Cast receivers). Checked 23-11-2026. */
    val webLogoUrl: String? = null,
) {
    /** Live studio page. Every 24seven.fm station has one (also used by StationDataFetcher). */
    val studioUrl: String get() = "$siteUrl/studio.php"

    /** The station's own web player (the site adds the station parameter itself). */
    val webPlayerUrl: String get() = "$siteUrl/player.php"
}

val sampleStations = listOf(
    RadioStation(
        id = 1,
        mediaId = "station_adagio",
        name = "Adagio.FM",
        streamUrl = "http://hi5.adagio.fm",
        siteUrl = "http://adagio.fm",
        bgHex = "#221100",
        titleHex = "#6B4C33",
        stationPrefix = "afm",
        logoResId = R.drawable.logo_afm_200x200,
        webLogoUrl = "https://adagio.fm/images/logos/logo_afm-300x300.png"
    ),
    RadioStation(
        id = 2,
        mediaId = "station_entranced",
        name = "Entranced.FM",
        streamUrl = "http://hi5.entranced.fm",
        siteUrl = "http://entranced.fm",
        bgHex = "#222200",
        titleHex = "#666633",
        stationPrefix = "efm",
        logoResId = R.drawable.logo_efm_g200x200,
        webLogoUrl = "https://entranced.fm/images/logos/logo_efm-300x300.png"
    ),
    RadioStation(
        id = 3,
        mediaId = "station_1980s",
        name = "1980s.FM",
        streamUrl = "http://hi5.1980s.fm",
        siteUrl = "http://1980s.fm",
        bgHex = "#110000",
        titleHex = "#66334C",
        stationPrefix = "80s",
        logoResId = R.drawable.logo_1980s_200x200,
        webLogoUrl = "https://1980s.fm/images/logos/logo_80s-300x300.png"
    ),
    RadioStation(
        id = 4,
        mediaId = "station_death",
        name = "Death.FM",
        streamUrl = "http://hi5.death.fm",
        siteUrl = "http://death.fm",
        bgHex = "#000000",
        titleHex = "#222222",
        stationPrefix = "dfm",
        logoResId = R.drawable.logo_dfm_200x200,
        webLogoUrl = "https://death.fm/images/logos/logo_dfm-300x300.png"
    ),
    RadioStation(
        id = 5,
        mediaId = "station_sst",
        name = "SST",
        streamUrl = "http://hi5.streamingsoundtracks.com",
        siteUrl = "http://www.streamingsoundtracks.com",
        bgHex = "#000044",
        titleHex = "#333366",
        stationPrefix = "sst",
        logoResId = R.drawable.logo_sst_v200x200,
        webLogoUrl = "https://streamingsoundtracks.com/images/logos/logo_sst-300x300.png"
    )
)