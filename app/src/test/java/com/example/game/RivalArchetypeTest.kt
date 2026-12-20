package com.example.game

import com.example.model.RivalArchetype
import com.example.model.rivalArchetypeFor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RivalArchetypeTest : RoboEngineTest() {
    @Test
    fun archetype_is_deterministic_for_id() {
        assertEquals(rivalArchetypeFor("ai_1"), rivalArchetypeFor("ai_1"))
        assertEquals(rivalArchetypeFor("police_oleary"), rivalArchetypeFor("police_oleary"))
    }

    @Test
    fun archetypes_vary_across_rivals() {
        val archetypes = (0..14).map { rivalArchetypeFor("ai_$it") }.toSet()
        assertEquals(3, archetypes.size)
    }

    @Test
    fun taunt_sets_speech_and_applies_cooldown() {
        val engine = newEngine()
        engine.skipCountdown()
        val rival = engine.opponentBikers.first()
        assertEquals(0f, engine.aiTauntCooldowns[0], 0.001f)

        engine.startAiAttack(rival, engine.playerBiker, 0)

        assertNotNull(rival.speechTaunt)
        assertEquals(2f, rival.tauntTimer, 0.001f)
        assertEquals(8f, engine.aiTauntCooldowns[0], 0.001f)
    }

    @Test
    fun taunt_clears_after_two_seconds() {
        val engine = newEngine()
        engine.skipCountdown()
        val rival = engine.opponentBikers.first()
        engine.startAiAttack(rival, engine.playerBiker, 0)

        engine.advance(2.1f)

        assertNull(rival.speechTaunt)
        assertTrue(rival.tauntTimer <= 0f)
    }

    @Test
    fun defensive_rival_does_not_initiate() {
        val engine = newEngine()
        engine.skipCountdown()
        val defensive = engine.opponentBikers.first {
            rivalArchetypeFor(it.id) == RivalArchetype.DEFENSIVE
        }

        assertFalse(engine.canAiInitiateAttack(defensive))

        defensive.lastHitByPlayerAt = engine.raceTimeSec
        assertTrue(engine.canAiInitiateAttack(defensive))
    }
}
