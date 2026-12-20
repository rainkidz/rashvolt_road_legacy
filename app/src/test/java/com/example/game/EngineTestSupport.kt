package com.example.game

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.PlayerProfile
import com.example.engine.RetroSoundEngine
import com.example.model.TrackTheme
import com.example.model.WeaponType
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
abstract class RoboEngineTest {
    protected fun newEngine(
        theme: TrackTheme = TrackTheme.ALPINE_VALLEY,
        profile: PlayerProfile = testProfile(),
        soundEngine: RetroSoundEngine? = null,
        raceMode: com.example.model.RaceMode = com.example.model.RaceMode.CAREER,
    ): RoadRashGameEngine {
        val context = ApplicationProvider.getApplicationContext<Context>()
        return RoadRashGameEngine(theme, profile, soundEngine ?: RetroSoundEngine(context), raceMode)
    }

    protected fun testProfile(
        bikeId: String = "bike_rat_250",
        engineLv: Int = 1,
        handlingLv: Int = 1,
        armorLv: Int = 1,
        nitroLv: Int = 1,
        gripLv: Int = 1,
        gearboxLv: Int = 1,
        cash: Int = 1500,
        weapon: WeaponType = WeaponType.FISTS,
        name: String = "TESTER",
    ): PlayerProfile = PlayerProfile(
        playerName = name,
        cash = cash,
        careerWins = 0,
        careerKOs = 0,
        selectedBikeId = bikeId,
        selectedWeapon = weapon,
        engineLevel = engineLv,
        handlingLevel = handlingLv,
        armorLevel = armorLv,
        nitroLevel = nitroLv,
        crtFilterEnabled = true,
        tireGripLevel = gripLv,
        gearboxLevel = gearboxLv,
    )

    /** Advance the simulation in fixed 1/60s steps (skips countdown by default). */
    protected fun RoadRashGameEngine.advance(seconds: Float, step: Float = 1f / 60f) {
        var remaining = seconds
        while (remaining > 0f) {
            val dt = minOf(step, remaining)
            update(dt)
            remaining -= dt
        }
    }

    /** Run the countdown until raceStarted == true. */
    protected fun RoadRashGameEngine.skipCountdown() {
        var guard = 0
        while (!raceStarted && guard++ < 600) update(1f / 60f)
    }
}
