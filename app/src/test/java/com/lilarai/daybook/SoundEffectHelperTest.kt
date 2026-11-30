package com.lilarai.daybook

import com.lilarai.daybook.util.SoundEffectHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class SoundEffectHelperTest {

    @Test
    fun testPcmBufferGeneration() {
        val sampleRate = 44100
        val durationMs = 140
        val expectedLength = (sampleRate * durationMs) / 1000

        val buffer = SoundEffectHelper.generatePcmBuffer(
            sampleRate = sampleRate,
            durationMs = durationMs,
            volume = 0.25
        )

        // 1. Verify buffer length
        assertEquals(expectedLength, buffer.size)

        // 2. First sample should start at 0 (soft attack)
        assertEquals(0.toShort(), buffer[0])

        // 3. Verify maximum amplitude is soft (<= 30% of Short.MAX_VALUE)
        var maxAmplitude = 0
        for (sample in buffer) {
            val magnitude = abs(sample.toInt())
            if (magnitude > maxAmplitude) {
                maxAmplitude = magnitude
            }
        }

        assertTrue("Max amplitude should be non-zero", maxAmplitude > 0)
        assertTrue(
            "Max amplitude should be soft (<= 10000 out of 32767)",
            maxAmplitude <= (Short.MAX_VALUE * 0.30).toInt()
        )

        // 4. End sample should have decayed near zero
        val tailMagnitude = abs(buffer.last().toInt())
        assertTrue("Tail should decay to near silence (< 1500)", tailMagnitude < 1500)
    }
}
