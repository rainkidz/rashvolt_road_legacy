package com.example.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EngineSmokeTest : RoboEngineTest() {
    @Test
    fun engine_constructs_with_opponents_and_track() {
        val engine = newEngine()
        assertTrue(engine.opponentBikers.isNotEmpty())
        assertTrue(engine.traffic.isNotEmpty())
        assertTrue(engine.trackLengthZ > 0f)
        assertTrue(engine.finishSegIdx < engine.segments.size)
        assertEquals("TESTER", engine.playerBiker.name)
    }
}
