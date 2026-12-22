package com.example.ui.controls

import android.content.Context

enum class RaceControl {
    STEER_PAD,
    GAS,
    NITRO,
    PUNCH,
    KICK
}

/** Button centre as a fraction of the touch layer, 0f..1f on each axis. */
data class ControlPos(val x: Float, val y: Float)

object RaceControlLayout {
    fun sizeDp(control: RaceControl, isLandscape: Boolean): Float = when (control) {
        RaceControl.STEER_PAD -> if (isLandscape) 150f else 176f
        RaceControl.GAS -> 96f
        RaceControl.PUNCH, RaceControl.KICK -> 76f
        RaceControl.NITRO -> 72f
    }

    fun name(control: RaceControl): String = when (control) {
        RaceControl.STEER_PAD -> "Stik kiri"
        RaceControl.GAS -> "Gas"
        RaceControl.NITRO -> "NOS"
        RaceControl.PUNCH -> "Pukul"
        RaceControl.KICK -> "Tendang"
    }

    fun defaultPositions(isLandscape: Boolean): Map<RaceControl, ControlPos> = if (isLandscape) {
        mapOf(
            RaceControl.STEER_PAD to ControlPos(0.13f, 0.58f),
            RaceControl.GAS to ControlPos(0.86f, 0.62f),
            RaceControl.NITRO to ControlPos(0.70f, 0.74f),
            RaceControl.PUNCH to ControlPos(0.76f, 0.36f),
            RaceControl.KICK to ControlPos(0.91f, 0.29f)
        )
    } else {
        mapOf(
            RaceControl.STEER_PAD to ControlPos(0.25f, 0.68f),
            RaceControl.GAS to ControlPos(0.84f, 0.85f),
            RaceControl.NITRO to ControlPos(0.60f, 0.89f),
            RaceControl.PUNCH to ControlPos(0.68f, 0.60f),
            RaceControl.KICK to ControlPos(0.89f, 0.58f)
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

    fun halfFractions(
        control: RaceControl,
        isLandscape: Boolean,
        widthPx: Float,
        heightPx: Float,
        density: Float
    ): Pair<Float, Float> {
        val radiusPx = sizeDp(control, isLandscape) * density * 0.5f
        return (radiusPx / widthPx.coerceAtLeast(1f)) to (radiusPx / heightPx.coerceAtLeast(1f))
    }

    /** Keeps a saved position fully inside the current playfield, even after an inset or size change. */
    fun clampToPlayfield(
        control: RaceControl,
        pos: ControlPos,
        isLandscape: Boolean,
        widthPx: Float,
        heightPx: Float,
        density: Float
    ): ControlPos {
        val (halfWidth, halfHeight) = halfFractions(control, isLandscape, widthPx, heightPx, density)
        return clamp(pos, halfWidth, halfHeight)
    }
}

internal fun RaceControl.testTag(): String = when (this) {
    RaceControl.STEER_PAD -> "steer_pad"
    RaceControl.GAS -> "throttle_button"
    RaceControl.NITRO -> "nitro_button"
    RaceControl.PUNCH -> "punch_button"
    RaceControl.KICK -> "kick_button"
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
