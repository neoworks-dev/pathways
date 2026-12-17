package dev.neoworks.pathways.feature.navigation.platform

import androidx.compose.runtime.Composable

/** Speaks short texts through the platform's speech synthesis. */
internal interface Speaker {
    /** Queues [text] after anything still being spoken. Speaks in the device's language. */
    fun speak(text: String)

    /** Drops everything queued and stops speaking. */
    fun stop()
}

/**
 * A [Speaker] tied to the composition: created when first used, released when it leaves. Android uses
 * `TextToSpeech`, iOS `AVSpeechSynthesizer`. Speech is routed as navigation guidance and lowers (ducks)
 * music or podcasts while it talks.
 */
@Composable
internal expect fun rememberSpeaker(): Speaker
