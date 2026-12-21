package com.example.ui.controls

import android.content.Context

enum class RaceControl {
    STEER_LEFT,
    STEER_RIGHT,
    BRAKE,
    GAS,
    NITRO,
    PUNCH,
    KICK
}

/** Button centre as a fraction of the touch layer, 0f..1f on each axis. */
data class ControlPos(val x: Float, val y: Float)

object RaceControlLayout {
    fun sizeDp(control: RaceControl): Float = when (control) {
        RaceControl.GAS -> 96f
        RaceControl.PUNCH, RaceControl.KICK -> 76f
        else -> 72f
    }

    fun label(control: RaceControl): String = when (control) {
        RaceControl.STEER_LEFT -> "KIRI"
        RaceControl.STEER_RIGHT -> "KANAN"
        RaceControl.BRAKE -> "REM"
        RaceControl.GAS -> "GAS"
        RaceControl.NITRO -> "NOS 2x"
        RaceControl.PUNCH -> "PUKUL"
        RaceControl.KICK -> "TENDANG"
    }

    fun defaultPositions(isLandscape: Boolean): Map<RaceControl, ControlPos> = if (isLandscape) {
        mapOf(
            RaceControl.STEER_LEFT to ControlPos(0.12f, 0.55f),
            RaceControl.STEER_RIGHT to ControlPos(0.30f, 0.55f),
            RaceControl.BRAKE to ControlPos(0.21f, 0.78f),
            RaceControl.GAS to ControlPos(0.85f, 0.62f),
            RaceControl.NITRO to ControlPos(0.69f, 0.72f),
            RaceControl.PUNCH to ControlPos(0.75f, 0.33f),
            RaceControl.KICK to ControlPos(0.92f, 0.30f)
        )
    } else {
        mapOf(
            RaceControl.STEER_LEFT to ControlPos(0.18f, 0.74f),
            RaceControl.STEER_RIGHT to ControlPos(0.45f, 0.74f),
            RaceControl.BRAKE to ControlPos(0.31f, 0.90f),
            RaceControl.GAS to ControlPos(0.83f, 0.86f),
            RaceControl.NITRO to ControlPos(0.57f, 0.90f),
            RaceControl.PUNCH to ControlPos(0.66f, 0.66f),
            RaceControl.KICK to ControlPos(0.90f, 0.62f)
        )
    }

    fun clamp(pos: ControlPos, halfWidthFraction: Float, halfHeightFraction: Float): ControlPos {
        val minX = halfWidthFraction.coerceIn(0f, 0.5f)
        val minY = halfHeightFraction.coerceIn(0f, 0.5f)
        return ControlPos(
            pos.x.coerceIn(minX, 1f - minX),
            pos.y.coerceIn(minY, 1f - minY)
        )
    }

    fun halfFractions(control: RaceControl, widthPx: Float, heightPx: Float, density: Float): Pair<Float, Float> {
        val radiusPx = sizeDp(control) * density * 0.5f
        return (radiusPx / widthPx.coerceAtLeast(1f)) to (radiusPx / heightPx.coerceAtLeast(1f))
    }
}

object RaceControlLayoutStore {
    private const val PREFS = "rashvolt_controls"
    private const val KEY_TUTORIAL = "tutorial_seen"

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun load(context: Context, isLandscape: Boolean): MutableMap<RaceControl, ControlPos> {
        val prefs = prefs(context)
        val prefix = if (isLandscape) "land_" else "port_"
        val defaults = RaceControlLayout.defaultPositions(isLandscape)
        return RaceControl.entries.associateWithTo(mutableMapOf()) { control ->
            val fallback = defaults.getValue(control)
            ControlPos(
                prefs.getFloat(prefix + control.name + "_x", fallback.x).coerceIn(0f, 1f),
                prefs.getFloat(prefix + control.name + "_y", fallback.y).coerceIn(0f, 1f)
            )
        }
    }

    fun save(context: Context, isLandscape: Boolean, positions: Map<RaceControl, ControlPos>) {
        val prefix = if (isLandscape) "land_" else "port_"
        val editor = prefs(context).edit()
        positions.forEach { (control, pos) ->
            editor.putFloat(prefix + control.name + "_x", pos.x)
            editor.putFloat(prefix + control.name + "_y", pos.y)
        }
        editor.apply()
    }

    fun resetToDefaults(positions: MutableMap<RaceControl, ControlPos>, isLandscape: Boolean) {
        positions.clear()
        positions.putAll(RaceControlLayout.defaultPositions(isLandscape))
    }

    fun tutorialSeen(context: Context): Boolean = prefs(context).getBoolean(KEY_TUTORIAL, false)

    fun markTutorialSeen(context: Context) {
        prefs(context).edit().putBoolean(KEY_TUTORIAL, true).apply()
    }

    fun resetTutorial(context: Context) {
        prefs(context).edit().putBoolean(KEY_TUTORIAL, false).apply()
    }
}
