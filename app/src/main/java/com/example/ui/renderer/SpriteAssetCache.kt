package com.example.ui.renderer

import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import com.example.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.max
import kotlin.math.min

data class SpriteSheetStrip(
    val bitmap: ImageBitmap,
    val frameCount: Int,
    val frameWidth: Int,
    val frameHeight: Int,
    val frameBottomMarginNorm: FloatArray? = null,
    val frameBottomLeftNorm: FloatArray? = null,
    val frameBottomRightNorm: FloatArray? = null,
    val rowCount: Int = 1,
    val maxAngleDeg: Float = 30f,
    val hasBakedShadow: Boolean = false,
    /** Per-frame opaque (alpha >= threshold) vertical fill ratio of the cell height (row 0), pre-baked at build time. */
    val frameOpaqueHeightNorm: FloatArray? = null,
    /** Per-frame opaque (alpha >= threshold) horizontal fill ratio of the cell width (row 0), pre-baked at build time. */
    val frameOpaqueWidthNorm: FloatArray? = null
)

data class WorldSpriteBundle(
    val carSedan: ImageBitmap,
    val carSports: ImageBitmap,
    val carSuv: ImageBitmap,
    val carPickup: ImageBitmap,
    val carMinibus: ImageBitmap,
    val carTaxi: ImageBitmap,
    val carTruck: ImageBitmap,
    val carPolice: ImageBitmap,
    val carSedanFront: ImageBitmap,
    val carSportsFront: ImageBitmap,
    val carSuvFront: ImageBitmap,
    val carPickupFront: ImageBitmap,
    val carMinibusFront: ImageBitmap,
    val carTaxiFront: ImageBitmap,
    val carTruckFront: ImageBitmap,
    val carPoliceFront: ImageBitmap,
    val pineTree: ImageBitmap,
    val alpineBoulder: ImageBitmap,
    val asphaltTexture: ImageBitmap,
    val spectatorCrowd: ImageBitmap,
    val spectatorCrowdSide: ImageBitmap? = null,
    val playerLeanSheet: SpriteSheetStrip,
    val playerPunchSheet: SpriteSheetStrip,
    val playerKickSheet: SpriteSheetStrip,
    val playerWheelieSheet: SpriteSheetStrip? = null,
    val playerTuckSheet: SpriteSheetStrip? = null,
    val playerBrakeSheet: SpriteSheetStrip? = null,
    val playerJumpSheet: SpriteSheetStrip? = null,
    val playerWeaponChainSheet: SpriteSheetStrip? = null,
    val playerWeaponCrowbarSheet: SpriteSheetStrip? = null,
    val playerWeaponBatonSheet: SpriteSheetStrip? = null,
    val rivalLeanSheets: List<SpriteSheetStrip?> = emptyList(),
    val rivalPunchSheets: List<SpriteSheetStrip?> = emptyList(),
    val rivalKickSheets: List<SpriteSheetStrip?> = emptyList(),
    val riderHitPlayer: SpriteSheetStrip? = null,
    val riderHitRivals: List<SpriteSheetStrip?> = emptyList(),
    val bikeWreckPlayer: SpriteSheetStrip? = null,
    val bikeWreckRivals: List<SpriteSheetStrip?> = emptyList(),
    val riderTumblePlayer: SpriteSheetStrip? = null,
    val riderTumbleRivals: List<SpriteSheetStrip?> = emptyList(),
    val riderRemountPlayer: SpriteSheetStrip? = null,
    val riderRemountRivals: List<SpriteSheetStrip?> = emptyList(),
    val riderRunPlayer: SpriteSheetStrip? = null,
    val riderRunRivals: List<SpriteSheetStrip?> = emptyList(),
    val riderRunBackPlayer: SpriteSheetStrip? = null,
    val riderRunBackRivals: List<SpriteSheetStrip?> = emptyList(),
    val riderRunSidePlayer: SpriteSheetStrip? = null,
    val riderRunSideRivals: List<SpriteSheetStrip?> = emptyList(),
    val riderGetupPlayer: SpriteSheetStrip? = null,
    val riderGetupRivals: List<SpriteSheetStrip?> = emptyList(),
    val riderTumbleEndoPlayer: SpriteSheetStrip? = null,
    val riderTumbleHighsidePlayer: SpriteSheetStrip? = null,
    val riderTumbleHeadonPlayer: SpriteSheetStrip? = null,
    val riderTumbleLowsidePlayer: SpriteSheetStrip? = null,
    val riderTumbleEndoRivals: List<SpriteSheetStrip?> = emptyList(),
    val riderTumbleHighsideRivals: List<SpriteSheetStrip?> = emptyList(),
    val riderTumbleHeadonRivals: List<SpriteSheetStrip?> = emptyList(),
    val riderTumbleLowsideRivals: List<SpriteSheetStrip?> = emptyList(),
    val policeLeanSheet: SpriteSheetStrip? = null,
    val policeTurnSlowSheet: SpriteSheetStrip? = null,
    val policePunchSheet: SpriteSheetStrip? = null,
    val policeKickSheet: SpriteSheetStrip? = null,
    val policeHitSheet: SpriteSheetStrip? = null,
    val policeRunSheet: SpriteSheetStrip? = null,
    val policeRunBackSheet: SpriteSheetStrip? = null,
    val policeRunSideSheet: SpriteSheetStrip? = null,
    val policeGetupSheet: SpriteSheetStrip? = null,
    val policeRemountSheet: SpriteSheetStrip? = null,
    val bikeWreckPolice: SpriteSheetStrip? = null,
    val riderTumblePolice: SpriteSheetStrip? = null,
    val policeTumbleEndoSheet: SpriteSheetStrip? = null,
    val policeTumbleHighsideSheet: SpriteSheetStrip? = null,
    val policeTumbleHeadonSheet: SpriteSheetStrip? = null,
    val policeTumbleLowsideSheet: SpriteSheetStrip? = null,
    val pedestrianCrossSheet: SpriteSheetStrip? = null,
    val deerCrossSheet: SpriteSheetStrip? = null,
    val pedestrianHitSheet: SpriteSheetStrip? = null,
    val deerHitSheet: SpriteSheetStrip? = null,
    val riderTurnSlowPlayer: SpriteSheetStrip? = null,
    val riderTurnSlowRivals: List<SpriteSheetStrip?> = emptyList(),
    val riderVictorySheet: SpriteSheetStrip? = null,
    val rivalVictorySheets: List<SpriteSheetStrip?> = emptyList(),
    val puddleSprite: ImageBitmap? = null,
    val puddleAlpine: ImageBitmap? = null,
    val puddlePacific: ImageBitmap? = null,
    val puddleMojave: ImageBitmap? = null,
    val puddleTokyo: ImageBitmap? = null,
    val waterSplashSheet: SpriteSheetStrip? = null,
    val roadBarrierSprite: ImageBitmap? = null,
    val spectatorCheerSheet: SpriteSheetStrip? = null,
    val spectatorVariants: List<SpriteSheetStrip?> = emptyList(),
    val marshalWaveSheet: SpriteSheetStrip? = null,
    val carSedanRearSheet: SpriteSheetStrip,
    val carSedanFrontSheet: SpriteSheetStrip,
    val carSportsRearSheet: SpriteSheetStrip,
    val carSportsFrontSheet: SpriteSheetStrip,
    val carSuvRearSheet: SpriteSheetStrip,
    val carSuvFrontSheet: SpriteSheetStrip,
    val carTruckRearSheet: SpriteSheetStrip,
    val carTruckFrontSheet: SpriteSheetStrip,
    val carPickupRearSheet: SpriteSheetStrip,
    val carPickupFrontSheet: SpriteSheetStrip,
    val carMinibusRearSheet: SpriteSheetStrip,
    val carMinibusFrontSheet: SpriteSheetStrip,
    val carTaxiRearSheet: SpriteSheetStrip,
    val carTaxiFrontSheet: SpriteSheetStrip,
    val carPoliceRearSheet: SpriteSheetStrip,
    val carPoliceFrontSheet: SpriteSheetStrip,
    // Far-horizon 4.2° eye-level sheets (6 yaw cols 0..48°, 2 wheel rows, baked shadow).
    val carSedanRearFarSheet: SpriteSheetStrip? = null,
    val carSedanFrontFarSheet: SpriteSheetStrip? = null,
    val carSportsRearFarSheet: SpriteSheetStrip? = null,
    val carSportsFrontFarSheet: SpriteSheetStrip? = null,
    val carSuvRearFarSheet: SpriteSheetStrip? = null,
    val carSuvFrontFarSheet: SpriteSheetStrip? = null,
    val carTruckRearFarSheet: SpriteSheetStrip? = null,
    val carTruckFrontFarSheet: SpriteSheetStrip? = null,
    val carPickupRearFarSheet: SpriteSheetStrip? = null,
    val carPickupFrontFarSheet: SpriteSheetStrip? = null,
    val carMinibusRearFarSheet: SpriteSheetStrip? = null,
    val carMinibusFrontFarSheet: SpriteSheetStrip? = null,
    val carTaxiRearFarSheet: SpriteSheetStrip? = null,
    val carTaxiFrontFarSheet: SpriteSheetStrip? = null,
    val carPoliceRearFarSheet: SpriteSheetStrip? = null,
    val carPoliceFrontFarSheet: SpriteSheetStrip? = null,
    // Mid-far 8.8° pitch sheets (6 yaw cols 0..40°, 4 wheel rows, baked shadow).
    val carSedanRearMidFarSheet: SpriteSheetStrip? = null,
    val carSedanFrontMidFarSheet: SpriteSheetStrip? = null,
    val carSportsRearMidFarSheet: SpriteSheetStrip? = null,
    val carSportsFrontMidFarSheet: SpriteSheetStrip? = null,
    val carSuvRearMidFarSheet: SpriteSheetStrip? = null,
    val carSuvFrontMidFarSheet: SpriteSheetStrip? = null,
    val carTruckRearMidFarSheet: SpriteSheetStrip? = null,
    val carTruckFrontMidFarSheet: SpriteSheetStrip? = null,
    val carPickupRearMidFarSheet: SpriteSheetStrip? = null,
    val carPickupFrontMidFarSheet: SpriteSheetStrip? = null,
    val carMinibusRearMidFarSheet: SpriteSheetStrip? = null,
    val carMinibusFrontMidFarSheet: SpriteSheetStrip? = null,
    val carTaxiRearMidFarSheet: SpriteSheetStrip? = null,
    val carTaxiFrontMidFarSheet: SpriteSheetStrip? = null,
    val carPoliceRearMidFarSheet: SpriteSheetStrip? = null,
    val carPoliceFrontMidFarSheet: SpriteSheetStrip? = null,
    // Mid-near 13.2° pitch sheets (6 yaw cols 0..35°, 4 wheel rows, baked shadow).
    val carSedanRearMidNearSheet: SpriteSheetStrip? = null,
    val carSedanFrontMidNearSheet: SpriteSheetStrip? = null,
    val carSportsRearMidNearSheet: SpriteSheetStrip? = null,
    val carSportsFrontMidNearSheet: SpriteSheetStrip? = null,
    val carSuvRearMidNearSheet: SpriteSheetStrip? = null,
    val carSuvFrontMidNearSheet: SpriteSheetStrip? = null,
    val carTruckRearMidNearSheet: SpriteSheetStrip? = null,
    val carTruckFrontMidNearSheet: SpriteSheetStrip? = null,
    val carPickupRearMidNearSheet: SpriteSheetStrip? = null,
    val carPickupFrontMidNearSheet: SpriteSheetStrip? = null,
    val carMinibusRearMidNearSheet: SpriteSheetStrip? = null,
    val carMinibusFrontMidNearSheet: SpriteSheetStrip? = null,
    val carTaxiRearMidNearSheet: SpriteSheetStrip? = null,
    val carTaxiFrontMidNearSheet: SpriteSheetStrip? = null,
    val carPoliceRearMidNearSheet: SpriteSheetStrip? = null,
    val carPoliceFrontMidNearSheet: SpriteSheetStrip? = null,
    // Tier 1 & Tier 2 HD scenery props, front-facing mirror bikers, ground textures & animated VFX sheets
    val palmTree: ImageBitmap? = null,
    val cactus: ImageBitmap? = null,
    val billboardRash: ImageBitmap? = null,
    val billboardNitro: ImageBitmap? = null,
    val streetLamp: ImageBitmap? = null,
    val roadPost: ImageBitmap? = null,
    val mirrorBikerRival: ImageBitmap? = null,
    val mirrorBikerPolice: ImageBitmap? = null,
    val grassTexture: ImageBitmap? = null,
    val sandTexture: ImageBitmap? = null,
    val nitroFlameSheet: SpriteSheetStrip? = null,
    val sparkBurstSheet: SpriteSheetStrip? = null
)

