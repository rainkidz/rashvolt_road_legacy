package com.example.model

enum class WeaponType(
    val displayName: String,
    val damage: Float,
    val range: Float,
    val knockback: Float,
    val iconName: String,
    val price: Int
) {
    FISTS("Bare Knuckles", 19f, 1.2f, 1.0f, "fist", 0),
    BATON("Police Baton", 25f, 1.4f, 1.15f, "baton", 400),
    CHAIN("Heavy Iron Chain", 31f, 1.8f, 1.30f, "chain", 850),
    CROWBAR("Titanium Crowbar", 36f, 1.6f, 1.45f, "crowbar", 1400)
}

enum class RaceMode {
    CAREER,
    TIME_ATTACK
}

enum class RivalArchetype {
    AGGRESSIVE,
    DEFENSIVE,
    BULLY
}

fun rivalArchetypeFor(id: String): RivalArchetype =
    RivalArchetype.entries[kotlin.math.abs(id.hashCode()) % RivalArchetype.entries.size]

val RIVAL_TAUNTS = listOf(
    "KAU JADI UMPAN!",
    "MINGGIR, AMATIR!",
    "TURUN DARI MOTOR!",
    "RASAKAN INI!",
    "JALANAN INI MILIKKU!"
)

enum class CombatAction {
    NONE,
    PUNCH_LEFT,
    PUNCH_RIGHT,
    KICK_LEFT,
    KICK_RIGHT,
    WEAPON_ATTACK,
    HIT_STAGGER,
    WIPEOUT,
    REMOUNTING
}

enum class HitReactionType {
    NONE,
    PUNCH_HEAD,
    KICK_SHOVE,
    WEAPON_SMACK,
    REAR_IMPACT
}

enum class CrashType {
    HIGHSIDE,
    LOWSIDE,
    HEAD_ON,
    ENDO
}

enum class SceneryType {
    PINE_TREE_TALL,
    PINE_TREE_SHORT,
    ALPINE_BOULDER,
    GRASS_TUFT,
    WILDFLOWERS,
    WOODEN_POST,
    PALM_TREE,
    COASTAL_CYPRESS,
    CACTUS,
    DESERT_MESA_ROCK,
    NEON_GANTRY,
    BILLBOARD_RASH,
    BILLBOARD_NITRO,
    STREET_LAMP,
    ROCK_BOULDER,
    CURVE_CHEVRON_LEFT,
    CURVE_CHEVRON_RIGHT,
    POLICE_CAR,
    SPECTATOR_CROWD,
    START_MARSHAL,
    FINISH_MARSHAL
}

enum class CarType {
    SEDAN,
    SPORTS_CAR,
    SUV,
    PICKUP,
    MINIBUS,
    TAXI,
    TRUCK,
    POLICE_CRUISER
}

