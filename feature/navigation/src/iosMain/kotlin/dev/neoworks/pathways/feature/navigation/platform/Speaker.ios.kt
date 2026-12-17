package dev.neoworks.pathways.feature.navigation.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import kotlinx.cinterop.ExperimentalForeignApi
import platform.AVFAudio.AVAudioSession
import platform.AVFAudio.AVAudioSessionCategoryOptionDuckOthers
import platform.AVFAudio.AVAudioSessionCategoryPlayback
import platform.AVFAudio.AVAudioSessionModeVoicePrompt
import platform.AVFAudio.AVSpeechBoundary
import platform.AVFAudio.AVSpeechSynthesisVoice
import platform.AVFAudio.AVSpeechSynthesizer
import platform.AVFAudio.AVSpeechUtterance
import platform.AVFAudio.setActive

@Composable
internal actual fun rememberSpeaker(): Speaker {
    val speaker = remember { IosSpeaker() }
    DisposableEffect(speaker) { onDispose(speaker::stop) }
    return speaker
}

/**
 * `AVSpeechSynthesizer` in the voice-prompt audio mode, which lowers other audio while speaking and
 * restores it afterwards. Utterances queue by themselves.
 */
@OptIn(ExperimentalForeignApi::class)
private class IosSpeaker : Speaker {
    private val synthesizer = AVSpeechSynthesizer()
    private val audioSession = AVAudioSession.sharedInstance()

    override fun speak(text: String) {
        audioSession.setCategory(
            AVAudioSessionCategoryPlayback,
            AVAudioSessionModeVoicePrompt,
            AVAudioSessionCategoryOptionDuckOthers,
            null,
        )
        audioSession.setActive(true, null)
        val utterance = AVSpeechUtterance.speechUtteranceWithString(text)
        utterance.voice = AVSpeechSynthesisVoice.voiceWithLanguage(AVSpeechSynthesisVoice.currentLanguageCode())
        synthesizer.speakUtterance(utterance)
    }

    override fun stop() {
        synthesizer.stopSpeakingAtBoundary(AVSpeechBoundary.AVSpeechBoundaryImmediate)
    }
}
