package dev.neoworks.pathways.feature.navigation.platform

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import java.util.concurrent.atomic.AtomicInteger

@Composable
internal actual fun rememberSpeaker(): Speaker {
    val context = LocalContext.current.applicationContext
    val speaker = remember(context) { AndroidSpeaker(context) }
    DisposableEffect(speaker) { onDispose(speaker::release) }
    return speaker
}

/**
 * `TextToSpeech` plays on the navigation-guidance stream and asks other apps to lower their volume while
 * it speaks. The engine starts asynchronously, so texts arriving before it is ready wait in a queue.
 */
private class AndroidSpeaker(context: Context) : Speaker {
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val attributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE)
        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
        .build()
    private val focusRequest = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
        .setAudioAttributes(attributes)
        .build()

    private val waiting = ArrayDeque<String>()
    private var ready = false
    private var released = false
    private var utteranceCounter = 0

    // Counted on the main thread, finished on the engine's thread.
    private val utterancesInFlight = AtomicInteger(0)

    private val engine: TextToSpeech = TextToSpeech(context) { status ->
        if (status == TextToSpeech.SUCCESS && !released) onEngineReady()
    }

    override fun speak(text: String) {
        if (released) return
        if (!ready) {
            waiting.addLast(text)
            return
        }
        say(text)
    }

    override fun stop() {
        waiting.clear()
        engine.stop()
        utterancesInFlight.set(0)
        audioManager.abandonAudioFocusRequest(focusRequest)
    }

    fun release() {
        released = true
        stop()
        engine.shutdown()
    }

    private fun onEngineReady() {
        engine.setAudioAttributes(attributes)
        engine.setOnUtteranceProgressListener(FocusReleasingListener())
        ready = true
        while (waiting.isNotEmpty()) say(waiting.removeFirst())
    }

    private fun say(text: String) {
        if (utterancesInFlight.getAndIncrement() == 0) audioManager.requestAudioFocus(focusRequest)
        engine.speak(text, TextToSpeech.QUEUE_ADD, null, "guidance-${utteranceCounter++}")
    }

    /** Gives the audio focus back once the last queued sentence is done, so music returns to full volume. */
    private inner class FocusReleasingListener : UtteranceProgressListener() {
        override fun onStart(utteranceId: String?) = Unit

        override fun onDone(utteranceId: String?) = utteranceFinished()

        @Deprecated("Replaced by onError(utteranceId, errorCode)", ReplaceWith("onError(utteranceId, -1)"))
        override fun onError(utteranceId: String?) = utteranceFinished()

        private fun utteranceFinished() {
            if (utterancesInFlight.decrementAndGet() <= 0) {
                utterancesInFlight.set(0)
                audioManager.abandonAudioFocusRequest(focusRequest)
            }
        }
    }
}
