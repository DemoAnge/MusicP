package com.example.music.domain.player

/** Frase corta para TTS al cambiar de pista. Opt-in; no habla al pausar ni al reanudar la misma. */
object TrackAnnounceOps {
    fun shouldSpeak(
        previousTrackId: String?,
        currentTrackId: String?,
        enabled: Boolean,
        isPlaying: Boolean,
    ): Boolean {
        if (!enabled || !isPlaying) return false
        val id = currentTrackId?.trim().orEmpty()
        if (id.isEmpty()) return false
        return id != previousTrackId
    }

    fun phrase(title: String, artist: String): String? {
        val spokenTitle = cleanTitle(title)
        if (spokenTitle.isEmpty()) return null
        val spokenArtist = cleanArtist(artist)
        return if (spokenArtist.isEmpty()) spokenTitle else "$spokenTitle, de $spokenArtist"
    }

    fun cleanTitle(title: String): String {
        val stripped = FILE_EXT.replace(title.trim(), "").trim(' ', '-', '_')
        return stripped
    }

    fun cleanArtist(artist: String): String {
        val trimmed = artist.trim()
        if (trimmed.isEmpty()) return ""
        if (GENERIC_ARTIST.any { it.equals(trimmed, ignoreCase = true) }) return ""
        return trimmed
    }

    private val FILE_EXT = Regex("""\.(mp3|flac|m4a|aac|wav|ogg|opus|wma)$""", RegexOption.IGNORE_CASE)

    private val GENERIC_ARTIST = setOf(
        "<unknown>",
        "unknown",
        "unknown artist",
        "artista desconocido",
        "youtube",
        "brave",
    )
}