enum class TrackTheme(
    val title: String,
    val shortName: String,
    val subtitle: String,
    val skyColorTop: Long,
    val skyColorBottom: Long,
    val fogColor: Long,
    val groundColor: Long,
    val groundColorAlt: Long,
    val shoulderDirtColor: Long,
    val roadDark: Long,
    val roadLight: Long,
    val rumbleColor1: Long,
    val rumbleColor2: Long,
    val centerLineColor: Long,
    val edgeLineColor: Long,
    val puddleSkyColor: Long,
    val hasPuddles: Boolean,
    val isNight: Boolean,
    val lengthSegments: Int
) {
    ALPINE_VALLEY(
        title = "Alpine Valley Pass",
        shortName = "Alpine",
        subtitle = "Snow-capped peaks, dense pine forests & wet asphalt",
        skyColorTop = 0xFF3A82D0,
        skyColorBottom = 0xFFCDE6FA,
        fogColor = 0xFFB8D4E8,
        groundColor = 0xFF566836,
        groundColorAlt = 0xFF4B5C2E,
        shoulderDirtColor = 0xFF8C7A5C,
        roadDark = 0xFF3D4046,
        roadLight = 0xFF474B52,
        rumbleColor1 = 0xFF6B655B,
        rumbleColor2 = 0xFF7A7367,
        centerLineColor = 0xFFF2C94C,
        edgeLineColor = 0xFFEAECEF,
        puddleSkyColor = 0xFF9AC5EB,
        hasPuddles = true,
        isNight = false,
        lengthSegments = 2500
    ),
    PACIFIC_COAST(
        title = "Pacific Coast Highway",
        shortName = "Pacific",
        subtitle = "Sunny coastal cliffs, cypress pines & ocean breeze",
        skyColorTop = 0xFF1E78CC,
        skyColorBottom = 0xFFA6DCF8,
        fogColor = 0xFFC5E4F7,
        groundColor = 0xFF5E6B38,
        groundColorAlt = 0xFF505D2F,
        shoulderDirtColor = 0xFFA59373,
        roadDark = 0xFF3E454C,
        roadLight = 0xFF485058,
        rumbleColor1 = 0xFF8A7F6E,
        rumbleColor2 = 0xFF9B8F7C,
        centerLineColor = 0xFFFFD54F,
        edgeLineColor = 0xFFF5F7FA,
        puddleSkyColor = 0xFF8CCCF2,
        hasPuddles = false,
        isNight = false,
        lengthSegments = 2300
    ),
    DESERT_CANYON(
        title = "Mojave Canyon Run",
        shortName = "Mojave",
        subtitle = "Golden sunset mesas, red rock bluffs & cacti",
        skyColorTop = 0xFF5C3566,
        skyColorBottom = 0xFFFFB76B,
        fogColor = 0xFFE8A46E,
        groundColor = 0xFF9A5C3A,
        groundColorAlt = 0xFF8B5030,
        shoulderDirtColor = 0xFFB8764C,
        roadDark = 0xFF343336,
        roadLight = 0xFF3E3D42,
        rumbleColor1 = 0xFFB06D43,
        rumbleColor2 = 0xFF9D5E38,
        centerLineColor = 0xFFFFCA28,
        edgeLineColor = 0xFFE8DCCB,
        puddleSkyColor = 0xFFFFC178,
        hasPuddles = false,
        isNight = false,
        lengthSegments = 2500
    ),
    NEON_TOKYO(
        title = "Tokyo Midnight Expressway",
        shortName = "Tokyo",
        subtitle = "Rain-slicked midnight highway & neon skyline",
        skyColorTop = 0xFF0A0D1C,
        skyColorBottom = 0xFF1F2B4D,
        fogColor = 0xFF1A2542,
        groundColor = 0xFF171A24,
        groundColorAlt = 0xFF131620,
        shoulderDirtColor = 0xFF282D3B,
        roadDark = 0xFF21242E,
        roadLight = 0xFF292D3A,
        rumbleColor1 = 0xFF00B8D4,
        rumbleColor2 = 0xFF263238,
        centerLineColor = 0xFFFFB300,
        edgeLineColor = 0xFFDDE7F0,
        puddleSkyColor = 0xFF4CA8D8,
        hasPuddles = true,
        isNight = true,
        lengthSegments = 2750
    )
}

data class SceneryProp(
    val type: SceneryType,
    val offsetX: Float, // road width multiples: < -1.0 left side, > 1.0 right side
    val scaleVar: Float = 1.0f,
    val shadeSeed: Int = 0,
    var isHit: Boolean = false,
    var hitTimer: Float = 0f,
    var hitVelX: Float = 0f,
    var hitVelY: Float = 0f,
    var hitSpinDeg: Float = 0f,
    val variant: Int = 0,
    val phaseOffset: Float = 0f
)

data class RoadPuddle(
    val offsetX: Float, // -0.75 to 0.75 across road
    val widthRatio: Float, // 0.25 to 0.65 of half-road width
    val shapeSeed: Int = 0,
    val clusterStartIdx: Int = 0,
    val clusterLen: Int = 3
)

data class TrafficVehicle(
    val id: Int,
    var z: Float,
    var x: Float, // -0.8 to 0.8 on road
    var speed: Float,
    val type: CarType,
    val color: Long,
    val isOncoming: Boolean = false,
    val baseSpeed: Float = speed,
    var brakeStopTimer: Float = 0f,
    var hazardTimer: Float = 0f,
    var brakeDive: Float = 0f,
    val homeLaneX: Float = x,
    var targetLaneX: Float = x,
    var isTrafficBraking: Boolean = false,
    var turnSignalDir: Int = 0, // -1 left, 0 none, +1 right
    var overtakeCooldown: Float = 0f,
    var isCrashed: Boolean = false,
    var crashImpactTimer: Float = 0f,
    var crashRollSign: Float = 1f,
    var crashSparkSide: Float = 0f,
    var isAbortingOvertake: Boolean = false,
    var steerYaw: Float = 0f,
    var visualTurnYaw: Float = 0f,
    var wheelPhase: Float = 0f,
    var suspensionPhase: Float = id * 1.7f,
    var bodyRollDeg: Float = 0f,
    var brakeSmokeTimer: Float = 0f,
    var inPuddleSpray: Float = 0f
)

