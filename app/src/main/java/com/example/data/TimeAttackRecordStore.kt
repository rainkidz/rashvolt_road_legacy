package com.example.data

import android.content.Context
import android.content.SharedPreferences
import androidx.room.withTransaction
import com.example.model.TrackTheme
import kotlinx.coroutines.flow.Flow
import java.util.Locale

class TimeAttackRecordStore(
    context: Context,
    private val db: AppDatabase = AppDatabase.getDatabase(context),
    private val legacyPrefs: SharedPreferences =
        context.getSharedPreferences(LEGACY_PREFS_NAME, Context.MODE_PRIVATE)
) {
    private val dao = db.timeAttackDao()

    fun bestFlow(theme: TrackTheme): Flow<Float?> = dao.bestFlow(theme.name)

    fun topTimes(theme: TrackTheme, limit: Int = 3): Flow<List<Float>> =
        dao.topTimes(theme.name, limit.coerceAtLeast(1))

    suspend fun load(theme: TrackTheme): Float? = dao.bestOnce(theme.name)

    suspend fun record(theme: TrackTheme, timeSec: Float): Boolean {
        if (!timeSec.isFinite() || timeSec <= 0f) return false
        migrateLegacy()
        return db.withTransaction {
            val previousBest = dao.bestOnce(theme.name)
            dao.insertRun(
                TimeAttackRunEntity(
                    theme = theme.name,
                    timeSec = timeSec,
                    createdAt = System.currentTimeMillis()
                )
            )
            previousBest == null || timeSec < previousBest
        }
    }

    suspend fun migrateLegacy() {
        if (legacyPrefs.getBoolean(MIGRATED_KEY, false)) return
        db.withTransaction {
            val legacyRuns = mutableListOf<TimeAttackRunEntity>()
            for (theme in TrackTheme.values()) {
                val legacyBest = legacyPrefs.getFloat("$LEGACY_KEY_PREFIX${theme.name}", 0f)
                if (legacyBest > 0f && dao.bestOnce(theme.name) == null) {
                    legacyRuns += TimeAttackRunEntity(
                        theme = theme.name,
                        timeSec = legacyBest,
                        createdAt = 0L
                    )
                }
            }
            if (legacyRuns.isNotEmpty()) dao.insertRuns(legacyRuns)
        }
        legacyPrefs.edit().putBoolean(MIGRATED_KEY, true).apply()
    }

    companion object {
        internal const val LEGACY_PREFS_NAME = "rashvolt_time_attack"
        private const val LEGACY_KEY_PREFIX = "best_"
        private const val MIGRATED_KEY = "migrated_to_room_v1"

        fun formatTime(timeSec: Float): String = String.format(Locale.US, "%.1fs", timeSec)
    }
}
