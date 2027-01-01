package com.example.game

import com.example.data.GarageRepository
import com.example.data.PlayerProfile
import com.example.engine.RetroSoundEngine
import com.example.engine.TrackGenerator
import com.example.model.BikeModel
import com.example.model.Biker
import com.example.model.CarType
import com.example.model.CombatAction
import com.example.model.CombatHitEvent
import com.example.model.CrashType
import com.example.model.CrossingObstacle
import com.example.model.CROSSING_COLLISION_HALF_Z
import com.example.model.CrossingObstacleType
import com.example.model.HitReactionType
import com.example.model.RIVAL_TAUNTS
import com.example.model.RaceMode
import com.example.model.RivalArchetype
import com.example.model.rivalArchetypeFor
import com.example.model.RacePayout
import com.example.model.RoadSegment
import com.example.model.WRECK_REPAIR_COST
import com.example.model.WeaponType
import com.example.model.computePayout
import com.example.model.SceneryProp
import com.example.model.SceneryType
import com.example.model.TrackTheme
import com.example.model.TrafficVehicle
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

class RoadRashGameEngine(
    val theme: TrackTheme,
    private val playerProfile: PlayerProfile,
    private val soundEngine: RetroSoundEngine,
    val raceMode: RaceMode = RaceMode.CAREER
) {
    val segments: List<RoadSegment> = TrackGenerator.generateSegments(theme)
    val finishSegIdx: Int = (segments.size - TrackGenerator.FINISH_RUNOFF_SEGMENTS).coerceAtLeast(10)
    val trackLengthZ: Float = finishSegIdx * TrackGenerator.SEGMENT_LENGTH
    private val checkpointZs: List<Float> = listOf(trackLengthZ / 3f, trackLengthZ * 2f / 3f)
    val traffic: List<TrafficVehicle> = TrackGenerator.generateTraffic(theme, segments.size)

    private val equippedBikeColor: Long = when (playerProfile.selectedBikeId) {
        "bike_kamikaze_500" -> 0xFF00ACC1
        "bike_diablo_750" -> 0xFFF9A825
        "bike_corsair_1000" -> 0xFFC62828
        else -> 0xFFD62828 // Classic crimson superbike matching reference art
    }

    // Selected bike chassis stats combined with Garage upgrade levels via single-source-of-truth helpers.
    // Stock Rat Scrambler 250 at Lv.1 = 190 km/h top speed, accel 35.1, rider HP 109.5, bike armor 115.5.
    private val equippedBike = GarageRepository.findBike(playerProfile.selectedBikeId)
    private val handlingSteps = (playerProfile.handlingLevel - 1).coerceIn(0, 4)
    private val armorSteps = (playerProfile.armorLevel - 1).coerceIn(0, 4)
    private val nitroSteps = (playerProfile.nitroLevel - 1).coerceIn(0, 4)
    private val gripSteps = (playerProfile.tireGripLevel - 1).coerceIn(0, 4)
    private val gearboxSteps = (playerProfile.gearboxLevel - 1).coerceIn(0, 4)

    private val playerTopSpeed: Float = GarageRepository.effectiveTopSpeed(equippedBike, playerProfile)
    private val playerAccel: Float = GarageRepository.effectiveAccel(equippedBike, playerProfile)
    private val playerRiderHealth: Float = GarageRepository.effectiveRiderHealth(equippedBike, playerProfile)
    private val playerBikeDurability: Float = GarageRepository.effectiveBikeDurability(equippedBike, playerProfile)
    private val playerBaseHandling: Float = GarageRepository.effectiveHandling(equippedBike, playerProfile)
    private val playerCurveGripCoeff: Float = GarageRepository.effectiveCurveGripCoeff(equippedBike, playerProfile)
    private val playerBrakeDecel: Float = GarageRepository.effectiveBrakeDecel(equippedBike, playerProfile)
    private val playerNitroAccelMult: Float = GarageRepository.effectiveNitroAccelMult(playerProfile)
    private val playerSuspDamp: Float = (1f - handlingSteps * 0.11f).coerceIn(0.55f, 1f)
    private val playerDamageTakenMult: Float = (1f - armorSteps * 0.08f).coerceIn(0.65f, 1f)
    private val playerKnockbackResist: Float =
        (1f - armorSteps * 0.07f - (equippedBike.baseArmor - 70f).coerceAtLeast(0f) * 0.0025f).coerceIn(0.58f, 1f)

    // Player Biker (Slot #16 at back-outer-left of the left-lane-only staggered illegal street-racing grid)
    val playerBiker = Biker(
        id = "player",
        name = playerProfile.playerName,
        isPlayer = true,
        z = 0f,
        x = -0.68f,
        speed = 0f,
        maxSpeed = playerTopSpeed,
        accel = playerAccel,
        health = playerRiderHealth,
        maxHealth = playerRiderHealth,
        bikeHealth = playerBikeDurability,
        maxBikeHealth = playerBikeDurability,
        weapon = playerProfile.selectedWeapon,
        bikeColor = equippedBikeColor,
        suitColor = 0xFF6B3E26, // Classic distressed brown racing leather
        suitAccentColor = 0xFFF1F3F5, // Crisp white shoulder/sleeve panels
        helmetColor = 0xFFD62828,
        nitroFuel = 100f,
        leftFootPlant = 1f
    )

    /** Highest speed (KM/H) the player reached this race, including NOS bursts. */
    val peakSpeedReached: Float
        get() = playerBiker.peakSpeedReached

    // Opponent Bikers
    val opponentBikers: MutableList<Biker> = mutableListOf()

    private val _combatEvents = MutableStateFlow<List<CombatHitEvent>>(emptyList())
    val combatEvents = _combatEvents.asStateFlow()

    private val _raceFinished = MutableStateFlow(false)
    val raceFinished = _raceFinished.asStateFlow()
    var isBusted: Boolean = false
    val crossingObstacles = mutableListOf<CrossingObstacle>()

    var raceTimeSec: Float = 0f
    var timeAttackRemaining: Float = 45f
        private set
    private var nextCheckpoint: Int = 0
    var dnfReason: String? = null
        private set
    var policeFines: Int = 0
    private var policeFineCharged = false
    var countdownRemainingSec: Float = 3.05f
        private set
    var raceStarted: Boolean = false
        private set
    var countdownStage: Int = 3
        private set
    var goBannerTimer: Float = 0f
        private set
    var countdownRevRatio: Float = 0f
        private set
    private var lastBeepedStage: Int = 4
    private var revIdleClockSec: Float = 0f

    /** True from countdown until all racers pass START_LINE_SEG_IDX (or raceTimeSec < 12f). */
    val isStartMarshalWaving: Boolean
        get() {
            if (!raceStarted || raceTimeSec < 12f) return true
            val startLineClearZ = TrackGenerator.START_LINE_SEG_IDX * TrackGenerator.SEGMENT_LENGTH + 150f
            if (playerBiker.z < startLineClearZ) return true
            for (i in opponentBikers.indices) {
                val op = opponentBikers[i]
                if (!op.isPolice && op.z < startLineClearZ) return true
            }
            return false
        }

    var targetedOpponent: Biker? = null
    var cameraShake: Float = 0f
    var cameraShakeDir: Float = 0f
    var skyParallaxOffset: Float = 0f
    var hitStopTimer: Float = 0f
    var fatalFlashAlpha: Float = 0f
    var fatalVignetteAlpha: Float = 0f
    var cameraZoomPunch: Float = 0f
    var cameraFocusOffsetX: Float = 0f
    private var lastBikeBumpTimeSec: Float = -10f
    private var lastRunOverTimeSec: Float = -10f
    private var lastPuddleSkidSoundSec: Float = -10f
    private var finishedOrderCount: Int = 0
    private var finishCelebrationTimer: Float = -1f
    private var aiTickFrameCounter: Int = 0
    private var playerAttackCooldown = 0f
    private var aiBurstTimer: FloatArray = FloatArray(0)
    internal var aiTauntCooldowns: FloatArray = FloatArray(0)
    private var aiBurstCooldown: FloatArray = FloatArray(0)
    private val activeRacersBuffer = ArrayList<Biker>(24)
    private val rankSortBuffer = ArrayList<Biker>(24)
    private val carHornCooldowns = FloatArray(traffic.size)
    private val carPlayerHitCooldowns = FloatArray(traffic.size)
    private val hitSceneryProps = ArrayList<SceneryProp>(16)

    // Touch input states
    var steerInput: Float = 0f // -1.0 to 1.0
    var throttleInput: Boolean = false
    var brakeInput: Boolean = false
    var nitroInput: Boolean = false

    // Hardware keyboard input states (kept separate so touch releases don't clobber held keys)
    var keySteerInput: Float = 0f
    var keyThrottleInput: Boolean = false
    var keyBrakeInput: Boolean = false
    var keyNitroInput: Boolean = false

    val effectiveSteerInput: Float
        get() = (steerInput + keySteerInput).coerceIn(-1f, 1f)

    val effectiveThrottleInput: Boolean
        get() = throttleInput || keyThrottleInput

    val effectiveBrakeInput: Boolean
        get() = brakeInput || keyBrakeInput

    val effectiveNitroInput: Boolean
        get() = nitroInput || keyNitroInput

    fun resetAllInputs() {
        steerInput = 0f
        throttleInput = false
        brakeInput = false
        nitroInput = false
        keySteerInput = 0f
        keyThrottleInput = false
        keyBrakeInput = false
        keyNitroInput = false
    }

    init {
        soundEngine.engineCc = equippedBike.engineCc
        soundEngine.policeProximity = 0f
        soundEngine.policeDopplerRatio = 1f
        if (raceMode != RaceMode.TIME_ATTACK) setupOpponents()
        aiBurstTimer = FloatArray(opponentBikers.size)
        aiBurstCooldown = FloatArray(opponentBikers.size)
        aiTauntCooldowns = FloatArray(opponentBikers.size)
        updateRankings()
    }

    /** Releases engine resources. Safe to call multiple times. */
    fun dispose() {
        soundEngine.isPoliceNear = false
        soundEngine.policeProximity = 0f
        soundEngine.policeDopplerRatio = 1f
    }


    private fun setupOpponents() {
        opponentBikers.clear()

        data class RivalPreset(
            val name: String,
            val bikeColor: Long,
            val suitColor: Long,
            val accentColor: Long,
            val helmetColor: Long,
            val weapon: WeaponType
        )

        val aiRivals = listOf(
            // Front pack (Slots #1..#5)
            RivalPreset("KAKANA", 0xFF1A4FD6, 0xFF1944B8, 0xFFF2F5F8, 0xFF69F0AE, WeaponType.FISTS),
            RivalPreset("VIPER", 0xFF28B446, 0xFF1565C0, 0xFF2ECC40, 0xFF00E676, WeaponType.CHAIN),
            RivalPreset("BIFF", 0xFFFBC02D, 0xFF263238, 0xFFFFEE58, 0xFFF9A825, WeaponType.BATON),
            RivalPreset("NATASHA", 0xFFC2185B, 0xFF212121, 0xFFFF80AB, 0xFFE91E63, WeaponType.FISTS),
            RivalPreset("AXEL", 0xFF00838F, 0xFF37474F, 0xFF80DEEA, 0xFF00BCD4, WeaponType.CROWBAR),
            // Mid pack (Slots #6..#10)
            RivalPreset("HAMMER", 0xFFE65100, 0xFF3E2723, 0xFFFFB74D, 0xFFFF6D00, WeaponType.BATON),
            RivalPreset("RAZOR", 0xFF8E24AA, 0xFF1F1630, 0xFFE1BEE7, 0xFFAB47BC, WeaponType.CHAIN),
            RivalPreset("BLAZE", 0xFFD84315, 0xFF2B1B17, 0xFFFFAB91, 0xFFFF5722, WeaponType.FISTS),
            RivalPreset("CORTEX", 0xFF00897B, 0xFF102A27, 0xFF80CBC4, 0xFF26A69A, WeaponType.CROWBAR),
            RivalPreset("JINX", 0xFF5E35B1, 0xFF201A38, 0xFFB39DDB, 0xFF7E57C2, WeaponType.BATON),
            // Rear pack ahead of Player Slot #16 (Slots #11..#15)
            RivalPreset("NITRO", 0xFF0288D1, 0xFF0F2537, 0xFF81D4FA, 0xFF29B6F6, WeaponType.FISTS),
            RivalPreset("SLADE", 0xFF546E7A, 0xFF1C262B, 0xFFCFD8DC, 0xFF78909C, WeaponType.CROWBAR),
            RivalPreset("KOBRA", 0xFF7CB342, 0xFF1E2D16, 0xFFC5E1A5, 0xFF9CCC65, WeaponType.CHAIN),
            RivalPreset("DIESEL", 0xFF6D4C41, 0xFF271D1A, 0xFFD7CCC8, 0xFF8D6E63, WeaponType.BATON),
            RivalPreset("MAVERICK", 0xFFAD1457, 0xFF2A1220, 0xFFF48FB1, 0xFFEC407A, WeaponType.FISTS)
        )

        // Left-lane-only illegal street-racing starting grid behind START_LINE_SEG_IDX (seg 13, worldZ = 1950f):
        // 8 rows x 2 staggered sub-columns inside LEFT lane: outer-left x = -0.68f, inner-left x = -0.24f (staggered 110f ahead).
        // Row spacing = 220f world Z; Slot #1 (pole, inner-left) at z = 1650f down to Slot #15 (inner-left) at z = 110f,
        // Player #16 cleanly at back-outer-left (x = -0.68f, z = 0f), leaving the right oncoming lane completely open.
        val rivalTopSpeeds = floatArrayOf(
            234f, 228f, 223f, 219f, 215f,
            211f, 207f, 203f, 199f, 196f,
            193f, 189f, 185f, 182f, 178f
        )

        val rowSpacingZ = 220f
        val halfRowStaggerZ = rowSpacingZ * 0.5f
        aiRivals.forEachIndexed { i, preset ->
            val slotFromBack = 15 - i
            val slotZ = slotFromBack * halfRowStaggerZ
            val slotX = if ((slotFromBack % 2) == 1) -0.24f else -0.68f
            val tierFactor = 1f - (i / 14f)
            val rivalMaxHp = 105f + tierFactor * 20f
            opponentBikers.add(
                Biker(
                    id = "ai_$i",
                    name = preset.name,
                    isPlayer = false,
                    z = slotZ,
                    x = slotX,
                    speed = 0f,
                    maxSpeed = rivalTopSpeeds[i],
                    accel = 36f + tierFactor * 18f,
                    health = rivalMaxHp,
                    maxHealth = rivalMaxHp,
                    bikeHealth = 110f + tierFactor * 20f,
                    maxBikeHealth = 110f + tierFactor * 20f,
                    weapon = preset.weapon,
                    bikeColor = preset.bikeColor,
                    suitColor = preset.suitColor,
                    suitAccentColor = preset.accentColor,
                    helmetColor = preset.helmetColor,
                    lean = -0.06f,
                    leftFootPlant = 1f
                )
            )
        }

        // Highway Patrol Police Motorcycle already cruising well ahead of the start line (START_LINE_SEG_IDX * 150f = 1950f)
        opponentBikers.add(
            Biker(
                id = "police_oleary",
                name = "O'LEARY",
                isPlayer = false,
                z = 2900f,
                x = -0.52f,
                speed = 152f,
                maxSpeed = playerBiker.maxSpeed * 1.05f,
                accel = 65f,
                health = 130f,
                maxHealth = 130f,
                bikeHealth = 140f,
                maxBikeHealth = 140f,
                weapon = WeaponType.BATON,
                bikeColor = 0xFFECEFF1,
                suitColor = 0xFF0D2F6E,
                suitAccentColor = 0xFFFFD54F,
                helmetColor = 0xFFF5F7FA,
                leftFootPlant = 0f,
                isPolice = true
            )
        )
    }

    fun update(dt: Float) {
        if (_raceFinished.value) return
        cameraShake = max(0f, min(1f, cameraShake) - dt * 8.5f)
        if (cameraShake <= 0.01f) cameraShakeDir = 0f
        fatalFlashAlpha = max(0f, fatalFlashAlpha - dt * 4.8f)
        fatalVignetteAlpha = max(0f, fatalVignetteAlpha - dt * 0.62f)
        cameraZoomPunch = max(0f, cameraZoomPunch - dt * 2.1f)

        if (hitStopTimer > 0f) {
            hitStopTimer = max(0f, hitStopTimer - dt)
            return
        }
        cameraFocusOffsetX *= (1f - dt * 2.1f).coerceIn(0f, 1f)

        if (goBannerTimer > 0f) {
            goBannerTimer = max(0f, goBannerTimer - dt)
        }

        if (!raceStarted) {
            revIdleClockSec += dt
            val stage = when {
                countdownRemainingSec > 2.05f -> 3
                countdownRemainingSec > 1.05f -> 2
                countdownRemainingSec > 0.05f -> 1
                else -> 0
            }
            countdownStage = stage
            if (stage > 0 && stage < lastBeepedStage) {
                lastBeepedStage = stage
                soundEngine.playCountdownBeep(isGo = false)
            }

            // Allow revving engine on starting grid while all motorcycles hold at 0 KM/H
            val isRevving = effectiveThrottleInput || effectiveNitroInput
            countdownRevRatio = if (isRevving) {
                min(1f, countdownRevRatio + dt * 2.4f)
            } else {
                max(0f, countdownRevRatio - dt * 1.9f)
            }
            soundEngine.currentSpeedRatio = countdownRevRatio * 0.78f
            soundEngine.isThrottlePressed = isRevving
            soundEngine.isNitroOn = effectiveNitroInput && playerBiker.nitroFuel > 0f

            playerBiker.speed = 0f
            playerBiker.isBraking = false
            playerBiker.leftFootPlant = 1f
            playerBiker.wheelieAmount = 0f
            playerBiker.brakeDiveAmount = 0f
            playerBiker.aeroTuckAmount = 0f
            playerBiker.jumpCooldown = 0f
            playerBiker.lean = -0.06f
            playerBiker.suspensionBounce = sin(revIdleClockSec * (12f + countdownRevRatio * 26f)) *
                (0.24f + countdownRevRatio * 0.85f)

            for (i in opponentBikers.indices) {
                val op = opponentBikers[i]
                if (op.isPolice) {
                    op.speed = 152f
                    op.isBraking = false
                    op.leftFootPlant = 0f
                    val dist = (op.speed / 3.6f) * dt * 15f
                    op.z += dist
                    val segIdx = ((op.z / TrackGenerator.SEGMENT_LENGTH).toInt()).coerceIn(0, segments.size - 1)
                    val curveLean = (segments[segIdx].curve * 0.14f).coerceIn(-0.45f, 0.45f)
                    op.lean += (curveLean - op.lean) * min(1f, dt * 5f)
                    op.wheelPhase = (op.wheelPhase + dist * 0.08f) % 100f
                    op.suspensionBounce = sin((revIdleClockSec + i * 0.7f) * 14f) * 0.42f
                } else {
                    op.speed = 0f
                    op.isBraking = false
                    op.leftFootPlant = 1f
                    op.lean = -0.06f
                    op.suspensionBounce = sin((revIdleClockSec + i * 0.7f) * 14f) * 0.25f
                }
            }

            countdownRemainingSec -= dt
            if (countdownRemainingSec <= 0.05f) {
                raceStarted = true
                countdownStage = 0
                goBannerTimer = 0.85f
                soundEngine.playCountdownBeep(isGo = true)
                if (isRevving && countdownRevRatio > 0.35f) {
                    playerBiker.speed = 26f * countdownRevRatio
                }
                for (i in opponentBikers.indices) {
                    val op = opponentBikers[i]
                    if (op.isPolice) {
                        op.speed = 195f
                        op.leftFootPlant = 0f
                    }
                }
            }
            updateRankings()
            return
        }

        raceTimeSec += dt
        playerAttackCooldown = max(0f, playerAttackCooldown - dt)

        soundEngine.currentSpeedRatio = (playerBiker.speed / playerBiker.maxSpeed).coerceIn(0f, 1.3f)
        soundEngine.isThrottlePressed = effectiveThrottleInput
        soundEngine.isNitroOn = playerBiker.isNitroActive

        updatePlayerBiker(dt)

        if (raceMode == RaceMode.TIME_ATTACK) {
            timeAttackRemaining -= dt
            while (nextCheckpoint < checkpointZs.size && playerBiker.z >= checkpointZs[nextCheckpoint]) {
                timeAttackRemaining += 35f
                nextCheckpoint++
            }
            if (timeAttackRemaining <= 0f && dnfReason == null && !playerBiker.finished) {
                dnfReason = "TIME UP"
                _raceFinished.value = true
                return
            }
        }

        updateOpponents(dt)
        resolveBikeToBikeCollisions()
        resolveRunOverDowned()
        updateTraffic(dt)
        updateCombatTimers(dt)
        updateHitSceneryProps(dt)
        updateCrossingObstacles(dt)

        // Track peak speed after all speed modifiers this frame (throttle, NOS, bump boosts)
        if (playerBiker.speed > playerBiker.peakSpeedReached) {
            playerBiker.peakSpeedReached = playerBiker.speed
        if (playerBiker.speed > playerBiker.topSpeedReached) {
            playerBiker.topSpeedReached = playerBiker.speed
        }
        }

        val finalWipeoutSettled = playerBiker.combatAction != CombatAction.WIPEOUT || playerBiker.wipeoutTimer <= 1.65f
        if (dnfReason == null && playerBiker.bikeHealth <= 0f && finalWipeoutSettled && !playerBiker.finished && playerBiker.finishRank == 0) {
            dnfReason = "BIKE WRECKED"
            _raceFinished.value = true
            return
        }

        val police = opponentBikers.find { it.isPolice }
        if (police != null && police.combatAction != CombatAction.WIPEOUT) {
            val dz = police.z - playerBiker.z
            val absDz = abs(dz)
            val prox = (1f - (absDz / 950f)).coerceIn(0f, 1f)
            soundEngine.isPoliceNear = absDz < 600f
            soundEngine.policeProximity = prox * prox
            // Positive closing speed raises pitch (approaching); negative drops pitch (receding)
            val closingSpeed = if (dz >= 0f) (playerBiker.speed - police.speed) else (police.speed - playerBiker.speed)
            soundEngine.policeDopplerRatio = (1f + (closingSpeed / 420f)).coerceIn(0.86f, 1.16f)
        } else {
            soundEngine.isPoliceNear = false
            soundEngine.policeProximity = 0f
            soundEngine.policeDopplerRatio = 1f
        }

        findTargetOpponent()
        updateRankings()

        if (!playerBiker.finished && playerBiker.z >= trackLengthZ) {
            if (playerBiker.combatAction == CombatAction.WIPEOUT) {
                playerBiker.wipeoutTimer = 0f
                playerBiker.wipeoutReason = null
                playerBiker.wipeoutBikeSlideX = 0f
                playerBiker.wipeoutBikeHeight = 0f
                playerBiker.wipeoutBikeRollDeg = 0f
                playerBiker.wipeoutBikePitchDeg = 0f
                playerBiker.wipeoutRiderOffsetX = 0f
                playerBiker.wipeoutRiderOffsetZ = 0f
                playerBiker.wipeoutRiderHeight = 0f
                playerBiker.wipeoutFlingOffsetX = 0f
                playerBiker.wipeoutFlingVelX = 0f
                playerBiker.wipeoutFlingHeight = 0f
                playerBiker.wipeoutFlingVelY = 0f
                playerBiker.wipeoutTumbleDeg = 0f
                playerBiker.wipeoutRiderSquashY = 1f
                playerBiker.wipeoutStandProgress = 0f
                resetRagdollPose(playerBiker)
            }
            playerBiker.combatAction = CombatAction.NONE
            playerBiker.combatTimer = 0f
            playerBiker.isRemounting = false
            playerBiker.remountProgress = 0f
            playerBiker.isNitroActive = false
            playerBiker.finished = true
            playerBiker.isBraking = playerBiker.speed > 1.5f
            playerBiker.finishTimeSec = raceTimeSec
            assignFinishRank(playerBiker)
            playerBiker.finishAnimTimer = 0f
            finishCelebrationTimer = 2.85f
            updateRankings()
        }

        if (finishCelebrationTimer > 0f) {
            finishCelebrationTimer -= dt
            val stoppedAndCelebrated = playerBiker.speed <= 0.5f && playerBiker.finishAnimTimer >= 1.50f
            if (stoppedAndCelebrated || finishCelebrationTimer <= 0f) {
                updateRankings()
                _raceFinished.value = true
                dispose()
            }
        }
    }

    private fun updatePlayerBiker(dt: Float) {
        val b = playerBiker

        if (b.finished) {
            b.finishAnimTimer += dt
            b.isNitroActive = false
            b.isAccelerating = false
            b.offRoadSlipRisk = max(0f, b.offRoadSlipRisk - 4f * dt)
            b.deepLean = max(0f, b.deepLean - 5f * dt)
            b.driftAmount = max(0f, b.driftAmount - 6f * dt)
            b.staggerDir *= (1f - dt * 6f).coerceIn(0f, 1f)
            b.prevX = b.x

            // Rapid automatic braking to a complete stop (0 KM/H) while holding finish celebration pose
            b.speed = max(0f, b.speed - 205f * dt)
            b.isBraking = b.speed > 1.5f
            b.wheelieAmount = 0f
            b.brakeDiveAmount = 0f
            b.aeroTuckAmount = 0f
            b.jumpCooldown = 0f

            val targetFootPlant = if (b.speed < 2.0f) 1f else (1f - ((b.speed - 2.0f) / 18f)).coerceIn(0f, 1f)
            b.leftFootPlant = if (targetFootPlant < b.leftFootPlant) {
                max(targetFootPlant, b.leftFootPlant - dt * 4.8f)
            } else {
                min(targetFootPlant, b.leftFootPlant + dt * 6.5f)
            }

            val safeX = b.x.coerceIn(-0.68f, 0.68f)
            b.x += (safeX - b.x) * min(1f, dt * 3.5f)
            val targetStopLean = if (b.speed < 2.0f) -b.leftFootPlant * 0.06f else 0f
            b.lean += (targetStopLean - b.lean) * min(1f, dt * 7f)

            val dist = (b.speed / 3.6f) * dt * 15f
            val maxRunoffZ = (segments.size - 1) * TrackGenerator.SEGMENT_LENGTH - 30f
            b.z = min(maxRunoffZ, b.z + dist)

            val speedRatio = (b.speed / b.maxSpeed).coerceIn(0f, 1.3f)
            if (b.speed > 0.5f) {
                b.wheelPhase = (b.wheelPhase + dist * 0.08f) % 100f
            }
            b.suspensionBounce = sin(raceTimeSec * (7.5f + speedRatio * 8.5f)) * (0.20f + speedRatio * 0.65f)
            b.inPuddleSpray = max(0f, b.inPuddleSpray - dt * 5f)
            b.inPuddleTimer = max(0f, b.inPuddleTimer - dt)
            b.puddleTurnExposure = 0f
            return
        }

        if (b.combatAction == CombatAction.WIPEOUT) {
            updateWipeoutPhysics(b, dt, isPlayer = true)
            return
        }
        b.prevX = b.x

        val isRemounting = b.combatAction == CombatAction.REMOUNTING
        val activeThrottle = !isRemounting && effectiveThrottleInput
        val activeBrake = !isRemounting && effectiveBrakeInput
        val activeNitro = !isRemounting && effectiveNitroInput
        val activeSteer = if (isRemounting) 0f else effectiveSteerInput

        val nitroDrainRate = (38f - nitroSteps * 4.5f).coerceAtLeast(18f)
        val nitroRechargeRate = 3.2f + nitroSteps * 1.4f
        val nitroBoostMult = 1.18f + nitroSteps * 0.025f
        val nitroEngageRatio = if (b.isNitroActive) 0.75f else 0.85f
        val canNitro = b.speed >= b.maxSpeed * nitroEngageRatio
        // Toggle-style nitro: drop the latch when the tank is empty so it does not re-fire on recharge
        if (activeNitro && b.nitroFuel <= 0f) nitroInput = false
        if (activeNitro && !activeBrake && b.nitroFuel > 0f && canNitro) {
            b.isNitroActive = true
            b.nitroFuel = max(0f, b.nitroFuel - nitroDrainRate * dt)
            if (b.nitroFuel <= 0f) nitroInput = false
            if (Random.nextFloat() < 0.2f) soundEngine.playNitro()
        } else {
            b.isNitroActive = false
            b.nitroFuel = min(100f, b.nitroFuel + nitroRechargeRate * dt)
        }

        val effectiveMaxSpeed = if (b.isNitroActive) b.maxSpeed * nitroBoostMult else b.maxSpeed

        // Detect off-road shoulder & small grass/wildflower clumps (non-fatal slip + surface rolling drag, never permanent stall)
        val centerSegIdx = ((b.z / TrackGenerator.SEGMENT_LENGTH).toInt()).coerceIn(0, segments.size - 1)
        val seg = segments[centerSegIdx]
        val isGroundedOnRoad = b.airborneHeight <= 0.05f
        val inPuddle = isGroundedOnRoad && seg.puddles.any { puddle ->
            abs(b.x - puddle.offsetX) < puddle.widthRatio * 0.8f
        }
        var touchingSmallPlant = false
        for (sIdx in (centerSegIdx - 1).coerceAtLeast(0)..(centerSegIdx + 1).coerceAtMost(segments.size - 1)) {
            val checkSeg = segments[sIdx]
            if (abs(b.z - checkSeg.worldZ) < 40f) {
                for (prop in checkSeg.props) {
                    if (prop.type == SceneryType.GRASS_TUFT || prop.type == SceneryType.WILDFLOWERS) {
                        if (abs(b.x - prop.offsetX) < 0.24f * prop.scaleVar.coerceIn(0.8f, 1.4f)) {
                            touchingSmallPlant = true
                            break
                        }
                    }
                }
            }
            if (touchingSmallPlant) break
        }

        val isOffRoad = abs(b.x) > 1.06f
        b.isOnGrassOrPlant = isOffRoad || touchingSmallPlant

        val offRoadCap = (effectiveMaxSpeed * (0.58f + gripSteps * 0.045f)).coerceAtLeast(95f)
        val plantCap = (effectiveMaxSpeed * (0.82f + gripSteps * 0.03f)).coerceAtLeast(130f)
        val surfaceMaxSpeed = when {
            isOffRoad -> offRoadCap
            touchingSmallPlant -> plantCap
            else -> effectiveMaxSpeed
        }
        val surfaceAccelMult = when {
            isOffRoad -> (0.72f + gripSteps * 0.05f).coerceAtMost(0.94f)
            touchingSmallPlant -> 0.88f
            else -> 1.0f
        }

        // Handbrake drift: brake + steer at speed keeps momentum while turning tighter
        val isDrifting = activeBrake && !isOffRoad && b.speed > 55f && abs(activeSteer) > 0.25f &&
            b.combatAction == CombatAction.NONE
        b.driftAmount += ((if (isDrifting) 1f else 0f) - b.driftAmount) * min(1f, dt * 8f)

        if (activeBrake) {
            val brakeDecel = if (isDrifting) playerBrakeDecel * 0.35f else playerBrakeDecel
            b.speed = max(0f, b.speed - brakeDecel * dt)
        } else if (activeThrottle || b.isNitroActive) {
            val torqueMult = if (b.speed < b.maxSpeed * 0.55f) {
                1.12f + gearboxSteps * 0.055f
            } else {
                0.88f + gearboxSteps * 0.025f
            }
            val nitroAccelBoost = if (b.isNitroActive) playerNitroAccelMult else 1.0f
            if (b.speed < surfaceMaxSpeed) {
                b.speed = min(surfaceMaxSpeed, b.speed + b.accel * torqueMult * nitroAccelBoost * surfaceAccelMult * dt)
            } else {
                val excessDrag = if (isOffRoad) 46f + (b.speed - surfaceMaxSpeed) * 0.90f else 24f
                b.speed = max(surfaceMaxSpeed, b.speed - excessDrag * dt)
            }
        } else {
            val coastDrag = when {
                isOffRoad -> 42f
                touchingSmallPlant -> 32f
                else -> 24f
            }
            b.speed = max(0f, b.speed - coastDrag * dt)
        }
        if (isOffRoad && b.speed > 30f) {
            cameraShake = max(cameraShake, 0.14f)
        } else if (touchingSmallPlant && b.speed > 30f) {
            cameraShake = max(cameraShake, 0.11f)
        }

        b.isBraking = activeBrake && b.speed > 2f
        b.isAccelerating = !activeBrake && (activeThrottle || b.isNitroActive) && b.speed in 3f..(b.maxSpeed * 0.58f)
        b.jumpCooldown = max(0f, b.jumpCooldown - dt)

        val wantWheelie = !activeBrake &&
            b.combatAction == CombatAction.NONE &&
            b.airborneHeight <= 0.02f &&
            !b.isOnGrassOrPlant &&
            abs(b.lean) < 0.30f &&
            ((activeThrottle && b.speed in 10f..98f) || (b.isNitroActive && b.speed < b.maxSpeed * 0.84f))
        b.wheelieAmount = if (wantWheelie) min(1f, b.wheelieAmount + dt * 4.4f) else max(0f, b.wheelieAmount - dt * 5.2f)

        val wantBrakeDive = b.isBraking && b.speed > 20f && b.combatAction == CombatAction.NONE && b.airborneHeight <= 0.02f
        b.brakeDiveAmount = if (wantBrakeDive) min(1f, b.brakeDiveAmount + dt * 6.0f) else max(0f, b.brakeDiveAmount - dt * 6.5f)

        val wantAeroTuck = !activeBrake &&
            b.combatAction == CombatAction.NONE &&
            b.airborneHeight <= 0.02f &&
            abs(b.lean) < 0.28f &&
            b.wheelieAmount < 0.30f &&
            (b.isNitroActive || b.speed > b.maxSpeed * 0.72f)
        b.aeroTuckAmount = if (wantAeroTuck) min(1f, b.aeroTuckAmount + dt * 3.8f) else max(0f, b.aeroTuckAmount - dt * 6.0f)

        // Smooth 0 KM/H left-foot ground plant & lift onto footpeg as bike starts rolling
        val targetFootPlant = if (b.speed < 2.0f) {
            1f
        } else {
            (1f - ((b.speed - 2.0f) / 18f)).coerceIn(0f, 1f)
        }
        b.leftFootPlant = if (targetFootPlant < b.leftFootPlant) {
            max(targetFootPlant, b.leftFootPlant - dt * 4.2f)
        } else {
            min(targetFootPlant, b.leftFootPlant + dt * 5.5f)
        }

        val steerSpeedScale = when {
            b.speed >= 1.5f -> (0.38f + 0.62f * (b.speed / b.maxSpeed).coerceIn(0f, 1.15f))
            activeThrottle -> 0.28f
            else -> 0f
        }
        val deepLeanTurnBonus = 1f + b.deepLean * 0.24f
        val trailBrakeTurnBonus = when {
            isDrifting -> 1.55f
            b.isBraking && b.speed > 30f && abs(activeSteer) > 0.25f -> 1.18f
            else -> 1.0f
        }
        val puddleGrip = if (inPuddle) 0.55f else 1f
        b.x += activeSteer * steerSpeedScale * playerBaseHandling * puddleGrip * deepLeanTurnBonus * trailBrakeTurnBonus * dt
        if (b.combatAction == CombatAction.HIT_STAGGER || b.bumpWobbleTimer > 0f || abs(b.staggerDir) > 0.12f) {
            b.x += b.staggerDir * 0.20f * dt
        }
        b.x = b.x.coerceIn(-2.05f, 2.05f)

        // Loose-surface grass / small-plant tire slip: damped by upgraded racing tires
        if (b.isOnGrassOrPlant && b.speed > 24f && b.combatAction != CombatAction.REMOUNTING) {
            val turnSharpness = max(abs(activeSteer), abs(b.lean) * 0.85f)
            val speedRatioSlip = (b.speed / b.maxSpeed).coerceIn(0.25f, 1.25f)
            val baseGrassSlip = if (touchingSmallPlant) 0.62f else 0.38f
            val gripSlipDamp = (1f - gripSteps * 0.12f).coerceIn(0.50f, 1f)
            val targetSlip = ((baseGrassSlip + turnSharpness * 0.44f * speedRatioSlip) * gripSlipDamp).coerceIn(0.22f, 0.96f)
            b.offRoadSlipRisk += (targetSlip - b.offRoadSlipRisk) * min(1f, dt * 6.0f)

            if (b.offRoadSlipRisk > 0.18f) {
                cameraShake = max(cameraShake, 0.14f + b.offRoadSlipRisk * 0.22f)
                b.x = (b.x + sin(raceTimeSec * 17f) * 0.14f * b.offRoadSlipRisk * dt).coerceIn(-2.05f, 2.05f)
            }
        } else {
            b.offRoadSlipRisk = max(0f, b.offRoadSlipRisk - 3.0f * dt)
        }

        // Progressive sharp-turn deep-lean animation when holding Left/Right continuously (~0.22s+) above 36 km/h
        if (b.speed > 36f && abs(activeSteer) > 0.35f && b.combatAction == CombatAction.NONE) {
            val steerSign = if (activeSteer > 0f) 1f else -1f
            if (steerSign == b.turnHoldDir) {
                b.turnHoldTimer += dt
            } else {
                b.turnHoldDir = steerSign
                b.turnHoldTimer = dt
            }
            val targetDeep = ((b.turnHoldTimer - 0.22f) / 0.24f).coerceIn(0f, 1f)
            b.deepLean += (targetDeep - b.deepLean) * min(1f, dt * 7.2f)
        } else {
            b.turnHoldTimer = max(0f, b.turnHoldTimer - dt * 3.5f)
            if (b.turnHoldTimer <= 0.02f) b.turnHoldDir = 0f
            b.deepLean = max(0f, b.deepLean - dt * 5.2f)
        }

        // Smooth banking lean + fishtail slip oscillation + puddle hydroplane wobble + stagger decay
        val slipWobble = if (b.offRoadSlipRisk > 0.18f) {
            sin(raceTimeSec * 38f) * 0.34f * b.offRoadSlipRisk
        } else 0f
        val puddleWobble = if (b.inPuddleTimer > 0f && b.speed > 25f) {
            sin(raceTimeSec * 34f) * 0.28f * (b.inPuddleTimer / 0.28f).coerceIn(0.35f, 1f)
        } else 0f
        val driftWobble = if (b.driftAmount > 0.05f) {
            sin(raceTimeSec * 26f) * 0.08f * b.driftAmount
        } else 0f
        val targetLean = if (b.speed < 1.5f && b.leftFootPlant > 0.5f) {
            -b.leftFootPlant * 0.06f
        } else {
            val steerDamp = if (b.combatAction == CombatAction.HIT_STAGGER || b.bumpWobbleTimer > 0f) 0.55f else 1f
            val leanDrive = activeSteer * steerDamp * (0.90f + b.deepLean * 0.30f + b.driftAmount * 0.35f)
            (leanDrive + b.staggerDir * 0.68f + slipWobble + puddleWobble + driftWobble).coerceIn(-1.25f, 1.25f)
        }
        val leanResponse = 8.5f + handlingSteps * 1.25f
        b.lean += (targetLean - b.lean) * min(1f, leanResponse * dt)
        b.staggerDir *= (1f - dt * 5.8f).coerceIn(0f, 1f)

        val speedRatio = (b.speed / b.maxSpeed).coerceIn(0f, 1.3f)
        b.x -= seg.curve * speedRatio.pow(1.65f) * (playerCurveGripCoeff * 1.48f) * dt
        skyParallaxOffset += seg.curve * speedRatio * dt * 0.085f

        val distanceTraveled = (b.speed / 3.6f) * dt * 15f
        b.z += distanceTraveled

        // Wheel phase & gentle organic suspension travel damped by Handling/Suspension upgrades
        b.wheelPhase = (b.wheelPhase + distanceTraveled * 0.08f) % 100f
        b.suspensionBounce = sin(raceTimeSec * (7.5f + speedRatio * 8.5f)) * (0.28f + speedRatio * 0.92f) * playerSuspDamp

        // Hill-crest airborne wheelie/jump at high speed (3-segment curvature catches C1 smoothBell crests)
        val segMinus3 = segments.getOrNull(centerSegIdx - 3)
        val segPlus3 = segments.getOrNull(centerSegIdx + 3)
        if (b.airborneHeight <= 0.001f && b.jumpCooldown <= 0f && segMinus3 != null && segPlus3 != null && b.speed > 115f) {
            val prevSlope3 = seg.elevation - segMinus3.elevation
            val nextSlope3 = segPlus3.elevation - seg.elevation
            if (prevSlope3 > 16f && nextSlope3 < -16f) {
                val speedBoost = ((b.speed - 115f) / 85f).coerceIn(0.65f, 1.45f)
                b.airborneVelY = (2.15f + speedBoost * 1.15f) * (if (b.isNitroActive) 1.18f else 1f)
                b.airborneGravity = 6.8f
                b.jumpCooldown = 1.6f
            }
        }
        if (b.airborneHeight > 0f || b.airborneVelY > 0f) {
            updateBikerAirborne(b, dt, isPlayer = true)
        }

        // Check puddle splash (only when tires are actually touching road surface, NEVER mid-jump)
        val isGroundedNow = b.airborneHeight <= 0.05f
        if (isGroundedNow && inPuddle && b.speed > 55f) {
            b.inPuddleSpray = min(1f, b.inPuddleSpray + dt * 6f)
        } else {
            val decayRate = if (isGroundedNow) 4f else 9f
            b.inPuddleSpray = max(0f, b.inPuddleSpray - dt * decayRate)
        }

        // Realistic water puddle physics: straight = hydroplane wobble + mild drag; turning at speed = slip-out forward tumble
        updateBikerPuddlePhysics(b, seg, dt, activeSteer, isPlayer = true)
        if (b.combatAction == CombatAction.WIPEOUT) return

        checkBikerTrafficCollision(b, isPlayer = true)
        checkSceneryCollision(b, isPlayer = true)
    }

    private fun updateBikerAirborne(b: Biker, dt: Float, isPlayer: Boolean) {
        b.airborneHeight += b.airborneVelY * dt
        b.airborneVelY -= b.airborneGravity * dt
        if (b.airborneHeight <= 0f) {
            b.airborneHeight = 0f
            b.airborneVelY = 0f
            b.airborneGravity = 6.8f
            if (isPlayer) cameraShake = max(cameraShake, 0.16f)
        }
    }

    private fun updateBikerPuddlePhysics(
        b: Biker,
        seg: RoadSegment,
        dt: Float,
        steerMagInput: Float,
        isPlayer: Boolean
    ) {
        if (b.puddleSlipCooldown > 0f) {
            b.puddleSlipCooldown = max(0f, b.puddleSlipCooldown - dt)
        }

        // Jumping cleanly over a puddle must NEVER trigger water splash, hydroplane drag, wobble, or slip-out.
        if (b.airborneHeight > 0.05f) {
            b.inPuddleTimer = max(0f, b.inPuddleTimer - dt * 5f)
            b.inPuddleSpray = max(0f, b.inPuddleSpray - dt * 9f)
            b.puddleTurnExposure = max(0f, b.puddleTurnExposure - dt * 3f)
            return
        }

        val inPuddle = seg.puddles.any { puddle ->
            abs(b.x - puddle.offsetX) < puddle.widthRatio * 0.8f
        }

        if (inPuddle && b.speed > 18f) {
            val enteringPuddle = b.inPuddleTimer <= 0.02f
            b.inPuddleTimer = 0.28f
            b.inPuddleSpray = min(1f, b.inPuddleSpray + dt * 6f)

            if (enteringPuddle && b.speed > 55f && (isPlayer || abs(b.z - playerBiker.z) < 360f)) {
                if (raceTimeSec - lastPuddleSkidSoundSec > 0.45f) {
                    lastPuddleSkidSoundSec = raceTimeSec
                    soundEngine.playTireScreech()
                }
            }

            if (b.combatAction == CombatAction.REMOUNTING) return

            val isHardTurning = abs(steerMagInput) >= 0.45f || abs(b.lean) >= 0.48f
            if (isHardTurning && b.speed > 75f) {
                // Sustained hard turning/leaning in a puddle at speed: accumulate exposure, only slip out after threshold
                b.puddleTurnExposure += dt
                val slipDir = if (b.lean >= 0f) 1f else -1f
                b.x = (b.x + slipDir * 0.28f * dt).coerceIn(-2.05f, 2.05f)
                b.bumpWobbleTimer = max(b.bumpWobbleTimer, 0.24f)
                // Gentle hydroplane speed drag (~6-8% over a crossing)
                b.speed = max(0f, b.speed * (1f - 0.19f * dt))
                if (isPlayer) {
                    cameraShake = max(cameraShake, 0.22f)
                }

                val slipOutThreshold = if (isPlayer) 0.56f + gripSteps * 0.07f else 0.64f
                if (b.puddleTurnExposure >= slipOutThreshold && b.puddleSlipCooldown <= 0f) {
                    b.puddleSlipCooldown = if (isPlayer) 3.5f else 6.0f
                    b.puddleTurnExposure = 0f
                    if (isPlayer || abs(b.z - playerBiker.z) < 420f) {
                        soundEngine.playTireScreech()
                    }
                    triggerWipeout(
                        biker = b,
                        isPlayer = isPlayer,
                        reason = "TERGELINCIR DI GENANGAN AIR!",
                        impactX = b.x - slipDir * 0.22f,
                        attackerName = "Puddle",
                        isHeavyCollision = false,
                        preImpactSpeed = b.speed,
                        crashType = CrashType.ENDO
                    )
                    return
                }
            } else {
                // Going straight or mild correction in a puddle: NEVER wipe out — hydroplane wobble + splash + ~6-8% drag
                b.puddleTurnExposure = max(0f, b.puddleTurnExposure - dt * 2.5f)
                val wobbleWave = sin(raceTimeSec * 28f + b.id.hashCode())
                b.x = (b.x + wobbleWave * 0.22f * dt).coerceIn(-2.05f, 2.05f)
                b.bumpWobbleTimer = max(b.bumpWobbleTimer, 0.20f)
                // Gentle ~7% speed drag over a typical ~0.35s puddle crossing
                b.speed = max(0f, b.speed * (1f - 0.20f * dt))
                if (isPlayer && b.speed > 35f) {
                    cameraShake = max(cameraShake, 0.14f)
                }
            }
        } else {
            b.inPuddleTimer = max(0f, b.inPuddleTimer - dt)
            b.inPuddleSpray = max(0f, b.inPuddleSpray - dt * 4f)
            b.puddleTurnExposure = max(0f, b.puddleTurnExposure - dt * 2.5f)
        }
    }

    private fun updateOpponents(dt: Float) {
        val playerZ = playerBiker.z
        aiTickFrameCounter++

        for (i in opponentBikers.indices) {
            val op = opponentBikers[i]

            if (aiTauntCooldowns[i] > 0f) aiTauntCooldowns[i] = max(0f, aiTauntCooldowns[i] - dt)
            if (op.tauntTimer > 0f) {
                op.tauntTimer = max(0f, op.tauntTimer - dt)
                if (op.tauntTimer <= 0f) op.speechTaunt = null
            }

            if (op.finished) {
                op.finishAnimTimer += dt
                op.prevX = op.x
                op.isAccelerating = false
                op.isNitroActive = false
                op.staggerDir *= (1f - dt * 6f).coerceIn(0f, 1f)

                op.speed = max(0f, op.speed - 195f * dt)
                op.isBraking = op.speed > 1.5f

                val targetStopFoot = if (op.speed < 2.0f) 1f else (1f - ((op.speed - 2.0f) / 18f)).coerceIn(0f, 1f)
                op.leftFootPlant = if (targetStopFoot < op.leftFootPlant) {
                    max(targetStopFoot, op.leftFootPlant - dt * 4.8f)
                } else {
                    min(targetStopFoot, op.leftFootPlant + dt * 6.5f)
                }

                val parkSlotX = when ((op.finishRank.coerceAtLeast(1) - 1) % 6) {
                    0 -> -0.78f
                    1 -> -0.46f
                    2 -> -0.14f
                    3 -> 0.14f
                    4 -> 0.46f
                    else -> 0.78f
                }
                if (op.speed > 2.5f) {
                    op.x += (parkSlotX - op.x) * min(1f, dt * 2.4f)
                    if (abs(op.z - playerBiker.z) < 60f && abs(op.x - playerBiker.x) < 0.28f) {
                        val push = if (op.x >= playerBiker.x) 0.55f else -0.55f
                        op.x = (op.x + push * dt).coerceIn(-0.76f, 0.76f)
                    }
                }
                val targetStopLean = if (op.speed < 2.0f) -op.leftFootPlant * 0.06f else 0f
                op.lean += (targetStopLean - op.lean) * min(1f, dt * 6f)

                val dist = (op.speed / 3.6f) * dt * 15f
                val maxRunoffZ = (segments.size - 1) * TrackGenerator.SEGMENT_LENGTH - 30f
                op.z = min(maxRunoffZ, op.z + dist)
                if (op.speed > 0.5f) {
                    op.wheelPhase = (op.wheelPhase + dist * 0.08f) % 100f
                }
                val opSpeedRatio = (op.speed / op.maxSpeed).coerceIn(0f, 1.2f)
                op.suspensionBounce = sin(raceTimeSec * 9f + op.id.hashCode()) * (0.18f + opSpeedRatio * 0.48f)
                op.inPuddleSpray = max(0f, op.inPuddleSpray - dt * 5f)
                op.inPuddleTimer = max(0f, op.inPuddleTimer - dt)
                op.puddleTurnExposure = 0f
                continue
            }

            if (op.combatAction == CombatAction.WIPEOUT) {
                updateWipeoutPhysics(op, dt, isPlayer = false)
                continue
            }
            op.prevX = op.x

            if (op.staggerTimer > 0f) {
                op.staggerTimer = max(0f, op.staggerTimer - dt)
            }
            if (op.aiAttackCooldown > 0f) {
                op.aiAttackCooldown = max(0f, op.aiAttackCooldown - dt)
            }
            if (op.pendingAttackTargetId != null) {
                if (op.combatAction == CombatAction.HIT_STAGGER || op.combatAction == CombatAction.REMOUNTING) {
                    op.pendingAttackTargetId = null
                    op.pendingAttackStrikeDelay = 0f
                } else {
                    op.pendingAttackStrikeDelay -= dt
                    if (op.pendingAttackStrikeDelay <= 0f) {
                        resolvePendingAiAttack(op)
                    }
                }
            }

            val prevX = op.x
            val difficulty = themeDifficulty(theme)
            val paceJitter = 0.985f + 0.025f * sin(raceTimeSec * 0.65f + i * 1.37f)
            var targetSpeed = if (op.isPolice) {
                op.maxSpeed * 0.94f
            } else {
                playerBiker.maxSpeed * aiPaceFactor(i, opponentBikers.size) * difficulty * paceJitter
            }

            // Road Rash brawl pace-matching: rivals within close range of the player match speed slightly to trade blows
            if (!op.isPolice &&
                !playerBiker.finished &&
                playerBiker.combatAction != CombatAction.WIPEOUT &&
                playerBiker.combatAction != CombatAction.REMOUNTING &&
                playerBiker.speed > 70f &&
                abs(op.z - playerZ) < 155f &&
                abs(op.maxSpeed - playerBiker.speed) < 32f
            ) {
                val duelSpeed = (playerBiker.speed + 3f).coerceIn(op.maxSpeed * 0.88f, op.maxSpeed * 1.04f)
                targetSpeed = targetSpeed * 0.45f + duelSpeed * 0.55f
            }

            if (op.z > playerZ + 900f) {
                targetSpeed *= 0.93f
            }
            if (!op.isPolice && op.z < playerZ - 700f) {
                targetSpeed *= 1.05f
            } else if (op.isPolice && abs(op.z - playerZ) < 520f) {
                targetSpeed *= 1.05f
                op.weapon = WeaponType.BATON
                if (playerBiker.combatAction == CombatAction.WIPEOUT &&
                    !playerBiker.finished &&
                    !_raceFinished.value &&
                    op.combatAction != CombatAction.WIPEOUT &&
                    abs(op.z - playerZ) < 42f &&
                    abs(op.x - playerBiker.x) < 0.78f
                ) {
                    op.speed = 0f
                    op.isBraking = true
                    isBusted = true
                    dnfReason = "BUSTED"
                    playerBiker.finished = true
                    playerBiker.finishTimeSec = raceTimeSec
                    playerBiker.finishRank = opponentBikers.count { !it.isPolice } + 1
                    _raceFinished.value = true
                }
            }
            if (op.staggerTimer > 0f) {
                targetSpeed *= 0.92f
            }
            if (!op.isPolice) {
                if (aiBurstTimer[i] > 0f) aiBurstTimer[i] = max(0f, aiBurstTimer[i] - dt)
                if (aiBurstCooldown[i] > 0f) aiBurstCooldown[i] = max(0f, aiBurstCooldown[i] - dt)
                if (op.z < playerZ - 650f && aiBurstCooldown[i] <= 0f) {
                    aiBurstTimer[i] = 1.6f
                    aiBurstCooldown[i] = 7f
                }
                if (aiBurstTimer[i] > 0f) {
                    targetSpeed *= 1.12f
                    op.isNitroActive = true
                }
            }
            if (op.isPolice && op.z >= trackLengthZ + 360f) {
                targetSpeed = 0f
            }

            if (op.speed < targetSpeed) {
                op.speed = min(targetSpeed, op.speed + op.accel * dt)
                op.isAccelerating = op.speed in 4f..(targetSpeed * 0.62f)
                op.isBraking = false
            } else {
                val decelRate = if (op.isPolice && targetSpeed == 0f) 180f else 28f
                op.speed = max(targetSpeed, op.speed - decelRate * dt)
                op.isAccelerating = false
                op.isBraking = op.isPolice && targetSpeed == 0f && op.speed > 1.5f
            }

            // Forward lookahead to weave around slower traffic & dodge oncoming vehicles cleanly (zero-alloc, staggered for distant pack)
            var threatCar: TrafficVehicle? = null
            var minThreatDist = Float.MAX_VALUE
            val runFullLookahead = op.isPolice || abs(op.z - playerZ) <= 1500f || ((i + aiTickFrameCounter) and 1) == 0
            if (runFullLookahead) {
                for (cIdx in traffic.indices) {
                    val car = traffic[cIdx]
                    val dzCar = car.z - op.z
                    val maxLookahead = if (car.isOncoming) 360f else 195f
                    if (dzCar in 22f..maxLookahead && abs(car.x - op.x) < 0.44f && dzCar < minThreatDist) {
                        minThreatDist = dzCar
                        threatCar = car
                    }
                }
            }

            // Find closest active competitor (player OR fellow AI/police rider) for overtaking & side-by-side combat
            var nearestRival: Biker? = null
            var minRivalScore = Float.MAX_VALUE
            if (!playerBiker.finished &&
                playerBiker.combatAction != CombatAction.WIPEOUT &&
                playerBiker.combatAction != CombatAction.REMOUNTING
            ) {
                val dzP = abs(playerBiker.z - op.z)
                if (dzP < 260f) {
                    minRivalScore = dzP * 0.78f + abs(playerBiker.x - op.x) * 200f
                    nearestRival = playerBiker
                }
            }
            for (j in opponentBikers.indices) {
                if (j == i) continue
                val other = opponentBikers[j]
                if (other.finished ||
                    other.combatAction == CombatAction.WIPEOUT ||
                    other.combatAction == CombatAction.REMOUNTING
                ) continue
                val dzO = abs(other.z - op.z)
                if (dzO < 260f) {
                    val score = dzO + abs(other.x - op.x) * 230f
                    if (score < minRivalScore) {
                        minRivalScore = score
                        nearestRival = other
                    }
                }
            }

            val isStaggered = op.combatAction == CombatAction.HIT_STAGGER || abs(op.staggerDir) > 0.16f
            val isBumped = op.bumpWobbleTimer > 0f
            if (isStaggered || isBumped) {
                // Controlled lateral knock-drift and wobble when bumped or struck
                op.x += op.staggerDir * 0.34f * dt
            }

            if (op.combatAction != CombatAction.HIT_STAGGER && !isBumped) {
                if (threatCar != null) {
                    val avoidDir = when {
                        threatCar.isOncoming -> if (op.x <= threatCar.x + 0.20f) -1f else 1f
                        threatCar.x > 0.18f -> -1f
                        threatCar.x < -0.18f -> 1f
                        op.x <= threatCar.x -> -1f
                        else -> 1f
                    }
                    val dodgeRate = if (threatCar.isOncoming) 1.35f else 1.05f
                    op.x += avoidDir * dodgeRate * dt
                } else if (op.combatAction == CombatAction.NONE && nearestRival != null) {
                    val archetype = rivalArchetypeFor(op.id)
                    val rangeScale = if (archetype == RivalArchetype.AGGRESSIVE) 1.25f else 1f
                    val dz = nearestRival.z - op.z
                    val dx = nearestRival.x - op.x
                    val absDx = abs(dx)

                    if (dz in 16f..95f && absDx < 0.16f) {
                        // Overtake bike directly in front smoothly rather than abruptly shying away when side-by-side
                        val passDir = when {
                            op.x > 0.35f -> -1f
                            op.x < -0.35f -> 1f
                            op.x <= nearestRival.x -> -1f
                            else -> 1f
                        }
                        op.x += passDir * 0.84f * dt
                    } else if (dz in (-22f * rangeScale)..(40f * rangeScale) && absDx in 0.155f..(0.34f * rangeScale) && abs(op.speed - nearestRival.speed) < 55f) {
                        // Visible side-by-side melee range: hold shoulder-to-shoulder & wind up telegraphed punch/kick
                        if (canAiInitiateAttack(op) && Random.nextFloat() < 0.055f) {
                            startAiAttack(op, nearestRival, i)
                            val cooldownScale = if (rivalArchetypeFor(op.id) == RivalArchetype.AGGRESSIVE) 0.8f else 1f
                            op.aiAttackCooldown = (1.35f + Random.nextFloat() * 0.95f) * cooldownScale
                        } else if (absDx > 0.25f) {
                            op.x += (if (dx > 0f) 0.42f else -0.42f) * dt
                        }
                    } else if (abs(dz) < 260f && absDx > 0.34f) {
                        val closeRate = if (op.isPolice) 0.96f else 0.78f
                        op.x += (if (dx > 0f) closeRate else -closeRate) * dt
                    }
                } else if (op.combatAction == CombatAction.NONE) {
                    val laneTarget = if (abs(op.id.hashCode()) % 2 == 0) -0.30f else -0.62f
                    op.x += (laneTarget - op.x) * 0.72f * dt
                }
            }

            val maxLateral = if (isStaggered || isBumped) 1.65f else 0.98f
            op.x = op.x.coerceIn(-maxLateral, maxLateral)
            val dxRate = ((op.x - prevX) / dt).coerceIn(-1.5f, 1.5f)
            val segIdx = ((op.z / TrackGenerator.SEGMENT_LENGTH).toInt()).coerceIn(0, segments.size - 1)
            val curveLean = (segments[segIdx].curve * 0.14f).coerceIn(-0.5f, 0.5f)
            val puddleWobble = if (op.inPuddleTimer > 0f && op.speed > 25f) {
                sin(raceTimeSec * 34f + op.id.hashCode()) * 0.24f * (op.inPuddleTimer / 0.28f).coerceIn(0.35f, 1f)
            } else 0f
            val targetLean = (dxRate * 0.55f + curveLean + op.staggerDir * 0.95f + puddleWobble).coerceIn(-1.25f, 1.25f)
            op.lean += (targetLean - op.lean) * 7f * dt
            op.staggerDir *= (1f - dt * 4.2f).coerceIn(0f, 1f)

            val distance = (op.speed / 3.6f) * dt * 15f
            val maxRunoffZ = (segments.size - 1) * TrackGenerator.SEGMENT_LENGTH - 30f
            op.z = min(maxRunoffZ, op.z + distance)
            if (op.airborneHeight > 0f || op.airborneVelY > 0f) {
                updateBikerAirborne(op, dt, isPlayer = false)
            }
            if (op.speed > 0.5f) {
                op.wheelPhase = (op.wheelPhase + distance * 0.08f) % 100f
            }
            op.suspensionBounce = sin(raceTimeSec * 9f + op.id.hashCode()) * 0.75f

            val targetOpFootPlant = if (op.speed < 2.0f) 1f else (1f - ((op.speed - 2.0f) / 18f)).coerceIn(0f, 1f)
            op.leftFootPlant = if (targetOpFootPlant < op.leftFootPlant) {
                max(targetOpFootPlant, op.leftFootPlant - dt * 4.2f)
            } else {
                min(targetOpFootPlant, op.leftFootPlant + dt * 5.5f)
            }

            updateBikerPuddlePhysics(op, segments[segIdx], dt, dxRate, isPlayer = false)
            if (op.combatAction == CombatAction.WIPEOUT) continue

            checkBikerTrafficCollision(op, isPlayer = false)
            checkSceneryCollision(op, isPlayer = false)

            if (!op.isPolice && op.z >= trackLengthZ && !op.finished) {
                op.finished = true
                op.isBraking = op.speed > 1.5f
                op.finishTimeSec = raceTimeSec
                assignFinishRank(op)
                op.finishAnimTimer = 0f
                op.combatAction = CombatAction.NONE
                op.combatTimer = 0f
                op.pendingAttackTargetId = null
                op.pendingAttackStrikeDelay = 0f
            }
        }
    }

    private fun updateTraffic(dt: Float) {
        val playerZ = playerBiker.z
        val recycleCutoffZ = trackLengthZ - 8500f
        val maxSafeZ = trackLengthZ - 600f

        for (i in traffic.indices) {
            val car = traffic[i]
            if (car.hazardTimer > 0f) {
                car.hazardTimer = max(0f, car.hazardTimer - dt)
            }
            if (car.overtakeCooldown > 0f) {
                car.overtakeCooldown = max(0f, car.overtakeCooldown - dt)
            }
            if (car.crashImpactTimer > 0f) {
                car.crashImpactTimer = max(0f, car.crashImpactTimer - dt)
            }
            if (carHornCooldowns[i] > 0f) {
                carHornCooldowns[i] = max(0f, carHornCooldowns[i] - dt)
            }
            if (carPlayerHitCooldowns[i] > 0f) {
                carPlayerHitCooldowns[i] = max(0f, carPlayerHitCooldowns[i] - dt)
            }

            val prevCarX = car.x
            val prevCarZ = car.z
            if (car.isCrashed) {
                car.speed = 0f
                car.isTrafficBraking = true
                car.turnSignalDir = 0
                car.targetLaneX = car.x
                car.isAbortingOvertake = false
                car.brakeDive += (0.38f - car.brakeDive) * min(1f, dt * 6f)
                car.steerYaw *= (1f - dt * 4f).coerceIn(0f, 1f)
                car.visualTurnYaw *= (1f - dt * 5f).coerceIn(0f, 1f)
                car.bodyRollDeg *= (1f - dt * 6f).coerceIn(0f, 1f)
                car.brakeSmokeTimer = max(0f, car.brakeSmokeTimer - dt)
                car.inPuddleSpray = max(0f, car.inPuddleSpray - dt * 4f)
                if (car.crashImpactTimer > 0.5f) {
                    val crashedSegIdx = ((car.z / TrackGenerator.SEGMENT_LENGTH).toInt()).coerceIn(0, segments.size - 1)
                    checkTrafficSpectatorCollision(car, crashedSegIdx)
                }
                continue
            }

            val travelSign = if (car.isOncoming) -1f else 1f
            val downedBlocker = blockingDownedBiker(car, travelSign)
            val downedAheadDz = if (downedBlocker != null) {
                (downedBlocker.z - car.z) * travelSign
            } else {
                Float.MAX_VALUE
            }
            val downedBlockingAhead = downedBlocker != null

            if (car.brakeStopTimer > 0f) {
                car.brakeStopTimer = max(0f, car.brakeStopTimer - dt)
                val decel = 340f * dt
                car.speed = when {
                    car.speed > 0f -> max(0f, car.speed - decel)
                    car.speed < 0f -> min(0f, car.speed + decel)
                    else -> 0f
                }
                val targetDive = if (abs(car.speed) > 4f) 1f else 0.35f
                car.brakeDive += (targetDive - car.brakeDive) * min(1f, dt * 10f)
                car.isTrafficBraking = true
                car.turnSignalDir = 0
                car.targetLaneX = car.x
                car.isAbortingOvertake = false
                car.steerYaw += (0f - car.steerYaw) * min(1f, dt * 6f)
            } else {
                val baseSpeedMag = abs(car.baseSpeed)
                val curSpeedMag = abs(car.speed)
                val passLaneX = if (car.isOncoming) -0.22f else 0.24f

                var aheadInCurLane: TrafficVehicle? = null
                var aheadCurDist = Float.MAX_VALUE
                var minOppThreatDist = Float.MAX_VALUE
                var hasHomeLaneBlocker = false
                var sideHomeBlockerSpeedMag = baseSpeedMag

                for (j in traffic.indices) {
                    if (j == i) continue
                    val other = traffic[j]
                    val relAhead = (other.z - car.z) * travelSign
                    if (other.isOncoming == car.isOncoming) {
                        if (relAhead > 0f && relAhead < 560f && abs(other.x - car.x) < 0.34f && relAhead < aheadCurDist) {
                            aheadCurDist = relAhead
                            aheadInCurLane = other
                        }
                        if (relAhead in -165f..210f && abs(other.x - car.homeLaneX) < 0.40f) {
                            hasHomeLaneBlocker = true
                            val spMag = abs(other.speed)
                            if (spMag < sideHomeBlockerSpeedMag) {
                                sideHomeBlockerSpeedMag = spMag
                            }
                        }
                    } else {
                        val lateralThreat = abs(other.x - car.x) < 0.60f || abs(other.x - passLaneX) < 0.46f
                        if (lateralThreat && relAhead in -160f..2200f && relAhead < minOppThreatDist) {
                            minOppThreatDist = relAhead
                        }
                    }
                }

                // Decide overtake initiation, defensive abort with brake-and-rejoin, or normal return to home lane
                val nearHomeLane = abs(car.x - car.homeLaneX) < 0.09f && abs(car.targetLaneX - car.homeLaneX) < 0.09f
                if (nearHomeLane) {
                    car.isAbortingOvertake = false
                    if (aheadInCurLane != null &&
                        aheadCurDist < 480f &&
                        (baseSpeedMag > abs(aheadInCurLane.speed) + 8f || abs(aheadInCurLane.speed) < 25f)
                    ) {
                        if (car.overtakeCooldown <= 0f && isPassingCorridorClear(car, i, passLaneX, travelSign)) {
                            car.targetLaneX = passLaneX
                        }
                    }
                } else {
                    val opposingDanger = minOppThreatDist < 1480f
                    if (opposingDanger) {
                        if (!hasHomeLaneBlocker) {
                            car.targetLaneX = car.homeLaneX
                            car.isAbortingOvertake = false
                            car.overtakeCooldown = 2.4f
                        } else {
                            // Abort overtake mid-maneuver: brake hard to drop behind the home-lane vehicle, then merge back
                            car.isAbortingOvertake = true
                            car.overtakeCooldown = 2.6f
                        }
                    } else if (!hasHomeLaneBlocker) {
                        car.targetLaneX = car.homeLaneX
                        car.isAbortingOvertake = false
                        car.overtakeCooldown = 1.6f
                    }
                }

                // Smooth lateral steering + directional turn signal (including aborting rejoin signal)
                val laneDiff = car.targetLaneX - car.x
                val steerStep = (if (car.isAbortingOvertake) 1.08f else 0.88f) * dt
                if (abs(laneDiff) <= steerStep) {
                    car.x = car.targetLaneX
                } else {
                    car.x += if (laneDiff > 0f) steerStep else -steerStep
                }
                val remDiff = car.targetLaneX - car.x
                car.turnSignalDir = when {
                    car.isAbortingOvertake -> if (car.homeLaneX > car.x) 1 else -1
                    remDiff > 0.035f -> 1
                    remDiff < -0.035f -> -1
                    else -> 0
                }
                val dxRate = ((car.x - prevCarX) / dt.coerceAtLeast(0.001f)).coerceIn(-1.4f, 1.4f)
                val speedYawScale = (abs(car.speed) / 65f).coerceIn(0f, 1f)
                val targetSteerYaw = ((dxRate * 0.72f + car.turnSignalDir * 0.14f) * speedYawScale).coerceIn(-0.95f, 0.95f)
                car.steerYaw += (targetSteerYaw - car.steerYaw) * min(1f, dt * 8.0f)

                // Re-evaluate vehicle ahead in current path
                var blockingCar: TrafficVehicle? = null
                var blockingDist = Float.MAX_VALUE
                for (j in traffic.indices) {
                    if (j == i) continue
                    val other = traffic[j]
                    if (other.isOncoming != car.isOncoming) continue
                    val relAhead = (other.z - car.z) * travelSign
                    if (relAhead > 0f && relAhead < 440f && abs(other.x - car.x) < 0.34f && relAhead < blockingDist) {
                        blockingDist = relAhead
                        blockingCar = other
                    }
                }

                // Condition A: Same-direction car detects player ahead in its lane -> horn + smooth emergency brake/stop
                val playerAheadDz = playerBiker.z - car.z
                val laneOverlapThreshold = trafficHalfWidth(car.type) + 0.14f
                val playerBlockingAhead = !car.isOncoming &&
                    !playerBiker.finished &&
                    playerAheadDz in 42f..520f &&
                    abs(playerBiker.x - car.x) < laneOverlapThreshold
                val stopGapZ = trafficHalfLengthZ(car.type) + 38f

                if (playerBlockingAhead) {
                    val closingSpeed = curSpeedMag - playerBiker.speed
                    val shouldHonk = (playerAheadDz in 95f..520f && closingSpeed > 5f) ||
                        (playerAheadDz < 240f && playerBiker.speed < 18f && curSpeedMag > 4f)
                    if (shouldHonk && carHornCooldowns[i] <= 0f) {
                        soundEngine.playCarHorn(durationSec = 0.95f, cooldownMs = 1350L)
                        if (closingSpeed > 32f && playerAheadDz < 320f) {
                            soundEngine.playTireScreech()
                        }
                        carHornCooldowns[i] = 2.6f
                    }
                    if (closingSpeed > 14f && curSpeedMag > 12f) {
                        car.brakeSmokeTimer = max(car.brakeSmokeTimer, 0.42f)
                    }
                }

                if (car.isAbortingOvertake) {
                    // Emergency defensive braking to drop cleanly behind the vehicle in home lane
                    val abortTargetMag = max(0f, min(sideHomeBlockerSpeedMag * 0.45f, curSpeedMag) - 12f)
                    val newMag = max(abortTargetMag, curSpeedMag - 320f * dt)
                    car.speed = travelSign * newMag
                    car.isTrafficBraking = true
                    car.brakeDive += (0.92f - car.brakeDive) * min(1f, dt * 10f)
                } else if (blockingCar != null || playerBlockingAhead || downedBlockingAhead) {
                    var desiredSpeedMag = baseSpeedMag
                    var minBlockerDist = 520f
                    var isHoldingStopped = false

                    if (blockingCar != null) {
                        val isLargeLeadOrSelf = car.type == CarType.TRUCK || blockingCar.type == CarType.TRUCK ||
                            car.type == CarType.MINIBUS || blockingCar.type == CarType.MINIBUS
                        val minFollowGap = if (isLargeLeadOrSelf) 158f else 132f
                        val leadSpeedMag = abs(blockingCar.speed)
                        val carDesired = if (blockingDist <= minFollowGap + 24f) {
                            max(0f, leadSpeedMag * 0.90f)
                        } else {
                            val t = ((blockingDist - (minFollowGap + 24f)) / (440f - (minFollowGap + 24f))).coerceIn(0f, 1f)
                            leadSpeedMag + (baseSpeedMag - leadSpeedMag) * t
                        }
                        if (carDesired < desiredSpeedMag) {
                            desiredSpeedMag = carDesired
                        }
                        if (blockingDist < minBlockerDist) {
                            minBlockerDist = blockingDist
                        }
                        if (leadSpeedMag < 8f && blockingDist < minFollowGap + 45f) {
                            isHoldingStopped = true
                        }
                    }

                    if (playerBlockingAhead) {
                        val playerDesired = if (playerAheadDz <= stopGapZ + 25f) {
                            if (playerBiker.speed < 4f) 0f else max(0f, playerBiker.speed - 3f)
                        } else {
                            val t = ((playerAheadDz - (stopGapZ + 25f)) / (520f - (stopGapZ + 25f))).coerceIn(0f, 1f)
                            playerBiker.speed + (baseSpeedMag - playerBiker.speed) * t
                        }
                        if (playerDesired < desiredSpeedMag) {
                            desiredSpeedMag = playerDesired
                        }
                        if (playerAheadDz < minBlockerDist) {
                            minBlockerDist = playerAheadDz
                        }
                        if (playerBiker.speed < 12f && playerAheadDz < stopGapZ + 55f) {
                            isHoldingStopped = true
                        }
                    }

                    if (downedBlockingAhead) {
                        val downedHoldGap = stopGapZ + 100f
                        val downedDesired = if (downedAheadDz <= downedHoldGap) {
                            0f
                        } else {
                            val t = ((downedAheadDz - downedHoldGap) / (520f - downedHoldGap)).coerceIn(0f, 1f)
                            baseSpeedMag * t
                        }
                        if (downedDesired < desiredSpeedMag) {
                            desiredSpeedMag = downedDesired
                        }
                        if (downedAheadDz < minBlockerDist) {
                            minBlockerDist = downedAheadDz
                        }
                        if (downedAheadDz < stopGapZ + 55f) {
                            isHoldingStopped = true
                        }
                    }

                    if (curSpeedMag > desiredSpeedMag + 1.5f) {
                        val urgency = (1f - ((minBlockerDist - stopGapZ) / (520f - stopGapZ)).coerceIn(0f, 1f))
                        val decel = (185f + urgency * 235f) * dt
                        val newMag = max(desiredSpeedMag, curSpeedMag - decel)
                        car.speed = travelSign * newMag
                        car.isTrafficBraking = true
                        val targetDive = ((curSpeedMag - desiredSpeedMag) / 45f).coerceIn(0.28f, 0.95f)
                        car.brakeDive += (targetDive - car.brakeDive) * min(1f, dt * 9f)
                    } else if (curSpeedMag < desiredSpeedMag - 1.5f) {
                        val newMag = min(desiredSpeedMag, curSpeedMag + 72f * dt)
                        car.speed = travelSign * newMag
                        car.isTrafficBraking = isHoldingStopped
                        val restDive = if (car.isTrafficBraking) 0.28f else 0f
                        car.brakeDive += (restDive - car.brakeDive) * min(1f, dt * 5f)
                    } else {
                        car.speed = travelSign * desiredSpeedMag
                        car.isTrafficBraking = isHoldingStopped
                        val restDive = if (car.isTrafficBraking) 0.30f else 0f
                        car.brakeDive += (restDive - car.brakeDive) * min(1f, dt * 6f)
                    }
                } else {
                    val newMag = if (curSpeedMag < baseSpeedMag) {
                        min(baseSpeedMag, curSpeedMag + 82f * dt)
                    } else {
                        max(baseSpeedMag, curSpeedMag - 55f * dt)
                    }
                    car.speed = travelSign * newMag
                    car.isTrafficBraking = false
                    car.brakeDive = max(0f, car.brakeDive - dt * 4.2f)
                }
            }

            val dist = (car.speed / 3.6f) * dt * 15f
            car.z += dist

            // Solid stop line: never let a car roll through a fallen bike and rider
            if (downedBlocker != null) {
                val downedStopGap = trafficHalfLengthZ(car.type) + 38f
                if ((downedBlocker.z - car.z) * travelSign < downedStopGap) {
                    car.z = downedBlocker.z - travelSign * downedStopGap
                    car.speed = 0f
                }
            }

            // Condition B: Solid rear-end collision / ram if a same-direction car reaches the player from behind
            resolveSameDirectionRearEndWithPlayer(car, i, prevCarZ)

            val absSpeed = abs(car.speed)
            if (absSpeed < 8f) {
                car.steerYaw *= (1f - dt * 6f).coerceIn(0f, 1f)
                car.visualTurnYaw *= (1f - dt * 5f).coerceIn(0f, 1f)
            }
            if (absSpeed > 0.5f) {
                car.wheelPhase = (car.wheelPhase + abs(dist) * 0.10f) % 1000f
            }
            if (absSpeed >= 2f) {
                val suspRate = 6.5f + (absSpeed / 90f).coerceIn(0f, 1.5f) * 7.5f
                car.suspensionPhase = (car.suspensionPhase + dt * suspRate) % (Math.PI.toFloat() * 200f)
            }

            // Lookahead road curvature (segIdx + up to 2 segments ahead along car's travel direction)
            val carSegIdx = ((car.z / TrackGenerator.SEGMENT_LENGTH).toInt()).coerceIn(0, segments.size - 1)
            val midSegIdx = if (car.isOncoming) {
                (carSegIdx - 1).coerceAtLeast(0)
            } else {
                (carSegIdx + 1).coerceAtMost(segments.size - 1)
            }
            val aheadSegIdx = if (car.isOncoming) {
                (carSegIdx - 2).coerceAtLeast(0)
            } else {
                (carSegIdx + 2).coerceAtMost(segments.size - 1)
            }
            val lookaheadCurve = segments[carSegIdx].curve * 0.45f +
                segments[midSegIdx].curve * 0.35f +
                segments[aheadSegIdx].curve * 0.20f

            val maxRoll: Float
            val rollSpring: Float
            when (car.type) {
                CarType.SPORTS_CAR -> {
                    maxRoll = 1.8f
                    rollSpring = 10.5f
                }
                CarType.SEDAN, CarType.TAXI, CarType.POLICE_CRUISER -> {
                    maxRoll = 3.2f
                    rollSpring = 8.0f
                }
                CarType.SUV, CarType.PICKUP -> {
                    maxRoll = 4.6f
                    rollSpring = 6.5f
                }
                CarType.MINIBUS, CarType.TRUCK -> {
                    maxRoll = 6.0f
                    rollSpring = 5.2f
                }
            }

            // Centrifugal roll tilts AWAY from the turn direction in screen space:
            // lookaheadCurve > 0 curves road right (+X), pushing both forward (+Z) and oncoming (-Z) chassis left (-X);
            // steerYaw > 0 steers right (+X), pushing chassis left (-X).
            val curveSpeedScale = (absSpeed / 85f).coerceIn(0f, 1.15f)
            val steerSpeedScale = (absSpeed / 60f).coerceIn(0f, 1.10f)
            val curveRollG = (lookaheadCurve / 3.5f) * curveSpeedScale
            val steerRollG = car.steerYaw * steerSpeedScale
            val targetBodyRollDeg = (-(curveRollG * 0.85f + steerRollG * 0.80f) * maxRoll)
                .coerceIn(-maxRoll, maxRoll)
            car.bodyRollDeg += (targetBodyRollDeg - car.bodyRollDeg) * min(1f, dt * rollSpring)

            if (car.brakeStopTimer > 0f ||
                car.isAbortingOvertake ||
                (car.isTrafficBraking && absSpeed > 25f)
            ) {
                car.brakeSmokeTimer = max(car.brakeSmokeTimer, 0.32f)
            } else {
                car.brakeSmokeTimer = max(0f, car.brakeSmokeTimer - dt)
            }

            val carInPuddle = segments[carSegIdx].puddles.any { puddle ->
                abs(car.x - puddle.offsetX) < puddle.widthRatio * 0.85f
            }
            car.inPuddleSpray = if (carInPuddle && absSpeed > 28f) {
                min(1f, car.inPuddleSpray + dt * 6f)
            } else {
                max(0f, car.inPuddleSpray - dt * 4f)
            }

            if (absSpeed > 8f) {
                checkTrafficSpectatorCollision(car, carSegIdx)
            }
        }

        // Resolve non-penetration across BOTH same-direction traffic and opposite-direction head-on/overlap impacts
        for (i in traffic.indices) {
            for (j in i + 1 until traffic.size) {
                val a = traffic[i]
                val b = traffic[j]

                if (a.isOncoming == b.isOncoming) {
                    if (abs(a.x - b.x) >= 0.34f || abs(a.z - b.z) >= 165f) continue

                    val travelSign = if (a.isOncoming) -1f else 1f
                    val aIsLead = if (!a.isOncoming) a.z >= b.z else a.z <= b.z
                    val lead = if (aIsLead) a else b
                    val trail = if (aIsLead) b else a

                    val isLargePair = lead.type == CarType.TRUCK || trail.type == CarType.TRUCK ||
                        lead.type == CarType.MINIBUS || trail.type == CarType.MINIBUS
                    val minBumperGap = if (isLargePair) 142f else 116f
                    val gap = (lead.z - trail.z) * travelSign
                    if (gap < minBumperGap) {
                        val closingMag = (trail.speed - lead.speed) * travelSign
                        trail.z = lead.z - travelSign * minBumperGap
                        if (lead.isCrashed && closingMag > 42f && !trail.isCrashed) {
                            triggerCarToCarCrash(trail, lead, playerZ)
                        } else {
                            if (!trail.isOncoming) {
                                trail.speed = min(trail.speed, lead.speed)
                            } else {
                                trail.speed = max(trail.speed, lead.speed)
                            }
                            trail.isTrafficBraking = true
                            trail.brakeDive = max(trail.brakeDive, 0.42f)
                        }
                    }
                } else {
                    val combinedHalfW = trafficHalfWidth(a.type) + trafficHalfWidth(b.type)
                    val dx = abs(a.x - b.x)
                    if (dx >= combinedHalfW) continue

                    val minContactGapZ = trafficHalfLengthZ(a.type) + trafficHalfLengthZ(b.type)
                    val dz = abs(a.z - b.z)
                    if (dz < minContactGapZ) {
                        val fwd = if (!a.isOncoming) a else b
                        val opp = if (a.isOncoming) a else b
                        val midZ = (fwd.z + opp.z) * 0.5f
                        val fwdIsBelow = fwd.z <= opp.z
                        val sepSign = if (fwdIsBelow) -1f else 1f
                        fwd.z = midZ + sepSign * (minContactGapZ * 0.5f)
                        opp.z = midZ - sepSign * (minContactGapZ * 0.5f)

                        if (!fwd.isCrashed || !opp.isCrashed) {
                            triggerCarToCarCrash(fwd, opp, playerZ)
                        }
                    }
                }
            }
        }

        // Recycle passed traffic of both directions (only once well behind player so crashes remain real obstacles ahead)
        for (i in traffic.indices) {
            val car = traffic[i]
            val behindCutoff = if (car.isCrashed) playerZ - 700f else playerZ - 550f
            if (car.brakeStopTimer <= 0f && car.z < behindCutoff && playerZ < recycleCutoffZ) {
                val baseOffset = if (car.isOncoming) 8200f else 5200f
                val spread = if (car.isOncoming) 550f else 400f
                val minGap = if (car.isOncoming) 6500f else 3200f
                var spawnZ = (playerZ + baseOffset + (car.id % 9) * spread).coerceAtMost(maxSafeZ)
                for (j in traffic.indices) {
                    if (j == i) continue
                    val other = traffic[j]
                    if (other.isOncoming == car.isOncoming && abs(other.z - spawnZ) < 180f) {
                        spawnZ = (spawnZ - 220f).coerceAtLeast(playerZ + minGap)
                    }
                }
                car.z = spawnZ
                car.x = car.homeLaneX
                car.targetLaneX = car.homeLaneX
                car.speed = car.baseSpeed
                car.brakeStopTimer = 0f
                car.hazardTimer = 0f
                car.brakeDive = 0f
                car.isTrafficBraking = false
                car.turnSignalDir = 0
                car.overtakeCooldown = 0f
                car.isCrashed = false
                car.crashImpactTimer = 0f
                car.crashSparkSide = 0f
                car.isAbortingOvertake = false
                car.steerYaw = 0f
                car.visualTurnYaw = 0f
                car.wheelPhase = 0f
                car.suspensionPhase = car.id * 1.7f
                car.bodyRollDeg = 0f
                car.brakeSmokeTimer = 0f
                car.inPuddleSpray = 0f
                carHornCooldowns[i] = 0f
                carPlayerHitCooldowns[i] = 0f
            }
        }
    }

    private fun blockingDownedBiker(car: TrafficVehicle, travelSign: Float): Biker? {
        val laneHalfWidth = trafficHalfWidth(car.type) + 0.14f
        var best: Biker? = null
        var bestDist = Float.MAX_VALUE
        for (k in 0..opponentBikers.size) {
            val b = if (k == 0) playerBiker else opponentBikers[k - 1]
            if (b.finished) continue
            if (b.combatAction != CombatAction.WIPEOUT && b.combatAction != CombatAction.REMOUNTING) continue
            val relAhead = (b.z - car.z) * travelSign
            if (relAhead !in 1f..520f || relAhead >= bestDist) continue
            // The bike slides and the rider tumbles offset from the engine position; either blocks the lane
            val bikeX = b.x + b.wipeoutBikeSlideX
            val riderX = b.x + b.wipeoutRiderOffsetX
            if (abs(bikeX - car.x) < laneHalfWidth || abs(riderX - car.x) < laneHalfWidth) {
                best = b
                bestDist = relAhead
            }
        }
        return best
    }

    private fun checkTrafficSpectatorCollision(car: TrafficVehicle, carSegIdx: Int) {
        val minSeg = (carSegIdx - 1).coerceAtLeast(0)
        val maxSeg = (carSegIdx + 1).coerceAtMost(segments.size - 1)
        val carHalfZ = trafficHalfLengthZ(car.type) + 14f
        val carHalfW = trafficHalfWidth(car.type)

        for (segIdx in minSeg..maxSeg) {
            val seg = segments[segIdx]
            if (abs(seg.worldZ - car.z) > carHalfZ) continue
            for (prop in seg.props) {
                if (!isSpectatorProp(prop.type) || prop.isHit) continue
                val specHalfW = if (prop.type == SceneryType.SPECTATOR_CROWD) {
                    0.24f * prop.scaleVar.coerceIn(0.8f, 1.3f)
                } else {
                    0.14f
                }
                if (abs(car.x - prop.offsetX) < specHalfW + carHalfW) {
                    val outSign = if (prop.offsetX >= 0f) 1f else -1f
                    val speedScale = (max(abs(car.speed), 60f) / 110f).coerceIn(0.75f, 2.0f)
                    prop.isHit = true
                    prop.hitTimer = 0.001f
                    prop.hitVelX = outSign * (2.1f + (prop.shadeSeed % 5) * 0.24f) * speedScale
                    prop.hitVelY = (2.9f + (prop.shadeSeed % 4) * 0.30f) * speedScale
                    prop.hitSpinDeg = outSign * (380f + (prop.shadeSeed % 7) * 50f) * speedScale
                    hitSceneryProps.add(prop)

                    if (abs(car.z - playerBiker.z) < 520f) {
                        soundEngine.playBump()
                    }
                }
            }
        }
    }

    private fun isSolidCrossingBlocker(type: SceneryType): Boolean {
        return type != SceneryType.GRASS_TUFT &&
            type != SceneryType.WILDFLOWERS &&
            type != SceneryType.SPECTATOR_CROWD &&
            type != SceneryType.START_MARSHAL &&
            type != SceneryType.FINISH_MARSHAL
    }

    private fun isCrossingBlockedAt(worldZ: Float, xPos: Float): Boolean {
        if (segments.isEmpty()) return false
        val segIdx = (worldZ / TrackGenerator.SEGMENT_LENGTH).toInt().coerceIn(0, segments.size - 1)
        for (sIdx in (segIdx - 1).coerceAtLeast(0)..(segIdx + 1).coerceAtMost(segments.size - 1)) {
            val seg = segments[sIdx]
            if (abs(worldZ - seg.worldZ) > TrackGenerator.SEGMENT_LENGTH * 0.95f) continue
            for (prop in seg.props) {
                if (prop.isHit || !isSolidCrossingBlocker(prop.type)) continue
                val blockerHalfW = when (prop.type) {
                    SceneryType.PINE_TREE_TALL,
                    SceneryType.PINE_TREE_SHORT,
                    SceneryType.PALM_TREE,
                    SceneryType.COASTAL_CYPRESS,
                    SceneryType.ALPINE_BOULDER,
                    SceneryType.ROCK_BOULDER,
                    SceneryType.DESERT_MESA_ROCK -> 0.48f
                    SceneryType.NEON_GANTRY,
                    SceneryType.BILLBOARD_RASH,
                    SceneryType.BILLBOARD_NITRO,
                    SceneryType.POLICE_CAR -> 0.68f
                    else -> 0.34f
                }
                if (abs(xPos - prop.offsetX) < blockerHalfW) return true
            }
        }
        return false
    }

    private fun findClearCrossingZ(baseZ: Float, entryX: Float): Float {
        if (segments.isEmpty()) return baseZ
        val stepZ = TrackGenerator.SEGMENT_LENGTH
        for (offsetSeg in 0..8) {
            val candZ = baseZ + offsetSeg * stepZ
            if (candZ >= trackLengthZ - 1100f) break
            if (!isCrossingBlockedAt(candZ, entryX) && !isCrossingBlockedAt(candZ, -entryX)) {
                return candZ
            }
        }
        return baseZ
    }

    private fun updateCrossingObstacles(dt: Float) {
        if (crossingObstacles.isEmpty() && trackLengthZ > 4000f) {
            var zPos = 3200f
            var idx = 0
            while (zPos < trackLengthZ - 1200f) {
                val isDeer = (idx % 2 == 1)
                val fromLeft = (idx % 3 != 0)
                val startX = if (fromLeft) -1.18f else 1.18f
                val dirX = if (fromLeft) 1f else -1f
                val clearZ = findClearCrossingZ(zPos, startX)
                crossingObstacles.add(
                    CrossingObstacle(
                        id = idx,
                        type = if (isDeer) CrossingObstacleType.DEER else CrossingObstacleType.PEDESTRIAN,
                        x = startX,
                        z = clearZ,
                        dirX = dirX,
                        speedX = if (isDeer) 0.58f else 0.36f
                    )
                )
                zPos = clearZ + 2800f + ((idx % 3) * 650f)
                idx++
            }
        }
        val p = playerBiker
        for (i in crossingObstacles.indices) {
            val obs = crossingObstacles[i]
            val dz = obs.z - p.z
            if (dz in -160f..1500f) {
                if (!obs.hit) {
                    val nextX = (obs.x + obs.dirX * obs.speedX * dt).coerceIn(-1.42f, 1.42f)
                    // Never walk through solid roadside pine trees, boulders, or buildings; turn back at clear shoulder edge
                    if (abs(nextX) > 1.02f && isCrossingBlockedAt(obs.z, nextX)) {
                        obs.dirX = -obs.dirX
                    } else {
                        obs.x = nextX
                        if (abs(obs.x) >= 1.38f && obs.x * obs.dirX > 0f) {
                            obs.dirX = -obs.dirX
                        }
                    }

                    // Traffic car collision (swept Z so fast oncoming cars never tunnel through deer or pedestrians)
                    for (car in traffic) {
                        val carHalfZ = trafficHalfLengthZ(car.type) + 12f + abs(car.speed) * dt * 0.65f
                        if (abs(obs.z - car.z) > carHalfZ) continue
                        if (abs(obs.x - car.x) > trafficCoreHalfWidth(car.type) + 0.08f) continue
                        obs.hit = true
                        val knockX = if (abs(obs.x - car.x) > 0.02f) {
                            if (obs.x >= car.x) 1f else -1f
                        } else {
                            obs.dirX
                        }
                        launchCrossingObstacle(
                            obs = obs,
                            knockDirX = knockX,
                            impactSpeedKmh = abs(car.speed).coerceAtLeast(35f),
                            impactDirZ = if (car.isOncoming) -1f else 1f,
                            isHeavyVehicle = true
                        )
                        car.brakeStopTimer = max(car.brakeStopTimer, 999f)
                        car.hazardTimer = max(car.hazardTimer, 999f)
                        car.brakeDive = 1f
                        car.isTrafficBraking = true
                        car.crashImpactTimer = max(car.crashImpactTimer, 0.95f)
                        car.crashSparkSide = knockX
                        car.turnSignalDir = 0
                        car.isAbortingOvertake = false
                        car.targetLaneX = car.x
                        if (abs(car.z - p.z) < 700f) {
                            soundEngine.playBump()
                            soundEngine.playTireScreech()
                            soundEngine.playCarHorn()
                            cameraShake = max(cameraShake, if (abs(car.z - p.z) < 280f) 0.35f else 0.12f)
                        }
                        break
                    }

                    // Player motorcycle collision (swept Z so high-speed bikes never pass through)
                    if (!obs.hit && !p.finished && p.combatAction != CombatAction.WIPEOUT && p.combatAction != CombatAction.REMOUNTING) {
                        val playerHalfZ = CROSSING_COLLISION_HALF_Z + p.speed * dt * 0.55f
                        if (abs(dz) < playerHalfZ && abs(obs.x - p.x) < 0.24f && p.airborneHeight < 0.45f) {
                            obs.hit = true
                            val knockX = if (abs(obs.x - p.x) > 0.03f) {
                                if (obs.x >= p.x) 1f else -1f
                            } else {
                                obs.dirX
                            }
                            if (obs.type == CrossingObstacleType.PEDESTRIAN) {
                                // Road Rash classic: clipping a pedestrian is only a light bump;
                                // the bike hops over and the pedestrian is thrown down
                                p.health = max(0f, p.health - 4f * playerDamageTakenMult)
                                p.bikeHealth = max(0f, p.bikeHealth - 1.5f * playerDamageTakenMult)
                                // Road Rash ride-over: pop half a pedestrian height, kick scales with speed, snappy arc
                                if (p.speed >= 30f) {
                                    p.airborneHeight = max(p.airborneHeight, 1.69f)
                                    p.airborneVelY = max(p.airborneVelY, 0.162f * min(p.speed, 250f))
                                    p.airborneGravity = 117.5f
                                }
                                launchCrossingObstacle(
                                    obs = obs,
                                    knockDirX = knockX,
                                    impactSpeedKmh = p.speed,
                                    impactDirZ = 1f,
                                    isHeavyVehicle = false
                                )
                                soundEngine.playBump()
                                cameraShake = max(cameraShake, 0.25f)
                            } else {
                                p.health = max(0f, p.health - 10f * playerDamageTakenMult)
                                p.bikeHealth = max(0f, p.bikeHealth - 10f * playerDamageTakenMult)
                                launchCrossingObstacle(
                                    obs = obs,
                                    knockDirX = knockX,
                                    impactSpeedKmh = p.speed,
                                    impactDirZ = 1f,
                                    isHeavyVehicle = false
                                )
                                soundEngine.playCrash()
                                cameraShake = max(cameraShake, 0.55f)
                                triggerWipeout(
                                    biker = p,
                                    isPlayer = true,
                                    reason = "HIT DEER!",
                                    impactX = obs.x,
                                    attackerName = "",
                                    crashType = CrashType.ENDO,
                                    applyWipeoutBikeDamage = false
                                )
                            }
                        }
                    }

                    // Rival & police motorcycle collision (swept Z)
                    if (!obs.hit) {
                        for (op in opponentBikers) {
                            if (op.finished ||
                                op.combatAction == CombatAction.WIPEOUT ||
                                op.combatAction == CombatAction.REMOUNTING
                            ) continue
                            val opHalfZ = CROSSING_COLLISION_HALF_Z + op.speed * dt * 0.55f
                            if (abs(obs.z - op.z) >= opHalfZ ||
                                abs(obs.x - op.x) >= 0.24f ||
                                op.airborneHeight >= 0.45f
                            ) continue
                            obs.hit = true
                            val knockX = if (abs(obs.x - op.x) > 0.03f) {
                                if (obs.x >= op.x) 1f else -1f
                            } else {
                                obs.dirX
                            }
                            if (obs.type == CrossingObstacleType.PEDESTRIAN) {
                                op.health = max(0f, op.health - 4f)
                                op.bikeHealth = max(0f, op.bikeHealth - 2.0f)
                                if (op.speed >= 30f) {
                                    op.airborneHeight = max(op.airborneHeight, 1.69f)
                                    op.airborneVelY = max(op.airborneVelY, 0.162f * min(op.speed, 250f))
                                    op.airborneGravity = 117.5f
                                }
                                launchCrossingObstacle(
                                    obs = obs,
                                    knockDirX = knockX,
                                    impactSpeedKmh = op.speed,
                                    impactDirZ = 1f,
                                    isHeavyVehicle = false
                                )
                            } else {
                                launchCrossingObstacle(
                                    obs = obs,
                                    knockDirX = knockX,
                                    impactSpeedKmh = op.speed,
                                    impactDirZ = 1f,
                                    isHeavyVehicle = false
                                )
                                triggerWipeout(
                                    biker = op,
                                    isPlayer = false,
                                    reason = "HIT DEER!",
                                    impactX = obs.x,
                                    attackerName = "",
                                    crashType = CrashType.ENDO
                                )
                            }
                            if (abs(op.z - p.z) < 420f) {
                                soundEngine.playBump()
                            }
                            break
                        }
                    }
                }
                if (obs.hit) {
                    obs.hitElapsed += dt
                    obs.fallProgress = (obs.fallProgress + dt * 6f).coerceAtMost(1f)
                    if (obs.flingHeight > 0f || obs.flingVelY > 0f) {
                        obs.flingHeight += obs.flingVelY * dt
                        obs.flingVelY -= 13.5f * dt
                        obs.flingOffsetX += obs.flingVelX * dt
                        obs.z = (obs.z + obs.flingVelZ * dt).coerceIn(100f, trackLengthZ - 100f)
                        obs.tumbleDeg += obs.tumbleVelDeg * dt
                        if (obs.flingHeight <= 0f) {
                            obs.flingHeight = 0f
                            obs.lastBounceTime = obs.hitElapsed
                            val impactSpeedY = abs(obs.flingVelY)
                            if (obs.bounceCount < 1 && impactSpeedY > 1.35f) {
                                obs.bounceCount++
                                obs.flingVelY = impactSpeedY * 0.34f
                                obs.flingVelX *= 0.55f
                                obs.flingVelZ *= 0.58f
                                obs.tumbleVelDeg *= 0.35f
                            } else {
                                obs.flingVelY = 0f
                                obs.tumbleVelDeg = 0f
                                obs.tumbleDeg = 0f
                            }
                        }
                    } else {
                        // Asphalt ground sliding friction after final touchdown
                        val groundDrag = (1f - 6.5f * dt).coerceIn(0f, 1f)
                        obs.flingVelX *= groundDrag
                        obs.flingVelZ *= groundDrag
                        if (abs(obs.flingVelX) < 0.02f) obs.flingVelX = 0f
                        if (abs(obs.flingVelZ) < 1.5f) obs.flingVelZ = 0f
                        obs.flingOffsetX += obs.flingVelX * dt
                        obs.z = (obs.z + obs.flingVelZ * dt).coerceIn(100f, trackLengthZ - 100f)
                        obs.tumbleDeg *= (1f - 10f * dt).coerceIn(0f, 1f)
                    }
                } else {
                    obs.animPhase += dt * (if (obs.type == CrossingObstacleType.DEER) 11f else 9f)
                }
            }
        }
    }

    private fun launchCrossingObstacle(
        obs: CrossingObstacle,
        knockDirX: Float,
        impactSpeedKmh: Float,
        impactDirZ: Float,
        isHeavyVehicle: Boolean
    ) {
        val normSpeed = (impactSpeedKmh / 140f).coerceIn(0.18f, 1.75f)
        val massScale = if (obs.type == CrossingObstacleType.DEER) 0.84f else 1.0f
        val heavyMult = if (isHeavyVehicle) 1.32f else 1.0f
        obs.hitDirX = if (knockDirX >= 0f) 1f else -1f
        obs.hitElapsed = 0f
        obs.bounceCount = 0
        obs.lastBounceTime = -1f
        obs.flingHeight = max(obs.flingHeight, 0.03f)
        obs.flingVelY = (1.85f + normSpeed * 1.45f) * massScale * heavyMult
        obs.flingVelX = obs.hitDirX * (0.28f + normSpeed * 0.42f) * massScale * heavyMult
        obs.flingVelZ = impactDirZ * (38f + impactSpeedKmh * 1.15f) * massScale * (if (isHeavyVehicle) 1.25f else 0.92f)
        obs.tumbleDeg = 0f
        obs.tumbleVelDeg = obs.hitDirX * (135f + normSpeed * 115f) * massScale
    }

    private fun resolveSameDirectionRearEndWithPlayer(car: TrafficVehicle, carIndex: Int, prevCarZ: Float) {
        if (car.isOncoming || car.isCrashed) return
        val b = playerBiker
        if (b.combatAction == CombatAction.WIPEOUT ||
            b.combatAction == CombatAction.REMOUNTING
        ) return

        val coreHalfW = trafficCoreHalfWidth(car.type)
        if (abs(b.x - car.x) >= coreHalfW) return

        val rearHitZ = (trafficHalfLengthZ(car.type) * 0.72f).coerceIn(36f, 52f)
        val wasBehindOrAtPlayer = prevCarZ <= b.z + 2f
        val bumperReachedPlayer = car.z >= b.z - rearHitZ && car.z <= b.z + 24f
        if (!wasBehindOrAtPlayer || !bumperReachedPlayer) return

        // Solid non-penetration: never let the car ghost through the player
        car.z = min(car.z, b.z - rearHitZ)

        if (carPlayerHitCooldowns[carIndex] > 0f) {
            car.speed = min(car.speed, b.speed)
            return
        }

        val preImpactCarSpeed = car.speed
        val closingSpeed = max(0f, preImpactCarSpeed - b.speed)
        if (closingSpeed < 4f && preImpactCarSpeed < 6f) {
            car.speed = min(car.speed, b.speed)
            return
        }

        carPlayerHitCooldowns[carIndex] = 0.55f
        car.brakeStopTimer = max(car.brakeStopTimer, if (closingSpeed >= 42f) 1.55f else 1.05f)
        car.brakeSmokeTimer = max(car.brakeSmokeTimer, 0.55f)
        car.brakeDive = 1f
        car.isTrafficBraking = true
        car.speed = min(car.speed, max(0f, b.speed * 0.72f))
        soundEngine.playCarHorn(durationSec = 0.90f, cooldownMs = 1200L)

        val pushDir = if (b.x <= car.x) -1f else 1f
        car.hazardTimer = max(car.hazardTimer, 6.5f)
        car.crashImpactTimer = max(car.crashImpactTimer, 1.25f)
        car.crashSparkSide = -pushDir
        if (closingSpeed >= 42f) {
            b.x = (car.x + pushDir * (coreHalfW + 0.06f)).coerceIn(-2.05f, 2.05f)
            b.z = max(b.z, car.z + rearHitZ + 6f)
            b.bikeHealth = max(0f, b.bikeHealth - 14f * playerDamageTakenMult)
            b.health = max(0f, b.health - 22f * playerDamageTakenMult)
            soundEngine.playTireScreech()
            cameraShake = max(cameraShake, 0.65f)
            triggerWipeout(
                biker = b,
                isPlayer = true,
                reason = "DITABRAK MOBIL DARI BELAKANG!",
                impactX = car.x,
                attackerName = "Traffic",
                isHeavyCollision = true,
                preImpactSpeed = max(b.speed, preImpactCarSpeed),
                crashType = CrashType.HIGHSIDE,
                applyWipeoutBikeDamage = false
            )
        } else {
            val forwardBoost = (closingSpeed * 0.55f + 16f).coerceIn(16f, 44f)
            b.speed = min(b.maxSpeed, max(b.speed, preImpactCarSpeed * 0.5f) + forwardBoost)
            b.z = max(b.z, car.z + rearHitZ + 8f)
            b.x = (b.x + pushDir * 0.16f).coerceIn(-2.05f, 2.05f)

            val bikeDmg = (3f + closingSpeed * 0.10f).coerceIn(3f, 8f) * playerDamageTakenMult
            val riderDmg = (6f + closingSpeed * 0.22f).coerceIn(6f, 16f) * playerDamageTakenMult
            b.bikeHealth = max(0f, b.bikeHealth - bikeDmg)
            b.health = max(0f, b.health - riderDmg)

            b.staggerDir = pushDir * 1.05f
            b.bumpWobbleTimer = max(b.bumpWobbleTimer, 0.45f)
            b.hitReactionType = HitReactionType.REAR_IMPACT
            b.hitReactionDuration = 0.42f
            b.hitReactionTimer = 0.42f
            b.hitReactionDir = pushDir
            b.combatAction = CombatAction.HIT_STAGGER
            b.combatDuration = 0.36f
            b.combatTimer = 0.36f

            cameraShake = max(cameraShake, 0.44f)
            soundEngine.playBump()
            soundEngine.playChainClang()

            if (b.health <= 0f || b.bikeHealth <= 0f) {
                soundEngine.playTireScreech()
                triggerWipeout(
                    biker = b,
                    isPlayer = true,
                    reason = "DITABRAK MOBIL DARI BELAKANG!",
                    impactX = car.x,
                    attackerName = "Traffic",
                    isHeavyCollision = true,
                    preImpactSpeed = max(b.speed, preImpactCarSpeed),
                    crashType = CrashType.HIGHSIDE,
                    applyWipeoutBikeDamage = false
                )
            }
        }
    }

    private fun trafficCoreHalfWidth(type: CarType): Float = when (type) {
        CarType.SEDAN -> 0.173f
        CarType.TAXI -> 0.177f
        CarType.SPORTS_CAR -> 0.187f
        CarType.SUV -> 0.189f
        CarType.PICKUP -> 0.189f
        CarType.MINIBUS -> 0.199f
        CarType.TRUCK -> 0.207f
        CarType.POLICE_CRUISER -> 0.181f
    }

    private fun trafficHalfWidth(type: CarType): Float = when (type) {
        CarType.SEDAN -> 0.165f
        CarType.TAXI -> 0.170f
        CarType.SPORTS_CAR -> 0.175f
        CarType.SUV -> 0.185f
        CarType.PICKUP -> 0.185f
        CarType.MINIBUS -> 0.195f
        CarType.TRUCK -> 0.200f
        CarType.POLICE_CRUISER -> 0.170f
    }

    private fun trafficHalfLengthZ(type: CarType): Float = when (type) {
        CarType.SEDAN -> 55f
        CarType.TAXI -> 56f
        CarType.SPORTS_CAR -> 52f
        CarType.SUV -> 58f
        CarType.PICKUP -> 60f
        CarType.MINIBUS -> 66f
        CarType.TRUCK -> 72f
        CarType.POLICE_CRUISER -> 55f
    }

    private fun triggerCarToCarCrash(carA: TrafficVehicle, carB: TrafficVehicle, playerZ: Float) {
        val combinedW = (trafficHalfWidth(carA.type) + trafficHalfWidth(carB.type)).coerceAtLeast(0.1f)
        val rollSignA = if (carA.x <= carB.x) -1f else 1f
        val sparkSideA = ((carB.x - carA.x) / combinedW).coerceIn(-1f, 1f)

        carA.isCrashed = true
        carA.speed = 0f
        carA.crashImpactTimer = 1.25f
        carA.hazardTimer = 24f
        carA.brakeDive = 1f
        carA.isTrafficBraking = true
        carA.turnSignalDir = 0
        carA.isAbortingOvertake = false
        carA.targetLaneX = carA.x
        carA.crashRollSign = rollSignA
        carA.crashSparkSide = sparkSideA

        carB.isCrashed = true
        carB.speed = 0f
        carB.crashImpactTimer = 1.25f
        carB.hazardTimer = 24f
        carB.brakeDive = 1f
        carB.isTrafficBraking = true
        carB.turnSignalDir = 0
        carB.isAbortingOvertake = false
        carB.targetLaneX = carB.x
        carB.crashRollSign = -rollSignA
        carB.crashSparkSide = -sparkSideA

        val crashZ = (carA.z + carB.z) * 0.5f
        val distToPlayer = abs(crashZ - playerZ)
        if (distToPlayer < 850f) {
            soundEngine.playCrash()
            soundEngine.playTireScreech()
            soundEngine.playCarHorn()
            cameraShake = max(cameraShake, if (distToPlayer < 320f) 0.45f else 0.18f)
        }
    }

    private fun isPassingCorridorClear(
        car: TrafficVehicle,
        carIndex: Int,
        passLaneX: Float,
        travelSign: Float
    ): Boolean {
        if (abs(playerBiker.z - car.z) < 230f && abs(playerBiker.x - passLaneX) < 0.34f) {
            return false
        }
        val selfSpeedMag = abs(car.baseSpeed)
        for (j in traffic.indices) {
            if (j == carIndex) continue
            val other = traffic[j]
            val relAhead = (other.z - car.z) * travelSign
            if (other.isOncoming != car.isOncoming) {
                val closingZPerSec = (selfSpeedMag + abs(other.speed)) * 4.17f
                val safeAhead = max(2150f, closingZPerSec * 3.8f)
                if (relAhead in -280f..safeAhead) return false
            } else {
                if (abs(other.z - car.z) < 380f && abs(other.x - passLaneX) < 0.42f) return false
            }
        }
        return true
    }

    private fun triggerOncomingCarEmergencyReaction(car: TrafficVehicle, biker: Biker, isPlayer: Boolean) {
        car.brakeStopTimer = 3.2f
        car.hazardTimer = 4.6f
        car.brakeDive = 1f
        if (isPlayer || abs(biker.z - playerBiker.z) < 420f) {
            soundEngine.playTireScreech()
            soundEngine.playCarHorn()
        }
        if (isPlayer) {
            cameraFocusOffsetX = ((car.x - biker.x) * 0.85f).coerceIn(-0.35f, 0.35f)
        }
    }

    private fun checkBikerTrafficCollision(b: Biker, isPlayer: Boolean) {
        if (b.combatAction == CombatAction.WIPEOUT || b.combatAction == CombatAction.REMOUNTING) return

        for (carIdx in traffic.indices) {
            val car = traffic[carIdx]
            // Asymmetric Z overlap: prevents high-closing-speed oncoming tunneling while keeping bumper contact crisp
            val relZ = car.z - b.z
            if (relZ !in -38f..24f) continue

            val dx = abs(b.x - car.x)
            val coreHalfW = trafficCoreHalfWidth(car.type)
            val grazeHalfW = when (car.type) {
                CarType.SEDAN -> 0.200f
                CarType.TAXI -> 0.205f
                CarType.SPORTS_CAR -> 0.215f
                CarType.SUV -> 0.218f
                CarType.PICKUP -> 0.218f
                CarType.MINIBUS -> 0.230f
                CarType.TRUCK -> 0.240f
                CarType.POLICE_CRUISER -> 0.208f
            }

            if (dx < coreHalfW) {
                // Same-direction car behind the player: route through dedicated solid rear-end collision handler
                if (isPlayer && !car.isOncoming && relZ < 0f) {
                    resolveSameDirectionRearEndWithPlayer(car, carIdx, car.z)
                    return
                }
                val pushDir = if (b.x <= car.x) -1f else 1f
                if (b.speed > 28f || (car.isOncoming && abs(car.speed) > 10f)) {
                    val wasStaggered = !isPlayer && (b.combatAction == CombatAction.HIT_STAGGER || abs(b.staggerDir) > 0.2f)
                    val preCrashSpeed = b.speed + if (car.isOncoming) abs(car.speed) * 0.35f else 0f
                    val crashType = when {
                        car.isOncoming -> CrashType.HEAD_ON
                        relZ > -10f -> CrashType.ENDO
                        else -> CrashType.LOWSIDE
                    }
                    if (car.isOncoming) {
                        triggerOncomingCarEmergencyReaction(car, b, isPlayer)
                    } else {
                        car.brakeStopTimer = max(car.brakeStopTimer, 2.2f)
                        car.brakeDive = 1f
                    }
                    car.hazardTimer = max(car.hazardTimer, 6.5f)
                    car.crashImpactTimer = max(car.crashImpactTimer, 1.25f)
                    car.crashSparkSide = -pushDir
                    val armorMult = if (isPlayer) playerDamageTakenMult else 1f
                    b.x = (car.x + pushDir * (coreHalfW + 0.04f)).coerceIn(-2.05f, 2.05f)
                    b.bikeHealth = max(0f, b.bikeHealth - (if (car.isOncoming) 18f else 14f) * armorMult)
                    triggerWipeout(
                        biker = b,
                        isPlayer = isPlayer,
                        reason = if (car.isOncoming) "TABRAKAN ADU BANTENG!" else "TERTABRAK MOBIL!",
                        impactX = car.x,
                        attackerName = if (wasStaggered) playerBiker.name else "Traffic",
                        isHeavyCollision = true,
                        preImpactSpeed = preCrashSpeed,
                        crashType = crashType,
                        applyWipeoutBikeDamage = false
                    )
                    if (wasStaggered) {
                        playerBiker.totalKOs++
                    }
                    return
                } else {
                    b.x = (car.x + pushDir * (coreHalfW + 0.02f)).coerceIn(-2.05f, 2.05f)
                    b.speed = min(b.speed, 14f)
                    if (isPlayer) {
                        cameraShake = max(cameraShake, 0.18f)
                    }
                    return
                }
            } else if (dx < grazeHalfW && b.speed > 22f) {
                // Thin side-mirror / flank graze: lateral rebound stagger with sparks instead of instant fall
                val pushDir = if (b.x <= car.x) -1f else 1f
                val preScrapeSpeed = b.speed
                val wasStaggered = !isPlayer && abs(b.staggerDir) > 0.2f
                val armorMult = if (isPlayer) playerDamageTakenMult else 1f
                b.x = (car.x + pushDir * (grazeHalfW + 0.025f)).coerceIn(-2.05f, 2.05f)
                b.staggerDir = pushDir * 0.55f
                b.combatAction = CombatAction.HIT_STAGGER
                b.combatDuration = 0.26f
                b.combatTimer = 0.26f
                b.speed *= 0.86f
                b.bikeHealth = max(0f, b.bikeHealth - 3.5f * armorMult)
                if (isPlayer || abs(b.z - playerBiker.z) < 380f) {
                    cameraShake = max(cameraShake, if (isPlayer) 0.42f else 0.16f)
                    soundEngine.playChainClang()
                }

                if (b.bikeHealth <= 0f && preScrapeSpeed > 32f) {
                    if (car.isOncoming) {
                        triggerOncomingCarEmergencyReaction(car, b, isPlayer)
                    }
                    triggerWipeout(
                        biker = b,
                        isPlayer = isPlayer,
                        reason = if (car.isOncoming) "TABRAKAN ADU BANTENG!" else "TERTABRAK MOBIL!",
                        impactX = car.x,
                        attackerName = if (wasStaggered) playerBiker.name else "Traffic",
                        isHeavyCollision = true,
                        preImpactSpeed = preScrapeSpeed,
                        crashType = if (car.isOncoming) CrashType.HEAD_ON else CrashType.LOWSIDE,
                        applyWipeoutBikeDamage = false
                    )
                    if (wasStaggered) {
                        playerBiker.totalKOs++
                    }
                }
                return
            }
        }
    }

    private fun resolveBikeToBikeCollisions() {
        val activeRacers = activeRacersBuffer
        activeRacers.clear()
        if (!playerBiker.finished &&
            playerBiker.combatAction != CombatAction.WIPEOUT &&
            playerBiker.combatAction != CombatAction.REMOUNTING
        ) {
            activeRacers.add(playerBiker)
        }
        for (i in opponentBikers.indices) {
            val op = opponentBikers[i]
            if (!op.finished &&
                op.combatAction != CombatAction.WIPEOUT &&
                op.combatAction != CombatAction.REMOUNTING
            ) {
                activeRacers.add(op)
            }
        }

        val minRubSepX = 0.16f
        for (i in 0 until activeRacers.size) {
            for (j in i + 1 until activeRacers.size) {
                val a = activeRacers[i]
                val b = activeRacers[j]
                val absDz = abs(a.z - b.z)
                if (absDz >= 26f) continue

                val diffX = a.x - b.x
                val absDx = abs(diffX)
                val prevDiffX = a.prevX - b.prevX
                val refDiff = if (abs(prevDiffX) > 0.012f) prevDiffX else diffX

                // 1. Rear-end collision: faster bike strikes directly behind a slower rider's rear fender
                val aBehindB = (b.z - a.z) in 9f..26f
                val bBehindA = (a.z - b.z) in 9f..26f
                if ((aBehindB || bBehindA) && absDx < 0.138f) {
                    val trail = if (aBehindB) a else b
                    val lead = if (aBehindB) b else a
                    val closingSpeed = trail.speed - lead.speed
                    if (closingSpeed > 18f) {
                        val evadeDir = if (abs(trail.prevX - lead.prevX) > 0.015f) {
                            if (trail.prevX >= lead.prevX) 1f else -1f
                        } else {
                            if (trail.x <= 0f) 1f else -1f
                        }

                        // Controlled longitudinal check + gentle evasion without flinging off the asphalt
                        trail.speed = max(lead.speed * 0.76f, trail.speed - (20f + closingSpeed * 0.30f))
                        lead.speed = min(lead.maxSpeed * 1.06f, lead.speed + min(14f, closingSpeed * 0.18f))
                        trail.x = (lead.x + evadeDir * 0.165f).coerceIn(-1.65f, 1.65f)
                        trail.z = min(trail.z, lead.z - 14f)

                        trail.staggerDir = (trail.staggerDir + evadeDir * 0.38f).coerceIn(-0.48f, 0.48f)
                        lead.staggerDir = (lead.staggerDir - evadeDir * 0.20f).coerceIn(-0.35f, 0.35f)
                        trail.bumpWobbleTimer = max(trail.bumpWobbleTimer, 0.22f)
                        lead.bumpWobbleTimer = max(lead.bumpWobbleTimer, 0.14f)

                        trail.hitReactionType = HitReactionType.REAR_IMPACT
                        trail.hitReactionDuration = 0.30f
                        trail.hitReactionTimer = 0.30f
                        trail.hitReactionDir = evadeDir
                        trail.bikeHealth = max(0f, trail.bikeHealth - (1.5f + closingSpeed * 0.02f))

                        val involvesPlayer = trail.isPlayer || lead.isPlayer
                        val nearPlayer = involvesPlayer || abs(trail.z - playerBiker.z) < 360f
                        if (nearPlayer && raceTimeSec - lastBikeBumpTimeSec > 0.22f) {
                            lastBikeBumpTimeSec = raceTimeSec
                            cameraShake = max(cameraShake, if (involvesPlayer) 0.28f else 0.10f)
                            soundEngine.playChainClang()
                        }
                        continue
                    }
                }

                // 2. Side-by-side fairing rubbing: stays locked shoulder-to-shoulder with gentle vibration & friction (NO lane ejection!)
                if (absDz < 20f && absDx < minRubSepX) {
                    val pushDir = if (refDiff >= 0f) 1f else -1f
                    val midX = (a.x + b.x) * 0.5f
                    val halfSep = minRubSepX * 0.5f
                    val targetAX = (midX + pushDir * halfSep).coerceIn(-1.65f, 1.65f)
                    val targetBX = (midX - pushDir * halfSep).coerceIn(-1.65f, 1.65f)
                    // Soft spring separation keeps riders within melee punch/kick range
                    a.x += (targetAX - a.x) * 0.48f
                    b.x += (targetBX - b.x) * 0.48f

                    a.rubTimer = 0.14f
                    b.rubTimer = 0.14f
                    a.rubSide = -pushDir
                    b.rubSide = pushDir

                    // Light fairing friction drag + subtle speed matching so riders can brawl cleanly
                    a.speed *= 0.996f
                    b.speed *= 0.996f
                    val avgSpeed = (a.speed + b.speed) * 0.5f
                    a.speed += (avgSpeed - a.speed) * 0.045f
                    b.speed += (avgSpeed - b.speed) * 0.045f

                    val involvesPlayer = a.isPlayer || b.isPlayer
                    val nearPlayer = involvesPlayer || abs(a.z - playerBiker.z) < 320f
                    if (nearPlayer && raceTimeSec - lastBikeBumpTimeSec > 0.36f) {
                        lastBikeBumpTimeSec = raceTimeSec
                        cameraShake = max(cameraShake, if (involvesPlayer) 0.035f else 0.015f)
                        soundEngine.playBump()
                    }
                }
            }
        }
    }

    private fun resolveRunOverDowned() {
        val downedRiders = ArrayList<Biker>(2)
        if (playerBiker.combatAction == CombatAction.WIPEOUT && !playerBiker.finished) {
            downedRiders.add(playerBiker)
        }
        for (op in opponentBikers) {
            if (op.combatAction == CombatAction.WIPEOUT && !op.finished) downedRiders.add(op)
        }
        if (downedRiders.isEmpty()) return
        if (raceTimeSec - lastRunOverTimeSec < 0.3f) return

        val runners = activeRacersBuffer
        runners.clear()
        if (!playerBiker.finished &&
            playerBiker.combatAction != CombatAction.WIPEOUT &&
            playerBiker.combatAction != CombatAction.REMOUNTING
        ) {
            runners.add(playerBiker)
        }
        for (op in opponentBikers) {
            if (!op.finished &&
                op.combatAction != CombatAction.WIPEOUT &&
                op.combatAction != CombatAction.REMOUNTING
            ) {
                runners.add(op)
            }
        }

        for (runner in runners) {
            if (runner.airborneHeight > 0.45f || runner.speed < 45f) continue
            for (downed in downedRiders) {
                if (runner === downed) continue
                if (abs(runner.z - downed.z) > 20f) continue
                val riderX = downed.x + downed.wipeoutRiderOffsetX * 0.6f
                if (abs(runner.x - riderX) > 0.22f) continue

                lastRunOverTimeSec = raceTimeSec
                runner.airborneHeight = max(runner.airborneHeight, 1.6f)
                runner.airborneVelY = max(runner.airborneVelY, 0.17f * min(runner.speed, 250f))
                runner.airborneGravity = 117.5f
                runner.bumpWobbleTimer = max(runner.bumpWobbleTimer, 0.18f)

                downed.wipeoutFlingHeight = max(downed.wipeoutFlingHeight, 2f)
                downed.wipeoutFlingVelY = max(downed.wipeoutFlingVelY, 55f)
                downed.wipeoutFlingVelX = if (downed.x >= runner.x) 0.55f else -0.55f
                downed.wipeoutLastImpactTime =
                    (downed.wipeoutTotalDuration - downed.wipeoutTimer).coerceAtLeast(0.1f)

                if (runner.isPlayer || downed.isPlayer || abs(runner.z - playerBiker.z) < 420f) {
                    soundEngine.playBump()
                    cameraShake = max(
                        cameraShake,
                        if (runner.isPlayer || downed.isPlayer) 0.42f else 0.14f
                    )
                }
                return
            }
        }
    }

    private data class ObstacleCollider(
        val centerX: Float,
        val coreHalfWidth: Float,
        val grazeHalfWidth: Float,
        val frontDepthZ: Float,
        val backDepthZ: Float,
        val crashReason: String
    )

    private fun resolveObstacleColliders(prop: SceneryProp): List<ObstacleCollider> {
        val sv = prop.scaleVar.coerceIn(0.75f, 1.45f)
        return when (prop.type) {
            SceneryType.GRASS_TUFT,
            SceneryType.WILDFLOWERS,
            SceneryType.SPECTATOR_CROWD,
            SceneryType.START_MARSHAL,
            SceneryType.FINISH_MARSHAL -> emptyList()
            SceneryType.NEON_GANTRY -> listOf(
                ObstacleCollider(prop.offsetX - 1.44f, 0.045f, 0.085f, 14f, 12f, "TERTABRAK TIANG GANTRY!"),
                ObstacleCollider(prop.offsetX + 1.44f, 0.045f, 0.085f, 14f, 12f, "TERTABRAK TIANG GANTRY!")
            )
            SceneryType.PINE_TREE_TALL -> listOf(ObstacleCollider(prop.offsetX, 0.065f * sv, 0.115f * sv, 16f, 12f, "TERTABRAK POHON PINUS!"))
            SceneryType.PINE_TREE_SHORT,
            SceneryType.COASTAL_CYPRESS -> listOf(ObstacleCollider(prop.offsetX, 0.055f * sv, 0.100f * sv, 15f, 12f, "TERTABRAK POHON!"))
            SceneryType.PALM_TREE -> listOf(ObstacleCollider(prop.offsetX, 0.055f * sv, 0.100f * sv, 15f, 12f, "TERTABRAK POHON PALEM!"))
            SceneryType.CACTUS -> listOf(ObstacleCollider(prop.offsetX, 0.060f * sv, 0.105f * sv, 15f, 12f, "TERTABRAK KAKTUS!"))
            SceneryType.ALPINE_BOULDER,
            SceneryType.ROCK_BOULDER -> listOf(ObstacleCollider(prop.offsetX, 0.095f * sv, 0.145f * sv, 16f, 13f, "TERTABRAK BATU!"))
            SceneryType.DESERT_MESA_ROCK -> listOf(ObstacleCollider(prop.offsetX, 0.135f * sv, 0.190f * sv, 18f, 14f, "TERTABRAK TEBING BATU!"))
            SceneryType.WOODEN_POST -> listOf(ObstacleCollider(prop.offsetX, 0.030f, 0.060f, 12f, 10f, "TERTABRAK TIANG JALAN!"))
            SceneryType.CURVE_CHEVRON_LEFT,
            SceneryType.CURVE_CHEVRON_RIGHT -> listOf(ObstacleCollider(prop.offsetX, 0.040f, 0.075f, 12f, 10f, "TERTABRAK RAMBU TIKUNGAN!"))
            SceneryType.STREET_LAMP -> listOf(ObstacleCollider(prop.offsetX, 0.035f, 0.065f, 12f, 10f, "TERTABRAK TIANG LAMPU!"))
            SceneryType.BILLBOARD_RASH,
            SceneryType.BILLBOARD_NITRO -> listOf(ObstacleCollider(prop.offsetX, 0.150f * sv, 0.210f * sv, 16f, 12f, "TERTABRAK PAPAN REKLAME!"))
            SceneryType.POLICE_CAR -> listOf(ObstacleCollider(prop.offsetX, 0.136f, 0.180f, 28f, 15f, "TERTABRAK MOBIL PATROLI!"))
        }
    }

    private fun isSpectatorProp(type: SceneryType): Boolean =
        type == SceneryType.SPECTATOR_CROWD ||
            type == SceneryType.START_MARSHAL ||
            type == SceneryType.FINISH_MARSHAL

    private fun updateHitSceneryProps(dt: Float) {
        var idx = 0
        while (idx < hitSceneryProps.size) {
            val prop = hitSceneryProps[idx]
            prop.hitTimer += dt
            if (prop.hitTimer >= 2.2f) {
                hitSceneryProps.removeAt(idx)
            } else {
                idx++
            }
        }
    }

    private fun checkSceneryCollision(b: Biker, isPlayer: Boolean) {
        if (b.combatAction == CombatAction.WIPEOUT || b.combatAction == CombatAction.REMOUNTING || b.finished) return

        val centerSegIdx = ((b.z / TrackGenerator.SEGMENT_LENGTH).toInt()).coerceIn(0, segments.size - 1)
        val minSeg = (centerSegIdx - 1).coerceAtLeast(0)
        val maxSeg = (centerSegIdx + 1).coerceAtMost(segments.size - 1)
        val bikeCoreHalfW = 0.06f
        val bikeGrazeHalfW = 0.09f

        for (segIdx in minSeg..maxSeg) {
            val seg = segments[segIdx]
            val relZ = seg.worldZ - b.z
            for (prop in seg.props) {
                if (isSpectatorProp(prop.type)) {
                    if (!prop.isHit && b.speed > 10f && relZ in -22f..18f) {
                        val specHalfW = if (prop.type == SceneryType.SPECTATOR_CROWD) {
                            0.24f * prop.scaleVar.coerceIn(0.8f, 1.3f)
                        } else {
                            0.14f
                        }
                        if (abs(b.x - prop.offsetX) < specHalfW + bikeCoreHalfW) {
                            val outSign = if (prop.offsetX >= 0f) 1f else -1f
                            val speedScale = (b.speed / 140f).coerceIn(0.55f, 1.85f)
                            prop.isHit = true
                            prop.hitTimer = 0.001f
                            prop.hitVelX = outSign * (1.8f + (prop.shadeSeed % 5) * 0.22f) * speedScale
                            prop.hitVelY = (2.6f + (prop.shadeSeed % 4) * 0.28f) * speedScale
                            prop.hitSpinDeg = outSign * (340f + (prop.shadeSeed % 7) * 45f) * speedScale
                            hitSceneryProps.add(prop)

                            // Brief impact jolt, inward bounce wobble, and speed drop to the bike
                            val bounceDir = -outSign
                            b.speed = max(0f, b.speed * 0.86f - 6f)
                            b.staggerDir = bounceDir * 0.55f
                            b.bumpWobbleTimer = max(b.bumpWobbleTimer, 0.26f)
                            if (isPlayer) {
                                cameraShake = max(cameraShake, 0.34f)
                                if (b.speed > 80f) {
                                    cameraZoomPunch = max(cameraZoomPunch, 0.14f)
                                }
                                soundEngine.playBump()
                            } else if (abs(b.z - playerBiker.z) < 420f) {
                                soundEngine.playBump()
                            }
                        }
                    }
                    continue
                }
                val colliders = resolveObstacleColliders(prop)
                for (col in colliders) {
                    if (relZ !in -col.frontDepthZ..col.backDepthZ) continue

                    val dx = abs(b.x - col.centerX)
                    val coreCombinedW = col.coreHalfWidth + bikeCoreHalfW
                    val grazeCombinedW = col.grazeHalfWidth + bikeGrazeHalfW
                    if (dx < coreCombinedW) {
                        val pushDir = if (b.x <= col.centerX) -1f else 1f
                        if (b.speed > 32f) {
                            val preCrashSpeed = b.speed
                            val wasStaggered = !isPlayer && (b.combatAction == CombatAction.HIT_STAGGER || abs(b.staggerDir) > 0.2f)
                            val sceneryCrashType = when (prop.type) {
                                SceneryType.ALPINE_BOULDER,
                                SceneryType.ROCK_BOULDER,
                                SceneryType.DESERT_MESA_ROCK,
                                SceneryType.WOODEN_POST,
                                SceneryType.CURVE_CHEVRON_LEFT,
                                SceneryType.CURVE_CHEVRON_RIGHT,
                                SceneryType.POLICE_CAR -> CrashType.ENDO
                                else -> if (b.speed > 135f) CrashType.HIGHSIDE else CrashType.LOWSIDE
                            }
                            val armorMult = if (isPlayer) playerDamageTakenMult else 1f
                            b.x = (col.centerX + pushDir * (coreCombinedW + 0.04f)).coerceIn(-2.05f, 2.05f)
                            b.bikeHealth = max(0f, b.bikeHealth - 12f * armorMult)
                            triggerWipeout(
                                biker = b,
                                isPlayer = isPlayer,
                                reason = col.crashReason,
                                impactX = col.centerX,
                                attackerName = if (wasStaggered) playerBiker.name else "Crash",
                                isHeavyCollision = true,
                                preImpactSpeed = preCrashSpeed,
                                crashType = sceneryCrashType,
                                applyWipeoutBikeDamage = false
                            )
                            if (wasStaggered) {
                                playerBiker.totalKOs++
                            }
                            return
                        } else {
                            // Low-speed solid block: prevent clipping through trees/boulders/posts
                            b.x = (col.centerX + pushDir * (coreCombinedW + 0.02f)).coerceIn(-2.05f, 2.05f)
                            b.speed = min(b.speed, 14f)
                            if (isPlayer) {
                                cameraShake = max(cameraShake, 0.18f)
                            }
                        }
                    } else if (dx < grazeCombinedW && b.speed > 26f) {
                        // Outer bark/bumper graze: lateral stagger & sparks instead of instant fall
                        val pushDir = if (b.x <= col.centerX) -1f else 1f
                        val preScrapeSpeed = b.speed
                        val armorMult = if (isPlayer) playerDamageTakenMult else 1f
                        b.x = (col.centerX + pushDir * (grazeCombinedW + 0.02f)).coerceIn(-2.05f, 2.05f)
                        b.staggerDir = pushDir * 0.55f
                        b.combatAction = CombatAction.HIT_STAGGER
                        b.combatDuration = 0.24f
                        b.combatTimer = 0.24f
                        b.speed *= 0.88f
                        b.bikeHealth = max(0f, b.bikeHealth - 2.5f * armorMult)
                        if (isPlayer) {
                            cameraShake = max(cameraShake, 0.36f)
                            soundEngine.playChainClang()
                        }
                        if (b.bikeHealth <= 0f && preScrapeSpeed > 32f) {
                            triggerWipeout(
                                biker = b,
                                isPlayer = isPlayer,
                                reason = col.crashReason,
                                impactX = col.centerX,
                                attackerName = "Crash",
                                isHeavyCollision = true,
                                preImpactSpeed = preScrapeSpeed,
                                crashType = CrashType.LOWSIDE,
                                applyWipeoutBikeDamage = false
                            )
                            return
                        }
                    }
                }
            }
        }
    }

    /**
     * Punch button shortcut: swings the held weapon once one is picked up, otherwise a smart punch.
     */
    fun triggerPunch() {
        if (playerBiker.weapon != WeaponType.FISTS) {
            triggerPlayerAttack(CombatAction.WEAPON_ATTACK)
        } else {
            triggerSmartAttack(isKick = false)
        }
    }

    /**
     * Automatically selects the attack side toward the nearest rival in combat range,
     * falling back to lane side when no opponent is beside the player.
     */
    fun triggerSmartAttack(isKick: Boolean) {
        val closest = opponentBikers
            .filter { !it.finished && it.combatAction != CombatAction.WIPEOUT && abs(it.z - playerBiker.z) < 260f }
            .minByOrNull { abs(it.z - playerBiker.z) + abs(it.x - playerBiker.x) * 260f }

        val attackRight = if (closest != null) {
            closest.x >= playerBiker.x
        } else {
            playerBiker.x <= 0f
        }

        val action = when {
            isKick && attackRight -> CombatAction.KICK_RIGHT
            isKick -> CombatAction.KICK_LEFT
            attackRight -> CombatAction.PUNCH_RIGHT
            else -> CombatAction.PUNCH_LEFT
        }
        triggerPlayerAttack(action)
    }

    fun triggerPlayerAttack(action: CombatAction) {
        if (!raceStarted) return
        if (playerAttackCooldown > 0f) return
        if (playerBiker.combatAction == CombatAction.WIPEOUT || playerBiker.combatAction == CombatAction.REMOUNTING) return

        playerBiker.combatAction = action
        playerBiker.combatDuration = 0.44f
        playerBiker.combatTimer = 0.44f
        playerAttackCooldown = 0.44f

        when (action) {
            CombatAction.PUNCH_LEFT, CombatAction.PUNCH_RIGHT -> soundEngine.playPunch()
            CombatAction.KICK_LEFT, CombatAction.KICK_RIGHT -> soundEngine.playKick()
            CombatAction.WEAPON_ATTACK -> {
                if (playerBiker.weapon == WeaponType.CHAIN) soundEngine.playChainClang()
                else soundEngine.playKick()
            }
            else -> {}
        }

        val target = opponentBikers.filter { !it.finished && it.combatAction != CombatAction.WIPEOUT }
            .minByOrNull { abs(it.z - playerBiker.z) + abs(it.x - playerBiker.x) * 300f }

        if (target != null) {
            val dz = target.z - playerBiker.z
            val dx = target.x - playerBiker.x

            val isKick = action == CombatAction.KICK_LEFT || action == CombatAction.KICK_RIGHT
            val isWeapon = action == CombatAction.WEAPON_ATTACK
            val rangeZ = if (isWeapon) 58f else 44f
            val rangeX = when {
                isWeapon -> 0.50f
                isKick -> 0.42f
                else -> 0.36f
            }

            val matchesSide = when (action) {
                CombatAction.PUNCH_LEFT, CombatAction.KICK_LEFT -> dx < 0.14f
                CombatAction.PUNCH_RIGHT, CombatAction.KICK_RIGHT -> dx > -0.14f
                CombatAction.WEAPON_ATTACK -> true
                else -> false
            }

            if (abs(dz) < rangeZ && abs(dx) < rangeX && matchesSide) {
                // Tactical Road Rash split:
                // - PUNCH: high HP damage, tiny knockback -> stays beside rival for 4-6 punch brawls
                // - WEAPON: heavy HP damage, moderate jolt -> still followable
                // - KICK: smaller boot damage, strong lateral shove toward traffic/trees/shoulder
                val dmg = when {
                    isKick -> 6f
                    isWeapon -> playerBiker.weapon.damage
                    else -> 10f
                }
                val knockDir = if (dx >= 0f) 1f else -1f
                val knockback = when {
                    isKick -> knockDir * 0.18f
                    isWeapon -> knockDir * 0.11f * playerBiker.weapon.knockback.coerceAtMost(1.35f)
                    else -> knockDir * 0.045f
                }

                applyHitToOpponent(target, dmg, knockback, action)
            }
        }
    }

    private fun applyHitToOpponent(target: Biker, damage: Float, knockback: Float, action: CombatAction) {
        val isKick = action == CombatAction.KICK_LEFT || action == CombatAction.KICK_RIGHT
        val isWeapon = action == CombatAction.WEAPON_ATTACK
        val isPunch = action == CombatAction.PUNCH_LEFT || action == CombatAction.PUNCH_RIGHT
        val isBackhand = isPunch && target.z < playerBiker.z
        val effectiveDamage = if (isBackhand) damage * 0.7f else damage
        val hitDir = if (knockback >= 0f) 1f else -1f

        target.staggerTimer = 0.25f
        target.lastHitByPlayerAt = raceTimeSec
        if (!isBackhand && target.pendingAttackStrikeDelay > 0f && target.weapon.damage > playerBiker.weapon.damage) {
            playerBiker.weapon = target.weapon
            target.weapon = WeaponType.FISTS
            target.pendingAttackStrikeDelay = 0f
            soundEngine.playChainClang()
        }

        target.health -= effectiveDamage
        target.bikeHealth = max(0f, target.bikeHealth - (if (isKick) effectiveDamage * 0.06f else 0f))
        target.x = (target.x + knockback).coerceIn(-1.80f, 1.80f)
        target.staggerDir = when {
            isKick -> hitDir * 0.72f
            isWeapon -> hitDir * 0.42f
            else -> hitDir * 0.22f
        }
        val reactDur = when {
            isKick -> 0.42f
            isWeapon -> 0.36f
            else -> 0.34f
        }
        target.hitReactionType = when {
            isKick -> HitReactionType.KICK_SHOVE
            isWeapon -> HitReactionType.WEAPON_SMACK
            else -> HitReactionType.PUNCH_HEAD
        }
        target.hitReactionDuration = reactDur
        target.hitReactionTimer = reactDur
        target.hitReactionDir = hitDir
        target.combatAction = CombatAction.HIT_STAGGER
        target.combatDuration = reactDur
        target.combatTimer = reactDur
        cameraShake = max(cameraShake, if (isKick) 0.56f else 0.40f)
        cameraShakeDir = hitDir

        val isKO = target.health <= 0f
        if (isKO) {
            playerBiker.totalKOs++
            val koCrashType = if (isKick && abs(target.lean) > 0.35f) CrashType.LOWSIDE else CrashType.HIGHSIDE
            triggerWipeout(
                biker = target,
                isPlayer = false,
                reason = "KNOCKED OUT!",
                impactX = target.x - knockback,
                attackerName = playerBiker.name,
                crashType = koCrashType
            )
            return
        }

        hitStopTimer = max(hitStopTimer, 0.045f)

        val event = CombatHitEvent(
            attackerName = playerBiker.name,
            targetName = target.name,
            action = action,
            damage = effectiveDamage,
            wasKO = false
        )
        val currentEvents = _combatEvents.value.toMutableList()
        currentEvents.add(0, event)
        _combatEvents.value = currentEvents.take(5)
    }

    internal fun canAiInitiateAttack(op: Biker): Boolean {
        if (op.staggerTimer > 0f || op.aiAttackCooldown > 0f) return false
        return when (rivalArchetypeFor(op.id)) {
            RivalArchetype.AGGRESSIVE -> true
            RivalArchetype.DEFENSIVE -> raceTimeSec - op.lastHitByPlayerAt <= 3f
            RivalArchetype.BULLY -> op.z >= playerBiker.z - 300f
        }
    }

    internal fun startAiAttack(attacker: Biker, target: Biker, index: Int) {
        if (target.combatAction == CombatAction.WIPEOUT || target.combatAction == CombatAction.REMOUNTING) return
        val dx = target.x - attacker.x
        val hitDir = if (dx >= 0f) 1f else -1f
        val kickProb = if (abs(target.x) > 0.65f) 0.55f else 0.30f
        val isKick = Random.nextFloat() < kickProb
        val action = if (hitDir < 0f) {
            if (isKick) CombatAction.KICK_LEFT else CombatAction.PUNCH_LEFT
        } else {
            if (isKick) CombatAction.KICK_RIGHT else CombatAction.PUNCH_RIGHT
        }

        attacker.combatAction = action
        attacker.combatDuration = 0.46f
        attacker.combatTimer = 0.46f
        attacker.pendingAttackTargetId = target.id
        // Wait until strike reaches full arm/leg extension (~30% progress) before checking hit
        attacker.pendingAttackStrikeDelay = 0.14f
        if (index in aiTauntCooldowns.indices && aiTauntCooldowns[index] <= 0f) {
            attacker.speechTaunt = RIVAL_TAUNTS[abs(attacker.id.hashCode()) % RIVAL_TAUNTS.size]
            attacker.tauntTimer = 2.0f
            aiTauntCooldowns[index] = 8f
            soundEngine.playTaunt()
        }
    }

    private fun resolvePendingAiAttack(attacker: Biker) {
        val targetId = attacker.pendingAttackTargetId ?: return
        attacker.pendingAttackTargetId = null
        attacker.pendingAttackStrikeDelay = 0f

        val target = if (playerBiker.id == targetId) {
            playerBiker
        } else {
            opponentBikers.firstOrNull { it.id == targetId }
        } ?: return

        if (target.finished ||
            target.combatAction == CombatAction.WIPEOUT ||
            target.combatAction == CombatAction.REMOUNTING
        ) return
        if (target.isPlayer && target.hitReactionTimer > 0.08f) return

        val action = attacker.combatAction
        val isSwingingLeft = action == CombatAction.PUNCH_LEFT || action == CombatAction.KICK_LEFT
        val isSwingingRight = action == CombatAction.PUNCH_RIGHT || action == CombatAction.KICK_RIGHT
        if (!isSwingingLeft && !isSwingingRight) return

        val dz = target.z - attacker.z
        val dx = target.x - attacker.x
        val matchesSide = if (isSwingingLeft) dx < 0.08f else dx > -0.08f
        if (dz !in -36f..54f || abs(dx) >= 0.38f || !matchesSide) return

        val hitDir = if (isSwingingRight) 1f else -1f
        val isKick = action == CombatAction.KICK_LEFT || action == CombatAction.KICK_RIGHT

        attacker.staggerDir = (-hitDir * 0.22f).coerceIn(-1.2f, 1.2f)
        attacker.x = (attacker.x - hitDir * 0.04f).coerceIn(-1.65f, 1.65f)

        val rawDmg = if (isKick) {
            5f
        } else {
            when (attacker.weapon) {
                WeaponType.FISTS -> 9f
                WeaponType.BATON -> 13f
                WeaponType.CHAIN -> 16f
                WeaponType.CROWBAR -> 19f
            }
        }
        val dmg = if (target.isPlayer) rawDmg * playerDamageTakenMult else rawDmg
        val knockback = if (isKick) {
            hitDir * 0.16f * (if (target.isPlayer) playerKnockbackResist else 1f)
        } else {
            hitDir * 0.045f
        }

        target.health -= dmg
        target.bikeHealth = max(0f, target.bikeHealth - (if (isKick) dmg * 0.05f else 0f))
        target.x = (target.x + knockback).coerceIn(-1.65f, 1.65f)
        target.staggerDir = if (isKick) {
            hitDir * 0.62f * (if (target.isPlayer) playerKnockbackResist else 1f)
        } else {
            hitDir * 0.20f
        }
        val reactDur = if (isKick) 0.40f else 0.34f
        target.hitReactionType = if (isKick) HitReactionType.KICK_SHOVE else HitReactionType.PUNCH_HEAD
        target.hitReactionDuration = reactDur
        target.hitReactionTimer = reactDur
        target.hitReactionDir = hitDir
        target.combatAction = CombatAction.HIT_STAGGER
        target.combatDuration = reactDur
        target.combatTimer = reactDur
        target.pendingAttackTargetId = null
        target.pendingAttackStrikeDelay = 0f

        val nearPlayer = attacker.isPlayer || target.isPlayer || abs(attacker.z - playerBiker.z) < 480f
        if (target.isPlayer) {
            cameraShake = max(cameraShake, 0.34f)
        } else if (nearPlayer) {
            cameraShake = max(cameraShake, 0.12f)
        }

        if (nearPlayer) {
            if (isKick) soundEngine.playKick() else soundEngine.playPunch()
        }

        if (target.health <= 0f) {
            attacker.totalKOs++
            val koCrashType = if (isKick && abs(target.lean) > 0.35f) CrashType.LOWSIDE else CrashType.HIGHSIDE
            triggerWipeout(
                biker = target,
                isPlayer = target.isPlayer,
                reason = if (target.isPlayer) {
                    "DIJATUHKAN ${attacker.name.uppercase()}!"
                } else {
                    "DIHANTAM ${attacker.name.uppercase()}!"
                },
                impactX = attacker.x,
                attackerName = attacker.name,
                crashType = koCrashType
            )
        } else if (nearPlayer) {
            val event = CombatHitEvent(
                attackerName = attacker.name,
                targetName = target.name,
                action = action,
                damage = dmg,
                wasKO = false
            )
            val currentEvents = _combatEvents.value.toMutableList()
            currentEvents.add(0, event)
            _combatEvents.value = currentEvents.take(5)
        }
    }

    internal fun triggerWipeout(
        biker: Biker,
        isPlayer: Boolean,
        reason: String,
        impactX: Float,
        attackerName: String,
        isHeavyCollision: Boolean = false,
        preImpactSpeed: Float = biker.speed,
        crashType: CrashType = CrashType.HIGHSIDE,
        applyWipeoutBikeDamage: Boolean = true
    ) {
        if (isPlayer && !policeFineCharged) {
            val policeNear = opponentBikers.any { it.isPolice && !it.finished && abs(it.z - biker.z) < 600f }
            if (policeNear) policeFines += 250
            policeFineCharged = true
        }

        val healthDepleted = biker.health <= 0f || biker.bikeHealth <= 0f
        val isFatal = isPlayer && ((isHeavyCollision && preImpactSpeed >= 125f) || healthDepleted)

        val totalDur = when {
            crashType == CrashType.HEAD_ON && isPlayer -> 4.00f
            isPlayer -> 3.80f
            else -> 4.05f
        }
        biker.health = 0f
        if (applyWipeoutBikeDamage) {
            val wipeoutBikeDmg = (if (isHeavyCollision) 11f else 7f) * (if (isPlayer) playerDamageTakenMult else 1f)
            biker.bikeHealth = max(0f, biker.bikeHealth - wipeoutBikeDmg)
        }
        biker.wheelieAmount = 0f
        biker.brakeDiveAmount = 0f
        biker.aeroTuckAmount = 0f
        biker.combatAction = CombatAction.WIPEOUT
        biker.wipeoutTotalDuration = totalDur
        biker.wipeoutTimer = totalDur
        biker.wipeoutReason = reason
        biker.wipeoutCrashType = crashType
        biker.wipeoutLaunchSpeed = preImpactSpeed.coerceIn(85f, 240f)
        biker.wipeoutDirX = when {
            impactX > biker.x + 0.04f -> -1f
            impactX < biker.x - 0.04f -> 1f
            biker.x >= 0f -> -1f
            else -> 1f
        }
        val d = biker.wipeoutDirX
        val initSpeedScale = (biker.wipeoutLaunchSpeed / 180f).coerceIn(0.65f, 1.35f)
        biker.wipeoutBikeSlideX = 0f
        biker.wipeoutBikeHeight = 0f
        biker.wipeoutBikeRollDeg = 0f
        biker.wipeoutBikePitchDeg = 0f
        biker.wipeoutRiderOffsetX = 0f
        biker.wipeoutRiderOffsetZ = 0f
        biker.wipeoutRiderHeight = 0f
        biker.wipeoutFlingOffsetX = 0f
        biker.wipeoutFlingVelX = 0f
        biker.wipeoutFlingHeight = 0f
        biker.wipeoutFlingVelY = 0f
        biker.wipeoutTumbleDeg = 0f
        biker.wipeoutRiderSquashY = 1f
        biker.wipeoutStandProgress = 0f
        biker.wipeoutLastImpactTime = -1f
        biker.wipeoutStandUpPhase = 0f
        biker.wipeoutRunPhase = 0f
        biker.wipeoutBikeLiftPhase = 0f
        biker.isRunningToBike = false
        biker.runBackDirX = 0f
        biker.runBackDirZ = 0f
        biker.isRemounting = false
        biker.remountProgress = 0f
        when (crashType) {
            CrashType.HEAD_ON, CrashType.ENDO -> {
                biker.ragdollTorsoDeg = d * 24f
                biker.ragdollTorsoVel = d * (380f + 130f * initSpeedScale)
                biker.ragdollSpineBendDeg = -d * 24f
                biker.ragdollSpineVel = -d * 180f
                biker.ragdollNeckBendDeg = -d * 20f
                biker.ragdollNeckVel = -d * 240f
                biker.ragdollArmLUpperDeg = -d * 120f
                biker.ragdollArmLUpperVel = -d * 220f
                biker.ragdollArmLLowerDeg = d * 42f
                biker.ragdollArmLLowerVel = d * 150f
                biker.ragdollArmRUpperDeg = -d * 68f
                biker.ragdollArmRUpperVel = d * 160f
                biker.ragdollArmRLowerDeg = d * 55f
                biker.ragdollArmRLowerVel = -d * 140f
                biker.ragdollThighLDeg = -d * 42f
                biker.ragdollThighLVel = -d * 170f
                biker.ragdollCalfLDeg = d * 68f
                biker.ragdollCalfLVel = d * 140f
                biker.ragdollThighRDeg = d * 22f
                biker.ragdollThighRVel = d * 190f
                biker.ragdollCalfRDeg = d * 52f
                biker.ragdollCalfRVel = -d * 120f
            }
            CrashType.HIGHSIDE -> {
                biker.ragdollTorsoDeg = d * 38f
                biker.ragdollTorsoVel = d * (430f + 150f * initSpeedScale)
                biker.ragdollSpineBendDeg = d * 22f
                biker.ragdollSpineVel = d * 160f
                biker.ragdollNeckBendDeg = d * 18f
                biker.ragdollNeckVel = d * 210f
                biker.ragdollArmLUpperDeg = -d * 135f
                biker.ragdollArmLUpperVel = -d * 280f
                biker.ragdollArmLLowerDeg = d * 34f
                biker.ragdollArmLLowerVel = d * 120f
                biker.ragdollArmRUpperDeg = d * 96f
                biker.ragdollArmRUpperVel = d * 250f
                biker.ragdollArmRLowerDeg = d * 48f
                biker.ragdollArmRLowerVel = -d * 140f
                biker.ragdollThighLDeg = -d * 56f
                biker.ragdollThighLVel = -d * 230f
                biker.ragdollCalfLDeg = d * 58f
                biker.ragdollCalfLVel = d * 180f
                biker.ragdollThighRDeg = d * 44f
                biker.ragdollThighRVel = d * 210f
                biker.ragdollCalfRDeg = d * 62f
                biker.ragdollCalfRVel = -d * 160f
            }
            CrashType.LOWSIDE -> {
                biker.ragdollTorsoDeg = d * 62f
                biker.ragdollTorsoVel = d * (175f + 75f * initSpeedScale)
                biker.ragdollSpineBendDeg = d * 14f
                biker.ragdollSpineVel = d * 110f
                biker.ragdollNeckBendDeg = -d * 12f
                biker.ragdollNeckVel = -d * 130f
                biker.ragdollArmLUpperDeg = -d * 78f
                biker.ragdollArmLUpperVel = -d * 150f
                biker.ragdollArmLLowerDeg = d * 38f
                biker.ragdollArmLLowerVel = d * 90f
                biker.ragdollArmRUpperDeg = d * 108f
                biker.ragdollArmRUpperVel = d * 160f
                biker.ragdollArmRLowerDeg = d * 26f
                biker.ragdollArmRLowerVel = d * 80f
                biker.ragdollThighLDeg = -d * 28f
                biker.ragdollThighLVel = -d * 110f
                biker.ragdollCalfLDeg = d * 44f
                biker.ragdollCalfLVel = d * 110f
                biker.ragdollThighRDeg = d * 34f
                biker.ragdollThighRVel = d * 130f
                biker.ragdollCalfRDeg = d * 28f
                biker.ragdollCalfRVel = -d * 90f
            }
        }
        biker.isAccelerating = false
        biker.isNitroActive = false
        biker.offRoadSlipRisk = 0f
        biker.turnHoldTimer = 0f
        biker.turnHoldDir = 0f
        biker.deepLean = 0f
        biker.isOnGrassOrPlant = false
        biker.bumpWobbleTimer = 0f
        biker.inPuddleTimer = 0f
        biker.inPuddleSpray = 0f
        biker.puddleTurnExposure = 0f
        biker.pendingAttackTargetId = null
        biker.pendingAttackStrikeDelay = 0f

        if (isFatal) {
            hitStopTimer = if (crashType == CrashType.HEAD_ON) 0.115f else 0.095f
            fatalFlashAlpha = if (crashType == CrashType.HEAD_ON) 0.75f else 0.68f
            fatalVignetteAlpha = 0.78f
            cameraZoomPunch = if (crashType == CrashType.HEAD_ON) 1.25f else 1.0f
            cameraShake = max(cameraShake, if (crashType == CrashType.HEAD_ON) 1.55f else 1.38f)
            soundEngine.playCrash()
        } else if (isPlayer || abs(biker.z - playerBiker.z) < 420f) {
            cameraShake = max(cameraShake, if (isPlayer) 0.92f else 0.72f)
            soundEngine.playCrash()
        }

        val event = CombatHitEvent(
            attackerName = attackerName,
            targetName = biker.name,
            action = CombatAction.WIPEOUT,
            damage = 100f,
            wasKO = true
        )
        val currentEvents = _combatEvents.value.toMutableList()
        currentEvents.add(0, event)
        _combatEvents.value = currentEvents.take(5)
    }

    private fun updateWipeoutPhysics(b: Biker, dt: Float, isPlayer: Boolean) {
        b.isAccelerating = false
        if (b.wipeoutFlingHeight > 0f || b.wipeoutFlingVelY > 0f || abs(b.wipeoutFlingOffsetX) > 0.001f) {
            b.wipeoutFlingHeight += b.wipeoutFlingVelY * dt
            b.wipeoutFlingVelY -= 130f * dt
            b.wipeoutFlingOffsetX += b.wipeoutFlingVelX * dt
            b.wipeoutFlingVelX *= (1f - dt * 2.2f).coerceIn(0f, 1f)
            if (b.wipeoutFlingHeight <= 0f) {
                b.wipeoutFlingHeight = 0f
                b.wipeoutFlingVelY = 0f
                b.wipeoutFlingVelX = 0f
            }
        }
        b.wipeoutTimer = max(0f, b.wipeoutTimer - dt)
        val decelRate = when (b.wipeoutCrashType) {
            CrashType.HEAD_ON -> 290f
            CrashType.ENDO -> 240f
            CrashType.LOWSIDE -> 115f
            CrashType.HIGHSIDE -> 145f
        }
        b.speed = max(0f, b.speed - decelRate * dt)
        b.staggerDir *= (1f - dt * 2.4f).coerceIn(0f, 1f)

        // Slide forward smoothly on decaying momentum
        val slideZ = (b.speed / 3.6f) * dt * 8.2f
        b.z += slideZ

        val totalDur = b.wipeoutTotalDuration.coerceAtLeast(3.1f)
        val elapsed = (totalDur - b.wipeoutTimer).coerceAtLeast(0f)
        val speedScale = (b.wipeoutLaunchSpeed / 180f).coerceIn(0.65f, 1.35f)
        val pi = Math.PI.toFloat()
        val bikeStandStart = totalDur - 0.72f
        val stage4Start = totalDur - 1.58f

        // 1. Bike motion tailored to crash mechanics
        when (b.wipeoutCrashType) {
            CrashType.HEAD_ON -> {
                val baseBikeSlideX = -b.wipeoutDirX * (0.045f * speedScale)
                if (elapsed < 0.36f) {
                    val u = (elapsed / 0.36f).coerceIn(0f, 1f)
                    val easeOut = 1f - (1f - u) * (1f - u)
                    b.wipeoutBikeHeight = sin(u * pi) * 18f * speedScale
                    b.wipeoutBikePitchDeg = -28f * sin(u * pi)
                    b.wipeoutBikeRollDeg = -b.wipeoutDirX * 76f * easeOut
                    b.wipeoutBikeSlideX = baseBikeSlideX * 0.65f * easeOut
                    b.wipeoutBikeLiftPhase = 0f
                } else if (elapsed < bikeStandStart) {
                    val su = ((elapsed - 0.36f) / (bikeStandStart - 0.36f)).coerceIn(0f, 1f)
                    val ease = 1f - (1f - su) * (1f - su)
                    b.wipeoutBikeHeight = 0f
                    b.wipeoutBikePitchDeg = 0f
                    b.wipeoutBikeRollDeg = -b.wipeoutDirX * (76f + 12f * ease)
                    b.wipeoutBikeSlideX = baseBikeSlideX * (0.65f + 0.35f * ease)
                    b.wipeoutBikeLiftPhase = 0f
                } else {
                    val upU = ((elapsed - bikeStandStart) / (totalDur - bikeStandStart).coerceAtLeast(0.25f)).coerceIn(0f, 1f)
                    val smoothUp = upU * upU * (3f - 2f * upU)
                    b.wipeoutBikeHeight = 0f
                    b.wipeoutBikePitchDeg = 0f
                    b.wipeoutBikeRollDeg = -b.wipeoutDirX * 88f * (1f - smoothUp)
                    b.wipeoutBikeSlideX = baseBikeSlideX * (1f - smoothUp)
                    b.wipeoutBikeLiftPhase = smoothUp
                }
            }
            CrashType.LOWSIDE -> {
                val baseBikeSlideX = -b.wipeoutDirX * (0.055f * speedScale)
                if (elapsed < 0.24f) {
                    val u = (elapsed / 0.24f).coerceIn(0f, 1f)
                    val easeOut = 1f - (1f - u) * (1f - u)
                    b.wipeoutBikeHeight = sin(u * pi) * 5f * speedScale
                    b.wipeoutBikePitchDeg = 0f
                    b.wipeoutBikeRollDeg = -b.wipeoutDirX * 84f * easeOut
                    b.wipeoutBikeSlideX = baseBikeSlideX * 0.35f * easeOut
                    b.wipeoutBikeLiftPhase = 0f
                } else if (elapsed < bikeStandStart) {
                    val su = ((elapsed - 0.24f) / (bikeStandStart - 0.24f)).coerceIn(0f, 1f)
                    val slideEase = 1f - (1f - su) * (1f - su) * (1f - su)
                    b.wipeoutBikeHeight = 0f
                    b.wipeoutBikePitchDeg = 0f
                    b.wipeoutBikeRollDeg = -b.wipeoutDirX * (84f + 8f * slideEase)
                    b.wipeoutBikeSlideX = baseBikeSlideX * (0.35f + 0.65f * slideEase)
                    b.wipeoutBikeLiftPhase = 0f
                } else {
                    val upU = ((elapsed - bikeStandStart) / (totalDur - bikeStandStart).coerceAtLeast(0.25f)).coerceIn(0f, 1f)
                    val smoothUp = upU * upU * (3f - 2f * upU)
                    b.wipeoutBikeHeight = 0f
                    b.wipeoutBikePitchDeg = 0f
                    b.wipeoutBikeRollDeg = -b.wipeoutDirX * 92f * (1f - smoothUp)
                    b.wipeoutBikeSlideX = baseBikeSlideX * (1f - smoothUp)
                    b.wipeoutBikeLiftPhase = smoothUp
                }
            }
            CrashType.ENDO -> {
                val baseBikeSlideX = -b.wipeoutDirX * (0.045f * speedScale)
                if (elapsed < 0.54f) {
                    val u = (elapsed / 0.54f).coerceIn(0f, 1f)
                    val pitchUp = sin((u * 0.85f) * pi).coerceAtLeast(0f)
                    b.wipeoutBikeHeight = sin(u * pi) * 28f * speedScale
                    b.wipeoutBikePitchDeg = pitchUp * 112f
                    b.wipeoutBikeRollDeg = -b.wipeoutDirX * 42f * u
                    b.wipeoutBikeSlideX = baseBikeSlideX * 0.45f * u
                    b.wipeoutBikeLiftPhase = 0f
                } else if (elapsed < 0.88f) {
                    val bu = ((elapsed - 0.54f) / 0.34f).coerceIn(0f, 1f)
                    b.wipeoutBikeHeight = sin(bu * pi) * 12f * speedScale
                    b.wipeoutBikePitchDeg = 48f * (1f - bu)
                    b.wipeoutBikeRollDeg = -b.wipeoutDirX * (42f + 46f * bu)
                    b.wipeoutBikeSlideX = baseBikeSlideX * (0.45f + 0.35f * bu)
                    b.wipeoutBikeLiftPhase = 0f
                } else if (elapsed < bikeStandStart) {
                    val su = ((elapsed - 0.88f) / (bikeStandStart - 0.88f)).coerceIn(0f, 1f)
                    val ease = 1f - (1f - su) * (1f - su)
                    b.wipeoutBikeHeight = 0f
                    b.wipeoutBikePitchDeg = 0f
                    b.wipeoutBikeRollDeg = -b.wipeoutDirX * (88f + 4f * ease)
                    b.wipeoutBikeSlideX = baseBikeSlideX * (0.80f + 0.20f * ease)
                    b.wipeoutBikeLiftPhase = 0f
                } else {
                    val upU = ((elapsed - bikeStandStart) / (totalDur - bikeStandStart).coerceAtLeast(0.25f)).coerceIn(0f, 1f)
                    val smoothUp = upU * upU * (3f - 2f * upU)
                    b.wipeoutBikeHeight = 0f
                    b.wipeoutBikePitchDeg = 0f
                    b.wipeoutBikeRollDeg = -b.wipeoutDirX * 92f * (1f - smoothUp)
                    b.wipeoutBikeSlideX = baseBikeSlideX * (1f - smoothUp)
                    b.wipeoutBikeLiftPhase = smoothUp
                }
            }
            CrashType.HIGHSIDE -> {
                val baseBikeSlideX = -b.wipeoutDirX * (0.050f * speedScale)
                if (elapsed < 0.48f) {
                    val u = (elapsed / 0.48f).coerceIn(0f, 1f)
                    val easeOut = 1f - (1f - u) * (1f - u)
                    b.wipeoutBikeHeight = sin(u * pi) * 34f * speedScale
                    b.wipeoutBikePitchDeg = 0f
                    b.wipeoutBikeRollDeg = -b.wipeoutDirX * 78f * easeOut
                    b.wipeoutBikeSlideX = baseBikeSlideX * 0.45f * easeOut
                    b.wipeoutBikeLiftPhase = 0f
                } else if (elapsed < 0.86f) {
                    val bu = ((elapsed - 0.48f) / 0.38f).coerceIn(0f, 1f)
                    val easeOut = 1f - (1f - bu) * (1f - bu)
                    b.wipeoutBikeHeight = sin(bu * pi) * 12f * speedScale
                    b.wipeoutBikePitchDeg = 0f
                    b.wipeoutBikeRollDeg = -b.wipeoutDirX * (78f + 16f * easeOut)
                    b.wipeoutBikeSlideX = baseBikeSlideX * (0.45f + 0.35f * easeOut)
                    b.wipeoutBikeLiftPhase = 0f
                } else if (elapsed < bikeStandStart) {
                    val su = ((elapsed - 0.86f) / (bikeStandStart - 0.86f)).coerceIn(0f, 1f)
                    val frictionEase = 1f - (1f - su) * (1f - su) * (1f - su)
                    b.wipeoutBikeHeight = 0f
                    b.wipeoutBikePitchDeg = 0f
                    b.wipeoutBikeRollDeg = -b.wipeoutDirX * 94f
                    b.wipeoutBikeSlideX = baseBikeSlideX * (0.80f + 0.20f * frictionEase)
                    b.wipeoutBikeLiftPhase = 0f
                } else {
                    val upU = ((elapsed - bikeStandStart) / (totalDur - bikeStandStart).coerceAtLeast(0.25f)).coerceIn(0f, 1f)
                    val smoothUp = upU * upU * (3f - 2f * upU)
                    b.wipeoutBikeHeight = 0f
                    b.wipeoutBikePitchDeg = 0f
                    b.wipeoutBikeRollDeg = -b.wipeoutDirX * 94f * (1f - smoothUp)
                    b.wipeoutBikeSlideX = baseBikeSlideX * (1f - smoothUp)
                    b.wipeoutBikeLiftPhase = smoothUp
                }
            }
        }

        // 2. Rider kinematics tailored to each crash type
        val s1End: Float
        val s2End: Float
        val peakHeight: Float
        val peakAirOffsetX: Float
        val peakAirOffsetZ: Float
        val endSlideOffsetX: Float
        val endSlideOffsetZ: Float
        val airTumbleDeg: Float
        val bounceExtraDeg: Float
        val rollExtraDeg: Float
        val b1Peak: Float
        val b2Peak: Float
        val b3Peak: Float

        when (b.wipeoutCrashType) {
            CrashType.HEAD_ON -> {
                // Newton inertia ejection: flies straight forward over handlebars with hard forward tumbles
                s1End = 0.82f
                s2End = 1.66f
                peakHeight = 64f * speedScale
                peakAirOffsetX = b.wipeoutDirX * (0.14f * speedScale)
                peakAirOffsetZ = 152f * speedScale
                endSlideOffsetX = b.wipeoutDirX * (0.20f * speedScale)
                endSlideOffsetZ = 220f * speedScale
                airTumbleDeg = 320f
                bounceExtraDeg = 140f
                rollExtraDeg = 45f
                b1Peak = 24f * speedScale
                b2Peak = 10f * speedScale
                b3Peak = 0f
            }
            CrashType.LOWSIDE -> {
                // Quick drop to asphalt + long low lateral & forward slide
                s1End = 0.36f
                s2End = 1.10f
                peakHeight = 16f * speedScale
                peakAirOffsetX = b.wipeoutDirX * (0.22f * speedScale)
                peakAirOffsetZ = 44f * speedScale
                endSlideOffsetX = b.wipeoutDirX * (0.46f * speedScale)
                endSlideOffsetZ = 118f * speedScale
                airTumbleDeg = 110f
                bounceExtraDeg = 85f
                rollExtraDeg = 35f
                b1Peak = 8f * speedScale
                b2Peak = 3f * speedScale
                b3Peak = 0f
            }
            CrashType.ENDO -> {
                // Pitch-over-handlebars somersault straight forward & down
                s1End = 0.72f
                s2End = 1.56f
                peakHeight = 76f * speedScale
                peakAirOffsetX = b.wipeoutDirX * (0.10f * speedScale)
                peakAirOffsetZ = 108f * speedScale
                endSlideOffsetX = b.wipeoutDirX * (0.16f * speedScale)
                endSlideOffsetZ = 158f * speedScale
                airTumbleDeg = 270f
                bounceExtraDeg = 135f
                rollExtraDeg = 38f
                b1Peak = 22f * speedScale
                b2Peak = 8f * speedScale
                b3Peak = 0f
            }
            CrashType.HIGHSIDE -> {
                // Violent upward catapult + 3 high elastic bounces + multi-spin
                s1End = 0.96f
                s2End = 1.88f
                peakHeight = 104f * speedScale
                peakAirOffsetX = b.wipeoutDirX * (0.34f * speedScale)
                peakAirOffsetZ = 82f * speedScale
                endSlideOffsetX = b.wipeoutDirX * (0.50f * speedScale)
                endSlideOffsetZ = 132f * speedScale
                airTumbleDeg = 340f
                bounceExtraDeg = 170f
                rollExtraDeg = 46f
                b1Peak = 31f * speedScale
                b2Peak = 13.5f * speedScale
                b3Peak = 5.5f * speedScale
            }
        }
        val s3End = stage4Start.coerceAtLeast(s2End + 0.22f)
        val totalEndDeg = airTumbleDeg + bounceExtraDeg + rollExtraDeg
        val d = if (b.wipeoutDirX < 0f) -1f else 1f
        var impactJustOccurred = false
        var impactStrength = 0.6f

        b.isRunningToBike = false
        b.runBackDirX = 0f
        b.runBackDirZ = 0f
        b.isRemounting = false
        b.remountProgress = 0f

        when {
            elapsed < s1End -> {
                val u = (elapsed / s1End).coerceIn(0f, 1f)
                val easeOut = 1f - (1f - u) * (1f - u)
                val spinEase = 1f - (1f - u) * (1f - u) * 0.35f
                b.wipeoutRiderHeight = (4f * peakHeight) * u * (1f - u)
                b.wipeoutRiderOffsetX = peakAirOffsetX * easeOut
                b.wipeoutRiderOffsetZ = peakAirOffsetZ * easeOut
                b.wipeoutTumbleDeg = d * (airTumbleDeg * (0.68f * u + 0.32f * spinEase))
                b.wipeoutRiderSquashY = 1f + 0.08f * sin(u * pi)
                b.wipeoutStandProgress = 0f
                b.wipeoutStandUpPhase = 0f
            }
            elapsed < s2End -> {
                val su = ((elapsed - s1End) / (s2End - s1End)).coerceIn(0f, 1f)
                val easeSlide = 1f - (1f - su) * (1f - su)
                b.wipeoutRiderOffsetX = peakAirOffsetX + (endSlideOffsetX - peakAirOffsetX) * (easeSlide * 0.78f)
                b.wipeoutRiderOffsetZ = peakAirOffsetZ + (endSlideOffsetZ - peakAirOffsetZ) * (easeSlide * 0.78f)
                b.wipeoutTumbleDeg = d * (airTumbleDeg + bounceExtraDeg * easeSlide)
                b.wipeoutStandProgress = 0f
                b.wipeoutStandUpPhase = 0f

                val s2Span = (s2End - s1End).coerceAtLeast(0.2f)
                val b1End = s1End + s2Span * 0.43f
                val b2End = s1End + s2Span * 0.75f
                val (localU, peakH, contactTime) = when {
                    elapsed < b1End -> Triple((elapsed - s1End) / (b1End - s1End), b1Peak, s1End)
                    elapsed < b2End || b3Peak <= 0.1f -> Triple((elapsed - b1End) / ((if (b3Peak <= 0.1f) s2End else b2End) - b1End), b2Peak, b1End)
                    else -> Triple((elapsed - b2End) / (s2End - b2End), b3Peak, b2End)
                }
                val bu = localU.coerceIn(0f, 1f)
                b.wipeoutRiderHeight = (4f * peakH) * bu * (1f - bu)

                if (b.wipeoutLastImpactTime < contactTime - 0.02f) {
                    b.wipeoutLastImpactTime = contactTime
                    impactJustOccurred = true
                    impactStrength = when {
                        contactTime <= s1End + 0.05f -> 1.0f
                        contactTime <= b1End + 0.05f -> 0.65f
                        else -> 0.40f
                    }
                    if (isPlayer && contactTime <= b1End + 0.05f) {
                        cameraShake = max(cameraShake, if (contactTime <= s1End + 0.05f) 0.45f else 0.22f)
                    }
                }

                val sinceContact = (elapsed - contactTime).coerceAtLeast(0f)
                b.wipeoutRiderSquashY = if (sinceContact < 0.14f) {
                    val squashAmt = when {
                        contactTime <= s1End + 0.05f -> 0.24f
                        contactTime <= b1End + 0.05f -> 0.14f
                        else -> 0.08f
                    }
                    1f - squashAmt * sin((sinceContact / 0.14f) * pi)
                } else {
                    1f + 0.04f * sin(bu * pi)
                }
            }
            elapsed < s3End -> {
                val ru = ((elapsed - s2End) / (s3End - s2End)).coerceIn(0f, 1f)
                val rollEase = 1f - (1f - ru) * (1f - ru) * (1f - ru)
                b.wipeoutRiderHeight = 0f
                b.wipeoutRiderOffsetX = peakAirOffsetX + (endSlideOffsetX - peakAirOffsetX) * (0.78f + 0.22f * rollEase)
                b.wipeoutRiderOffsetZ = peakAirOffsetZ + (endSlideOffsetZ - peakAirOffsetZ) * (0.78f + 0.22f * rollEase)
                b.wipeoutTumbleDeg = d * (airTumbleDeg + bounceExtraDeg + rollExtraDeg * rollEase)
                b.wipeoutRiderSquashY += (1f - b.wipeoutRiderSquashY) * min(1f, dt * 14f)
                b.wipeoutStandProgress = 0f
                b.wipeoutStandUpPhase = 0f
                if (b.wipeoutLastImpactTime < s2End - 0.02f) {
                    b.wipeoutLastImpactTime = s2End
                    impactJustOccurred = true
                    impactStrength = 0.35f
                }
            }
            else -> {
                val upU = ((elapsed - s3End) / (totalDur - s3End).coerceAtLeast(0.65f)).coerceIn(0f, 1f)
                b.wipeoutRiderSquashY = 1f
                b.wipeoutTumbleDeg = 0f

                if (upU < 0.22f) {
                    // Beat 1: Push up & climb to feet from asphalt sprawl (~0.35s)
                    val gU = (upU / 0.22f).coerceIn(0f, 1f)
                    val getUpSmooth = gU * gU * (3f - 2f * gU)
                    b.wipeoutStandUpPhase = getUpSmooth
                    b.wipeoutStandProgress = 0f
                    b.wipeoutRiderHeight = 0f
                    b.wipeoutRiderOffsetX = endSlideOffsetX
                    b.wipeoutRiderOffsetZ = endSlideOffsetZ

                    val runDir = if (endSlideOffsetX >= 0f) -1f else 1f
                    val targetTorso = if (gU < 0.52f) {
                        val p = gU / 0.52f
                        b.ragdollTorsoDeg + (runDir * 36f - b.ragdollTorsoDeg) * min(1f, dt * (7f + 7f * p))
                    } else {
                        runDir * 18f
                    }
                    b.ragdollTorsoDeg += (targetTorso - b.ragdollTorsoDeg) * min(1f, dt * 11f)
                    b.ragdollSpineBendDeg += (runDir * (22f * (1f - getUpSmooth) + 8f) - b.ragdollSpineBendDeg) * min(1f, dt * 12f)
                    b.ragdollNeckBendDeg += (-runDir * 12f - b.ragdollNeckBendDeg) * min(1f, dt * 12f)

                    val crouchFactor = sin(gU * pi)
                    b.ragdollThighLDeg += ((-runDir * 28f * crouchFactor - runDir * 8f) - b.ragdollThighLDeg) * min(1f, dt * 12f)
                    b.ragdollCalfLDeg += ((runDir * (68f * crouchFactor + 14f)) - b.ragdollCalfLDeg) * min(1f, dt * 12f)
                    b.ragdollThighRDeg += ((runDir * 18f * crouchFactor + runDir * 6f) - b.ragdollThighRDeg) * min(1f, dt * 12f)
                    b.ragdollCalfRDeg += ((runDir * (54f * crouchFactor + 12f)) - b.ragdollCalfRDeg) * min(1f, dt * 12f)
                    b.ragdollArmLUpperDeg += ((-runDir * 82f * (1f - getUpSmooth) - runDir * 14f) - b.ragdollArmLUpperDeg) * min(1f, dt * 12f)
                    b.ragdollArmLLowerDeg += (-52f * runDir - b.ragdollArmLLowerDeg) * min(1f, dt * 12f)
                    b.ragdollArmRUpperDeg += ((runDir * 42f * (1f - getUpSmooth) - runDir * 12f) - b.ragdollArmRUpperDeg) * min(1f, dt * 12f)
                    b.ragdollArmRLowerDeg += (-58f * runDir - b.ragdollArmRLowerDeg) * min(1f, dt * 12f)
                } else if (upU < 0.54f) {
                    // Beat 2: Jog briskly toward the fallen bike's left side (~0.51s)
                    val rU = ((upU - 0.22f) / 0.32f).coerceIn(0f, 1f)
                    val runSmooth = rU * rU * (3f - 2f * rU)
                    val bikeSideX = b.wipeoutBikeSlideX - 0.08f
                    val bikeSideZ = -4f
                    b.wipeoutStandUpPhase = 1f
                    b.wipeoutStandProgress = runSmooth
                    b.wipeoutRiderOffsetX = endSlideOffsetX * (1f - runSmooth) + bikeSideX * runSmooth
                    b.wipeoutRiderOffsetZ = endSlideOffsetZ * (1f - runSmooth) + bikeSideZ * runSmooth
                    b.wipeoutRunPhase += dt * 16.5f
                    val stride = sin(b.wipeoutRunPhase)
                    val arriveDamp = (1f - ((rU - 0.80f) / 0.20f).coerceIn(0f, 1f))
                    b.wipeoutRiderHeight = abs(stride) * 5.2f * arriveDamp

                    val runDx = bikeSideX - endSlideOffsetX
                    val runDz = bikeSideZ - endSlideOffsetZ
                    val runDir = if (runDx >= 0f) 1f else -1f
                    b.isRunningToBike = true
                    b.runBackDirX = runDx
                    b.runBackDirZ = runDz
                    val leanTarget = runDir * 15f * arriveDamp
                    b.ragdollTorsoDeg += (leanTarget - b.ragdollTorsoDeg) * min(1f, dt * 14f)
                    b.ragdollSpineBendDeg += (runDir * 10f * arriveDamp - b.ragdollSpineBendDeg) * min(1f, dt * 14f)
                    b.ragdollNeckBendDeg += (-runDir * 10f * arriveDamp - b.ragdollNeckBendDeg) * min(1f, dt * 14f)
                    b.ragdollThighLDeg = -runDir * stride * 42f * arriveDamp
                    b.ragdollCalfLDeg = runDir * (max(0f, -stride) * 76f + 16f) * arriveDamp
                    b.ragdollThighRDeg = runDir * stride * 42f * arriveDamp
                    b.ragdollCalfRDeg = runDir * (max(0f, stride) * 76f + 16f) * arriveDamp
                    b.ragdollArmLUpperDeg = runDir * (stride * 44f - 8f) * arriveDamp
                    b.ragdollArmLLowerDeg = -64f * runDir * arriveDamp
                    b.ragdollArmRUpperDeg = runDir * (-stride * 44f - 8f) * arriveDamp
                    b.ragdollArmRLowerDeg = -64f * runDir * arriveDamp
                } else {
                    // Beat 3: Crouch, hoist bike upright, swing leg over & sit ready to throttle (~0.72s)
                    val lU = ((upU - 0.54f) / 0.46f).coerceIn(0f, 1f)
                    val liftSmooth = lU * lU * (3f - 2f * lU)
                    val crouchCurve = sin(lU * pi)
                    val reachFactor = (1f - liftSmooth * 0.55f)
                    val bikeSideX = (b.wipeoutBikeSlideX - 0.08f) * (1f - liftSmooth)
                    b.isRemounting = true
                    b.remountProgress = lU
                    b.wipeoutStandUpPhase = 1f
                    b.wipeoutStandProgress = 1f
                    b.wipeoutRiderHeight = 0f
                    b.wipeoutRiderOffsetX = bikeSideX
                    b.wipeoutRiderOffsetZ = -4f * (1f - liftSmooth)

                    val grabDir = if (b.wipeoutDirX < 0f) -1f else 1f
                    b.ragdollTorsoDeg = grabDir * 16f * crouchCurve
                    b.ragdollSpineBendDeg = grabDir * 14f * crouchCurve
                    b.ragdollNeckBendDeg = -grabDir * 12f * crouchCurve
                    b.ragdollThighLDeg = -26f * crouchCurve - 6f * liftSmooth
                    b.ragdollCalfLDeg = 42f * crouchCurve + 8f * liftSmooth
                    b.ragdollThighRDeg = 22f * crouchCurve + 6f * liftSmooth
                    b.ragdollCalfRDeg = 36f * crouchCurve + 8f * liftSmooth
                    b.ragdollArmLUpperDeg = -34f * reachFactor - 12f * liftSmooth
                    b.ragdollArmLLowerDeg = -28f * crouchCurve - 14f * liftSmooth
                    b.ragdollArmRUpperDeg = 34f * reachFactor + 12f * liftSmooth
                    b.ragdollArmRLowerDeg = 28f * crouchCurve + 14f * liftSmooth
                }
            }
        }

        // Articulated spring-damper ragdoll physics during active airborne, bounce & sprawl stages
        if (elapsed < s3End) {
            val safeDt = dt.coerceIn(0.001f, 0.04f)
            val isGroundTouch = b.wipeoutRiderHeight < 10f
            val isResting = elapsed >= s2End

            if (impactJustOccurred) {
                b.ragdollTorsoVel *= 0.36f
                b.ragdollSpineVel += -d * 310f * impactStrength
                b.ragdollNeckVel += d * 390f * impactStrength
                b.ragdollArmLUpperVel += -d * 290f * impactStrength
                b.ragdollArmLLowerVel += d * 240f * impactStrength
                b.ragdollArmRUpperVel += d * 260f * impactStrength
                b.ragdollArmRLowerVel += -d * 210f * impactStrength
                b.ragdollThighLVel += d * 230f * impactStrength
                b.ragdollCalfLVel += -d * 190f * impactStrength
                b.ragdollThighRVel -= d * 200f * impactStrength
                b.ragdollCalfRVel += d * 180f * impactStrength
            }

            if (isResting) {
                // Smoothly settle torso onto horizontal sprawled posture on asphalt
                val restTorsoTarget = d * 88f
                b.ragdollTorsoVel += ((restTorsoTarget - b.ragdollTorsoDeg) * 26f - b.ragdollTorsoVel * 7.8f) * safeDt
                b.ragdollTorsoDeg += b.ragdollTorsoVel * safeDt
            } else if (isGroundTouch) {
                // Asphalt friction resists endless spin and pulls torso toward road plane
                val groundTarget = if (abs(b.ragdollTorsoDeg) > 135f) d * 170f else d * 86f
                b.ragdollTorsoVel += ((groundTarget - b.ragdollTorsoDeg) * 14f - b.ragdollTorsoVel * 5.2f) * safeDt
                b.ragdollTorsoDeg += b.ragdollTorsoVel * safeDt
            } else {
                // Airborne rotation with gentle aerodynamic damping
                b.ragdollTorsoVel *= (1f - 0.65f * safeDt).coerceIn(0f, 1f)
                b.ragdollTorsoDeg += b.ragdollTorsoVel * safeDt
            }

            val flailWave = sin(elapsed * 11.5f)
            val lagSpin = (-b.ragdollTorsoVel * 0.11f).coerceIn(-48f, 48f)
            val spineTarget = if (isResting) d * 10f else (lagSpin * 0.55f + flailWave * 14f)
            val neckTarget = if (isResting) -d * 8f else (-lagSpin * 0.7f - flailWave * 12f)

            b.ragdollSpineVel += ((spineTarget - b.ragdollSpineBendDeg) * 34f - b.ragdollSpineVel * 6.4f) * safeDt
            b.ragdollSpineBendDeg = (b.ragdollSpineBendDeg + b.ragdollSpineVel * safeDt).coerceIn(-42f, 42f)

            b.ragdollNeckVel += ((neckTarget - b.ragdollNeckBendDeg) * 42f - b.ragdollNeckVel * 6.8f) * safeDt
            b.ragdollNeckBendDeg = (b.ragdollNeckBendDeg + b.ragdollNeckVel * safeDt).coerceIn(-38f, 38f)

            val kJoint = if (isResting) 22f else 28f
            val cJoint = if (isResting) 7.6f else 5.4f

            val targetArmLU = if (isResting) -d * 112f else (-d * 105f + lagSpin + flailWave * 28f)
            val targetArmLL = if (isResting) -d * 38f else (-d * (54f + 24f * abs(flailWave)))
            val targetArmRU = if (isResting) d * 54f else (d * 88f - lagSpin - flailWave * 24f)
            val targetArmRL = if (isResting) -d * 62f else (-d * (46f + 22f * abs(flailWave)))

            val targetThighL = if (isResting) -d * 24f else (-d * 34f + lagSpin * 0.8f - flailWave * 24f)
            val targetCalfL = if (isResting) d * 42f else (d * (58f + 22f * max(0f, flailWave)))
            val targetThighR = if (isResting) d * 18f else (d * 28f - lagSpin * 0.7f + flailWave * 26f)
            val targetCalfR = if (isResting) d * 18f else (d * (48f + 24f * max(0f, -flailWave)))

            b.ragdollArmLUpperVel += ((targetArmLU - b.ragdollArmLUpperDeg) * kJoint - b.ragdollArmLUpperVel * cJoint) * safeDt
            b.ragdollArmLUpperDeg = (b.ragdollArmLUpperDeg + b.ragdollArmLUpperVel * safeDt).coerceIn(-165f, 165f)
            b.ragdollArmLLowerVel += ((targetArmLL - b.ragdollArmLLowerDeg) * (kJoint + 8f) - b.ragdollArmLLowerVel * cJoint) * safeDt
            b.ragdollArmLLowerDeg = (b.ragdollArmLLowerDeg + b.ragdollArmLLowerVel * safeDt).coerceIn(-132f, 132f)

            b.ragdollArmRUpperVel += ((targetArmRU - b.ragdollArmRUpperDeg) * kJoint - b.ragdollArmRUpperVel * cJoint) * safeDt
            b.ragdollArmRUpperDeg = (b.ragdollArmRUpperDeg + b.ragdollArmRUpperVel * safeDt).coerceIn(-165f, 165f)
            b.ragdollArmRLowerVel += ((targetArmRL - b.ragdollArmRLowerDeg) * (kJoint + 8f) - b.ragdollArmRLowerVel * cJoint) * safeDt
            b.ragdollArmRLowerDeg = (b.ragdollArmRLowerDeg + b.ragdollArmRLowerVel * safeDt).coerceIn(-132f, 132f)

            b.ragdollThighLVel += ((targetThighL - b.ragdollThighLDeg) * kJoint - b.ragdollThighLVel * cJoint) * safeDt
            b.ragdollThighLDeg = (b.ragdollThighLDeg + b.ragdollThighLVel * safeDt).coerceIn(-115f, 115f)
            b.ragdollCalfLVel += ((targetCalfL - b.ragdollCalfLDeg) * (kJoint + 6f) - b.ragdollCalfLVel * cJoint) * safeDt
            b.ragdollCalfLDeg = (b.ragdollCalfLDeg + b.ragdollCalfLVel * safeDt).coerceIn(-128f, 128f)

            b.ragdollThighRVel += ((targetThighR - b.ragdollThighRDeg) * kJoint - b.ragdollThighRVel * cJoint) * safeDt
            b.ragdollThighRDeg = (b.ragdollThighRDeg + b.ragdollThighRVel * safeDt).coerceIn(-115f, 115f)
            b.ragdollCalfRVel += ((targetCalfR - b.ragdollCalfRDeg) * (kJoint + 6f) - b.ragdollCalfRVel * cJoint) * safeDt
            b.ragdollCalfRDeg = (b.ragdollCalfRDeg + b.ragdollCalfRVel * safeDt).coerceIn(-128f, 128f)
        }

        // Slide laterally only while bike still has momentum, then stay right where it stopped (even on shoulder)
        if (elapsed < bikeStandStart && b.speed > 4f) {
            val driftScale = when (b.wipeoutCrashType) {
                CrashType.LOWSIDE -> 0.30f
                CrashType.HEAD_ON, CrashType.ENDO -> 0.12f
                CrashType.HIGHSIDE -> 0.20f
            }
            b.x = (b.x + b.wipeoutDirX * driftScale * dt).coerceIn(-1.55f, 1.55f)
        }

        if (b.wipeoutTimer <= 0f) {
            b.x = b.x.coerceIn(-1.55f, 1.55f)
            b.combatAction = CombatAction.REMOUNTING
            if (isPlayer) policeFineCharged = false
            b.combatDuration = 0.95f
            b.combatTimer = 0.95f
            b.health = max(b.health, b.maxHealth * (if (isPlayer) 0.62f else 0.65f))
            if (!isPlayer) {
                b.bikeHealth = max(b.bikeHealth, b.maxBikeHealth * 0.55f)
            }
            b.wipeoutTimer = 0f
            b.wipeoutReason = null
            b.wipeoutBikeSlideX = 0f
            b.wipeoutBikeHeight = 0f
            b.wipeoutBikeRollDeg = 0f
            b.wipeoutBikePitchDeg = 0f
            b.wipeoutRiderOffsetX = 0f
            b.wipeoutRiderOffsetZ = 0f
            b.wipeoutRiderHeight = 0f
            b.wipeoutTumbleDeg = 0f
            b.wipeoutRiderSquashY = 1f
            b.wipeoutStandProgress = 0f
            b.wipeoutLastImpactTime = -1f
            resetRagdollPose(b)
            b.staggerDir = 0f
            b.lean = 0f
            b.offRoadSlipRisk = 0f
            b.turnHoldTimer = 0f
            b.turnHoldDir = 0f
            b.deepLean = 0f
            b.isOnGrassOrPlant = false
            b.bumpWobbleTimer = 0f
            b.inPuddleTimer = 0f
            b.inPuddleSpray = 0f
            b.puddleTurnExposure = 0f
            b.puddleSlipCooldown = max(b.puddleSlipCooldown, 2.0f)
            b.pendingAttackTargetId = null
            b.pendingAttackStrikeDelay = 0f
            b.leftFootPlant = 1f
            b.wheelieAmount = 0f
            b.brakeDiveAmount = 0f
            b.aeroTuckAmount = 0f
            b.jumpCooldown = 0f
        }
    }

    private fun resetRagdollPose(b: Biker) {
        b.ragdollTorsoDeg = 0f
        b.ragdollTorsoVel = 0f
        b.ragdollSpineBendDeg = 0f
        b.ragdollSpineVel = 0f
        b.ragdollNeckBendDeg = 0f
        b.ragdollNeckVel = 0f
        b.ragdollArmLUpperDeg = 0f
        b.ragdollArmLUpperVel = 0f
        b.ragdollArmLLowerDeg = 0f
        b.ragdollArmLLowerVel = 0f
        b.ragdollArmRUpperDeg = 0f
        b.ragdollArmRUpperVel = 0f
        b.ragdollArmRLowerDeg = 0f
        b.ragdollArmRLowerVel = 0f
        b.ragdollThighLDeg = 0f
        b.ragdollThighLVel = 0f
        b.ragdollCalfLDeg = 0f
        b.ragdollCalfLVel = 0f
        b.ragdollThighRDeg = 0f
        b.ragdollThighRVel = 0f
        b.ragdollCalfRDeg = 0f
        b.ragdollCalfRVel = 0f
        b.wipeoutStandUpPhase = 0f
        b.wipeoutRunPhase = 0f
        b.wipeoutBikeLiftPhase = 0f
        b.isRunningToBike = false
        b.runBackDirX = 0f
        b.runBackDirZ = 0f
        b.isRemounting = false
        b.remountProgress = 0f
    }

    private fun updateCombatTimers(dt: Float) {
        if (playerBiker.bumpWobbleTimer > 0f) {
            playerBiker.bumpWobbleTimer = max(0f, playerBiker.bumpWobbleTimer - dt)
        }
        if (playerBiker.rubTimer > 0f) {
            playerBiker.rubTimer = max(0f, playerBiker.rubTimer - dt)
        }
        if (playerBiker.hitReactionTimer > 0f) {
            playerBiker.hitReactionTimer = max(0f, playerBiker.hitReactionTimer - dt)
            if (playerBiker.hitReactionTimer <= 0f) {
                playerBiker.hitReactionType = HitReactionType.NONE
            }
        }
        if (playerBiker.combatTimer > 0f) {
            playerBiker.combatTimer -= dt
            if (playerBiker.combatTimer <= 0f && playerBiker.combatAction != CombatAction.WIPEOUT) {
                playerBiker.combatAction = CombatAction.NONE
            }
        }

        for (i in opponentBikers.indices) {
            val op = opponentBikers[i]
            if (op.bumpWobbleTimer > 0f) {
                op.bumpWobbleTimer = max(0f, op.bumpWobbleTimer - dt)
            }
            if (op.rubTimer > 0f) {
                op.rubTimer = max(0f, op.rubTimer - dt)
            }
            if (op.hitReactionTimer > 0f) {
                op.hitReactionTimer = max(0f, op.hitReactionTimer - dt)
                if (op.hitReactionTimer <= 0f) {
                    op.hitReactionType = HitReactionType.NONE
                }
            }
            if (op.combatTimer > 0f) {
                op.combatTimer -= dt
                if (op.combatTimer <= 0f && op.combatAction != CombatAction.WIPEOUT) {
                    op.combatAction = CombatAction.NONE
                    op.pendingAttackTargetId = null
                    op.pendingAttackStrikeDelay = 0f
                }
            }
        }
    }

    private fun findTargetOpponent() {
        val playerZ = playerBiker.z
        var closest: Biker? = null
        var minDist = 420f
        for (i in opponentBikers.indices) {
            val op = opponentBikers[i]
            if (!op.finished && op.combatAction != CombatAction.WIPEOUT) {
                val d = abs(op.z - playerZ)
                if (d < minDist) {
                    minDist = d
                    closest = op
                }
            }
        }
        targetedOpponent = closest
    }

    private fun assignFinishRank(biker: Biker) {
        if (biker.finishRank > 0) return
        finishedOrderCount++
        biker.finishRank = finishedOrderCount
        biker.rank = finishedOrderCount
    }

    private fun updateRankings() {
        val all = rankSortBuffer
        all.clear()
        all.add(playerBiker)
        for (i in opponentBikers.indices) {
            val op = opponentBikers[i]
            if (!op.isPolice) {
                all.add(op)
            }
        }

        all.sortWith { a, b ->
            val aFin = a.finished && a.finishRank > 0
            val bFin = b.finished && b.finishRank > 0
            when {
                aFin && bFin -> a.finishRank.compareTo(b.finishRank)
                aFin -> -1
                bFin -> 1
                else -> b.z.compareTo(a.z)
            }
        }
        for (i in all.indices) {
            all[i].rank = i + 1
        }
        for (i in opponentBikers.indices) {
            val op = opponentBikers[i]
            if (op.isPolice) {
                op.rank = all.size + 1
            }
        }
    }

    fun hudTimeSeconds(): Int = ceil(if (raceMode == RaceMode.TIME_ATTACK) timeAttackRemaining else raceTimeSec).toInt()

    fun calculatePayout(): RacePayout {
        val dnf = dnfReason != null
        if (raceMode == RaceMode.TIME_ATTACK) {
            return RacePayout(
                prize = 0,
                koBonus = 0,
                fines = 0,
                repair = if (dnfReason == "BIKE WRECKED") WRECK_REPAIR_COST else 0
            )
        }
        return computePayout(
            rank = playerBiker.rank,
            dnf = dnf,
            koCount = playerBiker.totalKOs,
            fines = policeFines,
            repair = if (dnfReason == "BIKE WRECKED") WRECK_REPAIR_COST else 0
        )
    }

    companion object {
        const val TOTAL_RIDERS = 17

        fun aiPaceFactor(index: Int, total: Int): Float =
            0.88f + (1f - index / (total - 1f).coerceAtLeast(1f)) * 0.11f + (index % 3) * 0.015f

        fun themeDifficulty(theme: TrackTheme): Float = when (theme) {
            TrackTheme.ALPINE_VALLEY -> 0.96f
            TrackTheme.PACIFIC_COAST -> 0.99f
            TrackTheme.DESERT_CANYON -> 1.02f
            TrackTheme.NEON_TOKYO -> 1.05f
        }
    }


}
