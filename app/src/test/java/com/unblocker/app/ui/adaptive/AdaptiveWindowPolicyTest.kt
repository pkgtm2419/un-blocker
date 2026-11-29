package com.unblocker.app.ui.adaptive

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit tests verifying adaptive width-class thresholds (360 dp / 600 dp / 840 dp)
 * and layout policy flags (WP-52).
 */
class AdaptiveWindowPolicyTest {
    @Test
    fun widthClassesMatchCompactMediumExpandedBreakpoints() {
        assertEquals(WindowWidthClass.COMPACT, AdaptiveLayoutPolicy.widthClassFor(360))
        assertEquals(WindowWidthClass.COMPACT, AdaptiveLayoutPolicy.widthClassFor(599))
        assertEquals(WindowWidthClass.MEDIUM, AdaptiveLayoutPolicy.widthClassFor(600))
        assertEquals(WindowWidthClass.MEDIUM, AdaptiveLayoutPolicy.widthClassFor(839))
        assertEquals(WindowWidthClass.EXPANDED, AdaptiveLayoutPolicy.widthClassFor(840))
        assertEquals(WindowWidthClass.EXPANDED, AdaptiveLayoutPolicy.widthClassFor(1200))
    }

    @Test
    fun railAndDualPaneEnabledOnlyForMediumAndExpandedWidths() {
        assertFalse(AdaptiveLayoutPolicy.useNavigationRail(WindowWidthClass.COMPACT))
        assertFalse(AdaptiveLayoutPolicy.useTwoPaneDetail(WindowWidthClass.COMPACT))

        assertTrue(AdaptiveLayoutPolicy.useNavigationRail(WindowWidthClass.MEDIUM))
        assertTrue(AdaptiveLayoutPolicy.useTwoPaneDetail(WindowWidthClass.MEDIUM))

        assertTrue(AdaptiveLayoutPolicy.useNavigationRail(WindowWidthClass.EXPANDED))
        assertTrue(AdaptiveLayoutPolicy.useTwoPaneDetail(WindowWidthClass.EXPANDED))
    }
}
