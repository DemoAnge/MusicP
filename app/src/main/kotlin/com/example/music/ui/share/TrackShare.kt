package com.example.music.ui.share

import android.app.Activity
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.music.domain.model.Track
import com.example.music.domain.player.ShareTracksOps
import java.io.File

/** Abre el chooser del sistema (Bluetooth, Nearby, WhatsApp y el resto). */
object TrackShare {
    fun share(context: Context, track: Track): Boolean = share(context, listOf(track))

    fun share(context: Context, tracks: List<Track>): Boolean {
        val payload = ShareTracksOps.payload(tracks) ?: return false
        val streams = payload.streamUris.mapNotNull { toShareUri(context, it) }
        if (streams.isEmpty() && payload.text.isNullOrBlank()) return false
        val mime = if (streams.isEmpty()) "text/plain" else payload.mimeType
        val intent = Intent().apply {
            when {
                streams.size > 1 -> {
                    action = Intent.ACTION_SEND_MULTIPLE
                    putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(streams))
                }
                streams.size == 1 -> {
                    action = Intent.ACTION_SEND
                    putExtra(Intent.EXTRA_STREAM, streams.first())
                }
                else -> action = Intent.ACTION_SEND
            }
            type = mime
            payload.subject.takeIf { it.isNotBlank() }?.let { putExtra(Intent.EXTRA_SUBJECT, it) }
            val caption = payload.text ?: payload.subject.takeIf { streams.size <= 1 }
            caption?.takeIf { it.isNotBlank() }?.let { putExtra(Intent.EXTRA_TEXT, it) }
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            if (streams.isNotEmpty()) {
                clipData = ClipData.newUri(context.contentResolver, payload.subject, streams.first()).also { clip ->
                    streams.drop(1).forEach { uri -> clip.addItem(ClipData.Item(uri)) }
                }
            }
        }
        val chooser = Intent.createChooser(intent, ShareTracksOps.CHOOSER_TITLE)
        chooser.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        if (context !is Activity) chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return runCatching {
            context.startActivity(chooser)
            true
        }.getOrDefault(false)
    }

    private fun toShareUri(context: Context, raw: String): Uri? {
        val uri = runCatching { Uri.parse(raw) }.getOrNull() ?: return null
        return when (uri.scheme?.lowercase()) {
            "content" -> uri
            "file" -> {
                val file = uri.path?.let(::File)?.takeIf { it.exists() } ?: return null
                runCatching {
                    FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                }.getOrNull()
            }
            else -> null
        }
    }
}
