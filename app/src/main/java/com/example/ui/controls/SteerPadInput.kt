package com.example.ui.controls

import kotlin.math.abs

/** Steering (-1..1, negative = left) and brake read from the left analog pad for one touch position. */
data class SteerPadInput(val steer: Float, val brake: Boolean)

object SteerPad {
    private const val DEAD_ZONE = 0.08f
    private const val BRAKE_ENGAGE = 0.45f
    private const val BRAKE_RELEASE = 0.35f

    /**
     * @param dx horizontal offset from the pad centre in px, positive = right.
     * @param dy vertical offset from the pad centre in px, positive = pulled down for brake.
     * @param radius pad radius in px.
     * @param brakeLatched whether brake was engaged on the previous move, for release hysteresis.
     */
    fun read(dx: Float, dy: Float, radius: Float, brakeLatched: Boolean): SteerPadInput {
        val r = radius.coerceAtLeast(1f)
        val travel = ((abs(dx) / r - DEAD_ZONE) / (1f - DEAD_ZONE)).coerceIn(0f, 1f)
        // Ease-in response: fine control near the centre, full lock at the rim.
        val response = 0.4f * travel + 0.6f * travel * travel
        val steer = if (dx < 0f) -response else response
        val down = (dy / r).coerceIn(0f, 1f)
        val brake = down > if (brakeLatched) BRAKE_RELEASE else BRAKE_ENGAGE
        return SteerPadInput(steer, brake)
    }
}