data class Biker(
    val id: String,
    val name: String,
    val isPlayer: Boolean = false,
    var z: Float = 0f,
    var x: Float = 0f, // -1.0 to 1.0 (0 = center)
    var speed: Float = 0f,
    var peakSpeedReached: Float = 0f, // highest speed hit this race (incl. NOS bursts)
    var maxSpeed: Float = 240f,
    var accel: Float = 60f,
    var health: Float = 100f,
    var maxHealth: Float = 100f,
    var bikeHealth: Float = 100f,
    var maxBikeHealth: Float = 100f,
    var lean: Float = 0f, // -1.0 (left) to 1.0 (right)
    var staggerDir: Float = 0f, // -1 (pushed left) to 1 (pushed right)
    var combatAction: CombatAction = CombatAction.NONE,
    var combatTimer: Float = 0f,
    var combatDuration: Float = 0.38f,
    var weapon: WeaponType = WeaponType.FISTS,
    var bikeColor: Long = 0xFFD62828,
    var suitColor: Long = 0xFF5D3422,
    var suitAccentColor: Long = 0xFFEAECEF,
    var helmetColor: Long = 0xFFD62828,
    var isPolice: Boolean = false,
    var nitroFuel: Float = 100f,
    var isNitroActive: Boolean = false,
    var wipeoutTimer: Float = 0f,
    var wipeoutTotalDuration: Float = 2.8f,
    var wipeoutReason: String? = null,
    var wipeoutDirX: Float = 0f,
    var wipeoutLaunchSpeed: Float = 0f,
    var wipeoutBikeSlideX: Float = 0f,
    var wipeoutBikeHeight: Float = 0f,
    var wipeoutBikeRollDeg: Float = 0f,
    var wipeoutBikePitchDeg: Float = 0f,
    var wipeoutCrashType: CrashType = CrashType.HIGHSIDE,
    var wipeoutRiderOffsetX: Float = 0f,
    var wipeoutRiderOffsetZ: Float = 0f,
    var wipeoutRiderHeight: Float = 0f,
    /** Extra ballistic toss when another bike runs over the downed rider. */
    var wipeoutFlingOffsetX: Float = 0f,
    var wipeoutFlingVelX: Float = 0f,
    var wipeoutFlingHeight: Float = 0f,
    var wipeoutFlingVelY: Float = 0f,
    var wipeoutTumbleDeg: Float = 0f,
    var wipeoutRiderSquashY: Float = 1f,
    var wipeoutStandProgress: Float = 0f,
    var wipeoutLastImpactTime: Float = -1f,
    var ragdollTorsoDeg: Float = 0f,
    var ragdollTorsoVel: Float = 0f,
    var ragdollSpineBendDeg: Float = 0f,
    var ragdollSpineVel: Float = 0f,
    var ragdollNeckBendDeg: Float = 0f,
    var ragdollNeckVel: Float = 0f,
    var ragdollArmLUpperDeg: Float = 0f,
    var ragdollArmLUpperVel: Float = 0f,
    var ragdollArmLLowerDeg: Float = 0f,
    var ragdollArmLLowerVel: Float = 0f,
    var ragdollArmRUpperDeg: Float = 0f,
    var ragdollArmRUpperVel: Float = 0f,
    var ragdollArmRLowerDeg: Float = 0f,
    var ragdollArmRLowerVel: Float = 0f,
    var ragdollThighLDeg: Float = 0f,
    var ragdollThighLVel: Float = 0f,
    var ragdollCalfLDeg: Float = 0f,
    var ragdollCalfLVel: Float = 0f,
    var ragdollThighRDeg: Float = 0f,
    var ragdollThighRVel: Float = 0f,
    var ragdollCalfRDeg: Float = 0f,
    var ragdollCalfRVel: Float = 0f,
    var wipeoutStandUpPhase: Float = 0f,
    var wipeoutRunPhase: Float = 0f,
    var wipeoutBikeLiftPhase: Float = 0f,
    var isRunningToBike: Boolean = false,
    var runBackDirX: Float = 0f,
    var runBackDirZ: Float = 0f,
    var isRemounting: Boolean = false,
    var remountProgress: Float = 0f,
    var wheelPhase: Float = 0f,
    var isAccelerating: Boolean = false,
    var isBraking: Boolean = false,
    var leftFootPlant: Float = 0f,
    var offRoadSlipRisk: Float = 0f,
    var turnHoldTimer: Float = 0f,
    var turnHoldDir: Float = 0f,
    var deepLean: Float = 0f,
    var driftAmount: Float = 0f,
    var isOnGrassOrPlant: Boolean = false,
    var suspensionBounce: Float = 0f,
    var airborneHeight: Float = 0f,
    var airborneVelY: Float = 0f,
    var airborneGravity: Float = 6.8f,
    var jumpCooldown: Float = 0f,
    var wheelieAmount: Float = 0f,
    var brakeDiveAmount: Float = 0f,
    var aeroTuckAmount: Float = 0f,
    var inPuddleSpray: Float = 0f,
    var inPuddleTimer: Float = 0f,
    var puddleSlipCooldown: Float = 0f,
    var puddleTurnExposure: Float = 0f,
    var rank: Int = 1,
    var finished: Boolean = false,
    var finishRank: Int = 0,
    var finishAnimTimer: Float = 0f,
    var finishTimeSec: Float = 0f,
    var totalKOs: Int = 0,
    var topSpeedReached: Float = 0f,
    var speechTaunt: String? = null,
    var tauntTimer: Float = 0f,
    var staggerTimer: Float = 0f,
    var lastHitByPlayerAt: Float = -100f,
    var aiAttackCooldown: Float = 0f,
    var prevX: Float = x,
    var bumpWobbleTimer: Float = 0f,
    var rubTimer: Float = 0f,
    var rubSide: Float = 0f,
    var hitReactionType: HitReactionType = HitReactionType.NONE,
    var hitReactionTimer: Float = 0f,
    var hitReactionDuration: Float = 0.34f,
    var hitReactionDir: Float = 0f,
    var pendingAttackTargetId: String? = null,
    var pendingAttackStrikeDelay: Float = 0f
)

