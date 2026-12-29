# Sonora

A clean, AMOLED-first Android music streaming app built with **Kotlin**, **Jetpack Compose**, **Material 3**, and **Media3 ExoPlayer** — inspired by Metrolist.

[![Download Latest APK](https://img.shields.io/badge/Download-Latest_APK_(Android)-A78BFA?style=for-the-badge&logo=android&logoColor=white)](https://github.com/Ravikiranurl/Sonora/releases/latest)
[![Build & Test](https://github.com/Ravikiranurl/Sonora/actions/workflows/build.yml/badge.svg)](https://github.com/Ravikiranurl/Sonora/actions/workflows/build.yml)
[![License: MIT](https://img.shields.io/badge/License-MIT-blue.svg?style=for-the-badge)](LICENSE)

## Download & Install

1. Open the **[Latest Release page](https://github.com/Ravikiranurl/Sonora/releases/latest)**.
2. Under **Assets**, tap **`Sonora-v*-debug.apk`** to download.
3. Open the downloaded `.apk` on your Android phone (Android 8.0+) and tap **Install**.

*(Direct link for v3.0.1: [`Sonora-v3.0.1-debug.apk`](https://github.com/Ravikiranurl/Sonora/releases/download/v3.0.1/Sonora-v3.0.1-debug.apk))*

## Features

- **Pure Black AMOLED UI** — Solid `#000000` background with crisp hairline borders, opaque elevated cards, Charcoal Dark & Light theme options, and dynamic album-art accent tinting via AndroidX Palette.
- **Built-in 5-Band DSP Equalizer & Bass Boost** — Runs directly inside ExoPlayer's `DefaultAudioSink` PCM pipeline (no flaky OEM `audiofx` issues) with a live sound curve preview, plain-English bands (*Sub Bass*, *Bass*, *Vocals*, *Clarity*, *Treble*), presets, tap-to-zero reset, and automatic distortion protection.
- **Reliable 4-Tier Ad-Free Streaming** — Exact JioSaavn ID lookup + verified bitrate fallback (`320 → 160 → 96 kbps`), YouTube Music InnerTube (`ANDROID_VR` / `ANDROID` / `IOS` with progressive fallback), Piped API fallback, and artist-aware Audius fallback — plus automatic source-switching retry.
- **Optional Google / YouTube Music Sign-In** — Sign in inside Sonora (WebView + `SAPISIDHASH` cookies) for personalized feeds while keeping credentials strictly inside Android's `CookieManager`.
- **Clean Home Feed** — Quick Picks grid, Featured Albums carousel, Songs for You list, and instant *All / Songs / Albums* filtering.
- **Synced Lyrics (LRCLIB)** — Real-time rolling lyrics with automatic caching in Room and tap-to-seek support.
- **Full Background Playback (Media3)** — `MediaSessionService` foreground notification, lock-screen & Bluetooth controls, floating swipeable mini-player, full-screen Now Playing overlay, queue reordering, playback speed (0.75x–2.0x), sleep timer, and Skip Silence.
- **Offline Downloads & Local Audio** — Save tracks locally for offline playback and play MP3, FLAC, M4A files from your device via `MediaStore`.
- **Library & Playlists** — Liked Songs, custom playlists (create/rename/delete), downloads, and listening history persisted with Room + DataStore.

## Tech Stack

- **UI:** Jetpack Compose, Material 3, Edge-to-Edge, Coil 3, AndroidX Palette
- **Audio:** AndroidX Media3 (ExoPlayer + custom biquad DSP `AudioProcessor` + MediaSessionService + OkHttp DataSource)
- **Networking:** OkHttp + Kotlinx Serialization (JioSaavn API + YouTube Music InnerTube + Piped + Audius + LRCLIB)
- **Persistence:** Room Database + DataStore Preferences
- **Build:** AGP 8.7.3, Kotlin 2.0.21, Gradle 8.11.1, Min SDK 26, Compile/Target SDK 35

## Building Locally

1. Clone this repository:
   ```bash
   git clone https://github.com/Ravikiranurl/Sonora.git
   cd Sonora
   ```
2. Ensure JDK 17 and Android SDK (Platform 35, Build Tools 35.0.0) are installed.
3. Create `local.properties` in the project root with your SDK path:
   ```properties
   sdk.dir=/path/to/Android/Sdk
   ```
4. Run tests and build the debug APK:
   ```bash
   ./gradlew testDebugUnitTest assembleDebug
   ```

The APK will be generated at `app/build/outputs/apk/debug/app-debug.apk`.

## Disclaimer

Sonora is an independent open-source client created for educational and personal listening purposes. It is not affiliated with, endorsed by, or sponsored by Google or YouTube.

## License

Licensed under the [MIT License](LICENSE).
