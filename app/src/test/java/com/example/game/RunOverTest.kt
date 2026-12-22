package com.example.game

import com.example.model.CombatAction
import org.junit.Assert.assertTrue
import org.junit.Test

class RunOverTest : RoboEngineTest() {
    @Test
    fun rival_bike_running_over_fallen_player_jumps_and_player_is_flung() {
        val engine = newEngine()
        engine.skipCountdown()
        engine.crossingObstacles.clear()
        engine.traffic.forEach { it.z = 900_000f }
        val p = engine.playerBiker
        p.x = 0f
        p.z = 5000f
        p.speed = 0f
        engine.triggerWipeout(p, isPlayer = true, reason = "TEST", impactX = 0f, attackerName = "TEST")
        p.speed = 0f

        val runner = engine.opponentBikers.first { !it.isPolice }
        runner.x = 0f
        runner.z = p.z - 60f
        runner.speed = 120f
        runner.combatAction = CombatAction.NONE
        engine.opponentBikers.forEach { if (it !== runner) it.z = p.z - 5000f }

        var jumped = false
        var flung = false
        repeat(30) {
            engine.update(1f / 60f)
            if (runner.airborneHeight > 0f || runner.airborneVelY > 0f) jumped = true
            if (p.wipeoutFlingHeight > 0f || p.wipeoutFlingVelY > 0f) flung = true
        }

        assertTrue("bike running over a fallen rider must jump", jumped)
        assertTrue("fallen player must be flung again", flung)
    }

    @Test
    fun player_running_over_downed_rival_jumps_and_rival_is_flung() {
        val engine = newEngine()
        engine.skipCountdown()
        engine.crossingObstacles.clear()
        engine.traffic.forEach { it.z = 900_000f }
        val downed = engine.opponentBikers.first { !it.isPolice }
        downed.x = 0f
        downed.z = 5000f
        engine.triggerWipeout(downed, isPlayer = false, reason = "TEST", impactX = 0f, attackerName = "TEST")
        downed.speed = 0f
        engine.opponentBikers.forEach { if (it !== downed) it.z = 500f }

        val p = engine.playerBiker
        p.x = 0f
        p.z = downed.z - 60f
        p.speed = 150f
        p.combatAction = CombatAction.NONE

        var jumped = false
        var flung = false
        repeat(30) {
            engine.update(1f / 60f)
            if (p.airborneHeight > 0f || p.airborneVelY > 0f) jumped = true
            if (downed.wipeoutFlingHeight > 0f || downed.wipeoutFlingVelY > 0f) flung = true
        }

        assertTrue("player bike must jump over a downed rival", jumped)
        assertTrue("downed rival must be flung again", flung)
    }
}
