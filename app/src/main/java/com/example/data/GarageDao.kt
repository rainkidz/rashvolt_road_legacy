package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface GarageDao {
    @Query("SELECT * FROM player_profile WHERE id = 1")
    fun getProfile(): Flow<PlayerProfileEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProfile(profile: PlayerProfileEntity)

    @Query("SELECT * FROM bike_unlocks")
    fun getUnlockedBikes(): Flow<List<BikeUnlockEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBikeUnlock(bikeUnlock: BikeUnlockEntity)

    @Query("SELECT * FROM weapon_unlocks")
    fun getUnlockedWeapons(): Flow<List<WeaponUnlockEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWeaponUnlock(weaponUnlock: WeaponUnlockEntity)

    @Query("SELECT * FROM player_profile WHERE id = 1")
    suspend fun getProfileOnce(): PlayerProfileEntity?

    @Query("SELECT bikeId FROM bike_unlocks WHERE unlocked = 1")
    suspend fun getUnlockedBikeIdsOnce(): List<String>

    @Query("SELECT weaponName FROM weapon_unlocks WHERE unlocked = 1")
    suspend fun getUnlockedWeaponNamesOnce(): List<String>
}
