package com.example.game

import com.example.data.PlayerProfile
import com.example.data.applyRaceResult
import com.example.model.TrackTheme
import com.example.model.WeaponType
import org.junit.Assert.assertEquals
import org.junit.Test

class ThemeProgressTest {
    private fun profile(unlocked: Int = 0): PlayerProfile = PlayerProfile(
        playerName = "RIDER",
        cash = 500,
        careerWins = 0,
        careerKOs = 0,
        selectedBikeId = "bike_rat_250",
        selectedWeapon = WeaponType.FISTS,
        engineLevel = 1,
        handlingLevel = 1,
        armorLevel = 1,
        nitroLevel = 1,
        unlockedThemeOrdinal = unlocked
    )

    @Test
    fun top_four_unlocks_next_theme() {
        val result = applyRaceResult(
            profile(0), rank = 4, kos = 0, cashDelta = 0, dnf = false, theme = TrackTheme.ALPINE_VALLEY
        )
        assertEquals(1, result.unlockedThemeOrdinal)
    }

    @Test
    fun fifth_or_dnf_does_not_unlock() {
        val fifth = applyRaceResult(
            profile(0), rank = 5, kos = 0, cashDelta = 0, dnf = false, theme = TrackTheme.ALPINE_VALLEY
        )
        val dnf = applyRaceResult(
            profile(0), rank = 1, kos = 0, cashDelta = 0, dnf = true, theme = TrackTheme.ALPINE_VALLEY
        )

        assertEquals(0, fifth.unlockedThemeOrdinal)
        assertEquals(0, dnf.unlockedThemeOrdinal)
    }

    @Test
    fun unlock_is_sequential() {
        // Skipping ahead does not unlock
        val skipped = applyRaceResult(
            profile(1), rank = 1, kos = 0, cashDelta = 0, dnf = false, theme = TrackTheme.DESERT_CANYON
        )
        // Replaying an already unlocked theme does not advance
        val replay = applyRaceResult(
            profile(1), rank = 1, kos = 0, cashDelta = 0, dnf = false, theme = TrackTheme.ALPINE_VALLEY
        )
        // Final theme stays capped
        val capped = applyRaceResult(
            profile(3), rank = 1, kos = 0, cashDelta = 0, dnf = false, theme = TrackTheme.NEON_TOKYO
        )

        assertEquals(1, skipped.unlockedThemeOrdinal)
        assertEquals(1, replay.unlockedThemeOrdinal)
        assertEquals(3, capped.unlockedThemeOrdinal)
    }
}
