package com.example.game

import com.example.engine.TrackGenerator
import com.example.model.TrackTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TopSpeedTest : RoboEngineTest() {
    @Test
    fun top_speed_reached_tracks_player_peak() {
        val engine = newEngine()
        engine.skipCountdown()
        engine.throttleInput = true

        engine.advance(5f)

        val top = engine.playerBiker.topSpeedReached
        assertTrue("top speed reached should be positive", top > 0f)
        assertTrue("top speed should stay near max speed", top <= engine.playerBiker.maxSpeed * 1.35f)
        assertTrue("top speed should cover current speed", top >= engine.playerBiker.speed)
    }

    @Test
    fun race_distance_matches_engine_finish_line() {
        for (theme in TrackTheme.entries) {
            val engine = newEngine(theme = theme)
            assertEquals(
                engine.finishSegIdx * TrackGenerator.SEGMENT_LENGTH,
                TrackGenerator.raceDistanceMeters(theme).toFloat(),
                0.01f
            )
        }
    }

    @Test
    fun total_riders_matches_actual_grid() {
        val engine = newEngine()
        assertEquals(RoadRashGameEngine.TOTAL_RIDERS, engine.opponentBikers.size + 1)
    }
}
