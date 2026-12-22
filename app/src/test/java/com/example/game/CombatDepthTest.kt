package com.example.game

import com.example.model.CombatAction
import com.example.model.WeaponType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CombatDepthTest : RoboEngineTest() {
    private fun RoadRashGameEngine.placeRival(dz: Float, weapon: WeaponType = WeaponType.FISTS) =
        opponentBikers.first().also {
            it.z = playerBiker.z + dz
            it.x = playerBiker.x + 0.1f
            it.finished = false
            it.combatAction = CombatAction.NONE
            it.weapon = weapon
        }

    @Test
    fun steals_better_weapon_during_enemy_windup() {
        val engine = newEngine()
        engine.skipCountdown()
        val rival = engine.placeRival(10f, WeaponType.CROWBAR)
        rival.pendingAttackStrikeDelay = 0.1f
        engine.playerBiker.weapon = WeaponType.FISTS

        engine.triggerPlayerAttack(CombatAction.PUNCH_RIGHT)

        assertEquals(WeaponType.CROWBAR, engine.playerBiker.weapon)
        assertEquals(WeaponType.FISTS, rival.weapon)
        assertEquals(0f, rival.pendingAttackStrikeDelay, 0.001f)
    }

    @Test
    fun no_steal_after_strike_resolves() {
        val engine = newEngine()
        engine.skipCountdown()
        val rival = engine.placeRival(10f, WeaponType.CROWBAR)
        rival.pendingAttackStrikeDelay = 0f
        engine.playerBiker.weapon = WeaponType.FISTS

        engine.triggerPlayerAttack(CombatAction.PUNCH_RIGHT)

        assertEquals(WeaponType.FISTS, engine.playerBiker.weapon)
        assertEquals(WeaponType.CROWBAR, rival.weapon)
    }

    @Test
    fun backhand_deals_70_percent_damage() {
        val forward = newEngine()
        forward.skipCountdown()
        val forwardRival = forward.placeRival(10f)
        val forwardBefore = forwardRival.health
        forward.triggerPlayerAttack(CombatAction.PUNCH_RIGHT)
        val forwardDamage = forwardBefore - forwardRival.health

        val backhand = newEngine()
        backhand.skipCountdown()
        val backhandRival = backhand.placeRival(-10f)
        val backhandBefore = backhandRival.health
        backhand.triggerPlayerAttack(CombatAction.PUNCH_RIGHT)
        val backhandDamage = backhandBefore - backhandRival.health

        assertTrue(forwardDamage > 0f)
        assertEquals(forwardDamage * 0.7f, backhandDamage, 0.001f)
    }

    @Test
    fun hit_staggers_ai_and_blocks_attack_start() {
        val engine = newEngine()
        engine.skipCountdown()
        val rival = engine.placeRival(10f)
        engine.triggerPlayerAttack(CombatAction.PUNCH_RIGHT)
        assertEquals(0.25f, rival.staggerTimer, 0.001f)

        rival.staggerTimer = 5f
        rival.aiAttackCooldown = 0f
        repeat(180) {
            rival.z = engine.playerBiker.z
            rival.x = engine.playerBiker.x + 0.2f
            rival.speed = 0f
            engine.update(1f / 60f)
        }

        assertEquals(0f, rival.aiAttackCooldown, 0.001f)
        assertNull(rival.pendingAttackTargetId)
        assertEquals(CombatAction.NONE, rival.combatAction)
        assertTrue(rival.staggerTimer > 0f)
    }
}