data class RoadSegment(
    val index: Int,
    val worldZ: Float,
    val curve: Float,
    val elevation: Float,
    val props: MutableList<SceneryProp> = mutableListOf(),
    val puddles: MutableList<RoadPuddle> = mutableListOf(),
    var hasBarrier: Boolean = false
)

data class BikeModel(
    val id: String,
    val name: String,
    val desc: String,
    val engineCc: Int,
    val baseTopSpeed: Float,
    val baseAccel: Float,
    val baseArmor: Float,
    val price: Int,
    val color: Long,
    val unlocked: Boolean = false,
    val baseHandling: Float = 1.0f,
    val baseGrip: Float = 1.0f
)

data class CombatHitEvent(
    val attackerName: String,
    val targetName: String,
    val action: CombatAction,
    val damage: Float,
    val wasKO: Boolean,
    val timestamp: Long = System.currentTimeMillis()
)

const val CROSSING_COLLISION_HALF_Z = 24f

enum class CrossingObstacleType {
    PEDESTRIAN,
    DEER
}

data class CrossingObstacle(
    val id: Int,
    val type: CrossingObstacleType,
    var x: Float,
    var z: Float,
    var dirX: Float,
    val speedX: Float,
    var animPhase: Float = 0f,
    var hit: Boolean = false,
    /** Knocked-down body topples: 0 upright -> 1 flat (deer and pedestrian). */
    var fallProgress: Float = 0f,
    /** Vertical launch height in sprite-height units when struck by any vehicle. */
    var flingHeight: Float = 0f,
    var flingVelY: Float = 0f,
    var flingOffsetX: Float = 0f,
    var flingVelX: Float = 0f,
    /** Longitudinal throw speed along track Z (positive = forward, negative = oncoming hit). */
    var flingVelZ: Float = 0f,
    /** Knockback facing direction (+1 right, -1 left) from impacting vehicle. */
    var hitDirX: Float = 1f,
    /** Mid-air tumble roll angle in degrees (damps to 0 when settled in downed pose). */
    var tumbleDeg: Float = 0f,
    var tumbleVelDeg: Float = 0f,
    var bounceCount: Int = 0,
    var hitElapsed: Float = 0f,
    var lastBounceTime: Float = -1f
)

const val WRECK_REPAIR_COST = 300

data class RacePayout(
    val prize: Int,
    val koBonus: Int,
    val fines: Int,
    val repair: Int
) {
    val net: Int get() = prize + koBonus - fines - repair
}

fun computePayout(rank: Int, dnf: Boolean, koCount: Int, fines: Int = 0, repair: Int = 0): RacePayout {
    val prize = if (dnf) 0 else when (rank) {
        1 -> 1500
        2 -> 900
        3 -> 600
        4 -> 350
        else -> 0
    }
    return RacePayout(prize = prize, koBonus = koCount * 120, fines = fines, repair = if (dnf) repair else 0)
}
