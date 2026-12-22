package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface TimeAttackDao {
    @Insert
    suspend fun insertRun(run: TimeAttackRunEntity)

    @Insert
    suspend fun insertRuns(runs: List<TimeAttackRunEntity>)

    @Query("SELECT MIN(timeSec) FROM time_attack_runs WHERE theme = :theme")
    fun bestFlow(theme: String): Flow<Float?>

    @Query("SELECT MIN(timeSec) FROM time_attack_runs WHERE theme = :theme")
    suspend fun bestOnce(theme: String): Float?

    @Query(
        "SELECT timeSec FROM time_attack_runs WHERE theme = :theme " +
            "ORDER BY timeSec ASC, createdAt ASC LIMIT :limit"
    )
    fun topTimes(theme: String, limit: Int): Flow<List<Float>>
}
