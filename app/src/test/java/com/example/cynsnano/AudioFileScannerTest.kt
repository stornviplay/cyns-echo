package com.example.cynsnano

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AudioFileScannerTest {

    @Test
    fun acceptsAllSupportedAudioExtensions() {
        assertTrue(AudioFileScanner.isSupportedAudioFile("song.mp3"))
        assertTrue(AudioFileScanner.isSupportedAudioFile("track.m4a"))
        assertTrue(AudioFileScanner.isSupportedAudioFile("album.flac"))
        assertTrue(AudioFileScanner.isSupportedAudioFile("demo.wav"))
        assertTrue(AudioFileScanner.isSupportedAudioFile("theme.ogg"))
    }

    @Test
    fun acceptsUppercaseAndMixedCaseExtensions() {
        assertTrue(AudioFileScanner.isSupportedAudioFile("SONG.MP3"))
        assertTrue(AudioFileScanner.isSupportedAudioFile("Live.FlAc"))
    }

    @Test
    fun acceptsUnicodeAndJapaneseFilenames() {
        assertTrue(AudioFileScanner.isSupportedAudioFile("夜の音楽.mp3"))
        assertTrue(AudioFileScanner.isSupportedAudioFile("01 - サンプル曲.flac"))
    }

    @Test
    fun rejectsUnsupportedAndInvalidFilenames() {
        assertFalse(AudioFileScanner.isSupportedAudioFile("notes.txt"))
        assertFalse(AudioFileScanner.isSupportedAudioFile("cover.jpg"))
        assertFalse(AudioFileScanner.isSupportedAudioFile("readme.pdf"))
        assertFalse(AudioFileScanner.isSupportedAudioFile("noextension"))
        assertFalse(AudioFileScanner.isSupportedAudioFile(".mp3"))
        assertFalse(AudioFileScanner.isSupportedAudioFile("song."))
        assertFalse(AudioFileScanner.isSupportedAudioFile(""))
        assertFalse(AudioFileScanner.isSupportedAudioFile(null))
    }

    @Test
    fun extractsFolderNameFromDocumentId() {
        org.junit.Assert.assertEquals(
            "Music",
            AudioFileScanner.extractFolderNameFromDocumentId("primary:Music")
        )
        org.junit.Assert.assertEquals(
            "Rock",
            AudioFileScanner.extractFolderNameFromDocumentId("primary:Music/Rock/")
        )
        org.junit.Assert.assertEquals(
            "Selected Folder",
            AudioFileScanner.extractFolderNameFromDocumentId(null)
        )
    }
}
