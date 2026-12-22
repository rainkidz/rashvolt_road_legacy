package com.example.game

import com.example.game.RoadRashGameEngine.Companion.aiPaceFactor
import com.example.game.RoadRashGameEngine.Companion.themeDifficulty
import com.example.model.TrackTheme
import org.junit.Assert.assertTrue
import org.junit.Test

class AiPacingTest : RoboEngineTest() {
    @Test
    fun ai_pace_factor_decreases_with_index() {
        assertTrue(aiPaceFactor(0, 16) > aiPaceFactor(14, 16))
    }

    @Test
    fun ai_pace_bounds() {
        for (i in 0 until 16) {
            assertTrue("index $i", aiPaceFactor(i, 16) in 0.86f..1.04f)
        }
    }

    @Test
    fun theme_difficulty_increases_by_ordinal() {
        assertTrue(themeDifficulty(TrackTheme.ALPINE_VALLEY) < themeDifficulty(TrackTheme.PACIFIC_COAST))
        assertTrue(themeDifficulty(TrackTheme.PACIFIC_COAST) < themeDifficulty(TrackTheme.DESERT_CANYON))
        assertTrue(themeDifficulty(TrackTheme.DESERT_CANYON) < themeDifficulty(TrackTheme.NEON_TOKYO))
    }

    @Test
    fun ai_gets_burst_when_far_behind() {
        val engine = newEngine()
        engine.skipCountdown()
        val op = engine.opponentBikers.first { !it.isPolice }
        op.z = engine.playerBiker.z - 900f
        op.finished = false

        engine.advance(1f / 60f)

        assertTrue(op.isNitroActive)
    }
}
