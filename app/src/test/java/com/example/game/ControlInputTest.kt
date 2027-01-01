package com.example.game

import com.example.model.CombatAction
import com.example.model.WeaponType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ControlInputTest : RoboEngineTest() {
    @Test
    fun nitro_toggle_latch_releases_when_fuel_runs_out() {
        val engine = newEngine()
        engine.skipCountdown()
        val p = engine.playerBiker
        p.speed = p.maxSpeed * 0.9f
        p.nitroFuel = 1f
        engine.throttleInput = true
        engine.nitroInput = true

        engine.advance(0.5f)

        assertFalse("nitro latch must drop when the tank is empty", engine.nitroInput)
        assertFalse(p.isNitroActive)
    }

    @Test
    fun punch_button_swings_the_weapon_when_armed() {
        val engine = newEngine()
        engine.skipCountdown()
        engine.playerBiker.weapon = WeaponType.CROWBAR

        engine.triggerPunch()

        assertEquals(CombatAction.WEAPON_ATTACK, engine.playerBiker.combatAction)
    }

    @Test
    fun punch_button_stays_a_punch_when_unarmed() {
        val engine = newEngine()
        engine.skipCountdown()
        engine.playerBiker.weapon = WeaponType.FISTS

        engine.triggerPunch()

        assertTrue(
            "expected a punch, got ${engine.playerBiker.combatAction}",
            engine.playerBiker.combatAction == CombatAction.PUNCH_LEFT ||
                engine.playerBiker.combatAction == CombatAction.PUNCH_RIGHT
        )
    }
}
