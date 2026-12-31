# Resovyn

A clean, **Material 3 Expressive** Android music streaming app built with **Kotlin**, **Jetpack Compose**, and **Media3 ExoPlayer** — dynamic artwork-tinted surfaces, Speed Dial home grid, Audio/Video player toggle, studio 5-band DSP equalizer, and zero ads.

[![Download Latest APK](https://img.shields.io/badge/Download-Latest_APK_(Android)-F3B7A6?style=for-the-badge&logo=android&logoColor=2B130C)](https://github.com/Ravikiranurl/Resovyn/releases/latest)
[![Build & Test](https://github.com/Ravikiranurl/Resovyn/actions/workflows/build.yml/badge.svg)](https://github.com/Ravikiranurl/Resovyn/actions/workflows/build.yml)
[![License: MIT](https://img.shields.io/badge/License-MIT-blue.svg?style=for-the-badge)](LICENSE)

## Download & Install

1. Open the **[Latest Release page](https://github.com/Ravikiranurl/Resovyn/releases/latest)**.
2. Under **Assets**, tap **`Resovyn-v*-release.apk`** to download.
3. Open the downloaded `.apk` on your Android phone (Android 8.0+) and tap **Install**. *(If upgrading from an older debug build, uninstall it once first.)*

## Features

- **Material 3 Expressive Dynamic UI** — Artwork-driven warm/cool tonal palettes (Dark Expressive, AMOLED Black, and Light), scalloped avatar & mini-player artwork, thick rounded bar seek slider with vertical pill thumb, connected segmented controls, and adaptive Navigation Rail on tablets (`>= 600 dp`).
- **Speed Dial Home & Account Menu** — Clean 3-tab bottom bar (**Home**, **Search**, **Library**), **Speed Dial** 3×3 horizontally paged artwork grid with a **5-dot dice random track** tile, **SIMILAR TO** artist shelf, floating shuffle FAB, lazy-loaded mood chips, cached Home feed for instant startup, and an Expressive **Account Quick Menu** modal linking to **Statistics**, **Audio & Equalizer**, **Feedback**, and **Settings**.
- **Full Player with Audio / Video Mode Toggle** — Flip seamlessly between square album artwork (**Audio**) and 16:9 video playback (**Video**) with a fullscreen toggle, connected **Share / Like** pill buttons, wide accent **Play / Pause** pill with label, and a connected bottom utility bar (**Queue**, **Sleep Timer & Speed**, **Shuffle**, **Lyrics**, **Repeat**, and overflow menu).
- **Listening Statistics** — Track total plays, liked songs, top artists, and most played songs directly from Room.
- **Built-in Lock-Free 5-Band DSP Equalizer & Loudness Normalization** — Runs directly inside ExoPlayer's `DefaultAudioSink` PCM pipeline (`65 Hz / 220 Hz / 950 Hz / 3.5 kHz / 12 kHz`) with immutable coefficient snapshots (zero audio-thread lock contention), tuned `90 Hz` Bass Boost, soft-knee limiter, and YouTube Music `loudnessDb` normalization.
- **Reliable YouTube Music + SoundCloud Streaming** — Primary YouTube Music InnerTube (`VISIONOS 1.02` → `ANDROID_VR` → `ANDROID` → `IOS`) with targeted 1 MiB Range probes and an atomic circuit breaker with half-open recovery, plus **SoundCloud API v2** fallback (progressive MP3 & HLS AAC).
- **Smart Synced Lyrics** — LRCLIB with duration/artist/title match scoring, expanded YouTube Music title cleaning, **YouTube Music native lyrics fallback**, local track support, and 24-hour negative caching.
- **Offline Downloads (incl. Concurrent HLS) & Local Audio** — Save progressive MP3/M4A *and* SoundCloud HLS AAC streams (4x concurrent segment download, variant playlist resolution, cancel support, and full DB cleanup on clear), plus play local MP3/FLAC/M4A files via `MediaStore`.
- **Background Playback, Deep Links & Security** — Media3 `MediaSessionService` with lock-screen Like button, Android 13+/14+ `onPlaybackResumption`, windowed queue persistence (50 tracks centered around the active song), persisted playback speed, YouTube/YouTube Music deep links & share intents, and cloud-backup exclusion rules for session cookies.
- **Opt-In Peak Refresh Rate** — Choose between battery-friendly adaptive refresh rate (default) or forced 120–165 Hz in Settings.

## Tech Stack

- **UI:** Jetpack Compose, Material 3, Edge-to-Edge, Coil 3, AndroidX Palette
- **Audio & Video:** AndroidX Media3 (ExoPlayer + HLS + lock-free biquad DSP `AudioProcessor` + MediaSessionService + OkHttp DataSource)
- **Networking:** OkHttp + Kotlinx Serialization (YouTube Music InnerTube + SoundCloud API v2 + LRCLIB)
- **Persistence:** Room Database + DataStore Preferences
- **Build:** AGP 8.7.3, Kotlin 2.0.21, Gradle 8.11.1, Min SDK 26, Compile/Target SDK 35

## Building Locally

1. Clone this repository:
   ```bash
   git clone https://github.com/Ravikiranurl/Resovyn.git
   cd Resovyn
   ```
2. Ensure JDK 17+ and Android SDK (Platform 35, Build Tools 35.0.0) are installed.
3. Create `local.properties` in the project root with your SDK path:
   ```properties
   sdk.dir=/path/to/Android/Sdk
   ```
4. Run unit tests and build the debug APK:
   ```bash
   ./gradlew testDebugUnitTest assembleDebug
   ```

The APK will be generated at `app/build/outputs/apk/debug/app-debug.apk`.

### Optional Release Signing (CI)

Set the following environment variables in GitHub Actions secrets to sign release APKs with your own keystore (falls back to debug signing if unset):
`RESOVYN_KEYSTORE_PATH`, `RESOVYN_KEYSTORE_PASSWORD`, `RESOVYN_KEY_ALIAS`, `RESOVYN_KEY_PASSWORD`.

## Disclaimer

Resovyn is an independent open-source client created for educational and personal listening purposes. It is not affiliated with, endorsed by, or sponsored by Google or YouTube.

## License

Licensed under the [MIT License](LICENSE).
