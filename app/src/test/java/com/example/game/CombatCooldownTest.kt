package com.example.game

import com.example.model.CombatAction
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CombatCooldownTest : RoboEngineTest() {
    private fun RoadRashGameEngine.placeRivalInFront(): com.example.model.Biker {
        val rival = opponentBikers.first()
        rival.z = playerBiker.z + 10f
        rival.x = playerBiker.x + 0.1f
        rival.finished = false
        rival.combatAction = CombatAction.NONE
        return rival
    }

    @Test
    fun second_attack_within_cooldown_is_ignored() {
        val engine = newEngine()
        engine.skipCountdown()
        val rival = engine.placeRivalInFront()
        val before = rival.health

        engine.triggerPlayerAttack(CombatAction.PUNCH_RIGHT)
        val afterFirst = rival.health
        engine.placeRivalInFront()
        engine.triggerPlayerAttack(CombatAction.PUNCH_RIGHT)

        assertTrue(afterFirst < before)
        assertEquals(afterFirst, rival.health, 0.001f)
    }

    @Test
    fun attack_allowed_after_0_44s() {
        val engine = newEngine()
        engine.skipCountdown()
        val rival = engine.placeRivalInFront()
        engine.triggerPlayerAttack(CombatAction.PUNCH_RIGHT)
        val afterFirst = rival.health

        engine.advance(0.6f)
        engine.placeRivalInFront()
        engine.triggerPlayerAttack(CombatAction.PUNCH_RIGHT)

        assertTrue(rival.health < afterFirst)
    }
}
