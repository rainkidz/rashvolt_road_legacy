package com.example.game

import com.example.engine.TrackGenerator
import com.example.model.TrackTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemeIdentityTest {
    @Test
    fun themes_have_distinct_layouts() {
        val layouts = TrackTheme.entries.map { theme ->
            TrackGenerator.generateSegments(theme).map { it.curve to it.elevation }
        }

        assertEquals(TrackTheme.entries.size, layouts.toSet().size)
    }

    @Test
    fun generation_is_deterministic() {
        for (theme in TrackTheme.entries) {
            val first = TrackGenerator.generateSegments(theme).map { Triple(it.curve, it.elevation, it.props.size) }
            val second = TrackGenerator.generateSegments(theme).map { Triple(it.curve, it.elevation, it.props.size) }
            assertEquals(theme.name, first, second)
        }
    }

    @Test
    fun tokyo_traffic_denser_than_pacific() {
        val pacific = TrackGenerator.generateTraffic(TrackTheme.PACIFIC_COAST, 500).size
        val tokyo = TrackGenerator.generateTraffic(TrackTheme.NEON_TOKYO, 500).size

        assertTrue("tokyo=$tokyo pacific=$pacific", tokyo > pacific)
    }
}
