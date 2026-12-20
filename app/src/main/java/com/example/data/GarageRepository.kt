package com.example.data

import android.content.Context
import com.example.model.BikeModel
import com.example.model.TrackTheme
import com.example.model.WeaponType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking

data class PlayerProfile(
    val playerName: String,
    val cash: Int,
    val careerWins: Int,
    val careerKOs: Int,
    val selectedBikeId: String,
    val selectedWeapon: WeaponType,
    val engineLevel: Int, // 1 to 5
    val handlingLevel: Int, // 1 to 5
    val armorLevel: Int, // 1 to 5
    val nitroLevel: Int, // 1 to 5
    val crtFilterEnabled: Boolean = true,
    val tireGripLevel: Int = 1, // 1 to 5
    val gearboxLevel: Int = 1, // 1 to 5
    val unlockedThemeOrdinal: Int = 0
)

val bikeRoster = listOf(
    BikeModel(
        id = "bike_rat_250",
        name = "Rat Scrambler 250",
        desc = "Lightweight vintage street thumper. Nimble cornering.",
        engineCc = 250,
        baseTopSpeed = 190f,
        baseAccel = 45f,
        baseArmor = 70f,
        price = 0,
        color = 0xFFFF5722,
        unlocked = true
    ),
    BikeModel(
        id = "bike_kamikaze_500",
        name = "Kamikaze 500",
        desc = "Aggressive 2-stroke cafe racer. High acceleration and punch.",
        engineCc = 500,
        baseTopSpeed = 230f,
        baseAccel = 65f,
        baseArmor = 90f,
        price = 1200,
        color = 0xFF00E5FF,
        unlocked = false
    ),
    BikeModel(
        id = "bike_diablo_750",
        name = "Diablo Muscle 750",
        desc = "Heavyweight beast. Unstoppable armor resistance against kicks.",
        engineCc = 750,
        baseTopSpeed = 260f,
        baseAccel = 75f,
        baseArmor = 130f,
        price = 2800,
        color = 0xFFFFD600,
        unlocked = false
    ),
    BikeModel(
        id = "bike_corsair_1000",
        name = "Corsair Superbike 1000",
        desc = "Extreme circuit monster. Blistering top speed and long nitro burn.",
        engineCc = 1000,
        baseTopSpeed = 295f,
        baseAccel = 95f,
        baseArmor = 110f,
        price = 5500,
        color = 0xFFFF1744,
        unlocked = false
    )
)

class GarageRepository(context: Context) {
    private val db = AppDatabase.getDatabase(context)
    private val dao = db.garageDao()
    private val scope = CoroutineScope(Dispatchers.IO)

    private val _profile = MutableStateFlow(getDefaultProfile())
    val profile = _profile.asStateFlow()

    private var unlockedBikes = mutableSetOf("bike_rat_250")
    private var unlockedWeapons = mutableSetOf(WeaponType.FISTS.name)

    init {
        scope.launch {
            launch {
                dao.getProfile().collectLatest { entity ->
                    if (entity != null) {
                        _profile.value = PlayerProfile(
                            playerName = entity.playerName,
                            cash = entity.cash,
                            careerWins = entity.careerWins,
                            careerKOs = entity.careerKOs,
                            selectedBikeId = entity.selectedBikeId,
                            selectedWeapon = runCatching { WeaponType.valueOf(entity.selectedWeapon) }.getOrDefault(WeaponType.FISTS),
                            engineLevel = entity.engineLevel,
                            handlingLevel = entity.handlingLevel,
                            armorLevel = entity.armorLevel,
                            nitroLevel = entity.nitroLevel,
                            crtFilterEnabled = entity.crtFilterEnabled,
                            tireGripLevel = entity.tireGripLevel,
                            gearboxLevel = entity.gearboxLevel,
                            unlockedThemeOrdinal = entity.unlockedThemeOrdinal
                        )
                    } else {
                        dao.insertProfile(profileToEntity(getDefaultProfile()))
                    }
                }
            }
            launch {
                dao.getUnlockedBikes().collectLatest { list ->
                    unlockedBikes.clear()
                    unlockedBikes.add("bike_rat_250")
                    unlockedBikes.addAll(list.filter { it.unlocked }.map { it.bikeId })
                }
            }
            launch {
                dao.getUnlockedWeapons().collectLatest { list ->
                    unlockedWeapons.clear()
                    unlockedWeapons.add(WeaponType.FISTS.name)
                    unlockedWeapons.addAll(list.filter { it.unlocked }.map { it.weaponName })
                }
            }
        }
    }

    private fun getDefaultProfile(): PlayerProfile {
        return PlayerProfile(
            playerName = "WildRider",
            cash = 1500,
            careerWins = 0,
            careerKOs = 0,
            selectedBikeId = "bike_rat_250",
            selectedWeapon = WeaponType.FISTS,
            engineLevel = 1,
            handlingLevel = 1,
            armorLevel = 1,
            nitroLevel = 1,
            crtFilterEnabled = true,
            tireGripLevel = 1,
            gearboxLevel = 1
        )
    }

