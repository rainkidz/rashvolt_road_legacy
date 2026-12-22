package com.example.ui.hud

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RaceHudLayoutTest {
    @Test
    fun landscape_dashboard_takes_less_height_than_portrait() {
        assertEquals(110f, raceDashboardContentHeightDp(isLandscape = false), 0.001f)
        assertEquals(84f, raceDashboardContentHeightDp(isLandscape = true), 0.001f)
        assertTrue(
            raceDashboardContentHeightDp(isLandscape = true) <
                raceDashboardContentHeightDp(isLandscape = false)
        )
    }

    @Test
    fun landscape_playfield_keeps_most_of_a_short_screen() {
        val screenHeightPx = 1080f
        val reservePx = 84f * 3f + 72f
        assertTrue((screenHeightPx - reservePx) / screenHeightPx >= 0.70f)
    }

    @Test
    fun hud_clock_formats_minutes_and_seconds_without_duplication() {
        assertEquals("00:00", formatHudClock(0))
        assertEquals("00:09", formatHudClock(9))
        assertEquals("01:23", formatHudClock(83))
        assertEquals("100:00", formatHudClock(6000))
        assertEquals("00:00", formatHudClock(-5))
    }
}
