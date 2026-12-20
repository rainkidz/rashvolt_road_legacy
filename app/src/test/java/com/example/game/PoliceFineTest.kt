package com.example.game

import com.example.model.CombatAction
import org.junit.Assert.assertEquals
import org.junit.Test

class PoliceFineTest : RoboEngineTest() {
    @Test
    fun wipeout_near_police_adds_250_once() {
        val engine = newEngine()
        engine.skipCountdown()
        val police = engine.opponentBikers.first { it.isPolice }
        police.z = engine.playerBiker.z + 200f

        engine.triggerWipeout(engine.playerBiker, isPlayer = true, reason = "TEST", impactX = 0f, attackerName = "TEST")
        assertEquals(250, engine.policeFines)

        engine.triggerWipeout(engine.playerBiker, isPlayer = true, reason = "TEST", impactX = 0f, attackerName = "TEST")
        assertEquals(250, engine.policeFines)
    }

    @Test
    fun wipeout_far_from_police_has_no_fine() {
        val engine = newEngine()
        engine.skipCountdown()
        val police = engine.opponentBikers.first { it.isPolice }
        police.z = engine.playerBiker.z + 2000f

        engine.triggerWipeout(engine.playerBiker, isPlayer = true, reason = "TEST", impactX = 0f, attackerName = "TEST")

        assertEquals(0, engine.policeFines)
    }

    @Test
    fun police_never_strikes_down_player() {
        val engine = newEngine()
        engine.skipCountdown()
        val police = engine.opponentBikers.first { it.isPolice }
        val policeIndex = engine.opponentBikers.indexOf(police)
        engine.playerBiker.combatAction = CombatAction.WIPEOUT

        engine.startAiAttack(police, engine.playerBiker, policeIndex)

        assertEquals(CombatAction.NONE, police.combatAction)
    }
}
