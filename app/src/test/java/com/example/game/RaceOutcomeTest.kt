package com.example.game

import com.example.data.PlayerProfile
import com.example.data.applyRaceResult
import com.example.model.WeaponType
import com.example.model.computePayout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RaceOutcomeTest : RoboEngineTest() {
    private fun profile(cash: Int = 1000): PlayerProfile = PlayerProfile(
        playerName = "RIDER",
        cash = cash,
        careerWins = 2,
        careerKOs = 5,
        selectedBikeId = "bike_kamikaze_500",
        selectedWeapon = WeaponType.CHAIN,
        engineLevel = 3,
        handlingLevel = 2,
        armorLevel = 4,
        nitroLevel = 2,
        crtFilterEnabled = false,
        tireGripLevel = 2,
        gearboxLevel = 3,
    )

    @Test
    fun top_four_prizes_and_lower_ranks_earn_zero() {
        assertEquals(1500, computePayout(1, dnf = false, koCount = 0).prize)
        assertEquals(900, computePayout(2, dnf = false, koCount = 0).prize)
        assertEquals(600, computePayout(3, dnf = false, koCount = 0).prize)
        assertEquals(350, computePayout(4, dnf = false, koCount = 0).prize)
        assertEquals(0, computePayout(5, dnf = false, koCount = 0).prize)
        assertEquals(0, computePayout(9, dnf = false, koCount = 0).prize)
    }

    @Test
    fun dnf_earns_no_prize_but_keeps_ko_bonus() {
        val payout = computePayout(rank = 1, dnf = true, koCount = 2, repair = 300)
        assertEquals(0, payout.prize)
        assertEquals(240, payout.koBonus)
        assertEquals(300, payout.repair)
        assertEquals(-60, payout.net)
    }

    @Test
    fun negative_cash_bankrupts_and_resets_upgrades() {
        val result = applyRaceResult(profile(cash = 100), rank = 5, kos = 1, cashDelta = -300, dnf = true)
        assertEquals(0, result.cash)
        assertEquals(1, result.engineLevel)
        assertEquals(1, result.handlingLevel)
        assertEquals(1, result.armorLevel)
        assertEquals(1, result.nitroLevel)
        assertEquals(1, result.tireGripLevel)
        assertEquals(1, result.gearboxLevel)
        assertEquals("RIDER", result.playerName)
        assertEquals("bike_kamikaze_500", result.selectedBikeId)
        assertEquals(WeaponType.CHAIN, result.selectedWeapon)
        assertEquals(2, result.careerWins)
        assertEquals(6, result.careerKOs)
    }

    @Test
    fun losing_does_not_reset_upgrades() {
        val result = applyRaceResult(profile(cash = 500), rank = 5, kos = 0, cashDelta = 0, dnf = false)
        assertEquals(500, result.cash)
        assertEquals(3, result.engineLevel)
        assertEquals(2, result.careerWins)
    }

    @Test
    fun win_increments_career_wins_but_dnf_does_not() {
        assertEquals(3, applyRaceResult(profile(), rank = 1, kos = 0, cashDelta = 1500, dnf = false).careerWins)
        assertEquals(2, applyRaceResult(profile(), rank = 1, kos = 0, cashDelta = 0, dnf = true).careerWins)
    }

    @Test
    fun wrecked_bike_sets_dnf_and_finishes_race() {
        val engine = newEngine()
        engine.skipCountdown()
        engine.playerBiker.bikeHealth = 0f

        engine.advance(1f / 60f)

        assertEquals("BIKE WRECKED", engine.dnfReason)
        assertTrue(engine.raceFinished.value)
        val payout = engine.calculatePayout()
        assertEquals(0, payout.prize)
        assertEquals(300, payout.repair)
    }

    @Test
    fun healthy_finish_has_no_dnf_reason() {
        val engine = newEngine()
        engine.skipCountdown()
        engine.playerBiker.bikeHealth = 50f
        engine.advance(0.1f)
        assertNull(engine.dnfReason)
        assertTrue(!engine.raceFinished.value)
    }
}
