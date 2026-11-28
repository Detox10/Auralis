package com.auralis.music.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WindowLayoutClassifierTest {

    @Test
    fun `classifyWidth maps compact, medium, and expanded breakpoints`() {
        assertEquals(AuralisWidthClass.COMPACT, WindowLayoutClassifier.classifyWidth(360))
        assertEquals(AuralisWidthClass.COMPACT, WindowLayoutClassifier.classifyWidth(599))
        assertEquals(AuralisWidthClass.MEDIUM, WindowLayoutClassifier.classifyWidth(600))
        assertEquals(AuralisWidthClass.MEDIUM, WindowLayoutClassifier.classifyWidth(839))
        assertEquals(AuralisWidthClass.EXPANDED, WindowLayoutClassifier.classifyWidth(840))
        assertEquals(AuralisWidthClass.EXPANDED, WindowLayoutClassifier.classifyWidth(1280))
    }

    @Test
    fun `resolveNowPlayingLayout chooses portrait, landscape phone two-pane, or tablet three-pane`() {
        assertEquals(
            NowPlayingLayoutMode.PORTRAIT_COMPACT,
            WindowLayoutClassifier.resolveNowPlayingLayout(widthDp = 412, heightDp = 915)
        )
        assertEquals(
            NowPlayingLayoutMode.LANDSCAPE_PHONE_TWO_PANE,
            WindowLayoutClassifier.resolveNowPlayingLayout(widthDp = 780, heightDp = 390)
        )
        assertEquals(
            NowPlayingLayoutMode.TABLET_THREE_PANE,
            WindowLayoutClassifier.resolveNowPlayingLayout(widthDp = 1024, heightDp = 768)
        )
    }

    @Test
    fun `shouldUseNavigationRail is true for medium and expanded widths only`() {
        assertFalse(WindowLayoutClassifier.shouldUseNavigationRail(AuralisWidthClass.COMPACT))
        assertTrue(WindowLayoutClassifier.shouldUseNavigationRail(AuralisWidthClass.MEDIUM))
        assertTrue(WindowLayoutClassifier.shouldUseNavigationRail(AuralisWidthClass.EXPANDED))
    }
}
