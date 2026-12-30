# Cyn's Echo

A fast, **100% offline** Android music player built for people who own their audio files—featuring lossless FLAC support, on-device BPM analysis, dual-player automatic crossfading, 2-layer device and per-track Equalizer profiles, pitch-preserved live tempo control, and a beat-synced 2D flipbook avatar.

> **Zero internet permission. Zero ads. Zero tracking. Zero cloud accounts.**  
> Your music stays in the single folder you pick, and your audio files stay strictly read-only.

---

## Key Features

### Pure Offline Playback & Audio Polish
- **Single-Folder Library (SAF):** Pick one folder (such as `Music`) using Android's folder picker—ringtones and voice memos stay out.
- **Lossless-Friendly + Live Audio Format Badge:** Plays `.flac`, `.mp3`, `.m4a`, `.wav`, and `.ogg` with a live Now Playing format badge (e.g., `FLAC • 16-bit / 44.1 kHz`).
- **2-Layer Equalizer Profiles:** Save separate base EQ presets and custom band sliders per audio output (**Phone Speaker**, **Wired Headphones**, and **each Bluetooth device by name**), plus optional **per-track EQ overrides** that revert cleanly when the next song starts.
- **Per-Track Live Tempo / BPM Changer:** Speed up or slow down any individual track on the fly while keeping musical pitch normal (Key Lock). Saved per track without affecting the next song, with a one-tap **Normal / Custom BPM** toggle on the Now Playing action bar.
- **Dual-Player Automatic Crossfader:** Smooth 2–10 second crossfades between tracks with **Album-Safe Mode** (keeps sequential album playback un-faded) and **Linked-Track Protection**.
- **Sleep Timer:** Quick countdown presets plus *"End of current track."*

### Tempo, Playlists & Queue Control
- **On-Device BPM Analysis & Tempo Moods:** Analyzes track BPM locally (cached once in Room) with manual BPM overrides, Library BPM sorting, and one-tap Home Tempo Moods (*Chill*, *Groove*, *High Energy*, *Overdrive*).
- **Per-Playlist Linked Tracks:** Link up to 3 consecutive tracks inside a playlist so natural transitions stay paired in exact order even during shuffle.
- **Drag-and-Drop Playlists & Queue:** Reorder tracks smoothly in both Playlists and the active Queue, view **Previous / Current / Up Next** tracks in sequence, and pin favorites with a built-in **Favorites** playlist.
- **Full Library Sorting, Shortcuts & Swipe Navigation:** Sort by Alphabetical, Date Added, BPM, or Track Length (Ascending & Descending), swipe smoothly across `Home → Songs → Albums → Artists → Playlists`, jump straight to any track's Album or Artist from the long-press menu, and filter locally in real time.

### Personal Stats & 2D Flipbook Avatar
- **Private Listening Stats & Offline "Wrapped":** Track play counts, listening time, top artists, and shareable monthly/all-time recap cards—all calculated 100% on-device.
- **One-Tap JSON Backup & Restore:** Export and restore your playlists, Favorites, linked tracks, manual BPM overrides, and listening stats anytime.
- **BPM-Bopping 2D Flipbook Avatar:** Toggle the Now Playing artwork to layer a transparent 2–8 frame PNG flipbook character bopping in time with the active BPM, complete with a **Speed Multiplier**, framing sliders, and a saved **Animation Library** in Settings.

---

## Installation

### Option 1: GitHub Releases (Direct APK)
1. Open the **Releases** section of the `stornviplay/cyns-echo` repository on GitHub.
2. Download the latest `CynsEcho-v*.apk` file on your Android phone.
3. Open the downloaded file to install (enable *"Install unknown apps"* for your browser or file manager if prompted).

### Option 2: Google Play Store
*(Coming soon — link will be added here once closed testing and Play Store launch are complete.)*

---

## Tech Stack & Building from Source

- **Language & UI:** Kotlin + Jetpack Compose
- **Audio Engine:** Android Media3 (`media3-exoplayer`, `media3-session`)
- **Local Database:** Android Room (metadata cache, playlists, links, stats, per-track overrides)
- **Requirements:** Android 7.0+ (API 24+), Android Studio, JDK 11+

```bash
# Clone the stornviplay/cyns-echo repository, then run:
./gradlew assembleDebug testDebugUnitTest
```

---

## Privacy
Cyn's Echo collects zero data and does not request internet permission. Read the full [Privacy Policy](PRIVACY_POLICY.md).

## License
Licensed under the **GNU General Public License v3.0 (GPL-3.0)**. See [`LICENSE`](LICENSE) for details.
