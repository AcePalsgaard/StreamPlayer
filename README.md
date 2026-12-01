# 24Seven StreamPlayer

Android radio-stream player for 24Seven FM stations (`dk.Android.Cpmonster.StreamPlayer`).
Phone (portrait/landscape) + Android Auto. Kotlin, Jetpack Compose, Media3/ExoPlayer.

## Stack
| Area | Version |
|---|---|
| AGP / Gradle | 9.3.1 / 9.7.0 |
| Kotlin compose plugin | 2.4.10 |
| compileSdk / targetSdk / minSdk | 37 / 36 / 24 |
| Media3 | 1.11.0 |
| Compose BOM | 2026.06.01 |
| OkHttp / Jsoup / Coil | 5.4.0 / 1.23.1 / 2.7.0 |

## Structure
- `data/` – SOAP/HTML fetch of station metadata (`ApiClient`, `HtmlParser`, `StationDataFetcher`)
- `playback/` – `MusicService` (MediaLibraryService), `ExoPlayerFactory`, `RetryManager`, watchdog, sleep timer, Android Auto browse tree
- `ui/` – Compose screens, `MediaControllerManager`, `StationViewModel`
- `start_auto.bat` – launches Android Auto Desktop Head Unit for testing

## Review findings (23-11-2026)

### Stability
1. **No wake lock** – `ExoPlayerFactory` lacks `setWakeMode(C.WAKE_MODE_NETWORK)`. Stream can drop with screen off (Doze / Wi-Fi power save).
2. **Infinite read timeout** – `readTimeout(0)` lets a silently stalled socket hang forever. Use ~20 s so the error path + `RetryManager` kicks in.
3. **onDestroy crash risk** – `metadataManager` / `retryManager` are `lateinit`; if `onCreate` fails midway, `onDestroy` throws. Guard with `::x.isInitialized`.
4. **Release signed with debug key** – `signingConfig = debug` although `Cpmonster.keystore` exists. Fine only if signing via Studio wizard.
5. Cleanups: remove deprecated `package=` from manifest; Java 11 → 17.

### Up to date
Stack is recent. Check for bumps in Android Studio → Project Structure → Suggestions.

### Roadmap: Chromecast
- Add `androidx.media3:media3-cast` + Cast framework, `OptionsProvider`, cast button in toolbar.
- `MusicService` swaps between ExoPlayer and `CastPlayer` so notification, Android Auto and sleep timer keep working.
- Stream URLs must be plain HTTP(S) playable by the Default Media Receiver.

<!-- handoff:start -->
## Working with Claude
- `HANDOFF.md` – current task baton between Claude chat / hub session and Claude Code.
- `CLAUDE.md` – project instructions Claude Code loads automatically (imports HANDOFF.md).
- `Open in Claude Code.url` – double-click to open a Claude Code session here with the handoff prompt.
- `.handoffs/` – archive of earlier handoffs.

[▶ Open in Claude Code](claude://code/new?folder=C%3A%5CUsers%5Ccpmon%5CDocuments%5CSvnWorkspaces%5CandroidWorkspace%5C24SevenStreamPlayer&q=Read%20HANDOFF.md%20and%20work%20through%20the%20next%20steps.%20Start%20with%20step%201%20and%20show%20me%20the%20diff%20before%20moving%20on.)

```
claude://code/new?folder=C%3A%5CUsers%5Ccpmon%5CDocuments%5CSvnWorkspaces%5CandroidWorkspace%5C24SevenStreamPlayer&q=Read%20HANDOFF.md%20and%20work%20through%20the%20next%20steps.%20Start%20with%20step%201%20and%20show%20me%20the%20diff%20before%20moving%20on.
```
<!-- handoff:end -->
