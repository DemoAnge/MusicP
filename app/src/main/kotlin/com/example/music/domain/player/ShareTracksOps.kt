package com.example.music.domain.player

import com.example.music.domain.model.PlaybackSource
import com.example.music.domain.model.Track

/**
 * Qué se puede mandar al chooser nativo (Bluetooth, Nearby, WhatsApp y el resto).
 * Archivos locales van como stream; YouTube como enlace. No extrae audio de la web.
 */
object ShareTracksOps {
    const val CHOOSER_TITLE = "Compartir"

    data class Payload(
        val streamUris: List<String>,
        val text: String?,
        val mimeType: String,
        val subject: String,
    )

    fun canShare(track: Track): Boolean = payload(listOf(track)) != null

    fun payload(tracks: List<Track>): Payload? {
        val unique = tracks
            .filter { !it.isVideo }
            .distinctBy { it.id.ifBlank { it.mediaUri } }
        if (unique.isEmpty()) return null
        val streams = unique.mapNotNull(::fileShareUri).distinct()
        val links = unique.mapNotNull(::webShareText)
        if (streams.isEmpty() && links.isEmpty()) return null
        val subject = if (unique.size == 1) caption(unique.first()) else "${unique.size} canciones"
        val mime = if (streams.isEmpty()) {
            "text/plain"
        } else {
            commonAudioMime(unique.filter { fileShareUri(it) != null })
        }
        return Payload(
            streamUris = streams,
            text = links.takeIf { it.isNotEmpty() }?.joinToString("\n"),
            mimeType = mime,
            subject = subject,
        )
    }

    fun fileShareUri(track: Track): String? {
        if (track.source == PlaybackSource.WEB) return null
        val raw = track.mediaUri.trim()
        if (raw.isEmpty()) return null
        val lower = raw.lowercase()
        if (lower.startsWith("yt:") || lower.startsWith("ytsearch:")) return null
        if (lower.startsWith("content:") || lower.startsWith("file:")) return raw
        if (raw.startsWith("/")) return "file://$raw"
        return null
    }

    fun webShareText(track: Track): String? {
        if (track.source != PlaybackSource.WEB) return null
        val url = YouTubePageLinks.videoIdOfMedia(track.mediaUri)
            ?.let { YouTubePageLinks.watchUrl(it) }
            .orEmpty()
        if (url.isEmpty()) return null
        val label = caption(track)
        return if (label.isNotEmpty()) "$label\n$url" else url
    }

    fun caption(track: Track): String {
        val title = track.title.trim()
        val artist = track.artist.trim()
        return when {
            title.isNotEmpty() && artist.isNotEmpty() -> "$title — $artist"
            title.isNotEmpty() -> title
            else -> artist
        }
    }

    private fun commonAudioMime(tracks: List<Track>): String {
        val mimes = tracks.mapNotNull { track ->
            track.mimeType?.takeIf { it.startsWith("audio/") }
        }.distinct()
        return mimes.singleOrNull() ?: "audio/*"
    }
}
