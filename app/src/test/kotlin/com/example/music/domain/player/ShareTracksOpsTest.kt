package com.example.music.domain.player

import com.example.music.domain.model.PlaybackSource
import com.example.music.testTrack
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ShareTracksOpsTest {
    private val local = testTrack(
        id = "a",
        title = "Song",
        artist = "Artist",
        mediaUri = "content://media/external/audio/media/12",
        mimeType = "audio/mpeg",
    )
    private val web = testTrack(
        id = "yt",
        title = "Live",
        artist = "Band",
        source = PlaybackSource.WEB,
        mediaUri = "yt:dQw4w9WgXcQ",
    )

    @Test
    fun localFileGoesToTheChooserAsAudio() {
        val payload = ShareTracksOps.payload(listOf(local))
        assertEquals(listOf("content://media/external/audio/media/12"), payload?.streamUris)
        assertEquals("audio/mpeg", payload?.mimeType)
        assertEquals("Song — Artist", payload?.subject)
        assertNull(payload?.text)
        assertTrue(ShareTracksOps.canShare(local))
    }

    @Test
    fun youtubeTrackSharesTheWatchLink() {
        val payload = ShareTracksOps.payload(listOf(web))
        assertEquals(emptyList<String>(), payload?.streamUris)
        assertEquals("text/plain", payload?.mimeType)
        assertEquals("Live — Band\nhttps://www.youtube.com/watch?v=dQw4w9WgXcQ", payload?.text)
    }

    @Test
    fun mixedSelectionKeepsFilesAndLinks() {
        val payload = ShareTracksOps.payload(listOf(local, web))
        assertEquals(listOf("content://media/external/audio/media/12"), payload?.streamUris)
        assertEquals("audio/mpeg", payload?.mimeType)
        assertTrue(payload?.text.orEmpty().contains("youtube.com/watch"))
        assertEquals("2 canciones", payload?.subject)
    }

    @Test
    fun videosAndBlankUrisAreSkipped() {
        assertNull(ShareTracksOps.payload(listOf(testTrack("v", isVideo = true))))
        assertNull(
            ShareTracksOps.payload(
                listOf(testTrack("empty", mediaUri = "", source = PlaybackSource.LOCAL)),
            ),
        )
        assertFalse(ShareTracksOps.canShare(testTrack("ytsearch", source = PlaybackSource.WEB, mediaUri = "ytsearch:queen")))
        assertEquals("file:///sdcard/Music/a.mp3", ShareTracksOps.fileShareUri(testTrack("p", mediaUri = "/sdcard/Music/a.mp3")))
    }

    @Test
    fun severalLocalFilesUseGenericAudioMime() {
        val other = testTrack(
            id = "b",
            mediaUri = "content://media/external/audio/media/13",
            mimeType = "audio/flac",
        )
        val payload = ShareTracksOps.payload(listOf(local, other))
        assertEquals(2, payload?.streamUris?.size)
        assertEquals("audio/*", payload?.mimeType)
    }
}
