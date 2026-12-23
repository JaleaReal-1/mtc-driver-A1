package pe.puno.brevete.ui.components

import android.media.AudioManager
import android.media.ToneGenerator

/**
 * Lightweight native Android audio feedback using ToneGenerator (no external audio assets needed).
 * Wrapped safely in runCatching so it never throws on muted/restricted devices.
 */
class ExamSoundPlayer {
    private val toneGenerator: ToneGenerator? = runCatching {
        ToneGenerator(AudioManager.STREAM_MUSIC, 78)
    }.getOrNull()

    fun playCorrect() {
        runCatching {
            toneGenerator?.startTone(ToneGenerator.TONE_PROP_ACK, 180)
        }
    }

    fun playIncorrect() {
        runCatching {
            toneGenerator?.startTone(ToneGenerator.TONE_PROP_NACK, 240)
        }
    }

    fun release() {
        runCatching {
            toneGenerator?.release()
        }
    }
}
