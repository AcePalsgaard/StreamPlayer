# 24Seven StreamPlayer

An Android app for listening to the 24Seven radio stations, with live track info, Android Auto and Chromecast.

[<img src="https://play.google.com/intl/en_us/badges/static/images/badges/en_badge_web_generic.png" alt="Get it on Google Play" height="60">](https://play.google.com/store/apps/details?id=dk.Android.Cpmonster.StreamPlayer)

## Stations

- **Adagio.FM** – classical
- **Entranced.FM** – trance and electronic
- **1980s.FM** – 80s hits
- **Death.FM** – death metal
- **StreamingSoundtracks.com (SST)** – film, TV and game soundtracks

## Features

- **Live track info.** Title, artist, album and cover art, plus what's coming up next and what played recently
- **Background playback.** Notification and lock-screen controls; next/previous switch station
- **Android Auto.** Browse and play stations from the car screen
- **Chromecast.** Cast any station to a TV, Google Nest or Cast speaker, with title and cover on the screen
- **Sleep timer.** Stop playback after a set time, also while casting
- **Reliable streaming.** Automatic recovery from network drops and stalls
- Portrait and landscape layouts, light and dark theme

## Tech stack

Kotlin · Jetpack Compose · Material 3 · Media3 (ExoPlayer, MediaLibraryService, Cast) · OkHttp · Jsoup · Coil. Min SDK 24 (Android 7.0).

```
app/src/main/java/dk.Android.Cpmonster.StreamPlayer/
├── data/       Station list and now-playing/queue/history fetching
├── playback/   MusicService, ExoPlayer setup, retry and watchdog, sleep timer, Cast support
├── ui/         Compose screens, media controller and view model
└── util/       Helpers
```

## Building

1. Open the project in Android Studio (JDK 17).
2. Build and run the `app` configuration on a device or emulator.

Run the unit tests with:

```
./gradlew testDebugUnitTest
```

Release builds are signed with a key that isn't in this repo. Debug builds work without it.

To test Android Auto, `start_auto.bat` starts the Desktop Head Unit (Windows).

## Feedback

Questions and ideas go in [Discussions](https://github.com/AcePalsgaard/StreamPlayer/discussions); bugs go in [Issues](https://github.com/AcePalsgaard/StreamPlayer/issues).

## License

[MIT](LICENSE). Station names, logos and streams belong to their respective owners.
