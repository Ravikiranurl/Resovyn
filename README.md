# Sonora

A clean, AMOLED-first Android music streaming app built with **Kotlin**, **Jetpack Compose**, **Material 3**, and **Media3 ExoPlayer** — inspired by Metrolist.

[![Download Latest APK](https://img.shields.io/badge/Download-Latest_APK_(Android)-A78BFA?style=for-the-badge&logo=android&logoColor=white)](https://github.com/Ravikiranurl/Sonora/releases/latest)
[![Build & Test](https://github.com/Ravikiranurl/Sonora/actions/workflows/build.yml/badge.svg)](https://github.com/Ravikiranurl/Sonora/actions/workflows/build.yml)
[![License: MIT](https://img.shields.io/badge/License-MIT-blue.svg?style=for-the-badge)](LICENSE)

## Download & Install

1. Open the **[Latest Release page](https://github.com/Ravikiranurl/Sonora/releases/latest)**.
2. Under **Assets**, tap **`Sonora-v*-release.apk`** to download.
3. Open the downloaded `.apk` on your Android phone (Android 8.0+) and tap **Install**. *(If upgrading from an older debug build, uninstall it once first.)*

*(Direct link for v3.4.0: [`Sonora-v3.4.0-release.apk`](https://github.com/Ravikiranurl/Sonora/releases/download/v3.4.0/Sonora-v3.4.0-release.apk))*

## Features

- **Android Phone & Tablet Support** — Adaptive Navigation Rail on tablets, foldables, and landscape (`>= 600 dp`), bottom nav bar on phones, responsive 2/3/4-column Search Browse grid, centered reading widths on Library & Settings, and resizeable activity support.
- **YouTube Music–Style Home** — Crisp coral play-disc header, horizontal mood/activity chips, signature **Quick picks** 4-row paged columns with **Play all**, **Listen again**, **Recommended albums**, and adaptive **More tracks**.
- **Built-in Feedback Sheet** — Send categorized feedback (*Bug report*, *Song not playing*, *Feature idea*, *Design / UI*) right from Settings with optional device info via pre-filled GitHub Issue or clipboard copy.
- **Built for Speed (R8 Release Build)** — Shared HTTP/2 connection pool across API resolution, streaming, and downloads; YouTube 403 circuit breaker (skips dead calls immediately); automatic next-track prefetch (`0 ms` skip delay); `350 ms` playback buffer start; global Coil 3 cache (120 MB disk + 25% RAM); and non-debuggable R8-minified Compose runtime.
- **Built-in 5-Band DSP Equalizer & Bass Boost** — Runs directly inside ExoPlayer's `DefaultAudioSink` PCM pipeline (no flaky OEM `audiofx` issues) with a live sound curve preview, sleek custom sliders, plain-English bands (*Sub Bass*, *Bass*, *Vocals*, *Clarity*, *Treble*), presets, tap-to-zero reset, and distortion protection.
- **Reliable 4-Tier Ad-Free Streaming** — Exact JioSaavn ID lookup + verified bitrate fallback (`320 → 160 → 96 kbps`), YouTube Music InnerTube (`ANDROID_VR` / `ANDROID` / `IOS`), **SoundCloud API v2** (progressive MP3 & full-length HLS AAC MP4 for anime OSTs, AMVs, phonk & remixes), and artist-aware Audius fallback — plus live source label & automatic switching.
- **Optional Google / YouTube Music Sign-In** — Sign in inside Sonora (WebView + `SAPISIDHASH` cookies) for personalized feeds while keeping credentials strictly inside Android's `CookieManager`.
- **Simple Home & Discovery** — Quick Play grid, Listen Now carousel, Albums row, More Tracks list, instant *All / Songs / Albums* filters, and clean Browse categories on Search.
- **Synced Lyrics (LRCLIB)** — Real-time rolling lyrics with automatic caching in Room and tap-to-seek support.
- **Full Background Playback & Queue Persistence (Media3)** — `MediaSessionService` foreground notification, lock-screen & Bluetooth controls, remembers your last queue/song across restarts, swipeable docked mini-player, theme-aware full player, queue reordering, playback speed (0.75x–2.0x), sleep timer, and Skip Silence.
- **Offline Downloads (incl. HLS) & Local Audio** — Save progressive MP3/M4A *and* SoundCloud HLS AAC streams for offline listening, plus play local MP3, FLAC, and M4A files via `MediaStore`.
- **Library & Playlists** — Liked Songs, custom playlists (create/rename/delete), downloads, On Device banner, and listening history persisted with Room + DataStore.

## Tech Stack

- **UI:** Jetpack Compose, Material 3, Edge-to-Edge, Coil 3, AndroidX Palette
- **Audio:** AndroidX Media3 (ExoPlayer + HLS + custom biquad DSP `AudioProcessor` + MediaSessionService + OkHttp DataSource)
- **Networking:** OkHttp + Kotlinx Serialization (JioSaavn API + YouTube Music InnerTube + SoundCloud API v2 + Audius + LRCLIB)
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
