# Cyn's Echo

Cyn's Echo is a strictly offline Android music player built around a single user-chosen folder, read-only audio files, tempo-aware listening, and a separate landscape DJ mixing mode.

## Language

### Core Library & Playback

**Music Folder**:
The single directory (and its subfolders) the user grants Cyn's Echo permission to read. Audio outside it is ignored.
_Avoid_: Library folder, whole-device scan

**Track**:
A single read-only audio file inside the **Music Folder**, paired with privately stored app data (cached metadata, manual BPM overrides, play stats).
_Avoid_: Song file, media item

**Playlist**:
An ordered collection of **Tracks** used for everyday listening, supporting drag-and-drop reordering and **Linked Track** chains.
_Avoid_: Mix, setlist

**Linked Track**:
A per-**Playlist** chain of up to three consecutive **Tracks** that move together as one inseparable ordered block during shuffle and skip crossfading between each other.
_Avoid_: Track group, global link

**Tempo Mood**:
A one-tap **Home** mix bucket filtered by effective BPM (Chill, Groove, High Energy, Overdrive).
_Avoid_: Smart playlist, genre radio

### Avatars & Visual Themes

**Theme**:
A selectable visual skin from the **Theme Library** (colors, typography, shapes, card surfaces, and Now Playing styling) applied through one shared styling layer.
_Avoid_: Layout variant, separate app mode

**Avatar Animation Library**:
The unified collection of user-selectable 2D character animations (**Flipbook Avatars** and **Lottie Avatars**) stored privately on the device.
_Avoid_: Skin pack, sticker set

**Flipbook Avatar**:
A 2-to-8 frame PNG character animation cycled in sync with the active **Track**'s BPM.
_Avoid_: Sprite sheet, GIF avatar

**Lottie Avatar**:
A smooth vector animation (`.json` or `.lottie`) stored in the **Avatar Animation Library** and paced by the active **Track**'s BPM.
_Avoid_: Vector skin

**Live2D DJ Avatar**:
A rigged 2D character model rendered specifically behind the decks in **DJ Mode**, reacting to beats and transitions.
_Avoid_: Main avatar, Now Playing avatar

### Pulse Mode

**Pulse Mode**:
A workout-focused playback mode that matches **Track** BPM to the user's current heart rate from **Live Bluetooth HR** or **Health Connect**, with optional half-time/double-time matching.
_Avoid_: Fitness radio, HR streaming

**Live Bluetooth HR**:
Direct wireless heart-rate readings broadcast locally from a wearable (such as a Fitbit Air) over Bluetooth.
_Avoid_: Cloud sync

**Health Connect**:
Android's local on-device health store used by **Pulse Mode** as a passive heart-rate fallback when no **Live Bluetooth HR** sensor is connected.
_Avoid_: Google Fit cloud API

### DJ Mode

**DJ Mode**:
A dedicated, locked-landscape mixing mode with Deck A / Deck B controls, a live waveform, beat-matched transitions, and its own dedicated avatar slot.
_Avoid_: Crossfade mode, party mode

**DJ Setlist**:
A saved sequence of **Tracks** exclusive to **DJ Mode**, carrying DJ-only settings such as intro/outro trim points and transition lengths. Can be copied out as a regular **Playlist**.
_Avoid_: DJ Playlist, queue

**DJ Mode Avatar**:
The specific animation assigned to **DJ Mode** independently of the normal playback avatar — a **Live2D DJ Avatar** when imported, or a dedicated pick from the **Avatar Animation Library**.
_Avoid_: Shared avatar
