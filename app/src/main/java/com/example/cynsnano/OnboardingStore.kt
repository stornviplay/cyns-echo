package com.example.cynsnano

import android.content.Context

data class OnboardingPage(
    val badge: String,
    val title: String,
    val summary: String,
    val highlights: List<String>
)

data class GuideTip(
    val title: String,
    val description: String
)

data class GuideSection(
    val category: String,
    val tips: List<GuideTip>
)

object GuideContent {

    val onboardingPages: List<OnboardingPage> = listOf(
        OnboardingPage(
            badge = "1 OF 4  •  PRIVATE & OFFLINE",
            title = "Welcome to Cyn's Echo",
            summary = "A 100% offline, read-only local music player built for your own audio library.",
            highlights = listOf(
                "Pick any local music folder — Cyn's Echo never modifies your audio files.",
                "Zero accounts, zero cloud tracking, zero internet required.",
                "Everything stays privately on your device."
            )
        ),
        OnboardingPage(
            badge = "2 OF 4  •  NAVIGATION",
            title = "Navigate Effortlessly",
            summary = "Move through your library with quick swipes and gestures.",
            highlights = listOf(
                "Swipe left and right across Home, Songs, Albums, Artists, and Playlists.",
                "Tap the top-right rotating menu button anytime for Stats or Settings.",
                "Tap the mini-player to open Now Playing, and swipe down to close it."
            )
        ),
        OnboardingPage(
            badge = "3 OF 4  •  AUDIO & TEMPO",
            title = "Smart Playback & Tempo",
            summary = "Fine-tune how your music flows without touching the original files.",
            highlights = listOf(
                "Smooth Crossfade between songs — even when Repeat One is turned on.",
                "Built-in Equalizer, Sleep Timer, on-device BPM analysis, and live Tempo Changer.",
                "Link back-to-back songs in playlists so they always stay together on shuffle."
            )
        ),
        OnboardingPage(
            badge = "4 OF 4  •  PERSONALIZE",
            title = "Make It Yours",
            summary = "Add personality and keep your listening history safe.",
            highlights = listOf(
                "Toggle the beat-synced Flipbook Avatar right on Now Playing (3 built-in sets + custom PNGs).",
                "View offline Listening Stats & Monthly Wrapped recaps.",
                "Export or restore playlists, linked tracks, BPMs, and stats as a single local JSON file."
            )
        )
    )

    val featureSections: List<GuideSection> = listOf(
        GuideSection(
            category = "Navigation & Hidden Gestures",
            tips = listOf(
                GuideTip(
                    title = "Swipe Between Views",
                    description = "Swipe left or right from Home to glide straight into Songs, Albums, Artists, and Playlists."
                ),
                GuideTip(
                    title = "Now Playing Quick Actions",
                    description = "Swipe down from the top of Now Playing to collapse it. Long-press the song title, artist, or album on Now Playing to jump straight to that Album or Artist."
                ),
                GuideTip(
                    title = "Long-Press Any Track",
                    description = "Long-press a song in Home, Library, or a Playlist to add it to Up Next, add to a playlist, or edit its BPM."
                ),
                GuideTip(
                    title = "Reorder Your Queue",
                    description = "Scroll down on Now Playing to see Up Next. Drag the handle on any queued song to reorder it, or tap a song to jump straight to it."
                )
            )
        ),
        GuideSection(
            category = "Audio & Playback Tools",
            tips = listOf(
                GuideTip(
                    title = "Crossfade (Works with Repeat One)",
                    description = "Tap the Crossfade pill on Now Playing to toggle it, or long-press it to adjust fade duration. When Repeat One is active, Crossfade smoothly loops the track into itself."
                ),
                GuideTip(
                    title = "Built-In Equalizer",
                    description = "Shape your sound with presets or custom frequency bands from Now Playing or Settings."
                ),
                GuideTip(
                    title = "Sleep Timer",
                    description = "Set a countdown timer or choose 'End of Track' so playback stops automatically when you wind down."
                ),
                GuideTip(
                    title = "Audio Format Badge",
                    description = "Now Playing displays the live audio format, sample rate, and bitrate (such as FLAC, MP3, or M4A) of the current track."
                )
            )
        ),
        GuideSection(
            category = "BPM & Tempo Changer",
            tips = listOf(
                GuideTip(
                    title = "On-Device BPM Analysis",
                    description = "Analyze your library's tempo (beats per minute) completely offline from Settings. You can also tap or long-press a song to set a manual BPM override."
                ),
                GuideTip(
                    title = "Tempo Moods",
                    description = "On Home, pick a Tempo Mood (Chill, Groove, Upbeat, Hype) to instantly play songs that match your energy."
                ),
                GuideTip(
                    title = "Live Tempo Changer",
                    description = "Tap or long-press the BPM pill on Now Playing to speed up, slow down, or match a target BPM on the fly."
                )
            )
        ),
        GuideSection(
            category = "Playlists & Linked Tracks",
            tips = listOf(
                GuideTip(
                    title = "Favorites Playlist",
                    description = "Tap the heart (♥) on Now Playing to save a track to your Favorites playlist, always pinned at the top."
                ),
                GuideTip(
                    title = "Linked Tracks (Stay Together on Shuffle)",
                    description = "In any playlist, link a song to the next track so intros and transitions always play back-to-back in order — even when you tap Shuffle."
                )
            )
        ),
        GuideSection(
            category = "Flipbook Avatar",
            tips = listOf(
                GuideTip(
                    title = "Beat-Synced Animation",
                    description = "Tap the Avatar pill on Now Playing to show an animated character that moves in time with the current song's BPM."
                ),
                GuideTip(
                    title = "Built-In Sets & Custom PNGs",
                    description = "Open Avatar Settings (from Settings or by long-pressing the Avatar pill) to switch between 3 built-in sets, import your own PNG frames, and adjust zoom, position, flip, and speed."
                )
            )
        ),
        GuideSection(
            category = "Stats, Integrity & Backup",
            tips = listOf(
                GuideTip(
                    title = "Listening Stats & Wrapped",
                    description = "Track your listening time, top songs, and top artists privately on your device, with shareable Monthly Wrapped cards."
                ),
                GuideTip(
                    title = "File Integrity Check",
                    description = "Runs on folder refresh (or manually from Settings) to flag any corrupted or unreadable audio files in your folder."
                ),
                GuideTip(
                    title = "Local JSON Backup & Restore",
                    description = "Export your playlists, linked tracks, manual BPM overrides, and listening stats to a single local JSON file so you can restore them anytime."
                )
            )
        )
    )
}

class OnboardingStore(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun hasCompletedOnboarding(): Boolean = prefs.getBoolean(KEY_COMPLETED, false)

    fun setCompletedOnboarding(completed: Boolean) {
        prefs.edit().putBoolean(KEY_COMPLETED, completed).apply()
    }

    companion object {
        private const val PREFS_NAME = "cyns_echo_onboarding"
        private const val KEY_COMPLETED = "onboarding_completed_v1"
    }
}
