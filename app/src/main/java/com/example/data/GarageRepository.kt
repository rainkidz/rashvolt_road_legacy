package com.example.data

import android.content.Context
import androidx.room.withTransaction
import com.example.model.BikeModel
import com.example.model.TrackTheme
import com.example.model.WeaponType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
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

val bikeRoster: List<BikeModel> = GarageRepository.BIKE_ROSTER

class GarageRepository(
    context: Context,
    private val db: AppDatabase = AppDatabase.getDatabase(context),
    private val dao: GarageDao = db.garageDao()
) {
    companion object {
        const val DEFAULT_BIKE_ID = "bike_rat_250"

        val BIKE_ROSTER: List<BikeModel> = listOf(
            BikeModel(
                id = "bike_rat_250",
                name = "Rat Scrambler 250",
                desc = "Lightweight vintage street thumper. Nimble cornering.",
                engineCc = 250,
                baseTopSpeed = 190f,
                baseAccel = 45f,
                baseArmor = 70f,
                baseHandling = 1.08f,
                baseGrip = 1.04f,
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
                baseHandling = 1.04f,
                baseGrip = 1.02f,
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
                baseHandling = 0.92f,
                baseGrip = 0.96f,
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
                baseHandling = 1.12f,
                baseGrip = 1.14f,
                price = 5500,
                color = 0xFFFF1744,
                unlocked = false
            )
        )

        /** Static lookup so the race engine can resolve bike stats from a PlayerProfile alone. */
        fun findBike(bikeId: String): BikeModel =
            BIKE_ROSTER.firstOrNull { it.id == bikeId } ?: BIKE_ROSTER.first()

        fun upgradeCostForLevel(currentLevel: Int): Int = when (currentLevel) {
            1 -> 350
            2 -> 550
            3 -> 850
            4 -> 1250
            else -> 0
        }

        fun effectiveTopSpeed(bike: BikeModel, profile: PlayerProfile): Float {
            val engSteps = (profile.engineLevel - 1).coerceIn(0, 4)
            return bike.baseTopSpeed + engSteps * 12f
        }

        fun effectiveAccel(bike: BikeModel, profile: PlayerProfile): Float {
            val engSteps = (profile.engineLevel - 1).coerceIn(0, 4)
            val gearSteps = (profile.gearboxLevel - 1).coerceIn(0, 4)
            return bike.baseAccel * 0.78f + engSteps * 4.5f + gearSteps * 7.5f
        }

        fun effectiveHandling(bike: BikeModel, profile: PlayerProfile): Float {
            val handSteps = (profile.handlingLevel - 1).coerceIn(0, 4)
            return 1.68f * bike.baseHandling + handSteps * 0.20f
        }

        fun effectiveHandlingScore(bike: BikeModel, profile: PlayerProfile): Int =
            (effectiveHandling(bike, profile) * 40f).toInt()

        fun effectiveCurveGripCoeff(bike: BikeModel, profile: PlayerProfile): Float {
            val gripSteps = (profile.tireGripLevel - 1).coerceIn(0, 4)
            val handSteps = (profile.handlingLevel - 1).coerceIn(0, 4)
            return ((0.35f / bike.baseGrip) - gripSteps * 0.048f - handSteps * 0.015f).coerceAtLeast(0.08f)
        }

        fun effectiveGripScore(bike: BikeModel, profile: PlayerProfile): Int =
            (((1f - effectiveCurveGripCoeff(bike, profile) / 0.42f) * 100f).toInt()).coerceIn(20, 99)

        fun effectiveBrakeDecel(bike: BikeModel, profile: PlayerProfile): Float {
            val gripSteps = (profile.tireGripLevel - 1).coerceIn(0, 4)
            val handSteps = (profile.handlingLevel - 1).coerceIn(0, 4)
            return 175f + gripSteps * 18f + handSteps * 10f
        }

        fun effectiveRiderHealth(bike: BikeModel, profile: PlayerProfile): Float {
            val armorSteps = (profile.armorLevel - 1).coerceIn(0, 4)
            return 85f + bike.baseArmor * 0.35f + armorSteps * 18f
        }

        fun effectiveBikeDurability(bike: BikeModel, profile: PlayerProfile): Float {
            val armorSteps = (profile.armorLevel - 1).coerceIn(0, 4)
            return 70f + bike.baseArmor * 0.65f + armorSteps * 22f
        }

        fun effectiveNitroDurationSec(profile: PlayerProfile): Float {
            val nitroSteps = (profile.nitroLevel - 1).coerceIn(0, 4)
            val drain = (38f - nitroSteps * 4.5f).coerceAtLeast(18f)
            return 100f / drain
        }

        fun effectiveNitroAccelMult(profile: PlayerProfile): Float {
            val nitroSteps = (profile.nitroLevel - 1).coerceIn(0, 4)
            return 1.28f + nitroSteps * 0.08f
        }
    }

    private val scope = CoroutineScope(Dispatchers.IO)
    private val writeQueue = SerializedTaskQueue(scope, onError = { handleWriteFailure(it) })

    private val _saveErrors = Channel<String>(Channel.BUFFERED)
    val saveErrors: Flow<String> = _saveErrors.receiveAsFlow()

    private val _profile = MutableStateFlow(getDefaultProfile())
    val profile = _profile.asStateFlow()

    // Thread-safe, reactive unlock sets (immutable snapshots swapped atomically via StateFlow)
    private val _unlockedBikes = MutableStateFlow<Set<String>>(setOf(DEFAULT_BIKE_ID))
    val unlockedBikesFlow: StateFlow<Set<String>> = _unlockedBikes.asStateFlow()

    private val _unlockedWeapons = MutableStateFlow<Set<String>>(setOf(WeaponType.FISTS.name))
    val unlockedWeaponsFlow: StateFlow<Set<String>> = _unlockedWeapons.asStateFlow()

    init {
        scope.launch {
            launch {
                dao.getProfile().collectLatest { entity ->
                    if (entity != null) {
                        _profile.value = entity.toPlayerProfile()
                    } else {
                        writeQueue.enqueue { dao.insertProfile(profileToEntity(getDefaultProfile())) }
                    }
                }
            }
            launch {
                dao.getUnlockedBikes().collectLatest { list ->
                    _unlockedBikes.value = buildSet {
                        add(DEFAULT_BIKE_ID)
                        addAll(list.filter { it.unlocked }.map { it.bikeId })
                    }
                }
            }
            launch {
                dao.getUnlockedWeapons().collectLatest { list ->
                    _unlockedWeapons.value = buildSet {
                        add(WeaponType.FISTS.name)
                        addAll(list.filter { it.unlocked }.map { it.weaponName })
                    }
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
        writeQueue.enqueue { dao.insertProfile(profileToEntity(p)) }
    }

    private fun PlayerProfileEntity.toPlayerProfile(): PlayerProfile = PlayerProfile(
        playerName = playerName,
        cash = cash,
        careerWins = careerWins,
        careerKOs = careerKOs,
        selectedBikeId = selectedBikeId,
        selectedWeapon = runCatching { WeaponType.valueOf(selectedWeapon) }.getOrDefault(WeaponType.FISTS),
        engineLevel = engineLevel,
        handlingLevel = handlingLevel,
        armorLevel = armorLevel,
        nitroLevel = nitroLevel,
        crtFilterEnabled = crtFilterEnabled,
        tireGripLevel = tireGripLevel,
        gearboxLevel = gearboxLevel,
        unlockedThemeOrdinal = unlockedThemeOrdinal
    )

    private suspend fun handleWriteFailure(error: Throwable) {
        error.printStackTrace()
        runCatching {
            val entity = dao.getProfileOnce()
            if (entity != null) {
                _profile.value = entity.toPlayerProfile()
                _unlockedBikes.value = setOf(DEFAULT_BIKE_ID) + dao.getUnlockedBikeIdsOnce()
                _unlockedWeapons.value = setOf(WeaponType.FISTS.name) + dao.getUnlockedWeaponNamesOnce()
            }
        }
        _saveErrors.trySend("Gagal menyimpan data. Perubahan terakhir dibatalkan.")
    }

    fun savePlayerName(name: String) {
        val clean = name.trim().take(16)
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
        if (bikeId == DEFAULT_BIKE_ID) return true
        return _unlockedBikes.value.contains(bikeId)
    }

    fun buyBike(bike: BikeModel): Boolean {
        val p = _profile.value
        if (p.cash >= bike.price && !isBikeUnlocked(bike.id)) {
            val newCash = p.cash - bike.price
            val updated = p.copy(cash = newCash, selectedBikeId = bike.id)
            // Optimistically publish the unlock so UI/selectBike see it before Room round-trips
            _unlockedBikes.update { it + bike.id }
            _profile.value = updated
            writeQueue.enqueue {
                db.withTransaction {
                    dao.insertBikeUnlock(BikeUnlockEntity(bike.id, true))
                    dao.insertProfile(profileToEntity(updated))
                }
            }
            return true
        }
        return false
    }

    fun buyWeapon(weapon: WeaponType): Boolean {
        val p = _profile.value
        if (p.cash >= weapon.price && !isWeaponUnlocked(weapon)) {
            val newCash = p.cash - weapon.price
            val updated = p.copy(cash = newCash, selectedWeapon = weapon)
            _unlockedWeapons.update { it + weapon.name }
            _profile.value = updated
            writeQueue.enqueue {
                db.withTransaction {
                    dao.insertWeaponUnlock(WeaponUnlockEntity(weapon.name, true))
                    dao.insertProfile(profileToEntity(updated))
                }
            }
            return true
        }
        return false
    }

    fun isWeaponUnlocked(weapon: WeaponType): Boolean {
        if (weapon == WeaponType.FISTS) return true
        return _unlockedWeapons.value.contains(weapon.name)
    }

    fun selectWeapon(weapon: WeaponType) {
        if (isWeaponUnlocked(weapon)) {
            saveProfile(_profile.value.copy(selectedWeapon = weapon))
        }
    }

    fun upgradeStat(stat: String): Boolean {
        val p = _profile.value
        val currentLevel = when (stat) {
            "ENGINE" -> p.engineLevel
            "HANDLING" -> p.handlingLevel
            "ARMOR" -> p.armorLevel
            "NITRO" -> p.nitroLevel
            "TIRE_GRIP" -> p.tireGripLevel
            "GEARBOX" -> p.gearboxLevel
            else -> return false
        }
        if (currentLevel >= 5) return false
        val cost = upgradeCostForLevel(currentLevel)
        if (cost <= 0 || p.cash < cost) return false

        val newCash = p.cash - cost
        when (stat) {
            "ENGINE" -> saveProfile(p.copy(cash = newCash, engineLevel = p.engineLevel + 1))
            "HANDLING" -> saveProfile(p.copy(cash = newCash, handlingLevel = p.handlingLevel + 1))
            "ARMOR" -> saveProfile(p.copy(cash = newCash, armorLevel = p.armorLevel + 1))
            "NITRO" -> saveProfile(p.copy(cash = newCash, nitroLevel = p.nitroLevel + 1))
            "TIRE_GRIP" -> saveProfile(p.copy(cash = newCash, tireGripLevel = p.tireGripLevel + 1))
            "GEARBOX" -> saveProfile(p.copy(cash = newCash, gearboxLevel = p.gearboxLevel + 1))
            else -> return false
        }
        return true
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
