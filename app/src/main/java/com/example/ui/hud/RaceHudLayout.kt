package com.example.ui.hud

import com.example.game.RoadRashGameEngine
import com.example.model.Biker
import java.util.Locale
import kotlin.math.abs

// Dashboard content height excludes the navigation-bar inset, which is added from WindowInsets.
internal const val PORTRAIT_DASHBOARD_HEIGHT_DP = 110f // 38dp status strip + 2dp gap + 70dp cluster
internal const val LANDSCAPE_DASHBOARD_HEIGHT_DP = 84f // cluster only; health meters live in the top bar

internal fun raceDashboardContentHeightDp(isLandscape: Boolean): Float =
    if (isLandscape) LANDSCAPE_DASHBOARD_HEIGHT_DP else PORTRAIT_DASHBOARD_HEIGHT_DP

internal fun formatHudClock(totalSeconds: Int): String {
    val safeSeconds = totalSeconds.coerceAtLeast(0)
    return String.format(Locale.US, "%02d:%02d", safeSeconds / 60, safeSeconds % 60)
}

// Target of the combat HUD: the engine's active target, else the nearest rider still racing.
internal fun hudRival(gameEngine: RoadRashGameEngine): Biker? {
    gameEngine.targetedOpponent?.let { return it }
    val playerZ = gameEngine.playerBiker.z
    var closest: Biker? = null
    var minDist = Float.MAX_VALUE
    for (op in gameEngine.opponentBikers) {
        if (op.finished) continue
        val dist = abs(op.z - playerZ)
        if (dist < minDist) {
            minDist = dist
            closest = op
        }
    }
    return closest
}
