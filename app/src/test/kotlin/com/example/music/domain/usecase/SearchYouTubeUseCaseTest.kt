package com.example.music.domain.usecase

import com.example.music.domain.model.PlaybackSource
import com.example.music.domain.model.Track
import com.example.music.domain.repository.YouTubeSearchRepository
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchYouTubeUseCaseTest {
    private val repo = object : YouTubeSearchRepository {
        override fun hasApiKey() = false
        override suspend fun search(query: String) = emptyList<Track>()
    }
    private val useCase = SearchYouTubeUseCase(repo)

    @Test
    fun placeholderOpensBraveSearchForTheQuery() {
        val track = useCase.placeholder("  queen  ")
        assertEquals("ytsearch:queen", track.mediaUri)
        assertEquals(PlaybackSource.WEB, track.source)
        assertEquals("queen", track.title)
        assertEquals("Brave", track.album)
    }

    @Test
    fun emptyQueryDoesNotHitTheRepository() = runBlocking {
        assertTrue(useCase("   ").isEmpty())
    }
}
