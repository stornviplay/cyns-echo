# Keep Cyn's Nano Strictly Offline, Single-Folder, and Read-Only

Cyn's Nano stays strictly offline (zero internet permission), reads audio only from one user-selected **Music Folder**, and never writes changes back to audio files on disk.

## Considered Options

- **Add internet permissions for lyrics, cloud sync, or streaming:** Rejected — violates the core privacy, simplicity, and reliability promise of an offline player.
- **Allow whole-device MediaStore scanning:** Rejected — pulls in ringtones, voice memos, and stray downloads.
- **Allow in-app tag/metadata editing:** Rejected — mutating audio files risks corrupting the user's library; all overrides (manual BPM, linked tracks, trim points, stats) live privately in the local Room database instead.
