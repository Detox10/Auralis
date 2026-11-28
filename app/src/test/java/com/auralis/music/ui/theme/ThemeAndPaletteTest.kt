package com.auralis.music.ui.theme

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemeAndPaletteTest {

    @Test
    fun `resolveDarkTheme respects explicit dark, light, and system modes`() {
        assertTrue(resolveDarkTheme("dark", isSystemDark = false))
        assertFalse(resolveDarkTheme("light", isSystemDark = true))
        assertTrue(resolveDarkTheme("system", isSystemDark = true))
        assertFalse(resolveDarkTheme("system", isSystemDark = false))
    }

    @Test
    fun `selectPaletteArgb prefers darkMuted in dark theme and lightMuted in light theme`() {
        val darkMuted = 0xFF112233.toInt()
        val lightMuted = 0xFFDDEEFF.toInt()
        val vibrant = 0xFFFF8800.toInt()
        val fallbackDom = 0xFF000000.toInt()
        val fallbackAcc = 0xFFFFFFFF.toInt()

        val (domDark, accDark) = ArtworkPaletteSelector.selectPaletteArgb(
            darkMutedArgb = darkMuted,
            darkVibrantArgb = null,
            lightMutedArgb = lightMuted,
            lightVibrantArgb = null,
            mutedArgb = null,
            vibrantArgb = vibrant,
            dominantArgb = null,
            isDarkTheme = true,
            fallbackDominantArgb = fallbackDom,
            fallbackAccentArgb = fallbackAcc
        )
        assertEquals(darkMuted, domDark)
        assertEquals(vibrant, accDark)

        val (domLight, accLight) = ArtworkPaletteSelector.selectPaletteArgb(
            darkMutedArgb = darkMuted,
            darkVibrantArgb = null,
            lightMutedArgb = lightMuted,
            lightVibrantArgb = null,
            mutedArgb = null,
            vibrantArgb = vibrant,
            dominantArgb = null,
            isDarkTheme = false,
            fallbackDominantArgb = fallbackDom,
            fallbackAccentArgb = fallbackAcc
        )
        assertEquals(lightMuted, domLight)
        assertEquals(vibrant, accLight)
    }

    @Test
    fun `selectPaletteArgb falls back cleanly when all swatches are null`() {
        val fallbackDom = 0xFF123456.toInt()
        val fallbackAcc = 0xFF654321.toInt()

        val (dom, acc) = ArtworkPaletteSelector.selectPaletteArgb(
            darkMutedArgb = null,
            darkVibrantArgb = null,
            lightMutedArgb = null,
            lightVibrantArgb = null,
            mutedArgb = null,
            vibrantArgb = null,
            dominantArgb = null,
            isDarkTheme = true,
            fallbackDominantArgb = fallbackDom,
            fallbackAccentArgb = fallbackAcc
        )
        assertEquals(fallbackDom, dom)
        assertEquals(fallbackAcc, acc)
    }
}
