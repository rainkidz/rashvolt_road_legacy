package com.example.data

import android.content.Context
import com.example.model.TrackTheme
import java.util.Locale

object TimeAttackRecordStore {
    internal const val PREFS_NAME = "rashvolt_time_attack"
    private const val KEY_PREFIX = "best_"

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private fun key(theme: TrackTheme) = "$KEY_PREFIX${theme.name}"

    fun load(context: Context, theme: TrackTheme): Float? =
        prefs(context).getFloat(key(theme), 0f).takeIf { it > 0f }

    fun record(context: Context, theme: TrackTheme, timeSec: Float): Boolean {
        if (!timeSec.isFinite() || timeSec <= 0f) return false
        val current = load(context, theme)
        if (current != null && timeSec >= current) return false
        prefs(context).edit().putFloat(key(theme), timeSec).apply()
        return true
    }

    fun formatTime(timeSec: Float): String = String.format(Locale.US, "%.1fs", timeSec)
}
