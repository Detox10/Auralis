package com.auralis.music.source

import com.auralis.music.source.AudioQualitySelector.StreamCandidate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class QualitySelectionTest {

    private val sampleStreams = listOf(
        StreamCandidate(item = "opus_48", bitrateKbps = 48, isPreferredContainer = false),
        StreamCandidate(item = "m4a_64", bitrateKbps = 64, isPreferredContainer = true),
        StreamCandidate(item = "opus_128", bitrateKbps = 128, isPreferredContainer = false),
        StreamCandidate(item = "m4a_128", bitrateKbps = 128, isPreferredContainer = true),
        StreamCandidate(item = "opus_160", bitrateKbps = 160, isPreferredContainer = false),
        StreamCandidate(item = "m4a_256", bitrateKbps = 256, isPreferredContainer = true)
    )

    @Test
    fun `empty stream list returns null`() {
        assertNull(AudioQualitySelector.selectStream(emptyList<StreamCandidate<String>>(), "High"))
    }

    @Test
    fun `low ceiling caps bitrate at 64 kbps`() {
        val selected = AudioQualitySelector.selectStream(sampleStreams, "Low")
        assertEquals("m4a_64", selected?.item)
    }

    @Test
    fun `medium ceiling caps bitrate at 128 kbps and prefers m4a tiebreaker`() {
        val selected = AudioQualitySelector.selectStream(sampleStreams, "Medium")
        assertEquals("m4a_128", selected?.item)
    }

    @Test
    fun `high ceiling caps bitrate at 192 kbps`() {
        val selected = AudioQualitySelector.selectStream(sampleStreams, "High")
        assertEquals("opus_160", selected?.item)
    }

    @Test
    fun `highest ceiling selects maximum available bitrate`() {
        val selected = AudioQualitySelector.selectStream(sampleStreams, "Highest")
        assertEquals("m4a_256", selected?.item)
    }

    @Test
    fun `when all streams exceed ceiling, selects lowest available bitrate`() {
        val highOnly = listOf(
            StreamCandidate(item = "m4a_128", bitrateKbps = 128, isPreferredContainer = true),
            StreamCandidate(item = "m4a_256", bitrateKbps = 256, isPreferredContainer = true)
        )
        val selected = AudioQualitySelector.selectStream(highOnly, "Low")
        assertEquals("m4a_128", selected?.item)
    }

    @Test
    fun `normalizeBitrateKbps converts bps to kbps when above threshold`() {
        assertEquals(128, AudioQualitySelector.normalizeBitrateKbps(128))
        assertEquals(128, AudioQualitySelector.normalizeBitrateKbps(128_000))
        assertEquals(0, AudioQualitySelector.normalizeBitrateKbps(-1))
    }
}
