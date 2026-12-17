package com.example.ui.renderer

import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.res.imageResource
import com.example.R
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

data class RagdollPartBitmap(
    val bitmap: ImageBitmap,
    val pivotX: Float,
    val pivotY: Float,
    val lengthPx: Float,
    val restAngleDeg: Float
)

data class RagdollSpriteParts(
    val helmet: RagdollPartBitmap,
    val torso: RagdollPartBitmap,
    val upperArmL: RagdollPartBitmap,
    val forearmL: RagdollPartBitmap,
    val upperArmR: RagdollPartBitmap,
    val forearmR: RagdollPartBitmap,
    val thighL: RagdollPartBitmap,
    val calfL: RagdollPartBitmap,
    val thighR: RagdollPartBitmap,
    val calfR: RagdollPartBitmap,
    val shWidthRatio: Float,
    val shDropRatio: Float,
    val hipWidthRatio: Float,
    val hipDropRatio: Float,
    val neckLiftRatio: Float
)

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
    val playerBike: ImageBitmap,
    val playerStand: ImageBitmap,
    val playerFootLift: ImageBitmap,
    val playerLean: ImageBitmap,
    val playerDeepLean: ImageBitmap,
    val playerPunchMid: ImageBitmap,
    val playerPunch: ImageBitmap,
    val playerKickMid: ImageBitmap,
    val playerKick: ImageBitmap,
    val playerWipeoutRider: ImageBitmap,
    val rivalBike: ImageBitmap,
    val rivalStand: ImageBitmap,
    val rivalLean: ImageBitmap,
    val rivalPunchMid: ImageBitmap,
    val rivalPunch: ImageBitmap,
    val rivalKickMid: ImageBitmap,
    val rivalKick: ImageBitmap,
    val rivalWipeoutRider: ImageBitmap,
    val bikeWreckSlide: ImageBitmap,
    val policeBike: ImageBitmap,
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
    val playerRagdollParts: RagdollSpriteParts,
    val rivalRagdollParts: RagdollSpriteParts,
    val playerLeanSheet: SpriteSheetStrip,
    val playerPunchSheet: SpriteSheetStrip,
    val playerKickSheet: SpriteSheetStrip,
    val rivalLeanSheet: SpriteSheetStrip,
    val rivalLeanSheets: List<SpriteSheetStrip?> = emptyList(),
    val rivalPunchSheet: SpriteSheetStrip,
    val rivalPunchSheets: List<SpriteSheetStrip?> = emptyList(),
    val rivalKickSheet: SpriteSheetStrip,
    val rivalKickSheets: List<SpriteSheetStrip?> = emptyList(),
    val playerWipeoutSheet: SpriteSheetStrip,
    val rivalWipeoutSheet: SpriteSheetStrip,
    val rivalWipeoutSheets: List<SpriteSheetStrip?> = emptyList(),
    val bikeWreckPlayer: SpriteSheetStrip? = null,
    val bikeWreckRivals: List<SpriteSheetStrip?> = emptyList(),
    val riderTumblePlayer: SpriteSheetStrip? = null,
    val riderTumbleRivals: List<SpriteSheetStrip?> = emptyList(),
    val riderRemountPlayer: SpriteSheetStrip? = null,
    val riderRemountRivals: List<SpriteSheetStrip?> = emptyList(),
    val riderRunSheet: SpriteSheetStrip? = null,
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
    val playerBike = ImageBitmap.imageResource(id = R.drawable.img_sprite_player_bike)
    val playerStand = ImageBitmap.imageResource(id = R.drawable.img_sprite_player_stand)
    val playerFootLift = ImageBitmap.imageResource(id = R.drawable.img_sprite_player_foot_lift)
    val playerLean = ImageBitmap.imageResource(id = R.drawable.img_sprite_player_lean)
    val playerDeepLean = ImageBitmap.imageResource(id = R.drawable.img_sprite_player_deep_lean)
    val playerPunchMid = ImageBitmap.imageResource(id = R.drawable.img_sprite_player_punch_mid)
    val playerPunch = ImageBitmap.imageResource(id = R.drawable.img_sprite_player_punch)
    val playerKickMid = ImageBitmap.imageResource(id = R.drawable.img_sprite_player_kick_mid)
    val playerKick = ImageBitmap.imageResource(id = R.drawable.img_sprite_player_kick)
    val playerWipeoutRider = ImageBitmap.imageResource(id = R.drawable.img_sprite_player_wipeout_rider)
    val rivalBike = ImageBitmap.imageResource(id = R.drawable.img_sprite_rival_bike)
    val rivalStand = ImageBitmap.imageResource(id = R.drawable.img_sprite_rival_stand)
    val rivalLean = ImageBitmap.imageResource(id = R.drawable.img_sprite_rival_lean)
    val rivalPunchMid = ImageBitmap.imageResource(id = R.drawable.img_sprite_rival_punch_mid)
    val rivalPunch = ImageBitmap.imageResource(id = R.drawable.img_sprite_rival_punch)
    val rivalKickMid = ImageBitmap.imageResource(id = R.drawable.img_sprite_rival_kick_mid)
    val rivalKick = ImageBitmap.imageResource(id = R.drawable.img_sprite_rival_kick)
    val rivalWipeoutRider = ImageBitmap.imageResource(id = R.drawable.img_sprite_rival_wipeout_rider)
    val bikeWreckSlide = ImageBitmap.imageResource(id = R.drawable.img_sprite_bike_wreck_slide)
    val policeBike = ImageBitmap.imageResource(id = R.drawable.img_sprite_police_bike)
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
    val rivalLeanSheetBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_rival_lean)
    val rivalLeanBlueSheetBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_rival_lean_blue)
    val rivalLeanGreenSheetBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_rival_lean_green)
    val rivalLeanOrangeSheetBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_rival_lean_orange)
    val rivalLeanPurpleSheetBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_rival_lean_purple)
    val rivalPunchSheetBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_rival_punch)
    val rivalPunchBlueSheetBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_rival_punch_blue)
    val rivalPunchGreenSheetBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_rival_punch_green)
    val rivalPunchOrangeSheetBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_rival_punch_orange)
    val rivalPunchPurpleSheetBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_rival_punch_purple)
    val rivalKickSheetBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_rival_kick)
    val rivalKickBlueSheetBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_rival_kick_blue)
    val rivalKickGreenSheetBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_rival_kick_green)
    val rivalKickOrangeSheetBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_rival_kick_orange)
    val rivalKickPurpleSheetBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_rival_kick_purple)
    val playerWipeoutSheetBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_player_wipeout)
    val rivalWipeoutSheetBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_rival_wipeout)
    val rivalWipeoutBlueSheetBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_rival_wipeout_blue)
    val rivalWipeoutGreenSheetBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_rival_wipeout_green)
    val rivalWipeoutOrangeSheetBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_rival_wipeout_orange)
    val rivalWipeoutPurpleSheetBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_rival_wipeout_purple)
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
    val riderRunSheetBmp = ImageBitmap.imageResource(id = R.drawable.img_sheet_rider_run)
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
        playerBike,
        playerStand,
        playerFootLift,
        playerLean,
        playerDeepLean,
        playerPunchMid,
        playerPunch,
        playerKickMid,
        playerKick,
        playerWipeoutRider,
        rivalBike,
        rivalStand,
        rivalLean,
        rivalPunchMid,
        rivalPunch,
        rivalKickMid,
        rivalKick,
        rivalWipeoutRider,
        bikeWreckSlide,
        policeBike,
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
        rivalLeanSheetBmp,
        rivalLeanBlueSheetBmp,
        rivalLeanGreenSheetBmp,
        rivalLeanOrangeSheetBmp,
        rivalLeanPurpleSheetBmp,
        rivalPunchSheetBmp,
        rivalPunchBlueSheetBmp,
        rivalPunchGreenSheetBmp,
        rivalPunchOrangeSheetBmp,
        rivalPunchPurpleSheetBmp,
        rivalKickSheetBmp,
        rivalKickBlueSheetBmp,
        rivalKickGreenSheetBmp,
        rivalKickOrangeSheetBmp,
        rivalKickPurpleSheetBmp,
        playerWipeoutSheetBmp,
        rivalWipeoutSheetBmp,
        rivalWipeoutBlueSheetBmp,
        rivalWipeoutGreenSheetBmp,
        rivalWipeoutOrangeSheetBmp,
        rivalWipeoutPurpleSheetBmp,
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
        riderRunSheetBmp,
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
        val playerRagdollParts = buildPlayerRagdollParts(playerWipeoutRider)
        val rivalRagdollParts = buildRivalRagdollParts(rivalWipeoutRider)
        val playerLeanSheet = buildCarTurnSheetStrip(
            bitmap = playerLeanSheetBmp,
            frameCount = 5,
            rowCount = 4,
            maxAngleDeg = 36f,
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
        val rivalLeanSheet = SpriteSheetStrip(
            bitmap = rivalLeanSheetBmp,
            frameCount = 9,
            frameWidth = rivalLeanSheetBmp.width / 9,
            frameHeight = rivalLeanSheetBmp.height
        )
        val rivalLeanSheets: List<SpriteSheetStrip?> = listOf(
            buildCarTurnSheetStrip(
                bitmap = rivalLeanBlueSheetBmp,
                frameCount = 5,
                rowCount = 4,
                maxAngleDeg = 36f,
                hasBakedShadow = true
            ),
            buildCarTurnSheetStrip(
                bitmap = rivalLeanGreenSheetBmp,
                frameCount = 5,
                rowCount = 4,
                maxAngleDeg = 36f,
                hasBakedShadow = true
            ),
            buildCarTurnSheetStrip(
                bitmap = rivalLeanOrangeSheetBmp,
                frameCount = 5,
                rowCount = 4,
                maxAngleDeg = 36f,
                hasBakedShadow = true
            ),
            buildCarTurnSheetStrip(
                bitmap = rivalLeanPurpleSheetBmp,
                frameCount = 5,
                rowCount = 4,
                maxAngleDeg = 36f,
                hasBakedShadow = true
            )
        )
        val rivalPunchSheet = SpriteSheetStrip(
            bitmap = rivalPunchSheetBmp,
            frameCount = 5,
            frameWidth = rivalPunchSheetBmp.width / 5,
            frameHeight = rivalPunchSheetBmp.height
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
        val rivalKickSheet = SpriteSheetStrip(
            bitmap = rivalKickSheetBmp,
            frameCount = 5,
            frameWidth = rivalKickSheetBmp.width / 5,
            frameHeight = rivalKickSheetBmp.height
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
        val playerWipeoutSheet = buildCarTurnSheetStrip(
            bitmap = playerWipeoutSheetBmp,
            frameCount = 5,
            rowCount = 1,
            maxAngleDeg = 0f,
            hasBakedShadow = true
        )
        val rivalWipeoutSheet = SpriteSheetStrip(
            bitmap = rivalWipeoutSheetBmp,
            frameCount = 8,
            frameWidth = rivalWipeoutSheetBmp.width / 8,
            frameHeight = rivalWipeoutSheetBmp.height
        )
        val rivalWipeoutSheets: List<SpriteSheetStrip?> = listOf(
            buildCarTurnSheetStrip(
                bitmap = rivalWipeoutBlueSheetBmp,
                frameCount = 5,
                rowCount = 1,
                maxAngleDeg = 0f,
                hasBakedShadow = true
            ),
            buildCarTurnSheetStrip(
                bitmap = rivalWipeoutGreenSheetBmp,
                frameCount = 5,
                rowCount = 1,
                maxAngleDeg = 0f,
                hasBakedShadow = true
            ),
            buildCarTurnSheetStrip(
                bitmap = rivalWipeoutOrangeSheetBmp,
                frameCount = 5,
                rowCount = 1,
                maxAngleDeg = 0f,
                hasBakedShadow = true
            ),
            buildCarTurnSheetStrip(
                bitmap = rivalWipeoutPurpleSheetBmp,
                frameCount = 5,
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
        val riderRunSheet = buildCarTurnSheetStrip(
            bitmap = riderRunSheetBmp,
            frameCount = 6,
            rowCount = 1,
            maxAngleDeg = 0f,
            hasBakedShadow = true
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
            playerBike = playerBike,
            playerStand = playerStand,
            playerFootLift = playerFootLift,
            playerLean = playerLean,
            playerDeepLean = playerDeepLean,
            playerPunchMid = playerPunchMid,
            playerPunch = playerPunch,
            playerKickMid = playerKickMid,
            playerKick = playerKick,
            playerWipeoutRider = playerWipeoutRider,
            rivalBike = rivalBike,
            rivalStand = rivalStand,
            rivalLean = rivalLean,
            rivalPunchMid = rivalPunchMid,
            rivalPunch = rivalPunch,
            rivalKickMid = rivalKickMid,
            rivalKick = rivalKick,
            rivalWipeoutRider = rivalWipeoutRider,
            bikeWreckSlide = bikeWreckSlide,
            policeBike = policeBike,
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
            playerRagdollParts = playerRagdollParts,
            rivalRagdollParts = rivalRagdollParts,
            playerLeanSheet = playerLeanSheet,
            playerPunchSheet = playerPunchSheet,
            playerKickSheet = playerKickSheet,
            rivalLeanSheet = rivalLeanSheet,
            rivalLeanSheets = rivalLeanSheets,
            rivalPunchSheet = rivalPunchSheet,
            rivalPunchSheets = rivalPunchSheets,
            rivalKickSheet = rivalKickSheet,
            rivalKickSheets = rivalKickSheets,
            playerWipeoutSheet = playerWipeoutSheet,
            rivalWipeoutSheet = rivalWipeoutSheet,
            rivalWipeoutSheets = rivalWipeoutSheets,
            bikeWreckPlayer = bikeWreckPlayer,
            bikeWreckRivals = bikeWreckRivals,
            riderTumblePlayer = riderTumblePlayer,
            riderTumbleRivals = riderTumbleRivals,
            riderRemountPlayer = riderRemountPlayer,
            riderRemountRivals = riderRemountRivals,
            riderRunSheet = riderRunSheet,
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

private data class RagdollBoneDef(
    val ax: Float,
    val ay: Float,
    val bx: Float,
    val by: Float,
    val weight: Float
)

private fun buildRivalRagdollParts(src: ImageBitmap): RagdollSpriteParts {
    val bones = arrayOf(
        RagdollBoneDef(229f, 88f, 229f, 14f, 1.35f),    // 0: helmet
        RagdollBoneDef(229f, 286f, 229f, 106f, 1.65f),  // 1: torso
        RagdollBoneDef(166f, 118f, 86f, 134f, 1.0f),    // 2: upperArmL
        RagdollBoneDef(86f, 134f, 18f, 82f, 1.0f),      // 3: forearmL
        RagdollBoneDef(292f, 118f, 372f, 134f, 1.0f),   // 4: upperArmR
        RagdollBoneDef(372f, 134f, 440f, 82f, 1.0f),    // 5: forearmR
        RagdollBoneDef(184f, 304f, 108f, 344f, 1.05f),  // 6: thighL
        RagdollBoneDef(108f, 344f, 34f, 430f, 1.05f),   // 7: calfL
        RagdollBoneDef(274f, 304f, 350f, 344f, 1.05f),  // 8: thighR
        RagdollBoneDef(350f, 344f, 424f, 430f, 1.05f)   // 9: calfR
    )
    val parts = sliceRagdollPartsFromSprite(src, bones, excludePlayerLeftLeg = false)
    return RagdollSpriteParts(
        helmet = parts[0],
        torso = parts[1],
        upperArmL = parts[2],
        forearmL = parts[3],
        upperArmR = parts[4],
        forearmR = parts[5],
        thighL = parts[6],
        calfL = parts[7],
        thighR = parts[8],
        calfR = parts[9],
        shWidthRatio = 0.350f,
        shDropRatio = 0.067f,
        hipWidthRatio = 0.250f,
        hipDropRatio = 0.100f,
        neckLiftRatio = 0.100f
    )
}

private fun buildPlayerRagdollParts(src: ImageBitmap): RagdollSpriteParts {
    val bones = arrayOf(
        RagdollBoneDef(220f, 136f, 208f, 56f, 1.35f),   // 0: helmet
        RagdollBoneDef(246f, 304f, 226f, 148f, 1.75f),  // 1: torso
        RagdollBoneDef(176f, 178f, 94f, 224f, 1.0f),    // 2: upperArmL
        RagdollBoneDef(94f, 224f, 22f, 200f, 1.0f),     // 3: forearmL
        RagdollBoneDef(284f, 158f, 372f, 120f, 1.0f),   // 4: upperArmR
        RagdollBoneDef(372f, 120f, 418f, 26f, 1.0f),    // 5: forearmR
        RagdollBoneDef(286f, 292f, 354f, 228f, 1.05f),  // 6: thighR
        RagdollBoneDef(354f, 228f, 438f, 198f, 1.05f)   // 7: calfR
    )
    val parts = sliceRagdollPartsFromSprite(src, bones, excludePlayerLeftLeg = true)
    val thighR = parts[6]
    val calfR = parts[7]
    return RagdollSpriteParts(
        helmet = parts[0],
        torso = parts[1],
        upperArmL = parts[2],
        forearmL = parts[3],
        upperArmR = parts[4],
        forearmR = parts[5],
        thighL = mirrorPartHorizontally(thighR),
        calfL = mirrorPartHorizontally(calfR),
        thighR = thighR,
        calfR = calfR,
        shWidthRatio = 0.348f,
        shDropRatio = 0.129f,
        hipWidthRatio = 0.254f,
        hipDropRatio = 0.025f,
        neckLiftRatio = 0.081f
    )
}

private fun sliceRagdollPartsFromSprite(
    src: ImageBitmap,
    bones: Array<RagdollBoneDef>,
    excludePlayerLeftLeg: Boolean
): Array<RagdollPartBitmap> {
    val rawBmp = src.asAndroidBitmap()
    val softBmp = if (rawBmp.config == Bitmap.Config.HARDWARE) {
        rawBmp.copy(Bitmap.Config.ARGB_8888, false)
    } else {
        rawBmp
    }
    val w = softBmp.width
    val h = softBmp.height
    val srcPixels = IntArray(w * h)
    softBmp.getPixels(srcPixels, 0, w, 0, 0, w, h)

    val boneCount = bones.size
    val bestBone = IntArray(w * h) { -1 }
    for (y in 0 until h) {
        for (x in 0 until w) {
            val idx = y * w + x
            val a = (srcPixels[idx] ushr 24) and 0xFF
            if (a < 8) continue
            if (excludePlayerLeftLeg) {
                if (y > 334 && x < 260) continue
                if (y > 268 && x < 176) continue
            }
            var bestIdx = 0
            var bestDist = Float.MAX_VALUE
            val fx = x.toFloat()
            val fy = y.toFloat()
            for (b in 0 until boneCount) {
                val bone = bones[b]
                val d = distPointToSegment(fx, fy, bone.ax, bone.ay, bone.bx, bone.by) / bone.weight
                if (d < bestDist) {
                    bestDist = d
                    bestIdx = b
                }
            }
            bestBone[idx] = bestIdx
        }
    }

    // Shared joint overlap radii (neighbor index + joint pivot X, Y) for seamless bending
    val overlapRadius = 22f
    return Array(boneCount) { bIdx ->
        val bone = bones[bIdx]
        var minX = w
        var minY = h
        var maxX = -1
        var maxY = -1
        val maskAlpha = IntArray(w * h)

        for (y in 0 until h) {
            for (x in 0 until w) {
                val idx = y * w + x
                val owner = bestBone[idx]
                if (owner < 0) continue
                val srcA = (srcPixels[idx] ushr 24) and 0xFF
                var outA = 0
                if (owner == bIdx) {
                    outA = srcA
                } else if (areConnectedBones(bIdx, owner, excludePlayerLeftLeg)) {
                    val fx = x.toFloat()
                    val fy = y.toFloat()
                    val jx: Float
                    val jy: Float
                    if (isDistalNeighbor(bIdx, owner, excludePlayerLeftLeg)) {
                        jx = bone.bx
                        jy = bone.by
                    } else {
                        jx = bone.ax
                        jy = bone.ay
                    }
                    val dJoint = hypot(fx - jx, fy - jy)
                    if (dJoint < overlapRadius) {
                        val u = (1f - dJoint / overlapRadius).coerceIn(0f, 1f)
                        val smooth = u * u * (3f - 2f * u)
                        outA = (srcA * smooth).roundToInt()
                    }
                }
                if (outA >= 6) {
                    maskAlpha[idx] = outA
                    if (x < minX) minX = x
                    if (y < minY) minY = y
                    if (x > maxX) maxX = x
                    if (y > maxY) maxY = y
                }
            }
        }

        if (maxX < minX || maxY < minY) {
            minX = 0; minY = 0; maxX = 1; maxY = 1
        }
        val cropLeft = (minX - 2).coerceAtLeast(0)
        val cropTop = (minY - 2).coerceAtLeast(0)
        val cropRight = (maxX + 2).coerceAtMost(w - 1)
        val cropBottom = (maxY + 2).coerceAtMost(h - 1)
        val cw = (cropRight - cropLeft + 1).coerceAtLeast(2)
        val ch = (cropBottom - cropTop + 1).coerceAtLeast(2)
        val outPixels = IntArray(cw * ch)
        for (cy in 0 until ch) {
            val sy = cropTop + cy
            for (cx in 0 until cw) {
                val sx = cropLeft + cx
                val sIdx = sy * w + sx
                val a = maskAlpha[sIdx]
                if (a > 0) {
                    outPixels[cy * cw + cx] = (a shl 24) or (srcPixels[sIdx] and 0x00FFFFFF)
                }
            }
        }
        val outBmp = Bitmap.createBitmap(outPixels, cw, ch, Bitmap.Config.ARGB_8888)
        val len = hypot(bone.bx - bone.ax, bone.by - bone.ay).coerceAtLeast(1f)
        val restDeg = (atan2((bone.bx - bone.ax).toDouble(), -(bone.by - bone.ay).toDouble()) * (180.0 / PI)).toFloat()
        RagdollPartBitmap(
            bitmap = outBmp.asImageBitmap(),
            pivotX = bone.ax - cropLeft.toFloat(),
            pivotY = bone.ay - cropTop.toFloat(),
            lengthPx = len,
            restAngleDeg = restDeg
        )
    }
}

private fun areConnectedBones(a: Int, b: Int, playerLayout: Boolean): Boolean {
    if (a == b) return false
    val lo = min(a, b)
    val hi = max(a, b)
    return when {
        lo == 0 && hi == 1 -> true // helmet - torso
        lo == 1 && (hi == 2 || hi == 4 || hi == 6 || (!playerLayout && hi == 8)) -> true // torso - upperArms / thighs
        lo == 2 && hi == 3 -> true // upperArmL - forearmL
        lo == 4 && hi == 5 -> true // upperArmR - forearmR
        lo == 6 && hi == 7 -> true // thighL/R - calfL/R
        !playerLayout && lo == 8 && hi == 9 -> true // thighR - calfR
        else -> false
    }
}

private fun isDistalNeighbor(selfIdx: Int, neighborIdx: Int, playerLayout: Boolean): Boolean {
    return when (selfIdx) {
        1 -> neighborIdx == 0 || neighborIdx == 2 || neighborIdx == 4 // torso distal = neck/shoulders; proximal = hips (6,8)
        2 -> neighborIdx == 3
        4 -> neighborIdx == 5
        6 -> neighborIdx == 7
        8 -> !playerLayout && neighborIdx == 9
        else -> false
    }
}

private fun mirrorPartHorizontally(srcPart: RagdollPartBitmap): RagdollPartBitmap {
    val bmp = srcPart.bitmap.asAndroidBitmap()
    val w = bmp.width
    val h = bmp.height
    val srcPx = IntArray(w * h)
    val dstPx = IntArray(w * h)
    bmp.getPixels(srcPx, 0, w, 0, 0, w, h)
    for (y in 0 until h) {
        val rowOff = y * w
        for (x in 0 until w) {
            dstPx[rowOff + (w - 1 - x)] = srcPx[rowOff + x]
        }
    }
    val outBmp = Bitmap.createBitmap(dstPx, w, h, Bitmap.Config.ARGB_8888)
    return RagdollPartBitmap(
        bitmap = outBmp.asImageBitmap(),
        pivotX = (w - 1f) - srcPart.pivotX,
        pivotY = srcPart.pivotY,
        lengthPx = srcPart.lengthPx,
        restAngleDeg = -srcPart.restAngleDeg
    )
}

private fun distPointToSegment(px: Float, py: Float, ax: Float, ay: Float, bx: Float, by: Float): Float {
    val vx = bx - ax
    val vy = by - ay
    val wx = px - ax
    val wy = py - ay
    val c1 = vx * wx + vy * wy
    if (c1 <= 0f) return hypot(px - ax, py - ay)
    val c2 = vx * vx + vy * vy
    if (c2 <= c1) return hypot(px - bx, py - by)
    val t = c1 / c2
    return hypot(px - (ax + t * vx), py - (ay + t * vy))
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