/**
 * Loads all world sprites asynchronously on Dispatchers.IO without scaling density^2
 * and without main-thread pixel scans. Cached in-process so rematches are instant,
 * while applying distinct factory paint liveries for each garage bike.
 */
@Composable
fun rememberWorldSpriteBundle(selectedBikeId: String = "bike_rat_250"): WorldSpriteBundle? {
    val context = LocalContext.current
    val initial = WorldSpriteCache.peek(selectedBikeId)
    val bundle by produceState<WorldSpriteBundle?>(
        initialValue = initial,
        key1 = selectedBikeId
    ) {
        if (value == null) {
            value = withContext(Dispatchers.IO) {
                WorldSpriteCache.getOrLoad(context.resources, selectedBikeId)
            }
        }
    }
    return bundle
}

internal object WorldSpriteCache {
    @Volatile
    private var baseBundle: WorldSpriteBundle? = null
    @Volatile
    private var activeLiveryBikeId: String = "bike_rat_250"
    @Volatile
    private var activeLiveryBundle: WorldSpriteBundle? = null

    private val lock = Any()

    fun peek(selectedBikeId: String): WorldSpriteBundle? {
        val base = baseBundle ?: return null
        if (selectedBikeId == "bike_rat_250") return base
        return if (activeLiveryBikeId == selectedBikeId) activeLiveryBundle else null
    }

