package com.example.music.player

import android.content.Context
import android.media.AudioAttributes
import android.os.Build
import android.speech.tts.TextToSpeech
import com.example.music.domain.player.TrackAnnounceOps
import com.example.music.domain.usecase.ObserveLibraryPrefsUseCase
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import java.util.concurrent.atomic.AtomicBoolean

/** Dice título y artista al cambiar de pista cuando el ajuste está activo. Vive con el proceso (skip de notificación incluido). */
@Singleton
class TrackAnnounceEngine @Inject constructor(
    @ApplicationContext private val context: Context,
    private val player: IPlayerService,
    private val prefs: ObserveLibraryPrefsUseCase,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val started = AtomicBoolean(false)
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var pendingText: String? = null
    private var lastTrackId: String? = null

    @OptIn(FlowPreview::class)
    fun start() {
        if (!started.compareAndSet(false, true)) return
        combine(player.state, prefs.announceTracks()) { state, enabled ->
            Tick(
                trackId = state.currentTrack?.id,
                title = state.currentTrack?.title.orEmpty(),
                artist = state.currentTrack?.artist.orEmpty(),
                isPlaying = state.isPlaying,
                enabled = enabled,
            )
        }
            .distinctUntilChanged()
            .debounce(250)
            .onEach(::onTick)
            .launchIn(scope)
    }

    private fun onTick(tick: Tick) {
        val previous = lastTrackId
        if (tick.trackId != null) lastTrackId = tick.trackId
        if (!tick.enabled) {
            pendingText = null
            tts?.stop()
            return
        }
        if (!TrackAnnounceOps.shouldSpeak(previous, tick.trackId, enabled = true, isPlaying = tick.isPlaying)) {
            return
        }
        val text = TrackAnnounceOps.phrase(tick.title, tick.artist) ?: return
        speak(text)
    }

    private fun speak(text: String) {
        ensureTts()
        if (!ttsReady) {
            pendingText = text
            return
        }
        pendingText = null
        runCatching {
            tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, UTTERANCE)
        }
    }

    private fun ensureTts() {
        if (tts != null) return
        tts = TextToSpeech(context) { status ->
            val engine = tts ?: return@TextToSpeech
            ttsReady = status == TextToSpeech.SUCCESS
            if (!ttsReady) {
                pendingText = null
                return@TextToSpeech
            }
            val spanish = Locale.forLanguageTag("es")
            engine.language = if (engine.isLanguageAvailable(spanish) >= TextToSpeech.LANG_AVAILABLE) {
                spanish
            } else {
                Locale.getDefault()
            }
            val usage = if (Build.VERSION.SDK_INT >= 26) {
                AudioAttributes.USAGE_ASSISTANT
            } else {
                AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE
            }
            engine.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(usage)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build(),
            )
            val queued = pendingText
            pendingText = null
            if (!queued.isNullOrBlank()) {
                runCatching { engine.speak(queued, TextToSpeech.QUEUE_FLUSH, null, UTTERANCE) }
            }
        }
    }

    private data class Tick(
        val trackId: String?,
        val title: String,
        val artist: String,
        val isPlaying: Boolean,
        val enabled: Boolean,
    )

    private companion object {
        const val UTTERANCE = "track-announce"
    }
}
