package com.wasimaster.wmkeyboard.core.music

import kotlin.math.sqrt

/**
 * The clip the Music ID tool records: how long it listens, when a clip is
 * long enough to ask about, and whether anything was heard at all.
 *
 * The microphone records at 16 kHz mono, as `WhisperRecorder` does for
 * dictation. The online services take any sample rate (AudD and ACRCloud
 * decode the file they are sent), so the clip goes up as recorded; the one
 * service that wants 44.1 kHz PCM is given an upsampled copy ([upsample]),
 * and the offline engine resamples to its own rate itself.
 */
object MusicClip {

    /** The microphone's rate, the rate every clip is in. */
    const val SAMPLE_RATE = 16_000

    /** How long a clip is by default: the length Shazam and AudD work best at. */
    const val DEFAULT_SECONDS = 10

    const val MIN_SECONDS = 6
    const val MAX_SECONDS = 12

    fun rms(samples: FloatArray): Float {
        if (samples.isEmpty()) return 0f
        var sum = 0.0
        for (s in samples) sum += s * s
        return sqrt(sum / samples.size).toFloat()
    }

    /** [samples] as little-endian 16-bit PCM, the raw shape some services take. */
    fun pcm16(samples: FloatArray): ByteArray {
        val out = ByteArray(samples.size * 2)
        for (i in samples.indices) {
            val v = (samples[i].coerceIn(-1f, 1f) * Short.MAX_VALUE).toInt()
            out[i * 2] = (v and 0xFF).toByte()
            out[i * 2 + 1] = ((v shr 8) and 0xFF).toByte()
        }
        return out
    }
}
