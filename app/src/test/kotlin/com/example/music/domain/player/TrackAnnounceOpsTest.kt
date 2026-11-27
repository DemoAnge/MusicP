package com.example.music.domain.player

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TrackAnnounceOpsTest {
    @Test
    fun speaksOnlyWhenThePlayingTrackChanges() {
        assertTrue(TrackAnnounceOps.shouldSpeak(null, "a", enabled = true, isPlaying = true))
        assertFalse(TrackAnnounceOps.shouldSpeak("a", "a", enabled = true, isPlaying = true))
        assertTrue(TrackAnnounceOps.shouldSpeak("a", "b", enabled = true, isPlaying = true))
        assertFalse(TrackAnnounceOps.shouldSpeak("a", "b", enabled = true, isPlaying = false))
        assertFalse(TrackAnnounceOps.shouldSpeak("a", "b", enabled = false, isPlaying = true))
        assertFalse(TrackAnnounceOps.shouldSpeak(null, " ", enabled = true, isPlaying = true))
        assertFalse(TrackAnnounceOps.shouldSpeak("a", null, enabled = true, isPlaying = true))
    }

    @Test
    fun phraseUsesTitleAndArtist() {
        assertEquals("Bohemian Rhapsody, de Queen", TrackAnnounceOps.phrase("Bohemian Rhapsody", "Queen"))
        assertEquals("Intro", TrackAnnounceOps.phrase("Intro.mp3", "<unknown>"))
        assertEquals("Live", TrackAnnounceOps.phrase("Live", "YouTube"))
        assertNull(TrackAnnounceOps.phrase("  ", "Queen"))
        assertEquals("Tema", TrackAnnounceOps.phrase("Tema.flac", "Artista desconocido"))
    }
}
