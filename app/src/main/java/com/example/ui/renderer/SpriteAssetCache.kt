package com.example.ui.renderer

import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.res.imageResource
import com.example.R
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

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
    /** Per-frame opaque (alpha >= threshold) vertical fill ratio of the cell height (row 0), computed once at load. */
    val frameOpaqueHeightNorm: FloatArray? = null,
    /** Per-frame opaque (alpha >= threshold) horizontal fill ratio of the cell width (row 0), computed once at load. */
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
    val spectatorClap: ImageBitmap,
    val spectatorJump: ImageBitmap,
    val spectatorCrowdSide: ImageBitmap? = null,
    val startMarshalReady: ImageBitmap,
    val startMarshalPrep: ImageBitmap,
    val startMarshalMid: ImageBitmap,
    val startMarshalGo: ImageBitmap,
    val playerLeanSheet: SpriteSheetStrip,
    val playerPunchSheet: SpriteSheetStrip,
    val playerKickSheet: SpriteSheetStrip,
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
    val pedestrianCrossSheet: SpriteSheetStrip? = null,
    val deerCrossSheet: SpriteSheetStrip? = null,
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
    val carPoliceFrontMidNearSheet: SpriteSheetStrip? = null
)

@Composable
fun rememberWorldSpriteBundle(): WorldSpriteBundle {
    val carSedan = ImageBitmap.imageResource(id = R.drawable.img_sprite_car_sedan)
    val carSports = ImageBitmap.imageResource(id = R.drawable.img_sprite_car_sports)
    val carSuv = ImageBitmap.imageResource(id = R.drawable.img_sprite_car_suv)
    val carPickup = ImageBitmap.imageResource(id = R.drawable.img_sprite_car_pickup)
    val carMinibus = ImageBitmap.imageResource(id = R.drawable.img_sprite_car_minibus)
    val carTaxi = ImageBitmap.imageResource(id = R.drawable.img_sprite_car_taxi)
    val carTruck = ImageBitmap.imageResource(id = R.drawable.img_sprite_car_truck)
    val carPolice = ImageBitmap.imageResource(id = R.drawable.img_sprite_car_police)
    val carSedanFront = ImageBitmap.imageResource(id = R.drawable.img_sprite_car_sedan_front)
    val carSportsFront = ImageBitmap.imageResource(id = R.drawable.img_sprite_car_sports_front)
    val carSuvFront = ImageBitmap.imageResource(id = R.drawable.img_sprite_car_suv_front)
    val carPickupFront = ImageBitmap.imageResource(id = R.drawable.img_sprite_car_pickup_front)
    val carMinibusFront = ImageBitmap.imageResource(id = R.drawable.img_sprite_car_minibus_front)
    val carTaxiFront = ImageBitmap.imageResource(id = R.drawable.img_sprite_car_taxi_front)
    val carTruckFront = ImageBitmap.imageResource(id = R.drawable.img_sprite_car_truck_front)
    val carPoliceFront = ImageBitmap.imageResource(id = R.drawable.img_sprite_car_police_front)
    val pineTree = ImageBitmap.imageResource(id = R.drawable.img_sprite_pine_tree)
    val alpineBoulder = ImageBitmap.imageResource(id = R.drawable.img_sprite_alpine_boulder)
    val asphaltTexture = ImageBitmap.imageResource(id = R.drawable.img_tex_asphalt)
    val spectatorCrowd = ImageBitmap.imageResource(id = R.drawable.img_sprite_spectator_crowd)
    val spectatorClap = ImageBitmap.imageResource(id = R.drawable.img_sprite_spectator_clap)
    val spectatorJump = ImageBitmap.imageResource(id = R.drawable.img_sprite_spectator_jump)
    val spectatorCrowdSide = ImageBitmap.imageResource(id = R.drawable.img_sprite_crowd_side)
    val startMarshalReady = ImageBitmap.imageResource(id = R.drawable.img_sprite_start_marshal_ready)
    val startMarshalPrep = ImageBitmap.imageResource(id = R.drawable.img_sprite_start_marshal_prep)
    val startMarshalMid = ImageBitmap.imageResource(id = R.drawable.img_sprite_start_marshal_mid)
    val startMarshalGo = ImageBitmap.imageResource(id = R.drawable.img_sprite_start_marshal_go)
    val playerLeanSheetBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_player_lean)
    val playerPunchSheetBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_player_punch)
    val playerKickSheetBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_player_kick)
    val rivalLeanBlueSheetBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_rival_lean_blue)
    val rivalLeanGreenSheetBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_rival_lean_green)
    val rivalLeanOrangeSheetBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_rival_lean_orange)
    val rivalLeanPurpleSheetBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_rival_lean_purple)
    val rivalPunchBlueSheetBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_rival_punch_blue)
    val rivalPunchGreenSheetBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_rival_punch_green)
    val rivalPunchOrangeSheetBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_rival_punch_orange)
    val rivalPunchPurpleSheetBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_rival_punch_purple)
    val rivalKickBlueSheetBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_rival_kick_blue)
    val rivalKickGreenSheetBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_rival_kick_green)
    val rivalKickOrangeSheetBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_rival_kick_orange)
    val rivalKickPurpleSheetBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_rival_kick_purple)
    val riderHitPlayerBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_rider_hit_player)
    val riderHitBlueBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_rider_hit_blue)
    val riderHitGreenBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_rider_hit_green)
    val riderHitOrangeBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_rider_hit_orange)
    val riderHitPurpleBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_rider_hit_purple)
    val bikeWreckPlayerBmp = ImageBitmap.imageResource(id = R.drawable.img_sprite_bike_wreck_player)
    val bikeWreckBlueBmp = ImageBitmap.imageResource(id = R.drawable.img_sprite_bike_wreck_blue)
    val bikeWreckGreenBmp = ImageBitmap.imageResource(id = R.drawable.img_sprite_bike_wreck_green)
    val bikeWreckOrangeBmp = ImageBitmap.imageResource(id = R.drawable.img_sprite_bike_wreck_orange)
    val bikeWreckPurpleBmp = ImageBitmap.imageResource(id = R.drawable.img_sprite_bike_wreck_purple)
    val riderTumblePlayerBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_rider_tumble_player)
    val riderTumbleBlueBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_rider_tumble_blue)
    val riderTumbleGreenBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_rider_tumble_green)
    val riderTumbleOrangeBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_rider_tumble_orange)
    val riderTumblePurpleBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_rider_tumble_purple)
    val riderRemountPlayerBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_rider_remount_player)
    val riderRemountBlueBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_rider_remount_blue)
    val riderRemountGreenBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_rider_remount_green)
    val riderRemountOrangeBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_rider_remount_orange)
    val riderRemountPurpleBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_rider_remount_purple)
    val riderRunPlayerBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_rider_run_player)
    val riderRunBlueBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_rider_run_blue)
    val riderRunGreenBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_rider_run_green)
    val riderRunOrangeBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_rider_run_orange)
    val riderRunPurpleBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_rider_run_purple)
    val riderRunBackPlayerBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_rider_run_back_player)
    val riderRunBackBlueBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_rider_run_back_blue)
    val riderRunBackGreenBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_rider_run_back_green)
    val riderRunBackOrangeBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_rider_run_back_orange)
    val riderRunBackPurpleBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_rider_run_back_purple)
    val riderRunSidePlayerBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_rider_run_side_player)
    val riderRunSideBlueBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_rider_run_side_blue)
    val riderRunSideGreenBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_rider_run_side_green)
    val riderRunSideOrangeBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_rider_run_side_orange)
    val riderRunSidePurpleBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_rider_run_side_purple)
    val riderGetupPlayerBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_rider_getup_player)
    val riderGetupBlueBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_rider_getup_blue)
    val riderGetupGreenBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_rider_getup_green)
    val riderGetupOrangeBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_rider_getup_orange)
    val riderGetupPurpleBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_rider_getup_purple)
    val riderTumbleEndoPlayerBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_rider_tumble_endo_player)
    val riderTumbleHighsidePlayerBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_rider_tumble_highside_player)
    val riderTumbleHeadonPlayerBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_rider_tumble_headon_player)
    val riderTumbleLowsidePlayerBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_rider_tumble_lowside_player)
    val riderTumbleEndoBlueBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_rider_tumble_endo_blue)
    val riderTumbleEndoGreenBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_rider_tumble_endo_green)
    val riderTumbleEndoOrangeBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_rider_tumble_endo_orange)
    val riderTumbleEndoPurpleBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_rider_tumble_endo_purple)
    val riderTumbleHighsideBlueBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_rider_tumble_highside_blue)
    val riderTumbleHighsideGreenBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_rider_tumble_highside_green)
    val riderTumbleHighsideOrangeBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_rider_tumble_highside_orange)
    val riderTumbleHighsidePurpleBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_rider_tumble_highside_purple)
    val riderTumbleHeadonBlueBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_rider_tumble_headon_blue)
    val riderTumbleHeadonGreenBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_rider_tumble_headon_green)
    val riderTumbleHeadonOrangeBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_rider_tumble_headon_orange)
    val riderTumbleHeadonPurpleBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_rider_tumble_headon_purple)
    val riderTumbleLowsideBlueBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_rider_tumble_lowside_blue)
    val riderTumbleLowsideGreenBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_rider_tumble_lowside_green)
    val riderTumbleLowsideOrangeBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_rider_tumble_lowside_orange)
    val riderTumbleLowsidePurpleBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_rider_tumble_lowside_purple)
    val policeLeanBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_police_lean)
    val policeTurnSlowBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_police_turn_slow)
    val policePunchBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_police_punch)
    val policeKickBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_police_kick)
    val policeHitBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_police_hit)
    val policeRunBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_police_run)
    val policeRunBackBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_police_run_back)
    val policeRunSideBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_police_run_side)
    val policeGetupBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_police_getup)
    val policeRemountBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_police_remount)
    val bikeWreckPoliceBmp = ImageBitmap.imageResource(id = R.drawable.img_sprite_bike_wreck_police)
    val riderTumblePoliceBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_rider_tumble_police)
    val pedestrianCrossBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_pedestrian_cross)
    val deerCrossBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_deer_cross)
    val riderTurnSlowPlayerBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_rider_turn_slow_player)
    val riderTurnSlowBlueBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_rider_turn_slow_blue)
    val riderTurnSlowGreenBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_rider_turn_slow_green)
    val riderTurnSlowOrangeBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_rider_turn_slow_orange)
    val riderTurnSlowPurpleBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_rider_turn_slow_purple)
    val riderVictorySheetBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_rider_victory)
    val rivalVictoryBlueSheetBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_rival_victory_blue)
    val rivalVictoryGreenSheetBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_rival_victory_green)
    val rivalVictoryOrangeSheetBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_rival_victory_orange)
    val rivalVictoryPurpleSheetBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_rival_victory_purple)
    val puddleSprite = ImageBitmap.imageResource(id = R.drawable.img_sprite_puddle)
    val puddleAlpine = ImageBitmap.imageResource(id = R.drawable.img_sprite_puddle_alpine)
    val puddlePacific = ImageBitmap.imageResource(id = R.drawable.img_sprite_puddle_pacific)
    val puddleMojave = ImageBitmap.imageResource(id = R.drawable.img_sprite_puddle_mojave)
    val puddleTokyo = ImageBitmap.imageResource(id = R.drawable.img_sprite_puddle_tokyo)
    val waterSplashSheetBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_water_splash)
    val roadBarrierSprite = ImageBitmap.imageResource(id = R.drawable.img_sprite_road_barrier)
    val spectatorCheerSheetBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_spectator_cheer)
    val spectatorV1SheetBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_spectator_v1)
    val spectatorV2SheetBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_spectator_v2)
    val spectatorV3SheetBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_spectator_v3)
    val spectatorV4SheetBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_spectator_v4)
    val spectatorV5SheetBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_spectator_v5)
    val marshalWaveSheetBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_marshal_wave)
    val carSedanRearSheetBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_car_sedan_rear)
    val carSedanFrontSheetBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_car_sedan_front)
    val carSportsRearSheetBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_car_sports_rear)
    val carSportsFrontSheetBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_car_sports_front)
    val carSuvRearSheetBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_car_suv_rear)
    val carSuvFrontSheetBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_car_suv_front)
    val carTruckRearSheetBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_car_truck_rear)
    val carTruckFrontSheetBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_car_truck_front)
    val carPickupRearSheetBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_car_pickup_rear)
    val carPickupFrontSheetBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_car_pickup_front)
    val carMinibusRearSheetBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_car_minibus_rear)
    val carMinibusFrontSheetBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_car_minibus_front)
    val carTaxiRearSheetBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_car_taxi_rear)
    val carTaxiFrontSheetBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_car_taxi_front)
    val carPoliceRearSheetBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_car_police_rear)
    val carPoliceFrontSheetBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_car_police_front)
    val carSedanRearFarSheetBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_car_sedan_rear_far)
    val carSedanFrontFarSheetBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_car_sedan_front_far)
    val carSportsRearFarSheetBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_car_sports_rear_far)
    val carSportsFrontFarSheetBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_car_sports_front_far)
    val carSuvRearFarSheetBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_car_suv_rear_far)
    val carSuvFrontFarSheetBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_car_suv_front_far)
    val carTruckRearFarSheetBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_car_truck_rear_far)
    val carTruckFrontFarSheetBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_car_truck_front_far)
    val carPickupRearFarSheetBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_car_pickup_rear_far)
    val carPickupFrontFarSheetBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_car_pickup_front_far)
    val carMinibusRearFarSheetBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_car_minibus_rear_far)
    val carMinibusFrontFarSheetBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_car_minibus_front_far)
    val carTaxiRearFarSheetBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_car_taxi_rear_far)
    val carTaxiFrontFarSheetBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_car_taxi_front_far)
    val carPoliceRearFarSheetBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_car_police_rear_far)
    val carPoliceFrontFarSheetBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_car_police_front_far)
    val carSedanRearMidFarSheetBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_car_sedan_rear_midfar)
    val carSedanFrontMidFarSheetBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_car_sedan_front_midfar)
    val carSportsRearMidFarSheetBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_car_sports_rear_midfar)
    val carSportsFrontMidFarSheetBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_car_sports_front_midfar)
    val carSuvRearMidFarSheetBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_car_suv_rear_midfar)
    val carSuvFrontMidFarSheetBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_car_suv_front_midfar)
    val carTruckRearMidFarSheetBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_car_truck_rear_midfar)
    val carTruckFrontMidFarSheetBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_car_truck_front_midfar)
    val carPickupRearMidFarSheetBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_car_pickup_rear_midfar)
    val carPickupFrontMidFarSheetBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_car_pickup_front_midfar)
    val carMinibusRearMidFarSheetBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_car_minibus_rear_midfar)
    val carMinibusFrontMidFarSheetBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_car_minibus_front_midfar)
    val carTaxiRearMidFarSheetBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_car_taxi_rear_midfar)
    val carTaxiFrontMidFarSheetBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_car_taxi_front_midfar)
    val carPoliceRearMidFarSheetBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_car_police_rear_midfar)
    val carPoliceFrontMidFarSheetBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_car_police_front_midfar)
    val carSedanRearMidNearSheetBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_car_sedan_rear_midnear)
    val carSedanFrontMidNearSheetBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_car_sedan_front_midnear)
    val carSportsRearMidNearSheetBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_car_sports_rear_midnear)
    val carSportsFrontMidNearSheetBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_car_sports_front_midnear)
    val carSuvRearMidNearSheetBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_car_suv_rear_midnear)
    val carSuvFrontMidNearSheetBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_car_suv_front_midnear)
    val carTruckRearMidNearSheetBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_car_truck_rear_midnear)
    val carTruckFrontMidNearSheetBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_car_truck_front_midnear)
    val carPickupRearMidNearSheetBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_car_pickup_rear_midnear)
    val carPickupFrontMidNearSheetBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_car_pickup_front_midnear)
    val carMinibusRearMidNearSheetBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_car_minibus_rear_midnear)
    val carMinibusFrontMidNearSheetBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_car_minibus_front_midnear)
    val carTaxiRearMidNearSheetBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_car_taxi_rear_midnear)
    val carTaxiFrontMidNearSheetBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_car_taxi_front_midnear)
    val carPoliceRearMidNearSheetBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_car_police_rear_midnear)
    val carPoliceFrontMidNearSheetBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_car_police_front_midnear)

    return remember(
        carSedan,
        carSports,
        carSuv,
        carPickup,
        carMinibus,
        carTaxi,
        carTruck,
        carPolice,
        carSedanFront,
        carSportsFront,
        carSuvFront,
        carPickupFront,
        carMinibusFront,
        carTaxiFront,
        carTruckFront,
        carPoliceFront,
        pineTree,
        alpineBoulder,
        asphaltTexture,
        spectatorCrowd,
        spectatorClap,
        spectatorJump,
        spectatorCrowdSide,
        startMarshalReady,
        startMarshalPrep,
        startMarshalMid,
        startMarshalGo,
        playerLeanSheetBmp,
        playerPunchSheetBmp,
        playerKickSheetBmp,
        rivalLeanBlueSheetBmp,
        rivalLeanGreenSheetBmp,
        rivalLeanOrangeSheetBmp,
        rivalLeanPurpleSheetBmp,
        rivalPunchBlueSheetBmp,
        rivalPunchGreenSheetBmp,
        rivalPunchOrangeSheetBmp,
        rivalPunchPurpleSheetBmp,
        rivalKickBlueSheetBmp,
        rivalKickGreenSheetBmp,
        rivalKickOrangeSheetBmp,
        rivalKickPurpleSheetBmp,
        riderHitPlayerBmp,
        riderHitBlueBmp,
        riderHitGreenBmp,
        riderHitOrangeBmp,
        riderHitPurpleBmp,
        bikeWreckPlayerBmp,
        bikeWreckBlueBmp,
        bikeWreckGreenBmp,
        bikeWreckOrangeBmp,
        bikeWreckPurpleBmp,
        riderTumblePlayerBmp,
        riderTumbleBlueBmp,
        riderTumbleGreenBmp,
        riderTumbleOrangeBmp,
        riderTumblePurpleBmp,
        riderRemountPlayerBmp,
        riderRemountBlueBmp,
        riderRemountGreenBmp,
        riderRemountOrangeBmp,
        riderRemountPurpleBmp,
        riderRunPlayerBmp,
        riderRunBlueBmp,
        riderRunGreenBmp,
        riderRunOrangeBmp,
        riderRunPurpleBmp,
        riderRunBackPlayerBmp,
        riderRunBackBlueBmp,
        riderRunBackGreenBmp,
        riderRunBackOrangeBmp,
        riderRunBackPurpleBmp,
        riderGetupPlayerBmp,
        riderGetupBlueBmp,
        riderGetupGreenBmp,
        riderGetupOrangeBmp,
        riderGetupPurpleBmp,
        riderTumbleEndoBlueBmp,
        riderTumbleEndoGreenBmp,
        riderTumbleEndoOrangeBmp,
        riderTumbleEndoPurpleBmp,
        riderTumbleHighsideBlueBmp,
        riderTumbleHighsideGreenBmp,
        riderTumbleHighsideOrangeBmp,
        riderTumbleHighsidePurpleBmp,
        riderTumbleHeadonBlueBmp,
        riderTumbleHeadonGreenBmp,
        riderTumbleHeadonOrangeBmp,
        riderTumbleHeadonPurpleBmp,
        riderTumbleLowsideBlueBmp,
        riderTumbleLowsideGreenBmp,
        riderTumbleLowsideOrangeBmp,
        riderTumbleLowsidePurpleBmp,
        policeTurnSlowBmp,
        policeRunBackBmp,
        policeRunSideBmp,
        policeGetupBmp,
        policeRemountBmp,
        bikeWreckPoliceBmp,
        riderTumblePoliceBmp,
        riderTurnSlowPlayerBmp,
        riderTurnSlowBlueBmp,
        riderTurnSlowGreenBmp,
        riderTurnSlowOrangeBmp,
        riderTurnSlowPurpleBmp,
        riderVictorySheetBmp,
        rivalVictoryBlueSheetBmp,
        rivalVictoryGreenSheetBmp,
        rivalVictoryOrangeSheetBmp,
        rivalVictoryPurpleSheetBmp,
        puddleSprite,
        puddleAlpine,
        puddlePacific,
        puddleMojave,
        puddleTokyo,
        waterSplashSheetBmp,
        roadBarrierSprite,
        spectatorCheerSheetBmp,
        spectatorV1SheetBmp,
        spectatorV2SheetBmp,
        spectatorV3SheetBmp,
        spectatorV4SheetBmp,
        spectatorV5SheetBmp,
        marshalWaveSheetBmp,
        carSedanRearSheetBmp,
        carSedanFrontSheetBmp,
        carSportsRearSheetBmp,
        carSportsFrontSheetBmp,
        carSuvRearSheetBmp,
        carSuvFrontSheetBmp,
        carTruckRearSheetBmp,
        carTruckFrontSheetBmp,
        carPickupRearSheetBmp,
        carPickupFrontSheetBmp,
        carMinibusRearSheetBmp,
        carMinibusFrontSheetBmp,
        carTaxiRearSheetBmp,
        carTaxiFrontSheetBmp,
        carPoliceRearSheetBmp,
        carPoliceFrontSheetBmp,
        carSedanRearFarSheetBmp,
        carSedanFrontFarSheetBmp,
        carSportsRearFarSheetBmp,
        carSportsFrontFarSheetBmp,
        carSuvRearFarSheetBmp,
        carSuvFrontFarSheetBmp,
        carTruckRearFarSheetBmp,
        carTruckFrontFarSheetBmp,
        carPickupRearFarSheetBmp,
        carPickupFrontFarSheetBmp,
        carMinibusRearFarSheetBmp,
        carMinibusFrontFarSheetBmp,
        carTaxiRearFarSheetBmp,
        carTaxiFrontFarSheetBmp,
        carPoliceRearFarSheetBmp,
        carPoliceFrontFarSheetBmp,
        carSedanRearMidFarSheetBmp,
        carSedanFrontMidFarSheetBmp,
        carSportsRearMidFarSheetBmp,
        carSportsFrontMidFarSheetBmp,
        carSuvRearMidFarSheetBmp,
        carSuvFrontMidFarSheetBmp,
        carTruckRearMidFarSheetBmp,
        carTruckFrontMidFarSheetBmp,
        carPickupRearMidFarSheetBmp,
        carPickupFrontMidFarSheetBmp,
        carMinibusRearMidFarSheetBmp,
        carMinibusFrontMidFarSheetBmp,
        carTaxiRearMidFarSheetBmp,
        carTaxiFrontMidFarSheetBmp,
        carPoliceRearMidFarSheetBmp,
        carPoliceFrontMidFarSheetBmp,
        carSedanRearMidNearSheetBmp,
        carSedanFrontMidNearSheetBmp,
        carSportsRearMidNearSheetBmp,
        carSportsFrontMidNearSheetBmp,
        carSuvRearMidNearSheetBmp,
        carSuvFrontMidNearSheetBmp,
        carTruckRearMidNearSheetBmp,
        carTruckFrontMidNearSheetBmp,
        carPickupRearMidNearSheetBmp,
        carPickupFrontMidNearSheetBmp,
        carMinibusRearMidNearSheetBmp,
        carMinibusFrontMidNearSheetBmp,
        carTaxiRearMidNearSheetBmp,
        carTaxiFrontMidNearSheetBmp,
        carPoliceRearMidNearSheetBmp,
        carPoliceFrontMidNearSheetBmp
    ) {
        val playerLeanSheet = buildCarTurnSheetStrip(
            bitmap = playerLeanSheetBmp,
            frameCount = 6,
            rowCount = 4,
            maxAngleDeg = 46f,
            hasBakedShadow = true
        )
        val playerPunchSheet = buildCarTurnSheetStrip(
            bitmap = playerPunchSheetBmp,
            frameCount = 4,
            rowCount = 1,
            maxAngleDeg = 0f,
            hasBakedShadow = true
        )
        val playerKickSheet = buildCarTurnSheetStrip(
            bitmap = playerKickSheetBmp,
            frameCount = 4,
            rowCount = 1,
            maxAngleDeg = 0f,
            hasBakedShadow = true
        )
        val rivalLeanSheets: List<SpriteSheetStrip?> = listOf(
            buildCarTurnSheetStrip(
                bitmap = rivalLeanBlueSheetBmp,
                frameCount = 6,
                rowCount = 4,
                maxAngleDeg = 46f,
                hasBakedShadow = true
            ),
            buildCarTurnSheetStrip(
                bitmap = rivalLeanGreenSheetBmp,
                frameCount = 6,
                rowCount = 4,
                maxAngleDeg = 46f,
                hasBakedShadow = true
            ),
            buildCarTurnSheetStrip(
                bitmap = rivalLeanOrangeSheetBmp,
                frameCount = 6,
                rowCount = 4,
                maxAngleDeg = 46f,
                hasBakedShadow = true
            ),
            buildCarTurnSheetStrip(
                bitmap = rivalLeanPurpleSheetBmp,
                frameCount = 6,
                rowCount = 4,
                maxAngleDeg = 46f,
                hasBakedShadow = true
            )
        )
        val rivalPunchSheets: List<SpriteSheetStrip?> = listOf(
            buildCarTurnSheetStrip(
                bitmap = rivalPunchBlueSheetBmp,
                frameCount = 4,
                rowCount = 1,
                maxAngleDeg = 0f,
                hasBakedShadow = true
            ),
            buildCarTurnSheetStrip(
                bitmap = rivalPunchGreenSheetBmp,
                frameCount = 4,
                rowCount = 1,
                maxAngleDeg = 0f,
                hasBakedShadow = true
            ),
            buildCarTurnSheetStrip(
                bitmap = rivalPunchOrangeSheetBmp,
                frameCount = 4,
                rowCount = 1,
                maxAngleDeg = 0f,
                hasBakedShadow = true
            ),
            buildCarTurnSheetStrip(
                bitmap = rivalPunchPurpleSheetBmp,
                frameCount = 4,
                rowCount = 1,
                maxAngleDeg = 0f,
                hasBakedShadow = true
            )
        )
        val rivalKickSheets: List<SpriteSheetStrip?> = listOf(
            buildCarTurnSheetStrip(
                bitmap = rivalKickBlueSheetBmp,
                frameCount = 4,
                rowCount = 1,
                maxAngleDeg = 0f,
                hasBakedShadow = true
            ),
            buildCarTurnSheetStrip(
                bitmap = rivalKickGreenSheetBmp,
                frameCount = 4,
                rowCount = 1,
                maxAngleDeg = 0f,
                hasBakedShadow = true
            ),
            buildCarTurnSheetStrip(
                bitmap = rivalKickOrangeSheetBmp,
                frameCount = 4,
                rowCount = 1,
                maxAngleDeg = 0f,
                hasBakedShadow = true
            ),
            buildCarTurnSheetStrip(
                bitmap = rivalKickPurpleSheetBmp,
                frameCount = 4,
                rowCount = 1,
                maxAngleDeg = 0f,
                hasBakedShadow = true
            )
        )
        val riderHitPlayer = buildCarTurnSheetStrip(
            bitmap = riderHitPlayerBmp,
            frameCount = 3,
            rowCount = 1,
            maxAngleDeg = 0f,
            hasBakedShadow = true
        )
        val riderHitRivals: List<SpriteSheetStrip?> = listOf(
            buildCarTurnSheetStrip(
                bitmap = riderHitBlueBmp,
                frameCount = 3,
                rowCount = 1,
                maxAngleDeg = 0f,
                hasBakedShadow = true
            ),
            buildCarTurnSheetStrip(
                bitmap = riderHitGreenBmp,
                frameCount = 3,
                rowCount = 1,
                maxAngleDeg = 0f,
                hasBakedShadow = true
            ),
            buildCarTurnSheetStrip(
                bitmap = riderHitOrangeBmp,
                frameCount = 3,
                rowCount = 1,
                maxAngleDeg = 0f,
                hasBakedShadow = true
            ),
            buildCarTurnSheetStrip(
                bitmap = riderHitPurpleBmp,
                frameCount = 3,
                rowCount = 1,
                maxAngleDeg = 0f,
                hasBakedShadow = true
            )
        )
        val bikeWreckPlayer = buildCarTurnSheetStrip(
            bitmap = bikeWreckPlayerBmp,
            frameCount = 1,
            rowCount = 1,
            maxAngleDeg = 0f,
            hasBakedShadow = true
        )
        val bikeWreckRivals: List<SpriteSheetStrip?> = listOf(
            buildCarTurnSheetStrip(
                bitmap = bikeWreckBlueBmp,
                frameCount = 1,
                rowCount = 1,
                maxAngleDeg = 0f,
                hasBakedShadow = true
            ),
            buildCarTurnSheetStrip(
                bitmap = bikeWreckGreenBmp,
                frameCount = 1,
                rowCount = 1,
                maxAngleDeg = 0f,
                hasBakedShadow = true
            ),
            buildCarTurnSheetStrip(
                bitmap = bikeWreckOrangeBmp,
                frameCount = 1,
                rowCount = 1,
                maxAngleDeg = 0f,
                hasBakedShadow = true
            ),
            buildCarTurnSheetStrip(
                bitmap = bikeWreckPurpleBmp,
                frameCount = 1,
                rowCount = 1,
                maxAngleDeg = 0f,
                hasBakedShadow = true
            )
        )
        val riderTumblePlayer = buildCarTurnSheetStrip(
            bitmap = riderTumblePlayerBmp,
            frameCount = 5,
            rowCount = 1,
            maxAngleDeg = 0f,
            hasBakedShadow = false
        )
        val riderTumbleRivals: List<SpriteSheetStrip?> = listOf(
            buildCarTurnSheetStrip(
                bitmap = riderTumbleBlueBmp,
                frameCount = 5,
                rowCount = 1,
                maxAngleDeg = 0f,
                hasBakedShadow = false
            ),
            buildCarTurnSheetStrip(
                bitmap = riderTumbleGreenBmp,
                frameCount = 5,
                rowCount = 1,
                maxAngleDeg = 0f,
                hasBakedShadow = false
            ),
            buildCarTurnSheetStrip(
                bitmap = riderTumbleOrangeBmp,
                frameCount = 5,
                rowCount = 1,
                maxAngleDeg = 0f,
                hasBakedShadow = false
            ),
            buildCarTurnSheetStrip(
                bitmap = riderTumblePurpleBmp,
                frameCount = 5,
                rowCount = 1,
                maxAngleDeg = 0f,
                hasBakedShadow = false
            )
        )
        val riderRemountPlayer = buildCarTurnSheetStrip(
            bitmap = riderRemountPlayerBmp,
            frameCount = 4,
            rowCount = 1,
            maxAngleDeg = 0f,
            hasBakedShadow = true
        )
        val riderRemountRivals: List<SpriteSheetStrip?> = listOf(
            buildCarTurnSheetStrip(
                bitmap = riderRemountBlueBmp,
                frameCount = 4,
                rowCount = 1,
                maxAngleDeg = 0f,
                hasBakedShadow = true
            ),
            buildCarTurnSheetStrip(
                bitmap = riderRemountGreenBmp,
                frameCount = 4,
                rowCount = 1,
                maxAngleDeg = 0f,
                hasBakedShadow = true
            ),
            buildCarTurnSheetStrip(
                bitmap = riderRemountOrangeBmp,
                frameCount = 4,
                rowCount = 1,
                maxAngleDeg = 0f,
                hasBakedShadow = true
            ),
            buildCarTurnSheetStrip(
                bitmap = riderRemountPurpleBmp,
                frameCount = 4,
                rowCount = 1,
                maxAngleDeg = 0f,
                hasBakedShadow = true
            )
        )
        val riderRunPlayer = buildCarTurnSheetStrip(
            bitmap = riderRunPlayerBmp,
            frameCount = 6,
            rowCount = 1,
            maxAngleDeg = 0f,
            hasBakedShadow = false
        )
        val riderRunRivals: List<SpriteSheetStrip?> = listOf(
            buildCarTurnSheetStrip(
                bitmap = riderRunBlueBmp,
                frameCount = 6,
                rowCount = 1,
                maxAngleDeg = 0f,
                hasBakedShadow = false
            ),
            buildCarTurnSheetStrip(
                bitmap = riderRunGreenBmp,
                frameCount = 6,
                rowCount = 1,
                maxAngleDeg = 0f,
                hasBakedShadow = false
            ),
            buildCarTurnSheetStrip(
                bitmap = riderRunOrangeBmp,
                frameCount = 6,
                rowCount = 1,
                maxAngleDeg = 0f,
                hasBakedShadow = false
            ),
            buildCarTurnSheetStrip(
                bitmap = riderRunPurpleBmp,
                frameCount = 6,
                rowCount = 1,
                maxAngleDeg = 0f,
                hasBakedShadow = false
            )
        )
        val riderRunBackPlayer = buildCarTurnSheetStrip(
            bitmap = riderRunBackPlayerBmp,
            frameCount = 6,
            rowCount = 1,
            maxAngleDeg = 0f,
            hasBakedShadow = false
        )
        val riderRunBackRivals: List<SpriteSheetStrip?> = listOf(
            buildCarTurnSheetStrip(
                bitmap = riderRunBackBlueBmp,
                frameCount = 6,
                rowCount = 1,
                maxAngleDeg = 0f,
                hasBakedShadow = false
            ),
            buildCarTurnSheetStrip(
                bitmap = riderRunBackGreenBmp,
                frameCount = 6,
                rowCount = 1,
                maxAngleDeg = 0f,
                hasBakedShadow = false
            ),
            buildCarTurnSheetStrip(
                bitmap = riderRunBackOrangeBmp,
                frameCount = 6,
                rowCount = 1,
                maxAngleDeg = 0f,
                hasBakedShadow = false
            ),
            buildCarTurnSheetStrip(
                bitmap = riderRunBackPurpleBmp,
                frameCount = 6,
                rowCount = 1,
                maxAngleDeg = 0f,
                hasBakedShadow = false
            )
        )
        val riderRunSidePlayer = buildCarTurnSheetStrip(riderRunSidePlayerBmp, 8, 1, 0f, hasBakedShadow = false)
        val riderRunSideRivals: List<SpriteSheetStrip?> = listOf(
            buildCarTurnSheetStrip(riderRunSideBlueBmp, 8, 1, 0f, hasBakedShadow = false),
            buildCarTurnSheetStrip(riderRunSideGreenBmp, 8, 1, 0f, hasBakedShadow = false),
            buildCarTurnSheetStrip(riderRunSideOrangeBmp, 8, 1, 0f, hasBakedShadow = false),
            buildCarTurnSheetStrip(riderRunSidePurpleBmp, 8, 1, 0f, hasBakedShadow = false)
        )
        val riderGetupPlayer = buildCarTurnSheetStrip(riderGetupPlayerBmp, 8, 1, 0f, hasBakedShadow = false)
        val riderGetupRivals: List<SpriteSheetStrip?> = listOf(
            buildCarTurnSheetStrip(riderGetupBlueBmp, 8, 1, 0f, hasBakedShadow = false),
            buildCarTurnSheetStrip(riderGetupGreenBmp, 8, 1, 0f, hasBakedShadow = false),
            buildCarTurnSheetStrip(riderGetupOrangeBmp, 8, 1, 0f, hasBakedShadow = false),
            buildCarTurnSheetStrip(riderGetupPurpleBmp, 8, 1, 0f, hasBakedShadow = false)
        )
        val riderTumbleEndoPlayer = buildCarTurnSheetStrip(riderTumbleEndoPlayerBmp, 8, 1, 0f, hasBakedShadow = false)
        val riderTumbleHighsidePlayer = buildCarTurnSheetStrip(riderTumbleHighsidePlayerBmp, 8, 1, 0f, hasBakedShadow = false)
        val riderTumbleHeadonPlayer = buildCarTurnSheetStrip(riderTumbleHeadonPlayerBmp, 8, 1, 0f, hasBakedShadow = false)
        val riderTumbleLowsidePlayer = buildCarTurnSheetStrip(riderTumbleLowsidePlayerBmp, 8, 1, 0f, hasBakedShadow = false)
        val riderTumbleEndoRivals: List<SpriteSheetStrip?> = listOf(
            buildCarTurnSheetStrip(riderTumbleEndoBlueBmp, 8, 1, 0f, hasBakedShadow = false),
            buildCarTurnSheetStrip(riderTumbleEndoGreenBmp, 8, 1, 0f, hasBakedShadow = false),
            buildCarTurnSheetStrip(riderTumbleEndoOrangeBmp, 8, 1, 0f, hasBakedShadow = false),
            buildCarTurnSheetStrip(riderTumbleEndoPurpleBmp, 8, 1, 0f, hasBakedShadow = false)
        )
        val riderTumbleHighsideRivals: List<SpriteSheetStrip?> = listOf(
            buildCarTurnSheetStrip(riderTumbleHighsideBlueBmp, 8, 1, 0f, hasBakedShadow = false),
            buildCarTurnSheetStrip(riderTumbleHighsideGreenBmp, 8, 1, 0f, hasBakedShadow = false),
            buildCarTurnSheetStrip(riderTumbleHighsideOrangeBmp, 8, 1, 0f, hasBakedShadow = false),
            buildCarTurnSheetStrip(riderTumbleHighsidePurpleBmp, 8, 1, 0f, hasBakedShadow = false)
        )
        val riderTumbleHeadonRivals: List<SpriteSheetStrip?> = listOf(
            buildCarTurnSheetStrip(riderTumbleHeadonBlueBmp, 8, 1, 0f, hasBakedShadow = false),
            buildCarTurnSheetStrip(riderTumbleHeadonGreenBmp, 8, 1, 0f, hasBakedShadow = false),
            buildCarTurnSheetStrip(riderTumbleHeadonOrangeBmp, 8, 1, 0f, hasBakedShadow = false),
            buildCarTurnSheetStrip(riderTumbleHeadonPurpleBmp, 8, 1, 0f, hasBakedShadow = false)
        )
        val riderTumbleLowsideRivals: List<SpriteSheetStrip?> = listOf(
            buildCarTurnSheetStrip(riderTumbleLowsideBlueBmp, 8, 1, 0f, hasBakedShadow = false),
            buildCarTurnSheetStrip(riderTumbleLowsideGreenBmp, 8, 1, 0f, hasBakedShadow = false),
            buildCarTurnSheetStrip(riderTumbleLowsideOrangeBmp, 8, 1, 0f, hasBakedShadow = false),
            buildCarTurnSheetStrip(riderTumbleLowsidePurpleBmp, 8, 1, 0f, hasBakedShadow = false)
        )
        val policeLeanSheet = buildCarTurnSheetStrip(policeLeanBmp, 5, 4, 36f, hasBakedShadow = true)
        val policeTurnSlowSheet = buildCarTurnSheetStrip(policeTurnSlowBmp, 3, 1, 48f, hasBakedShadow = true)
        val policePunchSheet = buildCarTurnSheetStrip(policePunchBmp, 4, 1, 0f, hasBakedShadow = true)
        val policeKickSheet = buildCarTurnSheetStrip(policeKickBmp, 4, 1, 0f, hasBakedShadow = true)
        val policeHitSheet = buildCarTurnSheetStrip(policeHitBmp, 3, 1, 0f, hasBakedShadow = true)
        val policeRunSheet = buildCarTurnSheetStrip(policeRunBmp, 6, 1, 0f, hasBakedShadow = false)
        val policeRunBackSheet = buildCarTurnSheetStrip(policeRunBackBmp, 6, 1, 0f, hasBakedShadow = false)
        val policeRunSideSheet = buildCarTurnSheetStrip(policeRunSideBmp, 8, 1, 0f, hasBakedShadow = false)
        val policeGetupSheet = buildCarTurnSheetStrip(policeGetupBmp, 8, 1, 0f, hasBakedShadow = false)
        val policeRemountSheet = buildCarTurnSheetStrip(policeRemountBmp, 4, 1, 0f, hasBakedShadow = true)
        val bikeWreckPolice = buildCarTurnSheetStrip(bikeWreckPoliceBmp, 1, 1, 0f, hasBakedShadow = true)
        val riderTumblePolice = buildCarTurnSheetStrip(riderTumblePoliceBmp, 5, 1, 0f, hasBakedShadow = false)
        val pedestrianCrossSheet = buildCarTurnSheetStrip(pedestrianCrossBmp, 8, 1, 0f, hasBakedShadow = false)
        val deerCrossSheet = buildCarTurnSheetStrip(deerCrossBmp, 8, 1, 0f, hasBakedShadow = false)
        val riderTurnSlowPlayer = buildCarTurnSheetStrip(
            bitmap = riderTurnSlowPlayerBmp,
            frameCount = 3,
            rowCount = 1,
            maxAngleDeg = 48f,
            hasBakedShadow = true
        )
        val riderTurnSlowRivals: List<SpriteSheetStrip?> = listOf(
            buildCarTurnSheetStrip(
                bitmap = riderTurnSlowBlueBmp,
                frameCount = 3,
                rowCount = 1,
                maxAngleDeg = 48f,
                hasBakedShadow = true
            ),
            buildCarTurnSheetStrip(
                bitmap = riderTurnSlowGreenBmp,
                frameCount = 3,
                rowCount = 1,
                maxAngleDeg = 48f,
                hasBakedShadow = true
            ),
            buildCarTurnSheetStrip(
                bitmap = riderTurnSlowOrangeBmp,
                frameCount = 3,
                rowCount = 1,
                maxAngleDeg = 48f,
                hasBakedShadow = true
            ),
            buildCarTurnSheetStrip(
                bitmap = riderTurnSlowPurpleBmp,
                frameCount = 3,
                rowCount = 1,
                maxAngleDeg = 48f,
                hasBakedShadow = true
            )
        )
        val riderVictorySheet = buildCarTurnSheetStrip(
            bitmap = riderVictorySheetBmp,
            frameCount = 4,
            rowCount = 1,
            maxAngleDeg = 0f,
            hasBakedShadow = true
        )
        val rivalVictorySheets: List<SpriteSheetStrip?> = listOf(
            buildCarTurnSheetStrip(
                bitmap = rivalVictoryBlueSheetBmp,
                frameCount = 4,
                rowCount = 1,
                maxAngleDeg = 0f,
                hasBakedShadow = true
            ),
            buildCarTurnSheetStrip(
                bitmap = rivalVictoryGreenSheetBmp,
                frameCount = 4,
                rowCount = 1,
                maxAngleDeg = 0f,
                hasBakedShadow = true
            ),
            buildCarTurnSheetStrip(
                bitmap = rivalVictoryOrangeSheetBmp,
                frameCount = 4,
                rowCount = 1,
                maxAngleDeg = 0f,
                hasBakedShadow = true
            ),
            buildCarTurnSheetStrip(
                bitmap = rivalVictoryPurpleSheetBmp,
                frameCount = 4,
                rowCount = 1,
                maxAngleDeg = 0f,
                hasBakedShadow = true
            )
        )
        val waterSplashSheet = buildCarTurnSheetStrip(
            bitmap = waterSplashSheetBmp,
            frameCount = 4,
            rowCount = 1,
            maxAngleDeg = 0f,
            hasBakedShadow = false
        )
        val spectatorCheerSheet = buildCarTurnSheetStrip(
            bitmap = spectatorCheerSheetBmp,
            frameCount = 4,
            rowCount = 1,
            maxAngleDeg = 0f,
            hasBakedShadow = true
        )
        val spectatorVariants: List<SpriteSheetStrip?> = listOf(
            buildCarTurnSheetStrip(
                bitmap = spectatorV1SheetBmp,
                frameCount = 2,
                rowCount = 1,
                maxAngleDeg = 0f,
                hasBakedShadow = true
            ),
            buildCarTurnSheetStrip(
                bitmap = spectatorV2SheetBmp,
                frameCount = 2,
                rowCount = 1,
                maxAngleDeg = 0f,
                hasBakedShadow = true
            ),
            buildCarTurnSheetStrip(
                bitmap = spectatorV3SheetBmp,
                frameCount = 2,
                rowCount = 1,
                maxAngleDeg = 0f,
                hasBakedShadow = true
            ),
            buildCarTurnSheetStrip(
                bitmap = spectatorV4SheetBmp,
                frameCount = 2,
                rowCount = 1,
                maxAngleDeg = 0f,
                hasBakedShadow = true
            ),
            buildCarTurnSheetStrip(
                bitmap = spectatorV5SheetBmp,
                frameCount = 2,
                rowCount = 1,
                maxAngleDeg = 0f,
                hasBakedShadow = true
            )
        )
        val marshalWaveSheet = buildCarTurnSheetStrip(
            bitmap = marshalWaveSheetBmp,
            frameCount = 4,
            rowCount = 1,
            maxAngleDeg = 0f,
            hasBakedShadow = true
        )
        val carSedanRearSheet = buildCarTurnSheetStrip(
            bitmap = carSedanRearSheetBmp,
            frameCount = 6,
            rowCount = 4,
            maxAngleDeg = 30f,
            hasBakedShadow = true
        )
        val carSedanFrontSheet = buildCarTurnSheetStrip(
            bitmap = carSedanFrontSheetBmp,
            frameCount = 6,
            rowCount = 4,
            maxAngleDeg = 30f,
            hasBakedShadow = true
        )
        val carSportsRearSheet = buildCarTurnSheetStrip(
            bitmap = carSportsRearSheetBmp,
            frameCount = 6,
            rowCount = 4,
            maxAngleDeg = 30f,
            hasBakedShadow = true
        )
        val carSportsFrontSheet = buildCarTurnSheetStrip(
            bitmap = carSportsFrontSheetBmp,
            frameCount = 6,
            rowCount = 4,
            maxAngleDeg = 30f,
            hasBakedShadow = true
        )
        val carSuvRearSheet = buildCarTurnSheetStrip(
            bitmap = carSuvRearSheetBmp,
            frameCount = 6,
            rowCount = 4,
            maxAngleDeg = 30f,
            hasBakedShadow = true
        )
        val carSuvFrontSheet = buildCarTurnSheetStrip(
            bitmap = carSuvFrontSheetBmp,
            frameCount = 6,
            rowCount = 4,
            maxAngleDeg = 30f,
            hasBakedShadow = true
        )
        val carTruckRearSheet = buildCarTurnSheetStrip(
            bitmap = carTruckRearSheetBmp,
            frameCount = 6,
            rowCount = 4,
            maxAngleDeg = 30f,
            hasBakedShadow = true
        )
        val carTruckFrontSheet = buildCarTurnSheetStrip(
            bitmap = carTruckFrontSheetBmp,
            frameCount = 6,
            rowCount = 4,
            maxAngleDeg = 30f,
            hasBakedShadow = true
        )
        val carPickupRearSheet = buildCarTurnSheetStrip(
            bitmap = carPickupRearSheetBmp,
            frameCount = 6,
            rowCount = 4,
            maxAngleDeg = 30f,
            hasBakedShadow = true
        )
        val carPickupFrontSheet = buildCarTurnSheetStrip(
            bitmap = carPickupFrontSheetBmp,
            frameCount = 6,
            rowCount = 4,
            maxAngleDeg = 30f,
            hasBakedShadow = true
        )
        val carMinibusRearSheet = buildCarTurnSheetStrip(
            bitmap = carMinibusRearSheetBmp,
            frameCount = 6,
            rowCount = 4,
            maxAngleDeg = 30f,
            hasBakedShadow = true
        )
        val carMinibusFrontSheet = buildCarTurnSheetStrip(
            bitmap = carMinibusFrontSheetBmp,
            frameCount = 6,
            rowCount = 4,
            maxAngleDeg = 30f,
            hasBakedShadow = true
        )
        val carTaxiRearSheet = buildCarTurnSheetStrip(
            bitmap = carTaxiRearSheetBmp,
            frameCount = 6,
            rowCount = 4,
            maxAngleDeg = 30f,
            hasBakedShadow = true
        )
        val carTaxiFrontSheet = buildCarTurnSheetStrip(
            bitmap = carTaxiFrontSheetBmp,
            frameCount = 6,
            rowCount = 4,
            maxAngleDeg = 30f,
            hasBakedShadow = true
        )
        val carPoliceRearSheet = buildCarTurnSheetStrip(
            bitmap = carPoliceRearSheetBmp,
            frameCount = 6,
            rowCount = 4,
            maxAngleDeg = 30f,
            hasBakedShadow = true
        )
        val carPoliceFrontSheet = buildCarTurnSheetStrip(
            bitmap = carPoliceFrontSheetBmp,
            frameCount = 6,
            rowCount = 4,
            maxAngleDeg = 30f,
            hasBakedShadow = true
        )
        // Far-horizon 4.2° eye-level sheets (864x216 = 6 yaw cols [0..48°] x 2 wheel rows of 144x108)
        val carSedanRearFarSheet = buildCarTurnSheetStrip(
            bitmap = carSedanRearFarSheetBmp,
            frameCount = 6,
            rowCount = 2,
            maxAngleDeg = 48f,
            hasBakedShadow = true
        )
        val carSedanFrontFarSheet = buildCarTurnSheetStrip(
            bitmap = carSedanFrontFarSheetBmp,
            frameCount = 6,
            rowCount = 2,
            maxAngleDeg = 48f,
            hasBakedShadow = true
        )
        val carSportsRearFarSheet = buildCarTurnSheetStrip(
            bitmap = carSportsRearFarSheetBmp,
            frameCount = 6,
            rowCount = 2,
            maxAngleDeg = 48f,
            hasBakedShadow = true
        )
        val carSportsFrontFarSheet = buildCarTurnSheetStrip(
            bitmap = carSportsFrontFarSheetBmp,
            frameCount = 6,
            rowCount = 2,
            maxAngleDeg = 48f,
            hasBakedShadow = true
        )
        val carSuvRearFarSheet = buildCarTurnSheetStrip(
            bitmap = carSuvRearFarSheetBmp,
            frameCount = 6,
            rowCount = 2,
            maxAngleDeg = 48f,
            hasBakedShadow = true
        )
        val carSuvFrontFarSheet = buildCarTurnSheetStrip(
            bitmap = carSuvFrontFarSheetBmp,
            frameCount = 6,
            rowCount = 2,
            maxAngleDeg = 48f,
            hasBakedShadow = true
        )
        val carTruckRearFarSheet = buildCarTurnSheetStrip(
            bitmap = carTruckRearFarSheetBmp,
            frameCount = 6,
            rowCount = 2,
            maxAngleDeg = 48f,
            hasBakedShadow = true
        )
        val carTruckFrontFarSheet = buildCarTurnSheetStrip(
            bitmap = carTruckFrontFarSheetBmp,
            frameCount = 6,
            rowCount = 2,
            maxAngleDeg = 48f,
            hasBakedShadow = true
        )
        val carPickupRearFarSheet = buildCarTurnSheetStrip(
            bitmap = carPickupRearFarSheetBmp,
            frameCount = 6,
            rowCount = 2,
            maxAngleDeg = 48f,
            hasBakedShadow = true
        )
        val carPickupFrontFarSheet = buildCarTurnSheetStrip(
            bitmap = carPickupFrontFarSheetBmp,
            frameCount = 6,
            rowCount = 2,
            maxAngleDeg = 48f,
            hasBakedShadow = true
        )
        val carMinibusRearFarSheet = buildCarTurnSheetStrip(
            bitmap = carMinibusRearFarSheetBmp,
            frameCount = 6,
            rowCount = 2,
            maxAngleDeg = 48f,
            hasBakedShadow = true
        )
        val carMinibusFrontFarSheet = buildCarTurnSheetStrip(
            bitmap = carMinibusFrontFarSheetBmp,
            frameCount = 6,
            rowCount = 2,
            maxAngleDeg = 48f,
            hasBakedShadow = true
        )
        val carTaxiRearFarSheet = buildCarTurnSheetStrip(
            bitmap = carTaxiRearFarSheetBmp,
            frameCount = 6,
            rowCount = 2,
            maxAngleDeg = 48f,
            hasBakedShadow = true
        )
        val carTaxiFrontFarSheet = buildCarTurnSheetStrip(
            bitmap = carTaxiFrontFarSheetBmp,
            frameCount = 6,
            rowCount = 2,
            maxAngleDeg = 48f,
            hasBakedShadow = true
        )
        val carPoliceRearFarSheet = buildCarTurnSheetStrip(
            bitmap = carPoliceRearFarSheetBmp,
            frameCount = 6,
            rowCount = 2,
            maxAngleDeg = 48f,
            hasBakedShadow = true
        )
        val carPoliceFrontFarSheet = buildCarTurnSheetStrip(
            bitmap = carPoliceFrontFarSheetBmp,
            frameCount = 6,
            rowCount = 2,
            maxAngleDeg = 48f,
            hasBakedShadow = true
        )
        // Mid-far 8.8° pitch sheets (6 yaw cols [0..40°] x 4 wheel rows, baked shadow)
        val carSedanRearMidFarSheet = buildCarTurnSheetStrip(
            bitmap = carSedanRearMidFarSheetBmp,
            frameCount = 6,
            rowCount = 4,
            maxAngleDeg = 40f,
            hasBakedShadow = true
        )
        val carSedanFrontMidFarSheet = buildCarTurnSheetStrip(
            bitmap = carSedanFrontMidFarSheetBmp,
            frameCount = 6,
            rowCount = 4,
            maxAngleDeg = 40f,
            hasBakedShadow = true
        )
        val carSportsRearMidFarSheet = buildCarTurnSheetStrip(
            bitmap = carSportsRearMidFarSheetBmp,
            frameCount = 6,
            rowCount = 4,
            maxAngleDeg = 40f,
            hasBakedShadow = true
        )
        val carSportsFrontMidFarSheet = buildCarTurnSheetStrip(
            bitmap = carSportsFrontMidFarSheetBmp,
            frameCount = 6,
            rowCount = 4,
            maxAngleDeg = 40f,
            hasBakedShadow = true
        )
        val carSuvRearMidFarSheet = buildCarTurnSheetStrip(
            bitmap = carSuvRearMidFarSheetBmp,
            frameCount = 6,
            rowCount = 4,
            maxAngleDeg = 40f,
            hasBakedShadow = true
        )
        val carSuvFrontMidFarSheet = buildCarTurnSheetStrip(
            bitmap = carSuvFrontMidFarSheetBmp,
            frameCount = 6,
            rowCount = 4,
            maxAngleDeg = 40f,
            hasBakedShadow = true
        )
        val carTruckRearMidFarSheet = buildCarTurnSheetStrip(
            bitmap = carTruckRearMidFarSheetBmp,
            frameCount = 6,
            rowCount = 4,
            maxAngleDeg = 40f,
            hasBakedShadow = true
        )
        val carTruckFrontMidFarSheet = buildCarTurnSheetStrip(
            bitmap = carTruckFrontMidFarSheetBmp,
            frameCount = 6,
            rowCount = 4,
            maxAngleDeg = 40f,
            hasBakedShadow = true
        )
        val carPickupRearMidFarSheet = buildCarTurnSheetStrip(
            bitmap = carPickupRearMidFarSheetBmp,
            frameCount = 6,
            rowCount = 4,
            maxAngleDeg = 40f,
            hasBakedShadow = true
        )
        val carPickupFrontMidFarSheet = buildCarTurnSheetStrip(
            bitmap = carPickupFrontMidFarSheetBmp,
            frameCount = 6,
            rowCount = 4,
            maxAngleDeg = 40f,
            hasBakedShadow = true
        )
        val carMinibusRearMidFarSheet = buildCarTurnSheetStrip(
            bitmap = carMinibusRearMidFarSheetBmp,
            frameCount = 6,
            rowCount = 4,
            maxAngleDeg = 40f,
            hasBakedShadow = true
        )
        val carMinibusFrontMidFarSheet = buildCarTurnSheetStrip(
            bitmap = carMinibusFrontMidFarSheetBmp,
            frameCount = 6,
            rowCount = 4,
            maxAngleDeg = 40f,
            hasBakedShadow = true
        )
        val carTaxiRearMidFarSheet = buildCarTurnSheetStrip(
            bitmap = carTaxiRearMidFarSheetBmp,
            frameCount = 6,
            rowCount = 4,
            maxAngleDeg = 40f,
            hasBakedShadow = true
        )
        val carTaxiFrontMidFarSheet = buildCarTurnSheetStrip(
            bitmap = carTaxiFrontMidFarSheetBmp,
            frameCount = 6,
            rowCount = 4,
            maxAngleDeg = 40f,
            hasBakedShadow = true
        )
        val carPoliceRearMidFarSheet = buildCarTurnSheetStrip(
            bitmap = carPoliceRearMidFarSheetBmp,
            frameCount = 6,
            rowCount = 4,
            maxAngleDeg = 40f,
            hasBakedShadow = true
        )
        val carPoliceFrontMidFarSheet = buildCarTurnSheetStrip(
            bitmap = carPoliceFrontMidFarSheetBmp,
            frameCount = 6,
            rowCount = 4,
            maxAngleDeg = 40f,
            hasBakedShadow = true
        )
        // Mid-near 13.2° pitch sheets (6 yaw cols [0..35°] x 4 wheel rows, baked shadow)
        val carSedanRearMidNearSheet = buildCarTurnSheetStrip(
            bitmap = carSedanRearMidNearSheetBmp,
            frameCount = 6,
            rowCount = 4,
            maxAngleDeg = 35f,
            hasBakedShadow = true
        )
        val carSedanFrontMidNearSheet = buildCarTurnSheetStrip(
            bitmap = carSedanFrontMidNearSheetBmp,
            frameCount = 6,
            rowCount = 4,
            maxAngleDeg = 35f,
            hasBakedShadow = true
        )
        val carSportsRearMidNearSheet = buildCarTurnSheetStrip(
            bitmap = carSportsRearMidNearSheetBmp,
            frameCount = 6,
            rowCount = 4,
            maxAngleDeg = 35f,
            hasBakedShadow = true
        )
        val carSportsFrontMidNearSheet = buildCarTurnSheetStrip(
            bitmap = carSportsFrontMidNearSheetBmp,
            frameCount = 6,
            rowCount = 4,
            maxAngleDeg = 35f,
            hasBakedShadow = true
        )
        val carSuvRearMidNearSheet = buildCarTurnSheetStrip(
            bitmap = carSuvRearMidNearSheetBmp,
            frameCount = 6,
            rowCount = 4,
            maxAngleDeg = 35f,
            hasBakedShadow = true
        )
        val carSuvFrontMidNearSheet = buildCarTurnSheetStrip(
            bitmap = carSuvFrontMidNearSheetBmp,
            frameCount = 6,
            rowCount = 4,
            maxAngleDeg = 35f,
            hasBakedShadow = true
        )
        val carTruckRearMidNearSheet = buildCarTurnSheetStrip(
            bitmap = carTruckRearMidNearSheetBmp,
            frameCount = 6,
            rowCount = 4,
            maxAngleDeg = 35f,
            hasBakedShadow = true
        )
        val carTruckFrontMidNearSheet = buildCarTurnSheetStrip(
            bitmap = carTruckFrontMidNearSheetBmp,
            frameCount = 6,
            rowCount = 4,
            maxAngleDeg = 35f,
            hasBakedShadow = true
        )
        val carPickupRearMidNearSheet = buildCarTurnSheetStrip(
            bitmap = carPickupRearMidNearSheetBmp,
            frameCount = 6,
            rowCount = 4,
            maxAngleDeg = 35f,
            hasBakedShadow = true
        )
        val carPickupFrontMidNearSheet = buildCarTurnSheetStrip(
            bitmap = carPickupFrontMidNearSheetBmp,
            frameCount = 6,
            rowCount = 4,
            maxAngleDeg = 35f,
            hasBakedShadow = true
        )
        val carMinibusRearMidNearSheet = buildCarTurnSheetStrip(
            bitmap = carMinibusRearMidNearSheetBmp,
            frameCount = 6,
            rowCount = 4,
            maxAngleDeg = 35f,
            hasBakedShadow = true
        )
        val carMinibusFrontMidNearSheet = buildCarTurnSheetStrip(
            bitmap = carMinibusFrontMidNearSheetBmp,
            frameCount = 6,
            rowCount = 4,
            maxAngleDeg = 35f,
            hasBakedShadow = true
        )
        val carTaxiRearMidNearSheet = buildCarTurnSheetStrip(
            bitmap = carTaxiRearMidNearSheetBmp,
            frameCount = 6,
            rowCount = 4,
            maxAngleDeg = 35f,
            hasBakedShadow = true
        )
        val carTaxiFrontMidNearSheet = buildCarTurnSheetStrip(
            bitmap = carTaxiFrontMidNearSheetBmp,
            frameCount = 6,
            rowCount = 4,
            maxAngleDeg = 35f,
            hasBakedShadow = true
        )
        val carPoliceRearMidNearSheet = buildCarTurnSheetStrip(
            bitmap = carPoliceRearMidNearSheetBmp,
            frameCount = 6,
            rowCount = 4,
            maxAngleDeg = 35f,
            hasBakedShadow = true
        )
        val carPoliceFrontMidNearSheet = buildCarTurnSheetStrip(
            bitmap = carPoliceFrontMidNearSheetBmp,
            frameCount = 6,
            rowCount = 4,
            maxAngleDeg = 35f,
            hasBakedShadow = true
        )
        WorldSpriteBundle(
            carSedan = carSedan,
            carSports = carSports,
            carSuv = carSuv,
            carPickup = carPickup,
            carMinibus = carMinibus,
            carTaxi = carTaxi,
            carTruck = carTruck,
            carPolice = carPolice,
            carSedanFront = carSedanFront,
            carSportsFront = carSportsFront,
            carSuvFront = carSuvFront,
            carPickupFront = carPickupFront,
            carMinibusFront = carMinibusFront,
            carTaxiFront = carTaxiFront,
            carTruckFront = carTruckFront,
            carPoliceFront = carPoliceFront,
            pineTree = pineTree,
            alpineBoulder = alpineBoulder,
            asphaltTexture = asphaltTexture,
            spectatorCrowd = spectatorCrowd,
            spectatorClap = spectatorClap,
            spectatorJump = spectatorJump,
            spectatorCrowdSide = spectatorCrowdSide,
            startMarshalReady = startMarshalReady,
            startMarshalPrep = startMarshalPrep,
            startMarshalMid = startMarshalMid,
            startMarshalGo = startMarshalGo,
            playerLeanSheet = playerLeanSheet,
            playerPunchSheet = playerPunchSheet,
            playerKickSheet = playerKickSheet,
            rivalLeanSheets = rivalLeanSheets,
            rivalPunchSheets = rivalPunchSheets,
            rivalKickSheets = rivalKickSheets,
            riderHitPlayer = riderHitPlayer,
            riderHitRivals = riderHitRivals,
            bikeWreckPlayer = bikeWreckPlayer,
            bikeWreckRivals = bikeWreckRivals,
            riderTumblePlayer = riderTumblePlayer,
            riderTumbleRivals = riderTumbleRivals,
            riderRemountPlayer = riderRemountPlayer,
            riderRemountRivals = riderRemountRivals,
            riderRunPlayer = riderRunPlayer,
            riderRunRivals = riderRunRivals,
            riderRunBackPlayer = riderRunBackPlayer,
            riderRunBackRivals = riderRunBackRivals,
            riderRunSidePlayer = riderRunSidePlayer,
            riderRunSideRivals = riderRunSideRivals,
            riderGetupPlayer = riderGetupPlayer,
            riderGetupRivals = riderGetupRivals,
            riderTumbleEndoPlayer = riderTumbleEndoPlayer,
            riderTumbleHighsidePlayer = riderTumbleHighsidePlayer,
            riderTumbleHeadonPlayer = riderTumbleHeadonPlayer,
            riderTumbleLowsidePlayer = riderTumbleLowsidePlayer,
            riderTumbleEndoRivals = riderTumbleEndoRivals,
            riderTumbleHighsideRivals = riderTumbleHighsideRivals,
            riderTumbleHeadonRivals = riderTumbleHeadonRivals,
            riderTumbleLowsideRivals = riderTumbleLowsideRivals,
            policeLeanSheet = policeLeanSheet,
            policeTurnSlowSheet = policeTurnSlowSheet,
            policePunchSheet = policePunchSheet,
            policeKickSheet = policeKickSheet,
            policeHitSheet = policeHitSheet,
            policeRunSheet = policeRunSheet,
            policeRunBackSheet = policeRunBackSheet,
            policeRunSideSheet = policeRunSideSheet,
            policeGetupSheet = policeGetupSheet,
            policeRemountSheet = policeRemountSheet,
            bikeWreckPolice = bikeWreckPolice,
            riderTumblePolice = riderTumblePolice,
            pedestrianCrossSheet = pedestrianCrossSheet,
            deerCrossSheet = deerCrossSheet,
            riderTurnSlowPlayer = riderTurnSlowPlayer,
            riderTurnSlowRivals = riderTurnSlowRivals,
            riderVictorySheet = riderVictorySheet,
            rivalVictorySheets = rivalVictorySheets,
            puddleSprite = puddleSprite,
            puddleAlpine = puddleAlpine,
            puddlePacific = puddlePacific,
            puddleMojave = puddleMojave,
            puddleTokyo = puddleTokyo,
            waterSplashSheet = waterSplashSheet,
            roadBarrierSprite = roadBarrierSprite,
            spectatorCheerSheet = spectatorCheerSheet,
            spectatorVariants = spectatorVariants,
            marshalWaveSheet = marshalWaveSheet,
            carSedanRearSheet = carSedanRearSheet,
            carSedanFrontSheet = carSedanFrontSheet,
            carSportsRearSheet = carSportsRearSheet,
            carSportsFrontSheet = carSportsFrontSheet,
            carSuvRearSheet = carSuvRearSheet,
            carSuvFrontSheet = carSuvFrontSheet,
            carTruckRearSheet = carTruckRearSheet,
            carTruckFrontSheet = carTruckFrontSheet,
            carPickupRearSheet = carPickupRearSheet,
            carPickupFrontSheet = carPickupFrontSheet,
            carMinibusRearSheet = carMinibusRearSheet,
            carMinibusFrontSheet = carMinibusFrontSheet,
            carTaxiRearSheet = carTaxiRearSheet,
            carTaxiFrontSheet = carTaxiFrontSheet,
            carPoliceRearSheet = carPoliceRearSheet,
            carPoliceFrontSheet = carPoliceFrontSheet,
            carSedanRearFarSheet = carSedanRearFarSheet,
            carSedanFrontFarSheet = carSedanFrontFarSheet,
            carSportsRearFarSheet = carSportsRearFarSheet,
            carSportsFrontFarSheet = carSportsFrontFarSheet,
            carSuvRearFarSheet = carSuvRearFarSheet,
            carSuvFrontFarSheet = carSuvFrontFarSheet,
            carTruckRearFarSheet = carTruckRearFarSheet,
            carTruckFrontFarSheet = carTruckFrontFarSheet,
            carPickupRearFarSheet = carPickupRearFarSheet,
            carPickupFrontFarSheet = carPickupFrontFarSheet,
            carMinibusRearFarSheet = carMinibusRearFarSheet,
            carMinibusFrontFarSheet = carMinibusFrontFarSheet,
            carTaxiRearFarSheet = carTaxiRearFarSheet,
            carTaxiFrontFarSheet = carTaxiFrontFarSheet,
            carPoliceRearFarSheet = carPoliceRearFarSheet,
            carPoliceFrontFarSheet = carPoliceFrontFarSheet,
            carSedanRearMidFarSheet = carSedanRearMidFarSheet,
            carSedanFrontMidFarSheet = carSedanFrontMidFarSheet,
            carSportsRearMidFarSheet = carSportsRearMidFarSheet,
            carSportsFrontMidFarSheet = carSportsFrontMidFarSheet,
            carSuvRearMidFarSheet = carSuvRearMidFarSheet,
            carSuvFrontMidFarSheet = carSuvFrontMidFarSheet,
            carTruckRearMidFarSheet = carTruckRearMidFarSheet,
            carTruckFrontMidFarSheet = carTruckFrontMidFarSheet,
            carPickupRearMidFarSheet = carPickupRearMidFarSheet,
            carPickupFrontMidFarSheet = carPickupFrontMidFarSheet,
            carMinibusRearMidFarSheet = carMinibusRearMidFarSheet,
            carMinibusFrontMidFarSheet = carMinibusFrontMidFarSheet,
            carTaxiRearMidFarSheet = carTaxiRearMidFarSheet,
            carTaxiFrontMidFarSheet = carTaxiFrontMidFarSheet,
            carPoliceRearMidFarSheet = carPoliceRearMidFarSheet,
            carPoliceFrontMidFarSheet = carPoliceFrontMidFarSheet,
            carSedanRearMidNearSheet = carSedanRearMidNearSheet,
            carSedanFrontMidNearSheet = carSedanFrontMidNearSheet,
            carSportsRearMidNearSheet = carSportsRearMidNearSheet,
            carSportsFrontMidNearSheet = carSportsFrontMidNearSheet,
            carSuvRearMidNearSheet = carSuvRearMidNearSheet,
            carSuvFrontMidNearSheet = carSuvFrontMidNearSheet,
            carTruckRearMidNearSheet = carTruckRearMidNearSheet,
            carTruckFrontMidNearSheet = carTruckFrontMidNearSheet,
            carPickupRearMidNearSheet = carPickupRearMidNearSheet,
            carPickupFrontMidNearSheet = carPickupFrontMidNearSheet,
            carMinibusRearMidNearSheet = carMinibusRearMidNearSheet,
            carMinibusFrontMidNearSheet = carMinibusFrontMidNearSheet,
            carTaxiRearMidNearSheet = carTaxiRearMidNearSheet,
            carTaxiFrontMidNearSheet = carTaxiFrontMidNearSheet,
            carPoliceRearMidNearSheet = carPoliceRearMidNearSheet,
            carPoliceFrontMidNearSheet = carPoliceFrontMidNearSheet
        )
    }
}

/**
 * Builds a car turning sprite sheet strip and scans each frame's bottom alpha band ONCE
 * at bitmap load time to extract:
 *  - exact transparent bottom margin (so tires sit 100% flush on the road surface), and
 *  - exact bottom-band left/right opaque contact bounds (normalized -0.5..+0.5 of frameWidth)
 * with zero per-frame allocations during rendering.
 */
private fun buildCarTurnSheetStrip(
    bitmap: ImageBitmap,
    frameCount: Int,
    rowCount: Int = 1,
    maxAngleDeg: Float = 30f,
    hasBakedShadow: Boolean = false
): SpriteSheetStrip {
    val count = frameCount.coerceAtLeast(1)
    val rows = rowCount.coerceAtLeast(1)
    val fw = (bitmap.width / count).coerceAtLeast(1)
    val fh = (bitmap.height / rows).coerceAtLeast(1)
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
                // Full-cell opaque bounding box (row 0) -> exact vertical/horizontal body fill ratios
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