    fun getOrLoad(res: Resources, selectedBikeId: String): WorldSpriteBundle {
        val cached = peek(selectedBikeId)
        if (cached != null) return cached
        return synchronized(lock) {
            val base = baseBundle ?: loadBaseBundle(res).also { baseBundle = it }
            if (selectedBikeId == "bike_rat_250") {
                base
            } else if (activeLiveryBikeId == selectedBikeId && activeLiveryBundle != null) {
                activeLiveryBundle!!
            } else {
                val skinned = applyPlayerBikeLivery(base, selectedBikeId)
                activeLiveryBikeId = selectedBikeId
                activeLiveryBundle = skinned
                skinned
            }
        }
    }

    private fun decodeNodpi(res: Resources, resId: Int): ImageBitmap {
        val opts = BitmapFactory.Options().apply {
            inScaled = false
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val bmp = BitmapFactory.decodeResource(res, resId, opts)
            ?: throw IllegalStateException("Failed to decode drawable resource $resId")
        bmp.setHasMipMap(true)
        return bmp.asImageBitmap()
    }

    private fun loadStrip(
        res: Resources,
        resId: Int,
        frameCount: Int,
        rowCount: Int = 1,
        maxAngleDeg: Float = 30f,
        hasBakedShadow: Boolean = false
    ): SpriteSheetStrip {
        val bmp = decodeNodpi(res, resId)
        return buildCarTurnSheetStrip(
            bitmap = bmp,
            frameCount = frameCount,
            rowCount = rowCount,
            maxAngleDeg = maxAngleDeg,
            hasBakedShadow = hasBakedShadow,
            resId = resId
        )
    }

    private fun loadBaseBundle(res: Resources): WorldSpriteBundle = WorldSpriteBundle(
        carSedan = decodeNodpi(res, R.drawable.img_sprite_car_sedan),
        carSports = decodeNodpi(res, R.drawable.img_sprite_car_sports),
        carSuv = decodeNodpi(res, R.drawable.img_sprite_car_suv),
        carPickup = decodeNodpi(res, R.drawable.img_sprite_car_pickup),
        carMinibus = decodeNodpi(res, R.drawable.img_sprite_car_minibus),
        carTaxi = decodeNodpi(res, R.drawable.img_sprite_car_taxi),
        carTruck = decodeNodpi(res, R.drawable.img_sprite_car_truck),
        carPolice = decodeNodpi(res, R.drawable.img_sprite_car_police),
        carSedanFront = decodeNodpi(res, R.drawable.img_sprite_car_sedan_front),
        carSportsFront = decodeNodpi(res, R.drawable.img_sprite_car_sports_front),
        carSuvFront = decodeNodpi(res, R.drawable.img_sprite_car_suv_front),
        carPickupFront = decodeNodpi(res, R.drawable.img_sprite_car_pickup_front),
        carMinibusFront = decodeNodpi(res, R.drawable.img_sprite_car_minibus_front),
        carTaxiFront = decodeNodpi(res, R.drawable.img_sprite_car_taxi_front),
        carTruckFront = decodeNodpi(res, R.drawable.img_sprite_car_truck_front),
        carPoliceFront = decodeNodpi(res, R.drawable.img_sprite_car_police_front),
        pineTree = decodeNodpi(res, R.drawable.img_sprite_pine_tree),
        alpineBoulder = decodeNodpi(res, R.drawable.img_sprite_alpine_boulder),
        asphaltTexture = decodeNodpi(res, R.drawable.img_tex_asphalt),
        spectatorCrowd = decodeNodpi(res, R.drawable.img_sprite_spectator_crowd),
        spectatorCrowdSide = decodeNodpi(res, R.drawable.img_sprite_crowd_side),
        playerLeanSheet = loadStrip(res, R.drawable.img_sheet_player_lean, 6, 4, 46f, true),
        playerPunchSheet = loadStrip(res, R.drawable.img_sheet_player_punch, 4, 1, 0f, true),
        playerKickSheet = loadStrip(res, R.drawable.img_sheet_player_kick, 4, 1, 0f, true),
        playerWheelieSheet = loadStrip(res, R.drawable.img_sheet_player_wheelie, 4, 1, 0f, true),
        playerTuckSheet = loadStrip(res, R.drawable.img_sheet_player_tuck, 4, 1, 0f, true),
        playerBrakeSheet = loadStrip(res, R.drawable.img_sheet_player_brake, 4, 1, 0f, true),
        playerJumpSheet = loadStrip(res, R.drawable.img_sheet_player_jump, 4, 1, 0f, true),
        playerWeaponChainSheet = loadStrip(res, R.drawable.img_sheet_player_weapon_chain, 4, 1, 0f, true),
        playerWeaponCrowbarSheet = loadStrip(res, R.drawable.img_sheet_player_weapon_crowbar, 4, 1, 0f, true),
        playerWeaponBatonSheet = loadStrip(res, R.drawable.img_sheet_player_weapon_baton, 4, 1, 0f, true),
        rivalLeanSheets = listOf(
            loadStrip(res, R.drawable.img_sheet_rival_lean_blue, 6, 4, 46f, true),
            loadStrip(res, R.drawable.img_sheet_rival_lean_green, 6, 4, 46f, true),
            loadStrip(res, R.drawable.img_sheet_rival_lean_orange, 6, 4, 46f, true),
            loadStrip(res, R.drawable.img_sheet_rival_lean_purple, 6, 4, 46f, true)
        ),
        rivalPunchSheets = listOf(
            loadStrip(res, R.drawable.img_sheet_rival_punch_blue, 4, 1, 0f, true),
            loadStrip(res, R.drawable.img_sheet_rival_punch_green, 4, 1, 0f, true),
            loadStrip(res, R.drawable.img_sheet_rival_punch_orange, 4, 1, 0f, true),
            loadStrip(res, R.drawable.img_sheet_rival_punch_purple, 4, 1, 0f, true)
        ),
        rivalKickSheets = listOf(
            loadStrip(res, R.drawable.img_sheet_rival_kick_blue, 4, 1, 0f, true),
            loadStrip(res, R.drawable.img_sheet_rival_kick_green, 4, 1, 0f, true),
            loadStrip(res, R.drawable.img_sheet_rival_kick_orange, 4, 1, 0f, true),
            loadStrip(res, R.drawable.img_sheet_rival_kick_purple, 4, 1, 0f, true)
        ),
        riderHitPlayer = loadStrip(res, R.drawable.img_sheet_rider_hit_player, 3, 1, 0f, true),
        riderHitRivals = listOf(
            loadStrip(res, R.drawable.img_sheet_rider_hit_blue, 3, 1, 0f, true),
            loadStrip(res, R.drawable.img_sheet_rider_hit_green, 3, 1, 0f, true),
            loadStrip(res, R.drawable.img_sheet_rider_hit_orange, 3, 1, 0f, true),
            loadStrip(res, R.drawable.img_sheet_rider_hit_purple, 3, 1, 0f, true)
        ),
        bikeWreckPlayer = loadStrip(res, R.drawable.img_sheet_bike_wreck_player, 4, 1, 0f, false),
        bikeWreckRivals = listOf(
            loadStrip(res, R.drawable.img_sprite_bike_wreck_blue, 1, 1, 0f, true),
            loadStrip(res, R.drawable.img_sprite_bike_wreck_green, 1, 1, 0f, true),
            loadStrip(res, R.drawable.img_sprite_bike_wreck_orange, 1, 1, 0f, true),
            loadStrip(res, R.drawable.img_sprite_bike_wreck_purple, 1, 1, 0f, true)
        ),
        riderTumblePlayer = loadStrip(res, R.drawable.img_sheet_rider_tumble_player, 5, 1, 0f, false),
        riderTumbleRivals = listOf(
            loadStrip(res, R.drawable.img_sheet_rider_tumble_blue, 5, 1, 0f, false),
            loadStrip(res, R.drawable.img_sheet_rider_tumble_green, 5, 1, 0f, false),
            loadStrip(res, R.drawable.img_sheet_rider_tumble_orange, 5, 1, 0f, false),
            loadStrip(res, R.drawable.img_sheet_rider_tumble_purple, 5, 1, 0f, false)
        ),
        riderRemountPlayer = loadStrip(res, R.drawable.img_sheet_rider_remount_player, 4, 1, 0f, true),
        riderRemountRivals = listOf(
            loadStrip(res, R.drawable.img_sheet_rider_remount_blue, 4, 1, 0f, true),
            loadStrip(res, R.drawable.img_sheet_rider_remount_green, 4, 1, 0f, true),
            loadStrip(res, R.drawable.img_sheet_rider_remount_orange, 4, 1, 0f, true),
            loadStrip(res, R.drawable.img_sheet_rider_remount_purple, 4, 1, 0f, true)
        ),
        riderRunPlayer = loadStrip(res, R.drawable.img_sheet_rider_run_player, 6, 1, 0f, false),
        riderRunRivals = listOf(
            loadStrip(res, R.drawable.img_sheet_rider_run_blue, 6, 1, 0f, false),
            loadStrip(res, R.drawable.img_sheet_rider_run_green, 6, 1, 0f, false),
            loadStrip(res, R.drawable.img_sheet_rider_run_orange, 6, 1, 0f, false),
            loadStrip(res, R.drawable.img_sheet_rider_run_purple, 6, 1, 0f, false)
        ),
        riderRunBackPlayer = loadStrip(res, R.drawable.img_sheet_rider_run_back_player, 6, 1, 0f, false),
        riderRunBackRivals = listOf(
            loadStrip(res, R.drawable.img_sheet_rider_run_back_blue, 6, 1, 0f, false),
            loadStrip(res, R.drawable.img_sheet_rider_run_back_green, 6, 1, 0f, false),
            loadStrip(res, R.drawable.img_sheet_rider_run_back_orange, 6, 1, 0f, false),
            loadStrip(res, R.drawable.img_sheet_rider_run_back_purple, 6, 1, 0f, false)
        ),
        riderRunSidePlayer = loadStrip(res, R.drawable.img_sheet_rider_run_side_player, 8, 1, 0f, false),
        riderRunSideRivals = listOf(
            loadStrip(res, R.drawable.img_sheet_rider_run_side_blue, 8, 1, 0f, false),
            loadStrip(res, R.drawable.img_sheet_rider_run_side_green, 8, 1, 0f, false),
            loadStrip(res, R.drawable.img_sheet_rider_run_side_orange, 8, 1, 0f, false),
            loadStrip(res, R.drawable.img_sheet_rider_run_side_purple, 8, 1, 0f, false)
        ),
        riderGetupPlayer = loadStrip(res, R.drawable.img_sheet_rider_getup_player, 8, 1, 0f, false),
        riderGetupRivals = listOf(
            loadStrip(res, R.drawable.img_sheet_rider_getup_blue, 8, 1, 0f, false),
            loadStrip(res, R.drawable.img_sheet_rider_getup_green, 8, 1, 0f, false),
            loadStrip(res, R.drawable.img_sheet_rider_getup_orange, 8, 1, 0f, false),
            loadStrip(res, R.drawable.img_sheet_rider_getup_purple, 8, 1, 0f, false)
        ),
        riderTumbleEndoPlayer = loadStrip(res, R.drawable.img_sheet_rider_tumble_endo_player, 8, 1, 0f, false),
        riderTumbleHighsidePlayer = loadStrip(res, R.drawable.img_sheet_rider_tumble_highside_player, 8, 1, 0f, false),
        riderTumbleHeadonPlayer = loadStrip(res, R.drawable.img_sheet_rider_tumble_headon_player, 8, 1, 0f, false),
        riderTumbleLowsidePlayer = loadStrip(res, R.drawable.img_sheet_rider_tumble_lowside_player, 8, 1, 0f, false),
        riderTumbleEndoRivals = listOf(
            loadStrip(res, R.drawable.img_sheet_rider_tumble_endo_blue, 8, 1, 0f, false),
            loadStrip(res, R.drawable.img_sheet_rider_tumble_endo_green, 8, 1, 0f, false),
            loadStrip(res, R.drawable.img_sheet_rider_tumble_endo_orange, 8, 1, 0f, false),
            loadStrip(res, R.drawable.img_sheet_rider_tumble_endo_purple, 8, 1, 0f, false)
        ),
        riderTumbleHighsideRivals = listOf(
            loadStrip(res, R.drawable.img_sheet_rider_tumble_highside_blue, 8, 1, 0f, false),
            loadStrip(res, R.drawable.img_sheet_rider_tumble_highside_green, 8, 1, 0f, false),
            loadStrip(res, R.drawable.img_sheet_rider_tumble_highside_orange, 8, 1, 0f, false),
            loadStrip(res, R.drawable.img_sheet_rider_tumble_highside_purple, 8, 1, 0f, false)
        ),
        riderTumbleHeadonRivals = listOf(
            loadStrip(res, R.drawable.img_sheet_rider_tumble_headon_blue, 8, 1, 0f, false),
            loadStrip(res, R.drawable.img_sheet_rider_tumble_headon_green, 8, 1, 0f, false),
            loadStrip(res, R.drawable.img_sheet_rider_tumble_headon_orange, 8, 1, 0f, false),
            loadStrip(res, R.drawable.img_sheet_rider_tumble_headon_purple, 8, 1, 0f, false)
        ),
        riderTumbleLowsideRivals = listOf(
            loadStrip(res, R.drawable.img_sheet_rider_tumble_lowside_blue, 8, 1, 0f, false),
            loadStrip(res, R.drawable.img_sheet_rider_tumble_lowside_green, 8, 1, 0f, false),
            loadStrip(res, R.drawable.img_sheet_rider_tumble_lowside_orange, 8, 1, 0f, false),
            loadStrip(res, R.drawable.img_sheet_rider_tumble_lowside_purple, 8, 1, 0f, false)
        ),
        policeLeanSheet = loadStrip(res, R.drawable.img_sheet_police_lean, 5, 4, 36f, true),
        policeTurnSlowSheet = loadStrip(res, R.drawable.img_sheet_police_turn_slow, 3, 1, 48f, true),
        policePunchSheet = loadStrip(res, R.drawable.img_sheet_police_punch, 4, 1, 0f, true),
        policeKickSheet = loadStrip(res, R.drawable.img_sheet_police_kick, 4, 1, 0f, true),
        policeHitSheet = loadStrip(res, R.drawable.img_sheet_police_hit, 3, 1, 0f, true),
        policeRunSheet = loadStrip(res, R.drawable.img_sheet_police_run, 6, 1, 0f, false),
        policeRunBackSheet = loadStrip(res, R.drawable.img_sheet_police_run_back, 6, 1, 0f, false),
        policeRunSideSheet = loadStrip(res, R.drawable.img_sheet_police_run_side, 8, 1, 0f, false),
        policeGetupSheet = loadStrip(res, R.drawable.img_sheet_police_getup, 8, 1, 0f, false),
        policeRemountSheet = loadStrip(res, R.drawable.img_sheet_police_remount, 4, 1, 0f, true),
        bikeWreckPolice = loadStrip(res, R.drawable.img_sprite_bike_wreck_police, 1, 1, 0f, true),
        riderTumblePolice = loadStrip(res, R.drawable.img_sheet_rider_tumble_police, 5, 1, 0f, false),
        policeTumbleEndoSheet = loadStrip(res, R.drawable.img_sheet_police_tumble_endo, 4, 1, 0f, false),
        policeTumbleHighsideSheet = loadStrip(res, R.drawable.img_sheet_police_tumble_highside, 4, 1, 0f, false),
        policeTumbleHeadonSheet = loadStrip(res, R.drawable.img_sheet_police_tumble_headon, 4, 1, 0f, false),
        policeTumbleLowsideSheet = loadStrip(res, R.drawable.img_sheet_police_tumble_lowside, 4, 1, 0f, false),
        pedestrianCrossSheet = loadStrip(res, R.drawable.img_sheet_pedestrian_cross, 8, 1, 0f, false),
        deerCrossSheet = loadStrip(res, R.drawable.img_sheet_deer_cross, 8, 1, 0f, false),
        pedestrianHitSheet = loadStrip(res, R.drawable.img_sheet_pedestrian_hit, 4, 1, 0f, false),
        deerHitSheet = loadStrip(res, R.drawable.img_sheet_deer_hit, 4, 1, 0f, false),
        riderTurnSlowPlayer = loadStrip(res, R.drawable.img_sheet_rider_turn_slow_player, 3, 1, 48f, true),
        riderTurnSlowRivals = listOf(
            loadStrip(res, R.drawable.img_sheet_rider_turn_slow_blue, 3, 1, 48f, true),
            loadStrip(res, R.drawable.img_sheet_rider_turn_slow_green, 3, 1, 48f, true),
            loadStrip(res, R.drawable.img_sheet_rider_turn_slow_orange, 3, 1, 48f, true),
            loadStrip(res, R.drawable.img_sheet_rider_turn_slow_purple, 3, 1, 48f, true)
        ),
        riderVictorySheet = loadStrip(res, R.drawable.img_sheet_rider_victory, 4, 1, 0f, true),
        rivalVictorySheets = listOf(
            loadStrip(res, R.drawable.img_sheet_rival_victory_blue, 4, 1, 0f, true),
            loadStrip(res, R.drawable.img_sheet_rival_victory_green, 4, 1, 0f, true),
            loadStrip(res, R.drawable.img_sheet_rival_victory_orange, 4, 1, 0f, true),
            loadStrip(res, R.drawable.img_sheet_rival_victory_purple, 4, 1, 0f, true)
        ),
        puddleSprite = decodeNodpi(res, R.drawable.img_sprite_puddle),
        puddleAlpine = decodeNodpi(res, R.drawable.img_sprite_puddle_alpine),
        puddlePacific = decodeNodpi(res, R.drawable.img_sprite_puddle_pacific),
        puddleMojave = decodeNodpi(res, R.drawable.img_sprite_puddle_mojave),
        puddleTokyo = decodeNodpi(res, R.drawable.img_sprite_puddle_tokyo),
        waterSplashSheet = loadStrip(res, R.drawable.img_sheet_water_splash, 4, 1, 0f, false),
        roadBarrierSprite = decodeNodpi(res, R.drawable.img_sprite_road_barrier),
        spectatorCheerSheet = loadStrip(res, R.drawable.img_sheet_spectator_cheer, 4, 1, 0f, true),
        spectatorVariants = listOf(
            loadStrip(res, R.drawable.img_sheet_spectator_v1, 2, 1, 0f, true),
            loadStrip(res, R.drawable.img_sheet_spectator_v2, 2, 1, 0f, true),
            loadStrip(res, R.drawable.img_sheet_spectator_v3, 2, 1, 0f, true),
            loadStrip(res, R.drawable.img_sheet_spectator_v4, 2, 1, 0f, true),
            loadStrip(res, R.drawable.img_sheet_spectator_v5, 2, 1, 0f, true)
        ),
        marshalWaveSheet = loadStrip(res, R.drawable.img_sheet_marshal_wave, 4, 1, 0f, true),
        carSedanRearSheet = loadStrip(res, R.drawable.img_sheet_car_sedan_rear, 6, 4, 30f, true),
        carSedanFrontSheet = loadStrip(res, R.drawable.img_sheet_car_sedan_front, 6, 4, 30f, true),
        carSportsRearSheet = loadStrip(res, R.drawable.img_sheet_car_sports_rear, 6, 4, 30f, true),
        carSportsFrontSheet = loadStrip(res, R.drawable.img_sheet_car_sports_front, 6, 4, 30f, true),
        carSuvRearSheet = loadStrip(res, R.drawable.img_sheet_car_suv_rear, 6, 4, 30f, true),
        carSuvFrontSheet = loadStrip(res, R.drawable.img_sheet_car_suv_front, 6, 4, 30f, true),
        carTruckRearSheet = loadStrip(res, R.drawable.img_sheet_car_truck_rear, 6, 4, 30f, true),
        carTruckFrontSheet = loadStrip(res, R.drawable.img_sheet_car_truck_front, 6, 4, 30f, true),
        carPickupRearSheet = loadStrip(res, R.drawable.img_sheet_car_pickup_rear, 6, 4, 30f, true),
        carPickupFrontSheet = loadStrip(res, R.drawable.img_sheet_car_pickup_front, 6, 4, 30f, true),
        carMinibusRearSheet = loadStrip(res, R.drawable.img_sheet_car_minibus_rear, 6, 4, 30f, true),
        carMinibusFrontSheet = loadStrip(res, R.drawable.img_sheet_car_minibus_front, 6, 4, 30f, true),
        carTaxiRearSheet = loadStrip(res, R.drawable.img_sheet_car_taxi_rear, 6, 4, 30f, true),
        carTaxiFrontSheet = loadStrip(res, R.drawable.img_sheet_car_taxi_front, 6, 4, 30f, true),
        carPoliceRearSheet = loadStrip(res, R.drawable.img_sheet_car_police_rear, 6, 4, 30f, true),
        carPoliceFrontSheet = loadStrip(res, R.drawable.img_sheet_car_police_front, 6, 4, 30f, true),
        carSedanRearFarSheet = loadStrip(res, R.drawable.img_sheet_car_sedan_rear_far, 6, 2, 48f, true),
        carSedanFrontFarSheet = loadStrip(res, R.drawable.img_sheet_car_sedan_front_far, 6, 2, 48f, true),
        carSportsRearFarSheet = loadStrip(res, R.drawable.img_sheet_car_sports_rear_far, 6, 2, 48f, true),
        carSportsFrontFarSheet = loadStrip(res, R.drawable.img_sheet_car_sports_front_far, 6, 2, 48f, true),
        carSuvRearFarSheet = loadStrip(res, R.drawable.img_sheet_car_suv_rear_far, 6, 2, 48f, true),
        carSuvFrontFarSheet = loadStrip(res, R.drawable.img_sheet_car_suv_front_far, 6, 2, 48f, true),
        carTruckRearFarSheet = loadStrip(res, R.drawable.img_sheet_car_truck_rear_far, 6, 2, 48f, true),
        carTruckFrontFarSheet = loadStrip(res, R.drawable.img_sheet_car_truck_front_far, 6, 2, 48f, true),
        carPickupRearFarSheet = loadStrip(res, R.drawable.img_sheet_car_pickup_rear_far, 6, 2, 48f, true),
        carPickupFrontFarSheet = loadStrip(res, R.drawable.img_sheet_car_pickup_front_far, 6, 2, 48f, true),
        carMinibusRearFarSheet = loadStrip(res, R.drawable.img_sheet_car_minibus_rear_far, 6, 2, 48f, true),
        carMinibusFrontFarSheet = loadStrip(res, R.drawable.img_sheet_car_minibus_front_far, 6, 2, 48f, true),
        carTaxiRearFarSheet = loadStrip(res, R.drawable.img_sheet_car_taxi_rear_far, 6, 2, 48f, true),
        carTaxiFrontFarSheet = loadStrip(res, R.drawable.img_sheet_car_taxi_front_far, 6, 2, 48f, true),
        carPoliceRearFarSheet = loadStrip(res, R.drawable.img_sheet_car_police_rear_far, 6, 2, 48f, true),
        carPoliceFrontFarSheet = loadStrip(res, R.drawable.img_sheet_car_police_front_far, 6, 2, 48f, true),
        carSedanRearMidFarSheet = loadStrip(res, R.drawable.img_sheet_car_sedan_rear_midfar, 6, 4, 40f, true),
        carSedanFrontMidFarSheet = loadStrip(res, R.drawable.img_sheet_car_sedan_front_midfar, 6, 4, 40f, true),
        carSportsRearMidFarSheet = loadStrip(res, R.drawable.img_sheet_car_sports_rear_midfar, 6, 4, 40f, true),
        carSportsFrontMidFarSheet = loadStrip(res, R.drawable.img_sheet_car_sports_front_midfar, 6, 4, 40f, true),
        carSuvRearMidFarSheet = loadStrip(res, R.drawable.img_sheet_car_suv_rear_midfar, 6, 4, 40f, true),
        carSuvFrontMidFarSheet = loadStrip(res, R.drawable.img_sheet_car_suv_front_midfar, 6, 4, 40f, true),
        carTruckRearMidFarSheet = loadStrip(res, R.drawable.img_sheet_car_truck_rear_midfar, 6, 4, 40f, true),
        carTruckFrontMidFarSheet = loadStrip(res, R.drawable.img_sheet_car_truck_front_midfar, 6, 4, 40f, true),
        carPickupRearMidFarSheet = loadStrip(res, R.drawable.img_sheet_car_pickup_rear_midfar, 6, 4, 40f, true),
        carPickupFrontMidFarSheet = loadStrip(res, R.drawable.img_sheet_car_pickup_front_midfar, 6, 4, 40f, true),
        carMinibusRearMidFarSheet = loadStrip(res, R.drawable.img_sheet_car_minibus_rear_midfar, 6, 4, 40f, true),
        carMinibusFrontMidFarSheet = loadStrip(res, R.drawable.img_sheet_car_minibus_front_midfar, 6, 4, 40f, true),
        carTaxiRearMidFarSheet = loadStrip(res, R.drawable.img_sheet_car_taxi_rear_midfar, 6, 4, 40f, true),
        carTaxiFrontMidFarSheet = loadStrip(res, R.drawable.img_sheet_car_taxi_front_midfar, 6, 4, 40f, true),
        carPoliceRearMidFarSheet = loadStrip(res, R.drawable.img_sheet_car_police_rear_midfar, 6, 4, 40f, true),
        carPoliceFrontMidFarSheet = loadStrip(res, R.drawable.img_sheet_car_police_front_midfar, 6, 4, 40f, true),
        carSedanRearMidNearSheet = loadStrip(res, R.drawable.img_sheet_car_sedan_rear_midnear, 6, 4, 35f, true),
        carSedanFrontMidNearSheet = loadStrip(res, R.drawable.img_sheet_car_sedan_front_midnear, 6, 4, 35f, true),
        carSportsRearMidNearSheet = loadStrip(res, R.drawable.img_sheet_car_sports_rear_midnear, 6, 4, 35f, true),
        carSportsFrontMidNearSheet = loadStrip(res, R.drawable.img_sheet_car_sports_front_midnear, 6, 4, 35f, true),
        carSuvRearMidNearSheet = loadStrip(res, R.drawable.img_sheet_car_suv_rear_midnear, 6, 4, 35f, true),
        carSuvFrontMidNearSheet = loadStrip(res, R.drawable.img_sheet_car_suv_front_midnear, 6, 4, 35f, true),
        carTruckRearMidNearSheet = loadStrip(res, R.drawable.img_sheet_car_truck_rear_midnear, 6, 4, 35f, true),
        carTruckFrontMidNearSheet = loadStrip(res, R.drawable.img_sheet_car_truck_front_midnear, 6, 4, 35f, true),
        carPickupRearMidNearSheet = loadStrip(res, R.drawable.img_sheet_car_pickup_rear_midnear, 6, 4, 35f, true),
        carPickupFrontMidNearSheet = loadStrip(res, R.drawable.img_sheet_car_pickup_front_midnear, 6, 4, 35f, true),
        carMinibusRearMidNearSheet = loadStrip(res, R.drawable.img_sheet_car_minibus_rear_midnear, 6, 4, 35f, true),
        carMinibusFrontMidNearSheet = loadStrip(res, R.drawable.img_sheet_car_minibus_front_midnear, 6, 4, 35f, true),
        carTaxiRearMidNearSheet = loadStrip(res, R.drawable.img_sheet_car_taxi_rear_midnear, 6, 4, 35f, true),
        carTaxiFrontMidNearSheet = loadStrip(res, R.drawable.img_sheet_car_taxi_front_midnear, 6, 4, 35f, true),
        carPoliceRearMidNearSheet = loadStrip(res, R.drawable.img_sheet_car_police_rear_midnear, 6, 4, 35f, true),
        carPoliceFrontMidNearSheet = loadStrip(res, R.drawable.img_sheet_car_police_front_midnear, 6, 4, 35f, true),
        palmTree = decodeNodpi(res, R.drawable.img_sprite_palm_tree),
        cactus = decodeNodpi(res, R.drawable.img_sprite_cactus),
        billboardRash = decodeNodpi(res, R.drawable.img_sprite_billboard_rash),
        billboardNitro = decodeNodpi(res, R.drawable.img_sprite_billboard_nitro),
        streetLamp = decodeNodpi(res, R.drawable.img_sprite_street_lamp),
        roadPost = decodeNodpi(res, R.drawable.img_sprite_road_post),
        mirrorBikerRival = decodeNodpi(res, R.drawable.img_sprite_mirror_biker_rival),
        mirrorBikerPolice = decodeNodpi(res, R.drawable.img_sprite_mirror_biker_police),
        grassTexture = decodeNodpi(res, R.drawable.img_tex_grass),
        sandTexture = decodeNodpi(res, R.drawable.img_tex_sand),
        nitroFlameSheet = decodeNodpi(res, R.drawable.img_sheet_nitro_flame).let { bmp ->
            SpriteSheetStrip(bitmap = bmp, frameCount = 4, frameWidth = bmp.width / 4, frameHeight = bmp.height)
        },
        sparkBurstSheet = decodeNodpi(res, R.drawable.img_sheet_spark_burst).let { bmp ->
            SpriteSheetStrip(bitmap = bmp, frameCount = 4, frameWidth = bmp.width / 4, frameHeight = bmp.height)
        }
    )

    /**
     * Remaps only the saturated crimson fairing & suit accent pixels of the player's own sprite sheets
     * so each unlockable garage bike has an unmistakable factory livery on track while preserving black
     * leather, tires, chrome exhausts, and yellow blinkers untouched.
     */
    private fun applyPlayerBikeLivery(base: WorldSpriteBundle, bikeId: String): WorldSpriteBundle {
        fun SpriteSheetStrip.recolored(): SpriteSheetStrip =
            copy(bitmap = recolorPlayerRedAccents(bitmap, bikeId))

        return base.copy(
            playerLeanSheet = base.playerLeanSheet.recolored(),
            playerPunchSheet = base.playerPunchSheet.recolored(),
            playerKickSheet = base.playerKickSheet.recolored(),
            playerWheelieSheet = base.playerWheelieSheet?.recolored(),
            playerTuckSheet = base.playerTuckSheet?.recolored(),
            playerBrakeSheet = base.playerBrakeSheet?.recolored(),
            playerJumpSheet = base.playerJumpSheet?.recolored(),
            playerWeaponChainSheet = base.playerWeaponChainSheet?.recolored(),
            playerWeaponCrowbarSheet = base.playerWeaponCrowbarSheet?.recolored(),
            playerWeaponBatonSheet = base.playerWeaponBatonSheet?.recolored(),
            riderHitPlayer = base.riderHitPlayer?.recolored(),
            riderTurnSlowPlayer = base.riderTurnSlowPlayer?.recolored(),
            riderVictorySheet = base.riderVictorySheet?.recolored(),
            bikeWreckPlayer = base.bikeWreckPlayer?.recolored(),
            riderRemountPlayer = base.riderRemountPlayer?.recolored(),
            riderRunPlayer = base.riderRunPlayer?.recolored(),
            riderRunBackPlayer = base.riderRunBackPlayer?.recolored(),
            riderRunSidePlayer = base.riderRunSidePlayer?.recolored(),
            riderGetupPlayer = base.riderGetupPlayer?.recolored(),
            riderTumblePlayer = base.riderTumblePlayer?.recolored(),
            riderTumbleEndoPlayer = base.riderTumbleEndoPlayer?.recolored(),
            riderTumbleHighsidePlayer = base.riderTumbleHighsidePlayer?.recolored(),
            riderTumbleHeadonPlayer = base.riderTumbleHeadonPlayer?.recolored(),
            riderTumbleLowsidePlayer = base.riderTumbleLowsidePlayer?.recolored()
        )
    }

    private fun recolorPlayerRedAccents(src: ImageBitmap, bikeId: String): ImageBitmap {
        val raw = src.asAndroidBitmap()
        val w = raw.width
        val h = raw.height
        val pixels = IntArray(w * h)
        raw.getPixels(pixels, 0, w, 0, 0, w, h)

        val mode = when (bikeId) {
            "bike_kamikaze_500" -> 1 // Electric Cyan / Street Teal
            "bike_diablo_750" -> 2   // Racing Gold / Chrome Yellow
            "bike_corsair_1000" -> 3 // Pearl White & Metallic Silver GP
            else -> return src
        }

        for (i in pixels.indices) {
            val px = pixels[i]
            val a = (px ushr 24) and 0xFF
            if (a < 16) continue
            val r = (px ushr 16) and 0xFF
            val g = (px ushr 8) and 0xFF
            val b = px and 0xFF
            val gbMax = if (g > b) g else b
            val redness = r - gbMax
            if (redness > 18 && r > 48) {
                val strength = min(1f, (redness - 18f) / 45f)
                val hi = r / 255f
                val tr: Int
                val tg: Int
                val tb: Int
                when (mode) {
                    1 -> {
                        tr = min(255, (g * 0.45f + 12f * hi).toInt())
                        tg = min(255, (r * 0.92f + g * 0.18f).toInt())
                        tb = min(255, (r * 1.05f + b * 0.15f).toInt())
                    }
                    2 -> {
                        tr = min(255, (r * 1.06f + 14f * hi).toInt())
                        tg = min(255, (r * 0.86f + g * 0.14f).toInt())
                        tb = min(255, (b * 0.38f).toInt())
                    }
                    else -> {
                        val baseLum = min(255f, r * 1.18f + 26f * hi)
                        tr = min(255, (baseLum * 0.96f).toInt())
                        tg = min(255, (baseLum * 0.98f).toInt())
                        tb = min(255, (baseLum * 1.03f).toInt())
                    }
                }
                val nr = (r + (tr - r) * strength).toInt().coerceIn(0, 255)
                val ng = (g + (tg - g) * strength).toInt().coerceIn(0, 255)
                val nb = (b + (tb - b) * strength).toInt().coerceIn(0, 255)
                pixels[i] = (a shl 24) or (nr shl 16) or (ng shl 8) or nb
            }
        }

        val dst = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        dst.setPixels(pixels, 0, w, 0, 0, w, h)
        dst.setHasMipMap(true)
        return dst.asImageBitmap()
    }
}

/**
 * Builds a sprite sheet strip using build-time pre-baked metrics when available (zero runtime
 * pixel scanning), falling back to a one-time scan only for unindexed assets.
 */
private fun buildCarTurnSheetStrip(
    bitmap: ImageBitmap,
    frameCount: Int,
    rowCount: Int = 1,
    maxAngleDeg: Float = 30f,
    hasBakedShadow: Boolean = false,
    resId: Int = 0
): SpriteSheetStrip {
    val count = frameCount.coerceAtLeast(1)
    val rows = rowCount.coerceAtLeast(1)
    val fw = (bitmap.width / count).coerceAtLeast(1)
    val fh = (bitmap.height / rows).coerceAtLeast(1)

    val prebaked = if (resId != 0) PrebakedSpriteMetrics.lookup(resId) else null
    if (prebaked != null && prebaked.bottomMargins.size == count) {
        return SpriteSheetStrip(
            bitmap = bitmap,
            frameCount = count,
            frameWidth = fw,
            frameHeight = fh,
            frameBottomMarginNorm = prebaked.bottomMargins,
            frameBottomLeftNorm = prebaked.bottomLefts,
            frameBottomRightNorm = prebaked.bottomRights,
            rowCount = rows,
            maxAngleDeg = maxAngleDeg,
            hasBakedShadow = hasBakedShadow,
            frameOpaqueHeightNorm = prebaked.opaqueHeights,
            frameOpaqueWidthNorm = prebaked.opaqueWidths
        )
    }

    val bottomMargins = FloatArray(count) { 4f / fh.toFloat() }
    val bottomLefts = FloatArray(count) { -0.25f }
    val bottomRights = FloatArray(count) { 0.25f }
    val opaqueHeights = FloatArray(count) { 0.60f }
    val opaqueWidths = FloatArray(count) { 0.50f }

    try {
        val rawBmp = bitmap.asAndroidBitmap()
        val softBmp = if (rawBmp.config == Bitmap.Config.HARDWARE) {
            rawBmp.copy(Bitmap.Config.ARGB_8888, false)
        } else {
            rawBmp
        }
        try {
            val scanTop = (fh * 0.65f).toInt().coerceIn(0, fh - 1)
            val bandThickness = max(4, (fh * 0.04f).toInt())
            val alphaThreshold = if (hasBakedShadow) 200 else 64
            val rowPixels = IntArray(fw)
            val invFw = 1f / fw.toFloat()
            val invFh = 1f / fh.toFloat()

            for (f in 0 until count) {
                val frameX0 = f * fw
                if (frameX0 + fw > softBmp.width) break
                var maxOpaqueY = -1
                for (y in (fh - 1) downTo scanTop) {
                    softBmp.getPixels(rowPixels, 0, fw, frameX0, y, fw, 1)
                    var rowHasOpaque = false
                    for (x in 0 until fw) {
                        if (((rowPixels[x] ushr 24) and 0xFF) >= alphaThreshold) {
                            rowHasOpaque = true
                            break
                        }
                    }
                    if (rowHasOpaque) {
                        maxOpaqueY = y
                        break
                    }
                }
                if (maxOpaqueY >= 0) {
                    bottomMargins[f] = ((fh - 1 - maxOpaqueY).coerceAtLeast(0)) * invFh
                    val bandTop = (maxOpaqueY - bandThickness).coerceAtLeast(scanTop)
                    var minBx = fw
                    var maxBx = -1
                    for (y in bandTop..maxOpaqueY) {
                        softBmp.getPixels(rowPixels, 0, fw, frameX0, y, fw, 1)
                        for (x in 0 until fw) {
                            if (((rowPixels[x] ushr 24) and 0xFF) >= alphaThreshold) {
                                if (x < minBx) minBx = x
                                if (x > maxBx) maxBx = x
                            }
                        }
                    }
                    if (minBx <= maxBx) {
                        bottomLefts[f] = minBx * invFw - 0.5f
                        bottomRights[f] = maxBx * invFw - 0.5f
                    }
                }
                var topY = -1
                var botY = -1
                var minOx = fw
                var maxOx = -1
                for (y in 0 until fh) {
                    softBmp.getPixels(rowPixels, 0, fw, frameX0, y, fw, 1)
                    var rowHasOpaque = false
                    for (x in 0 until fw) {
                        if (((rowPixels[x] ushr 24) and 0xFF) >= alphaThreshold) {
                            rowHasOpaque = true
                            if (x < minOx) minOx = x
                            if (x > maxOx) maxOx = x
                        }
                    }
                    if (rowHasOpaque) {
                        if (topY < 0) topY = y
                        botY = y
                    }
                }
                if (topY >= 0 && botY >= topY) {
                    opaqueHeights[f] = (botY - topY + 1) * invFh
                }
                if (minOx <= maxOx) {
                    opaqueWidths[f] = (maxOx - minOx + 1) * invFw
                }
            }
        } finally {
            if (softBmp !== rawBmp) {
                softBmp.recycle()
            }
        }
    } catch (_: Throwable) {
        // Fallback to default margin & contact bounds if bitmap pixels are unreadable
    }

    return SpriteSheetStrip(
        bitmap = bitmap,
        frameCount = count,
        frameWidth = fw,
        frameHeight = fh,
        frameBottomMarginNorm = bottomMargins,
        frameBottomLeftNorm = bottomLefts,
        frameBottomRightNorm = bottomRights,
        rowCount = rows,
        maxAngleDeg = maxAngleDeg,
        hasBakedShadow = hasBakedShadow,
        frameOpaqueHeightNorm = opaqueHeights,
        frameOpaqueWidthNorm = opaqueWidths
    )
}
