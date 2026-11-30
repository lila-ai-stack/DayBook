package com.lilarai.daybook.util

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

object SoundEffectHelper {

    private const val SAMPLE_RATE = 44100
    private const val DURATION_MS = 140

    // Pre-computed audio buffer for instant zero-latency playback
    internal val pcmBuffer: ShortArray by lazy {
        generatePcmBuffer()
    }

    internal fun generatePcmBuffer(
        sampleRate: Int = SAMPLE_RATE,
        durationMs: Int = DURATION_MS,
        primaryFreq: Double = 880.0,
        harmonicFreq: Double = 1320.0,
        volume: Double = 0.25
    ): ShortArray {
        val numSamples = (sampleRate * durationMs) / 1000
        val buffer = ShortArray(numSamples)
        val attackSamples = (sampleRate * 0.008).toInt() // 8ms linear attack to eliminate clicks

        for (i in 0 until numSamples) {
            val t = i.toDouble() / sampleRate
            val envelope = exp(-t * 22.0)
            val attack = if (i < attackSamples) i.toDouble() / attackSamples else 1.0

            val sampleValue = (0.75 * sin(2.0 * PI * primaryFreq * t) + 0.25 * sin(2.0 * PI * harmonicFreq * t)) * envelope * attack
            val pcm = (sampleValue * Short.MAX_VALUE * volume).toInt()
            buffer[i] = pcm.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return buffer
    }

    /**
     * Plays a small, soft, pleasant chime sound when a task is checked done.
     * Runs asynchronously on Dispatchers.IO to never block the UI thread.
     */
    fun playTaskDoneSound() {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val buffer = pcmBuffer
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(SAMPLE_RATE)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(buffer.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()

                track.write(buffer, 0, buffer.size)
                track.play()

                // Release audio track resources after playback completes
                Thread.sleep(DURATION_MS + 40L)
                try {
                    track.stop()
                    track.release()
                } catch (_: Exception) {}
            } catch (_: Exception) {
                // Silently ignore if audio hardware is unavailable or in silent mode
            }
        }
    }
}
