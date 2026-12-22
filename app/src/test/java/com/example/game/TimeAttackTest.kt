package com.example.game

import com.example.model.RaceMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TimeAttackTest : RoboEngineTest() {
    private fun timeAttackEngine() = newEngine(raceMode = RaceMode.TIME_ATTACK)

    @Test
    fun time_attack_has_no_rivals() {
        val engine = timeAttackEngine()
        assertTrue(engine.opponentBikers.isEmpty())
        assertTrue(engine.traffic.isNotEmpty())
    }

    @Test
    fun timer_starts_45_and_counts_down() {
        val engine = timeAttackEngine()
        assertEquals(45f, engine.timeAttackRemaining, 0.001f)
        engine.skipCountdown()
        engine.advance(1f)
        assertTrue(engine.timeAttackRemaining in 43.5f..44.5f)
    }

    @Test
    fun checkpoint_adds_35_only_once() {
        val engine = timeAttackEngine()
        engine.skipCountdown()
        engine.playerBiker.z = engine.trackLengthZ / 3f + 10f
        engine.advance(1f / 60f)
        val afterFirst = engine.timeAttackRemaining
        assertTrue("checkpoint should add 35s", afterFirst > 79f)

        engine.advance(1f / 60f)
        assertTrue("checkpoint must only trigger once", engine.timeAttackRemaining <= afterFirst)
    }

    @Test
    fun timeout_triggers_dnf_time_up() {
        val engine = timeAttackEngine()
        engine.skipCountdown()
        val field = RoadRashGameEngine::class.java.getDeclaredField("timeAttackRemaining")
        field.isAccessible = true
        field.setFloat(engine, 0.01f)

        engine.advance(0.1f)

        assertEquals("TIME UP", engine.dnfReason)
        assertTrue(engine.raceFinished.value)
        assertEquals(0, engine.calculatePayout().prize)
    }

    @Test
    fun finishing_before_time_up_is_not_a_dnf() {
        val engine = timeAttackEngine()
        engine.skipCountdown()
        engine.playerBiker.z = engine.trackLengthZ / 3f + 10f
        engine.advance(1f / 60f)
        engine.playerBiker.z = engine.trackLengthZ * 2f / 3f + 10f
        engine.advance(1f / 60f)
        val field = RoadRashGameEngine::class.java.getDeclaredField("timeAttackRemaining")
        field.isAccessible = true
        field.setFloat(engine, 1f)
        engine.playerBiker.z = engine.trackLengthZ + 10f

        engine.advance(4f)

        assertNull(engine.dnfReason)
        assertTrue(engine.playerBiker.finishTimeSec > 0f)
        assertTrue(engine.raceFinished.value)
    }

    @Test
    fun career_mode_ignores_time_attack_timer() {
        val engine = newEngine()
        engine.skipCountdown()
        engine.advance(2f)
        assertEquals(45f, engine.timeAttackRemaining, 0.001f)
        assertNull(engine.dnfReason)
    }
}