    private fun profileToEntity(p: PlayerProfile): PlayerProfileEntity {
        return PlayerProfileEntity(
            id = 1,
            playerName = p.playerName,
            cash = p.cash,
            careerWins = p.careerWins,
            careerKOs = p.careerKOs,
            selectedBikeId = p.selectedBikeId,
            selectedWeapon = p.selectedWeapon.name,
            engineLevel = p.engineLevel,
            handlingLevel = p.handlingLevel,
            armorLevel = p.armorLevel,
            nitroLevel = p.nitroLevel,
            crtFilterEnabled = p.crtFilterEnabled,
            tireGripLevel = p.tireGripLevel,
            gearboxLevel = p.gearboxLevel,
            unlockedThemeOrdinal = p.unlockedThemeOrdinal
        )
    }

    private fun saveProfile(p: PlayerProfile) {
        _profile.value = p
        scope.launch {
            dao.insertProfile(profileToEntity(p))
        }
    }

    fun savePlayerName(name: String) {
        val clean = name.trim().take(12)
        if (clean.isNotEmpty()) {
            saveProfile(_profile.value.copy(playerName = clean))
        }
    }

    fun selectBike(bikeId: String) {
        if (isBikeUnlocked(bikeId)) {
            saveProfile(_profile.value.copy(selectedBikeId = bikeId))
        }
    }

    fun isBikeUnlocked(bikeId: String): Boolean {
        if (bikeId == "bike_rat_250") return true
        return unlockedBikes.contains(bikeId)
    }

    fun buyBike(bike: BikeModel): Boolean {
        val p = _profile.value
        if (p.cash >= bike.price && !isBikeUnlocked(bike.id)) {
            val newCash = p.cash - bike.price
            scope.launch {
                dao.insertBikeUnlock(BikeUnlockEntity(bike.id, true))
            }
            saveProfile(p.copy(cash = newCash, selectedBikeId = bike.id))
            return true
        }
        return false
    }

    fun buyWeapon(weapon: WeaponType): Boolean {
        val p = _profile.value
        if (p.cash >= weapon.price && !isWeaponUnlocked(weapon)) {
            val newCash = p.cash - weapon.price
            scope.launch {
                dao.insertWeaponUnlock(WeaponUnlockEntity(weapon.name, true))
            }
            saveProfile(p.copy(cash = newCash, selectedWeapon = weapon))
            return true
        }
        return false
    }

    fun isWeaponUnlocked(weapon: WeaponType): Boolean {
        if (weapon == WeaponType.FISTS) return true
        return unlockedWeapons.contains(weapon.name)
    }

    fun selectWeapon(weapon: WeaponType) {
        if (isWeaponUnlocked(weapon)) {
            saveProfile(_profile.value.copy(selectedWeapon = weapon))
        }
    }

    fun upgradeStat(stat: String): Boolean {
        val p = _profile.value
        val cost = 350
        if (p.cash < cost) return false

        val newCash = p.cash - cost

        when (stat) {
            "ENGINE" -> {
                if (p.engineLevel >= 5) return false
                saveProfile(p.copy(cash = newCash, engineLevel = p.engineLevel + 1))
                return true
            }
            "HANDLING" -> {
                if (p.handlingLevel >= 5) return false
                saveProfile(p.copy(cash = newCash, handlingLevel = p.handlingLevel + 1))
                return true
            }
            "ARMOR" -> {
                if (p.armorLevel >= 5) return false
                saveProfile(p.copy(cash = newCash, armorLevel = p.armorLevel + 1))
                return true
            }
            "NITRO" -> {
                if (p.nitroLevel >= 5) return false
                saveProfile(p.copy(cash = newCash, nitroLevel = p.nitroLevel + 1))
                return true
            }
            "TIRE_GRIP" -> {
                if (p.tireGripLevel >= 5) return false
                saveProfile(p.copy(cash = newCash, tireGripLevel = p.tireGripLevel + 1))
                return true
            }
            "GEARBOX" -> {
                if (p.gearboxLevel >= 5) return false
                saveProfile(p.copy(cash = newCash, gearboxLevel = p.gearboxLevel + 1))
                return true
            }
        }
        return false
    }

    fun recordRaceResult(rank: Int, kos: Int, cashDelta: Int, dnf: Boolean = false, theme: TrackTheme) {
        saveProfile(applyRaceResult(_profile.value, rank, kos, cashDelta, dnf, theme))
    }

    fun toggleCrtFilter(): Boolean {
        val current = _profile.value.crtFilterEnabled
        saveProfile(_profile.value.copy(crtFilterEnabled = !current))
        return !current
    }
}

fun applyRaceResult(
    p: PlayerProfile,
    rank: Int,
    kos: Int,
    cashDelta: Int,
    dnf: Boolean,
    theme: TrackTheme = TrackTheme.ALPINE_VALLEY
): PlayerProfile {
    val unlocksNext = !dnf &&
        rank in 1..4 &&
        theme.ordinal == p.unlockedThemeOrdinal &&
        theme.ordinal < TrackTheme.entries.lastIndex
    val updated = p.copy(
        careerWins = if (!dnf && rank == 1) p.careerWins + 1 else p.careerWins,
        careerKOs = p.careerKOs + kos,
        unlockedThemeOrdinal = if (unlocksNext) p.unlockedThemeOrdinal + 1 else p.unlockedThemeOrdinal
    )
    val rawCash = p.cash + cashDelta
    return if (rawCash < 0) {
        updated.copy(
            cash = 0,
            engineLevel = 1,
            handlingLevel = 1,
            armorLevel = 1,
            nitroLevel = 1,
            tireGripLevel = 1,
            gearboxLevel = 1
        )
    } else {
        updated.copy(cash = rawCash)
    }
}
