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
        val unsupportedFormat = AudioFormat(44100, 2, C.ENCODING_PCM_8BIT)
        assertEquals(AudioFormat.NOT_SET, processor.configure(unsupportedFormat))
    }

    @Test
    fun `flat zero-gain bands pass PCM_FLOAT samples through unmodified`() {
        val processor = SoftwareEqualizerAudioProcessor()
        val floatFormat = AudioFormat(44100, 2, C.ENCODING_PCM_FLOAT)
        assertEquals(floatFormat, processor.configure(floatFormat))
        processor.flush()
        processor.setEnabled(true)
        processor.setBandLevels(listOf(0, 0, 0, 0, 0))

        val expected = floatArrayOf(0.25f, -0.25f, 0.75f, -0.75f)
        val input = ByteBuffer.allocateDirect(expected.size * 4).order(ByteOrder.nativeOrder())
        expected.forEach { input.putFloat(it) }
        input.flip()

        processor.queueInput(input)
        val output = processor.output
        assertEquals(expected.size * 4, output.remaining())
        for (sample in expected) {
            assertEquals(sample, output.float, 1e-6f)
        }
    }

    @Test
    fun `enabled processor boosts and clamps PCM_FLOAT 60Hz signal safely`() {
        val processor = SoftwareEqualizerAudioProcessor()
        val floatFormat = AudioFormat(44100, 1, C.ENCODING_PCM_FLOAT)
        assertEquals(floatFormat, processor.configure(floatFormat))
        processor.flush()
        processor.setEnabled(true)
        processor.setBandLevels(listOf(1500, 0, 0, 0, 0)) // +15 dB at 60 Hz

        val numSamples = 256
        val input = ByteBuffer.allocateDirect(numSamples * 4).order(ByteOrder.nativeOrder())
        val inputSamples = FloatArray(numSamples) { i ->
            (0.8 * sin(2.0 * PI * 60.0 * i / 44100.0)).toFloat()
        }
        inputSamples.forEach { input.putFloat(it) }
        input.flip()

        processor.queueInput(input)
        val output = processor.output
        assertEquals(numSamples * 4, output.remaining())

        var maxOutput = 0f
        for (i in 0 until numSamples) {
            val s = output.float
            assertTrue("Sample $s exceeded [-1f, 1f] bounds", s in -1.0f..1.0f)
            maxOutput = maxOf(maxOutput, kotlin.math.abs(s))
        }
        assertTrue("Expected boosted 60Hz float output > 0.8f, got $maxOutput", maxOutput > 0.8f)
    }

    @Test
    fun `enabled processor attenuates 60Hz signal on both PCM_16BIT and PCM_FLOAT`() {
        val processor16 = SoftwareEqualizerAudioProcessor()
        val fmt16 = AudioFormat(44100, 1, C.ENCODING_PCM_16BIT)
        assertEquals(fmt16, processor16.configure(fmt16))
        processor16.flush()
        processor16.setEnabled(true)
        processor16.setBandLevels(listOf(-1500, 0, 0, 0, 0))

        val numSamples = 256
        val in16 = ByteBuffer.allocateDirect(numSamples * 2).order(ByteOrder.nativeOrder())
        for (i in 0 until numSamples) {
            in16.putShort((10000.0 * sin(2.0 * PI * 60.0 * i / 44100.0)).toInt().toShort())
        }
        in16.flip()
        processor16.queueInput(in16)
        val out16 = processor16.output
        var max16 = 0
        for (i in 0 until numSamples) {
            max16 = maxOf(max16, kotlin.math.abs(out16.short.toInt()))
        }
        assertTrue("Expected attenuated PCM_16BIT < 10000, got $max16", max16 < 10000)

        val processorF = SoftwareEqualizerAudioProcessor()
        val fmtF = AudioFormat(44100, 1, C.ENCODING_PCM_FLOAT)
        assertEquals(fmtF, processorF.configure(fmtF))
        processorF.flush()
        processorF.setEnabled(true)
        processorF.setBandLevels(listOf(-1500, 0, 0, 0, 0))

        val inF = ByteBuffer.allocateDirect(numSamples * 4).order(ByteOrder.nativeOrder())
        for (i in 0 until numSamples) {
            inF.putFloat((0.5 * sin(2.0 * PI * 60.0 * i / 44100.0)).toFloat())
        }
        inF.flip()
        processorF.queueInput(inF)
        val outF = processorF.output
        var maxF = 0f
        for (i in 0 until numSamples) {
            maxF = maxOf(maxF, kotlin.math.abs(outF.float))
        }
        assertTrue("Expected attenuated PCM_FLOAT < 0.5f, got $maxF", maxF < 0.5f)
    }
}
