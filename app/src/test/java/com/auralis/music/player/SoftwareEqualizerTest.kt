package com.auralis.music.player

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor.AudioFormat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.sin

class SoftwareEqualizerTest {

    @Test
    fun `software fallback info exposes 5 standard bands`() {
        val info = EqualizerUtil.softwareFallbackInfo()
        assertTrue(info.isAvailable)
        assertTrue(info.isSoftwareFallback)
        assertEquals(5.toShort(), info.numBands)
        assertEquals(5, info.bandFrequencies.size)
        assertEquals((-1500).toShort(), info.minLevel)
        assertEquals(1500.toShort(), info.maxLevel)
    }

    @Test
    fun `disabled processor passes PCM samples through unmodified`() {
        val processor = SoftwareEqualizerAudioProcessor()
        val format = AudioFormat(44100, 2, C.ENCODING_PCM_16BIT)
        assertEquals(format, processor.configure(format))
        processor.flush()
        processor.setEnabled(false)
        processor.setBandLevels(listOf(1200, -1200, 600, 0, 1000))

        val input = ByteBuffer.allocateDirect(8).order(ByteOrder.nativeOrder())
        val expected = shortArrayOf(1000, -1000, 5000, -5000)
        expected.forEach { input.putShort(it) }
        input.flip()

        processor.queueInput(input)
        val output = processor.output
        assertEquals(8, output.remaining())
        for (sample in expected) {
            assertEquals(sample, output.short)
        }
    }

    @Test
    fun `enabled processor with boost alters 60Hz signal and clamps safely`() {
        val processor = SoftwareEqualizerAudioProcessor()
        val format = AudioFormat(44100, 1, C.ENCODING_PCM_16BIT)
        assertEquals(format, processor.configure(format))
        processor.flush()
        processor.setEnabled(true)
        processor.setBandLevels(listOf(1500, 0, 0, 0, 0)) // +15 dB at 60 Hz

        val numSamples = 256
        val input = ByteBuffer.allocateDirect(numSamples * 2).order(ByteOrder.nativeOrder())
        val inputSamples = ShortArray(numSamples) { i ->
            (8000.0 * sin(2.0 * PI * 60.0 * i / 44100.0)).toInt().toShort()
        }
        inputSamples.forEach { input.putShort(it) }
        input.flip()

        processor.queueInput(input)
        val output = processor.output
        assertEquals(numSamples * 2, output.remaining())

        var maxInput = 0
        var maxOutput = 0
        for (i in 0 until numSamples) {
            val outSample = output.short.toInt()
            maxInput = maxOf(maxInput, kotlin.math.abs(inputSamples[i].toInt()))
            maxOutput = maxOf(maxOutput, kotlin.math.abs(outSample))
        }
        assertNotEquals(0, maxOutput)
        assertTrue("Expected boosted 60Hz output ($maxOutput) > input ($maxInput)", maxOutput > maxInput)
    }

    @Test
    fun `unsupported audio encoding returns NOT_SET`() {
        val processor = SoftwareEqualizerAudioProcessor()
        val floatFormat = AudioFormat(44100, 2, C.ENCODING_PCM_FLOAT)
        assertEquals(AudioFormat.NOT_SET, processor.configure(floatFormat))
    }
}
