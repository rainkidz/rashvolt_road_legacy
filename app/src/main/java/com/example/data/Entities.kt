package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.model.WeaponType

@Entity(tableName = "player_profile")
data class PlayerProfileEntity(
    @PrimaryKey val id: Int = 1,
    val playerName: String,
    val cash: Int,
    val careerWins: Int,
    val careerKOs: Int,
    val selectedBikeId: String,
    val selectedWeapon: String,
    val engineLevel: Int,
    val handlingLevel: Int,
    val armorLevel: Int,
    val nitroLevel: Int,
    val crtFilterEnabled: Boolean,
    val tireGripLevel: Int = 1,
    val gearboxLevel: Int = 1,
    val unlockedThemeOrdinal: Int = 0
)

@Entity(tableName = "bike_unlocks")
data class BikeUnlockEntity(
    @PrimaryKey val bikeId: String,
    val unlocked: Boolean
)

@Entity(tableName = "weapon_unlocks")
data class WeaponUnlockEntity(
    @PrimaryKey val weaponName: String,
    val unlocked: Boolean
)

@Entity(tableName = "time_attack_runs")
data class TimeAttackRunEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val theme: String,
    val timeSec: Float,
    val createdAt: Long
)
