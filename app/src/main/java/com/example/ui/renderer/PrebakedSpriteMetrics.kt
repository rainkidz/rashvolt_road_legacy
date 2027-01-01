package com.example.ui.renderer

import com.example.R

internal data class PrebakedSheetMetrics(
    val bottomMargins: FloatArray,
    val bottomLefts: FloatArray,
    val bottomRights: FloatArray,
    val opaqueHeights: FloatArray,
    val opaqueWidths: FloatArray
)

/**
 * Build-time pre-computed per-frame ground margins and opaque bounds for all 171 sprite sheets.
 * Eliminates runtime Bitmap.copy(ARGB_8888) and getPixels() scanning on race startup.
 */
internal object PrebakedSpriteMetrics {
    fun lookup(resId: Int): PrebakedSheetMetrics? = when (resId) {
        R.drawable.img_sheet_rider_run_side_player -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.0402f, 0.0402f, 0.0402f, 0.0402f, 0.0402f, 0.0402f, 0.0402f, 0.0402f),
            bottomLefts = floatArrayOf(0.1250f, -0.1116f, -0.2455f, -0.2188f, 0.1205f, -0.1071f, -0.2366f, -0.2188f),
            bottomRights = floatArrayOf(0.2455f, 0.0312f, -0.1384f, -0.1652f, 0.2545f, 0.0357f, -0.1295f, -0.1652f),
            opaqueHeights = floatArrayOf(0.8929f, 0.8929f, 0.8929f, 0.8929f, 0.8929f, 0.8929f, 0.8929f, 0.8929f),
            opaqueWidths = floatArrayOf(0.5357f, 0.3527f, 0.5312f, 0.5268f, 0.5446f, 0.3438f, 0.5179f, 0.5268f)
        )
        R.drawable.img_sheet_rider_run_side_blue -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.0402f, 0.0402f, 0.0402f, 0.0402f, 0.0402f, 0.0402f, 0.0402f, 0.0402f),
            bottomLefts = floatArrayOf(0.1250f, -0.1116f, -0.2455f, -0.2188f, 0.1205f, -0.1071f, -0.2366f, -0.2188f),
            bottomRights = floatArrayOf(0.2455f, 0.0312f, -0.1384f, -0.1652f, 0.2545f, 0.0357f, -0.1295f, -0.1652f),
            opaqueHeights = floatArrayOf(0.8929f, 0.8929f, 0.8929f, 0.8929f, 0.8929f, 0.8929f, 0.8929f, 0.8929f),
            opaqueWidths = floatArrayOf(0.5357f, 0.3527f, 0.5312f, 0.5268f, 0.5446f, 0.3438f, 0.5179f, 0.5268f)
        )
        R.drawable.img_sheet_rider_run_side_green -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.0402f, 0.0402f, 0.0402f, 0.0402f, 0.0402f, 0.0402f, 0.0402f, 0.0402f),
            bottomLefts = floatArrayOf(0.1250f, -0.1116f, -0.2455f, -0.2188f, 0.1205f, -0.1071f, -0.2366f, -0.2188f),
            bottomRights = floatArrayOf(0.2455f, 0.0312f, -0.1384f, -0.1652f, 0.2545f, 0.0357f, -0.1295f, -0.1652f),
            opaqueHeights = floatArrayOf(0.8929f, 0.8929f, 0.8929f, 0.8929f, 0.8929f, 0.8929f, 0.8929f, 0.8929f),
            opaqueWidths = floatArrayOf(0.5357f, 0.3527f, 0.5312f, 0.5268f, 0.5446f, 0.3438f, 0.5179f, 0.5268f)
        )
        R.drawable.img_sheet_rider_run_side_orange -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.0402f, 0.0402f, 0.0402f, 0.0402f, 0.0402f, 0.0402f, 0.0402f, 0.0402f),
            bottomLefts = floatArrayOf(0.1250f, -0.1116f, -0.2455f, -0.2188f, 0.1205f, -0.1071f, -0.2366f, -0.2188f),
            bottomRights = floatArrayOf(0.2455f, 0.0312f, -0.1384f, -0.1652f, 0.2545f, 0.0357f, -0.1295f, -0.1652f),
            opaqueHeights = floatArrayOf(0.8929f, 0.8929f, 0.8929f, 0.8929f, 0.8929f, 0.8929f, 0.8929f, 0.8929f),
            opaqueWidths = floatArrayOf(0.5357f, 0.3527f, 0.5312f, 0.5268f, 0.5446f, 0.3438f, 0.5179f, 0.5268f)
        )
        R.drawable.img_sheet_rider_run_side_purple -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.0402f, 0.0402f, 0.0402f, 0.0402f, 0.0402f, 0.0402f, 0.0402f, 0.0402f),
            bottomLefts = floatArrayOf(0.1250f, -0.1116f, -0.2455f, -0.2188f, 0.1205f, -0.1071f, -0.2366f, -0.2188f),
            bottomRights = floatArrayOf(0.2455f, 0.0312f, -0.1384f, -0.1652f, 0.2545f, 0.0357f, -0.1295f, -0.1652f),
            opaqueHeights = floatArrayOf(0.8929f, 0.8929f, 0.8929f, 0.8929f, 0.8929f, 0.8929f, 0.8929f, 0.8929f),
            opaqueWidths = floatArrayOf(0.5357f, 0.3527f, 0.5312f, 0.5268f, 0.5446f, 0.3438f, 0.5179f, 0.5268f)
        )
        R.drawable.img_sheet_rider_getup_player -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.0402f, 0.0402f, 0.0402f, 0.0402f, 0.0402f, 0.0402f, 0.0402f, 0.0402f),
            bottomLefts = floatArrayOf(-0.2991f, -0.3080f, -0.2455f, -0.2143f, -0.3705f, -0.3527f, -0.2500f, 0.0223f),
            bottomRights = floatArrayOf(-0.2321f, -0.2455f, -0.1786f, -0.1473f, -0.2991f, 0.2277f, 0.2098f, 0.1830f),
            opaqueHeights = floatArrayOf(0.6830f, 0.7857f, 0.8795f, 0.8929f, 0.8929f, 0.8929f, 0.8929f, 0.8929f),
            opaqueWidths = floatArrayOf(0.8929f, 0.8929f, 0.8929f, 0.8482f, 0.7500f, 0.7098f, 0.6518f, 0.6027f)
        )
        R.drawable.img_sheet_rider_getup_blue -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.0402f, 0.0402f, 0.0402f, 0.0402f, 0.0402f, 0.0402f, 0.0402f, 0.0402f),
            bottomLefts = floatArrayOf(-0.2991f, -0.3080f, -0.2455f, -0.2143f, -0.3705f, -0.3527f, -0.2500f, 0.0223f),
            bottomRights = floatArrayOf(-0.2321f, -0.2455f, -0.1786f, -0.1473f, -0.2991f, 0.2277f, 0.2098f, 0.1830f),
            opaqueHeights = floatArrayOf(0.6830f, 0.7857f, 0.8795f, 0.8929f, 0.8929f, 0.8929f, 0.8929f, 0.8929f),
            opaqueWidths = floatArrayOf(0.8929f, 0.8929f, 0.8929f, 0.8482f, 0.7500f, 0.7098f, 0.6518f, 0.6027f)
        )
        R.drawable.img_sheet_rider_getup_green -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.0402f, 0.0402f, 0.0402f, 0.0402f, 0.0402f, 0.0402f, 0.0402f, 0.0402f),
            bottomLefts = floatArrayOf(-0.2991f, -0.3080f, -0.2455f, -0.2143f, -0.3705f, -0.3527f, -0.2500f, 0.0223f),
            bottomRights = floatArrayOf(-0.2321f, -0.2455f, -0.1786f, -0.1473f, -0.2991f, 0.2277f, 0.2098f, 0.1830f),
            opaqueHeights = floatArrayOf(0.6830f, 0.7857f, 0.8795f, 0.8929f, 0.8929f, 0.8929f, 0.8929f, 0.8929f),
            opaqueWidths = floatArrayOf(0.8929f, 0.8929f, 0.8929f, 0.8482f, 0.7500f, 0.7098f, 0.6518f, 0.6027f)
        )
        R.drawable.img_sheet_rider_getup_orange -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.0402f, 0.0402f, 0.0402f, 0.0402f, 0.0402f, 0.0402f, 0.0402f, 0.0402f),
            bottomLefts = floatArrayOf(-0.2991f, -0.3080f, -0.2455f, -0.2143f, -0.3705f, -0.3527f, -0.2500f, 0.0223f),
            bottomRights = floatArrayOf(-0.2321f, -0.2455f, -0.1786f, -0.1473f, -0.2991f, 0.2277f, 0.2098f, 0.1830f),
            opaqueHeights = floatArrayOf(0.6830f, 0.7857f, 0.8795f, 0.8929f, 0.8929f, 0.8929f, 0.8929f, 0.8929f),
            opaqueWidths = floatArrayOf(0.8929f, 0.8929f, 0.8929f, 0.8482f, 0.7500f, 0.7098f, 0.6518f, 0.6027f)
        )
        R.drawable.img_sheet_rider_getup_purple -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.0402f, 0.0402f, 0.0402f, 0.0402f, 0.0402f, 0.0402f, 0.0402f, 0.0402f),
            bottomLefts = floatArrayOf(-0.2991f, -0.3080f, -0.2455f, -0.2143f, -0.3705f, -0.3527f, -0.2500f, 0.0223f),
            bottomRights = floatArrayOf(-0.2321f, -0.2455f, -0.1786f, -0.1473f, -0.2991f, 0.2277f, 0.2098f, 0.1830f),
            opaqueHeights = floatArrayOf(0.6830f, 0.7857f, 0.8795f, 0.8929f, 0.8929f, 0.8929f, 0.8929f, 0.8929f),
            opaqueWidths = floatArrayOf(0.8929f, 0.8929f, 0.8929f, 0.8482f, 0.7500f, 0.7098f, 0.6518f, 0.6027f)
        )
        R.drawable.img_sheet_rider_tumble_endo_player -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.0536f, 0.0536f, 0.0536f, 0.0536f, 0.0536f, 0.0536f, 0.0536f, 0.0625f),
            bottomLefts = floatArrayOf(-0.1830f, -0.2411f, -0.3259f, -0.1339f, 0.1920f, 0.1339f, -0.0804f, -0.0223f),
            bottomRights = floatArrayOf(0.1161f, -0.1741f, -0.0580f, -0.0580f, 0.2812f, 0.2098f, 0.3616f, 0.4107f),
            opaqueHeights = floatArrayOf(0.8929f, 0.8929f, 0.8929f, 0.8929f, 0.8929f, 0.8929f, 0.8929f, 0.8795f),
            opaqueWidths = floatArrayOf(0.5312f, 0.5179f, 0.6473f, 0.7366f, 0.7366f, 0.5938f, 0.7857f, 0.8929f)
        )
        R.drawable.img_sheet_rider_tumble_highside_player -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.0536f, 0.0536f, 0.0536f, 0.0536f, 0.0536f, 0.0536f, 0.0536f, 0.0536f),
            bottomLefts = floatArrayOf(-0.1384f, -0.1518f, -0.1875f, -0.0848f, -0.1250f, -0.1473f, -0.1741f, -0.1429f),
            bottomRights = floatArrayOf(0.1339f, 0.1473f, 0.1786f, 0.0759f, 0.0491f, 0.1339f, 0.1027f, 0.1295f),
            opaqueHeights = floatArrayOf(0.8929f, 0.8929f, 0.8929f, 0.8929f, 0.8929f, 0.8929f, 0.8929f, 0.8929f),
            opaqueWidths = floatArrayOf(0.5000f, 0.5625f, 0.7277f, 0.6205f, 0.6116f, 0.5491f, 0.5714f, 0.4955f)
        )
        R.drawable.img_sheet_rider_tumble_headon_player -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.2143f, 0.2054f, 0.2143f, 0.2679f, 0.2857f, 0.2277f, 0.2366f, 0.2321f),
            bottomLefts = floatArrayOf(0.0045f, 0.0223f, -0.2098f, -0.2009f, -0.2009f, 0.0670f, 0.0759f, 0.0580f),
            bottomRights = floatArrayOf(0.2009f, 0.2366f, -0.0938f, 0.2946f, 0.3125f, 0.2812f, 0.2946f, 0.2902f),
            opaqueHeights = floatArrayOf(0.4821f, 0.4286f, 0.4018f, 0.3304f, 0.2991f, 0.3482f, 0.3438f, 0.3170f),
            opaqueWidths = floatArrayOf(0.7634f, 0.8438f, 0.8348f, 0.8170f, 0.8125f, 0.7991f, 0.7946f, 0.8170f)
        )
        R.drawable.img_sheet_rider_tumble_lowside_player -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.2098f, 0.2857f, 0.2366f, 0.2589f, 0.2902f, 0.2991f, 0.2366f, 0.2589f),
            bottomLefts = floatArrayOf(0.1920f, 0.0982f, 0.0134f, -0.1161f, -0.3080f, -0.2991f, -0.2723f, -0.2991f),
            bottomRights = floatArrayOf(0.2545f, 0.2232f, 0.2589f, 0.2857f, 0.0938f, -0.0312f, -0.2098f, -0.2455f),
            opaqueHeights = floatArrayOf(0.5893f, 0.4330f, 0.5268f, 0.4821f, 0.4241f, 0.4062f, 0.5268f, 0.4821f),
            opaqueWidths = floatArrayOf(0.8929f, 0.8929f, 0.8929f, 0.8929f, 0.8929f, 0.8929f, 0.8929f, 0.8929f)
        )
        R.drawable.img_sheet_rider_tumble_endo_blue -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.0536f, 0.0536f, 0.0536f, 0.0536f, 0.0536f, 0.0536f, 0.0536f, 0.0625f),
            bottomLefts = floatArrayOf(-0.1830f, -0.2411f, -0.3259f, -0.1339f, 0.1920f, 0.1339f, -0.0804f, -0.0223f),
            bottomRights = floatArrayOf(0.1161f, -0.1741f, -0.0580f, -0.0580f, 0.2812f, 0.2098f, 0.3616f, 0.4107f),
            opaqueHeights = floatArrayOf(0.8929f, 0.8929f, 0.8929f, 0.8929f, 0.8929f, 0.8929f, 0.8929f, 0.8795f),
            opaqueWidths = floatArrayOf(0.5312f, 0.5179f, 0.6473f, 0.7366f, 0.7366f, 0.5938f, 0.7857f, 0.8929f)
        )
        R.drawable.img_sheet_rider_tumble_endo_green -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.0536f, 0.0536f, 0.0536f, 0.0536f, 0.0536f, 0.0536f, 0.0536f, 0.0625f),
            bottomLefts = floatArrayOf(-0.1830f, -0.2411f, -0.3259f, -0.1339f, 0.1920f, 0.1339f, -0.0804f, -0.0223f),
            bottomRights = floatArrayOf(0.1161f, -0.1741f, -0.0580f, -0.0580f, 0.2812f, 0.2098f, 0.3616f, 0.4107f),
            opaqueHeights = floatArrayOf(0.8929f, 0.8929f, 0.8929f, 0.8929f, 0.8929f, 0.8929f, 0.8929f, 0.8795f),
            opaqueWidths = floatArrayOf(0.5312f, 0.5179f, 0.6473f, 0.7366f, 0.7366f, 0.5938f, 0.7857f, 0.8929f)
        )
        R.drawable.img_sheet_rider_tumble_endo_orange -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.0536f, 0.0536f, 0.0536f, 0.0536f, 0.0536f, 0.0536f, 0.0536f, 0.0625f),
            bottomLefts = floatArrayOf(-0.1830f, -0.2411f, -0.3259f, -0.1339f, 0.1920f, 0.1339f, -0.0804f, -0.0223f),
            bottomRights = floatArrayOf(0.1161f, -0.1741f, -0.0580f, -0.0580f, 0.2812f, 0.2098f, 0.3616f, 0.4107f),
            opaqueHeights = floatArrayOf(0.8929f, 0.8929f, 0.8929f, 0.8929f, 0.8929f, 0.8929f, 0.8929f, 0.8795f),
            opaqueWidths = floatArrayOf(0.5312f, 0.5179f, 0.6473f, 0.7366f, 0.7366f, 0.5938f, 0.7857f, 0.8929f)
        )
        R.drawable.img_sheet_rider_tumble_endo_purple -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.0536f, 0.0536f, 0.0536f, 0.0536f, 0.0536f, 0.0536f, 0.0536f, 0.0625f),
            bottomLefts = floatArrayOf(-0.1830f, -0.2411f, -0.3259f, -0.1339f, 0.1920f, 0.1339f, -0.0804f, -0.0223f),
            bottomRights = floatArrayOf(0.1161f, -0.1741f, -0.0580f, -0.0580f, 0.2812f, 0.2098f, 0.3616f, 0.4107f),
            opaqueHeights = floatArrayOf(0.8929f, 0.8929f, 0.8929f, 0.8929f, 0.8929f, 0.8929f, 0.8929f, 0.8795f),
            opaqueWidths = floatArrayOf(0.5312f, 0.5179f, 0.6473f, 0.7366f, 0.7366f, 0.5938f, 0.7857f, 0.8929f)
        )
        R.drawable.img_sheet_rider_tumble_highside_blue -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.0536f, 0.0536f, 0.0536f, 0.0536f, 0.0536f, 0.0536f, 0.0536f, 0.0536f),
            bottomLefts = floatArrayOf(-0.1384f, -0.1518f, -0.1875f, -0.0848f, -0.1250f, -0.1473f, -0.1741f, -0.1429f),
            bottomRights = floatArrayOf(0.1339f, 0.1473f, 0.1786f, 0.0759f, 0.0491f, 0.1339f, 0.1027f, 0.1295f),
            opaqueHeights = floatArrayOf(0.8929f, 0.8929f, 0.8929f, 0.8929f, 0.8929f, 0.8929f, 0.8929f, 0.8929f),
            opaqueWidths = floatArrayOf(0.5000f, 0.5625f, 0.7277f, 0.6205f, 0.6116f, 0.5491f, 0.5714f, 0.4955f)
        )
        R.drawable.img_sheet_rider_tumble_highside_green -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.0536f, 0.0536f, 0.0536f, 0.0536f, 0.0536f, 0.0536f, 0.0536f, 0.0536f),
            bottomLefts = floatArrayOf(-0.1384f, -0.1518f, -0.1875f, -0.0848f, -0.1250f, -0.1473f, -0.1741f, -0.1429f),
            bottomRights = floatArrayOf(0.1339f, 0.1473f, 0.1786f, 0.0759f, 0.0491f, 0.1339f, 0.1027f, 0.1295f),
            opaqueHeights = floatArrayOf(0.8929f, 0.8929f, 0.8929f, 0.8929f, 0.8929f, 0.8929f, 0.8929f, 0.8929f),
            opaqueWidths = floatArrayOf(0.5000f, 0.5625f, 0.7277f, 0.6205f, 0.6116f, 0.5491f, 0.5714f, 0.4955f)
        )
        R.drawable.img_sheet_rider_tumble_highside_orange -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.0536f, 0.0536f, 0.0536f, 0.0536f, 0.0536f, 0.0536f, 0.0536f, 0.0536f),
            bottomLefts = floatArrayOf(-0.1384f, -0.1518f, -0.1875f, -0.0848f, -0.1250f, -0.1473f, -0.1741f, -0.1429f),
            bottomRights = floatArrayOf(0.1339f, 0.1473f, 0.1786f, 0.0759f, 0.0491f, 0.1339f, 0.1027f, 0.1295f),
            opaqueHeights = floatArrayOf(0.8929f, 0.8929f, 0.8929f, 0.8929f, 0.8929f, 0.8929f, 0.8929f, 0.8929f),
            opaqueWidths = floatArrayOf(0.5000f, 0.5625f, 0.7277f, 0.6205f, 0.6116f, 0.5491f, 0.5714f, 0.4955f)
        )
        R.drawable.img_sheet_rider_tumble_highside_purple -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.0536f, 0.0536f, 0.0536f, 0.0536f, 0.0536f, 0.0536f, 0.0536f, 0.0536f),
            bottomLefts = floatArrayOf(-0.1384f, -0.1518f, -0.1875f, -0.0848f, -0.1250f, -0.1473f, -0.1741f, -0.1429f),
            bottomRights = floatArrayOf(0.1339f, 0.1473f, 0.1786f, 0.0759f, 0.0491f, 0.1339f, 0.1027f, 0.1295f),
            opaqueHeights = floatArrayOf(0.8929f, 0.8929f, 0.8929f, 0.8929f, 0.8929f, 0.8929f, 0.8929f, 0.8929f),
            opaqueWidths = floatArrayOf(0.5000f, 0.5625f, 0.7277f, 0.6205f, 0.6116f, 0.5491f, 0.5714f, 0.4955f)
        )
        R.drawable.img_sheet_rider_tumble_headon_blue -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.2143f, 0.2054f, 0.2143f, 0.2679f, 0.2857f, 0.2277f, 0.2366f, 0.2321f),
            bottomLefts = floatArrayOf(0.0045f, 0.0223f, -0.2098f, -0.2009f, -0.2009f, 0.0670f, 0.0759f, 0.0580f),
            bottomRights = floatArrayOf(0.2009f, 0.2366f, -0.0938f, 0.2946f, 0.3125f, 0.2812f, 0.2946f, 0.2902f),
            opaqueHeights = floatArrayOf(0.4821f, 0.4286f, 0.4018f, 0.3304f, 0.2991f, 0.3482f, 0.3438f, 0.3170f),
            opaqueWidths = floatArrayOf(0.7634f, 0.8438f, 0.8348f, 0.8170f, 0.8125f, 0.7991f, 0.7946f, 0.8170f)
        )
        R.drawable.img_sheet_rider_tumble_headon_green -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.2143f, 0.2054f, 0.2143f, 0.2679f, 0.2857f, 0.2277f, 0.2366f, 0.2321f),
            bottomLefts = floatArrayOf(0.0045f, 0.0223f, -0.2098f, -0.2009f, -0.2009f, 0.0670f, 0.0759f, 0.0580f),
            bottomRights = floatArrayOf(0.2009f, 0.2366f, -0.0938f, 0.2946f, 0.3125f, 0.2812f, 0.2946f, 0.2902f),
            opaqueHeights = floatArrayOf(0.4821f, 0.4286f, 0.4018f, 0.3304f, 0.2991f, 0.3482f, 0.3438f, 0.3170f),
            opaqueWidths = floatArrayOf(0.7634f, 0.8438f, 0.8348f, 0.8170f, 0.8125f, 0.7991f, 0.7946f, 0.8170f)
        )
        R.drawable.img_sheet_rider_tumble_headon_orange -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.2143f, 0.2054f, 0.2143f, 0.2679f, 0.2857f, 0.2277f, 0.2366f, 0.2321f),
            bottomLefts = floatArrayOf(0.0045f, 0.0223f, -0.2098f, -0.2009f, -0.2009f, 0.0670f, 0.0759f, 0.0580f),
            bottomRights = floatArrayOf(0.2009f, 0.2366f, -0.0938f, 0.2946f, 0.3125f, 0.2812f, 0.2946f, 0.2902f),
            opaqueHeights = floatArrayOf(0.4821f, 0.4286f, 0.4018f, 0.3304f, 0.2991f, 0.3482f, 0.3438f, 0.3170f),
            opaqueWidths = floatArrayOf(0.7634f, 0.8438f, 0.8348f, 0.8170f, 0.8125f, 0.7991f, 0.7946f, 0.8170f)
        )
        R.drawable.img_sheet_rider_tumble_headon_purple -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.2143f, 0.2054f, 0.2143f, 0.2679f, 0.2857f, 0.2277f, 0.2366f, 0.2321f),
            bottomLefts = floatArrayOf(0.0045f, 0.0223f, -0.2098f, -0.2009f, -0.2009f, 0.0670f, 0.0759f, 0.0580f),
            bottomRights = floatArrayOf(0.2009f, 0.2366f, -0.0938f, 0.2946f, 0.3125f, 0.2812f, 0.2946f, 0.2902f),
            opaqueHeights = floatArrayOf(0.4821f, 0.4286f, 0.4018f, 0.3304f, 0.2991f, 0.3482f, 0.3438f, 0.3170f),
            opaqueWidths = floatArrayOf(0.7634f, 0.8438f, 0.8348f, 0.8170f, 0.8125f, 0.7991f, 0.7946f, 0.8170f)
        )
        R.drawable.img_sheet_rider_tumble_lowside_blue -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.2098f, 0.2857f, 0.2366f, 0.2589f, 0.2902f, 0.2991f, 0.2366f, 0.2589f),
            bottomLefts = floatArrayOf(0.1920f, 0.0982f, 0.0134f, -0.1161f, -0.3080f, -0.2991f, -0.2723f, -0.2991f),
            bottomRights = floatArrayOf(0.2545f, 0.2232f, 0.2589f, 0.2857f, 0.0938f, -0.0312f, -0.2098f, -0.2455f),
            opaqueHeights = floatArrayOf(0.5893f, 0.4330f, 0.5268f, 0.4821f, 0.4241f, 0.4062f, 0.5268f, 0.4821f),
            opaqueWidths = floatArrayOf(0.8929f, 0.8929f, 0.8929f, 0.8929f, 0.8929f, 0.8929f, 0.8929f, 0.8929f)
        )
        R.drawable.img_sheet_rider_tumble_lowside_green -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.2098f, 0.2857f, 0.2366f, 0.2589f, 0.2902f, 0.2991f, 0.2366f, 0.2589f),
            bottomLefts = floatArrayOf(0.1920f, 0.0982f, 0.0134f, -0.1161f, -0.3080f, -0.2991f, -0.2723f, -0.2991f),
            bottomRights = floatArrayOf(0.2545f, 0.2232f, 0.2589f, 0.2857f, 0.0938f, -0.0312f, -0.2098f, -0.2455f),
            opaqueHeights = floatArrayOf(0.5893f, 0.4330f, 0.5268f, 0.4821f, 0.4241f, 0.4062f, 0.5268f, 0.4821f),
            opaqueWidths = floatArrayOf(0.8929f, 0.8929f, 0.8929f, 0.8929f, 0.8929f, 0.8929f, 0.8929f, 0.8929f)
        )
        R.drawable.img_sheet_rider_tumble_lowside_orange -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.2098f, 0.2857f, 0.2366f, 0.2589f, 0.2902f, 0.2991f, 0.2366f, 0.2589f),
            bottomLefts = floatArrayOf(0.1920f, 0.0982f, 0.0134f, -0.1161f, -0.3080f, -0.2991f, -0.2723f, -0.2991f),
            bottomRights = floatArrayOf(0.2545f, 0.2232f, 0.2589f, 0.2857f, 0.0938f, -0.0312f, -0.2098f, -0.2455f),
            opaqueHeights = floatArrayOf(0.5893f, 0.4330f, 0.5268f, 0.4821f, 0.4241f, 0.4062f, 0.5268f, 0.4821f),
            opaqueWidths = floatArrayOf(0.8929f, 0.8929f, 0.8929f, 0.8929f, 0.8929f, 0.8929f, 0.8929f, 0.8929f)
        )
        R.drawable.img_sheet_rider_tumble_lowside_purple -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.2098f, 0.2857f, 0.2366f, 0.2589f, 0.2902f, 0.2991f, 0.2366f, 0.2589f),
            bottomLefts = floatArrayOf(0.1920f, 0.0982f, 0.0134f, -0.1161f, -0.3080f, -0.2991f, -0.2723f, -0.2991f),
            bottomRights = floatArrayOf(0.2545f, 0.2232f, 0.2589f, 0.2857f, 0.0938f, -0.0312f, -0.2098f, -0.2455f),
            opaqueHeights = floatArrayOf(0.5893f, 0.4330f, 0.5268f, 0.4821f, 0.4241f, 0.4062f, 0.5268f, 0.4821f),
            opaqueWidths = floatArrayOf(0.8929f, 0.8929f, 0.8929f, 0.8929f, 0.8929f, 0.8929f, 0.8929f, 0.8929f)
        )
        R.drawable.img_sheet_police_lean -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.0885f, 0.0885f, 0.0885f, 0.0885f, 0.0885f),
            bottomLefts = floatArrayOf(-0.1458f, -0.1250f, -0.1146f, -0.1146f, -0.1094f),
            bottomRights = floatArrayOf(-0.0104f, -0.0104f, 0.0104f, 0.0469f, 0.1823f),
            opaqueHeights = floatArrayOf(0.7552f, 0.7344f, 0.6927f, 0.6406f, 0.6250f),
            opaqueWidths = floatArrayOf(0.3698f, 0.3854f, 0.3958f, 0.4427f, 0.4740f)
        )
        R.drawable.img_sheet_police_turn_slow -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.0885f, 0.0885f, 0.0885f),
            bottomLefts = floatArrayOf(-0.1562f, -0.2083f, -0.2083f),
            bottomRights = floatArrayOf(-0.0625f, -0.1094f, -0.1146f),
            opaqueHeights = floatArrayOf(0.7552f, 0.7344f, 0.7083f),
            opaqueWidths = floatArrayOf(0.4688f, 0.4844f, 0.5104f)
        )
        R.drawable.img_sheet_police_punch -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.1094f, 0.1094f, 0.1094f, 0.1094f),
            bottomLefts = floatArrayOf(-0.1927f, -0.1823f, -0.1771f, -0.1875f),
            bottomRights = floatArrayOf(-0.0625f, -0.0573f, -0.0573f, -0.0573f),
            opaqueHeights = floatArrayOf(0.7083f, 0.7083f, 0.7031f, 0.7083f),
            opaqueWidths = floatArrayOf(0.3490f, 0.5521f, 0.6250f, 0.4375f)
        )
        R.drawable.img_sheet_police_kick -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.0885f, 0.0885f, 0.0885f, 0.0885f),
            bottomLefts = floatArrayOf(-0.1823f, -0.1927f, -0.1979f, -0.1823f),
            bottomRights = floatArrayOf(-0.0417f, -0.0417f, -0.0417f, -0.0417f),
            opaqueHeights = floatArrayOf(0.7500f, 0.7500f, 0.7344f, 0.7500f),
            opaqueWidths = floatArrayOf(0.3906f, 0.4167f, 0.5990f, 0.3698f)
        )
        R.drawable.img_sheet_police_hit -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.0885f, 0.0885f, 0.0885f),
            bottomLefts = floatArrayOf(-0.0156f, 0.0365f, 0.0781f),
            bottomRights = floatArrayOf(0.0833f, 0.1354f, 0.1719f),
            opaqueHeights = floatArrayOf(0.7552f, 0.7396f, 0.7031f),
            opaqueWidths = floatArrayOf(0.4531f, 0.4792f, 0.5469f)
        )
        R.drawable.img_sheet_police_run -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.0446f, 0.0446f, 0.0446f, 0.0446f, 0.0446f, 0.0446f),
            bottomLefts = floatArrayOf(-0.0625f, -0.0938f, 0.0179f, 0.0045f, 0.0268f, -0.0848f),
            bottomRights = floatArrayOf(-0.0089f, -0.0357f, 0.0759f, 0.0580f, 0.0848f, -0.0268f),
            opaqueHeights = floatArrayOf(0.8438f, 0.8393f, 0.8393f, 0.8438f, 0.8393f, 0.8438f),
            opaqueWidths = floatArrayOf(0.3839f, 0.3795f, 0.3795f, 0.3839f, 0.3795f, 0.3795f)
        )
        R.drawable.img_sheet_police_run_back -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.0446f, 0.0446f, 0.0446f, 0.0446f, 0.0446f, 0.0446f),
            bottomLefts = floatArrayOf(0.0134f, -0.0134f, -0.0536f, -0.0670f, -0.0491f, -0.0045f),
            bottomRights = floatArrayOf(0.0625f, 0.0357f, -0.0045f, -0.0179f, 0.0000f, 0.0446f),
            opaqueHeights = floatArrayOf(0.8482f, 0.8482f, 0.8482f, 0.8482f, 0.8482f, 0.8482f),
            opaqueWidths = floatArrayOf(0.4286f, 0.4330f, 0.4286f, 0.4286f, 0.4330f, 0.4330f)
        )
        R.drawable.img_sheet_police_run_side -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.0446f, 0.0446f, 0.0446f, 0.0446f, 0.0446f, 0.0446f, 0.0446f, 0.0446f),
            bottomLefts = floatArrayOf(0.1250f, -0.1071f, -0.2455f, -0.2188f, 0.1250f, -0.0982f, -0.2411f, -0.2188f),
            bottomRights = floatArrayOf(0.2455f, 0.0312f, -0.1384f, -0.1652f, 0.2500f, 0.0357f, -0.1339f, -0.1696f),
            opaqueHeights = floatArrayOf(0.8884f, 0.8884f, 0.8884f, 0.8884f, 0.8929f, 0.8929f, 0.8884f, 0.8884f),
            opaqueWidths = floatArrayOf(0.5402f, 0.3482f, 0.5268f, 0.5223f, 0.5402f, 0.3393f, 0.5134f, 0.5223f)
        )
        R.drawable.img_sheet_police_getup -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.0446f, 0.0446f, 0.0446f, 0.0446f, 0.0446f, 0.0446f, 0.0446f, 0.0446f),
            bottomLefts = floatArrayOf(-0.2768f, -0.2857f, -0.2277f, -0.1964f, -0.3482f, -0.3304f, 0.0312f, 0.0268f),
            bottomRights = floatArrayOf(-0.2277f, -0.2321f, -0.1696f, -0.1429f, -0.2857f, 0.2098f, 0.1875f, 0.1696f),
            opaqueHeights = floatArrayOf(0.6696f, 0.7723f, 0.8750f, 0.8795f, 0.8884f, 0.8884f, 0.8929f, 0.8884f),
            opaqueWidths = floatArrayOf(0.8304f, 0.8214f, 0.8304f, 0.7857f, 0.6920f, 0.6562f, 0.6027f, 0.5580f)
        )
        R.drawable.img_sheet_police_remount -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.1198f, 0.1198f, 0.1250f, 0.1250f),
            bottomLefts = floatArrayOf(-0.2500f, -0.2552f, -0.2917f, -0.2917f),
            bottomRights = floatArrayOf(0.1719f, 0.0469f, -0.1510f, -0.1510f),
            opaqueHeights = floatArrayOf(0.5729f, 0.7135f, 0.7604f, 0.7812f),
            opaqueWidths = floatArrayOf(0.7135f, 0.4896f, 0.4323f, 0.3906f)
        )
        R.drawable.img_sprite_bike_wreck_police -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.1406f),
            bottomLefts = floatArrayOf(-0.0625f),
            bottomRights = floatArrayOf(0.2292f),
            opaqueHeights = floatArrayOf(0.7969f),
            opaqueWidths = floatArrayOf(0.8333f)
        )
        R.drawable.img_sheet_rider_tumble_police -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.2000f, 0.0250f, 0.2125f, 0.2188f, 0.3000f),
            bottomLefts = floatArrayOf(-0.2188f, -0.2500f, -0.0187f, -0.1625f, -0.0375f),
            bottomRights = floatArrayOf(0.0813f, 0.2500f, 0.0687f, 0.0062f, 0.0687f),
            opaqueHeights = floatArrayOf(0.6125f, 0.4062f, 0.4750f, 0.5563f, 0.4875f),
            opaqueWidths = floatArrayOf(0.5438f, 0.5250f, 0.3000f, 0.4625f, 0.5312f)
        )
        R.drawable.img_sheet_police_tumble_endo -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.1250f, 0.1696f, 0.1875f, 0.0580f),
            bottomLefts = floatArrayOf(-0.1920f, -0.1830f, -0.1920f, -0.1518f),
            bottomRights = floatArrayOf(-0.1295f, -0.0625f, -0.1384f, -0.0179f),
            opaqueHeights = floatArrayOf(0.7455f, 0.6562f, 0.6250f, 0.4196f),
            opaqueWidths = floatArrayOf(0.7857f, 0.5000f, 0.8080f, 0.8214f)
        )
        R.drawable.img_sheet_police_tumble_highside -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.1205f, 0.0893f, 0.2679f, 0.0580f),
            bottomLefts = floatArrayOf(0.0804f, -0.1161f, -0.2812f, -0.2857f),
            bottomRights = floatArrayOf(0.1652f, 0.0000f, 0.0357f, 0.2545f),
            opaqueHeights = floatArrayOf(0.7589f, 0.8214f, 0.4688f, 0.3125f),
            opaqueWidths = floatArrayOf(0.7098f, 0.7366f, 0.6429f, 0.6339f)
        )
        R.drawable.img_sheet_police_tumble_headon -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.0893f, 0.2768f, 0.2143f, 0.0580f),
            bottomLefts = floatArrayOf(-0.0893f, -0.0625f, -0.0446f, -0.2500f),
            bottomRights = floatArrayOf(-0.0223f, 0.1518f, 0.2902f, 0.2098f),
            opaqueHeights = floatArrayOf(0.8214f, 0.4509f, 0.5759f, 0.3304f),
            opaqueWidths = floatArrayOf(0.7054f, 0.6696f, 0.6161f, 0.7857f)
        )
        R.drawable.img_sheet_police_tumble_lowside -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.1696f, 0.1920f, 0.2188f, 0.0580f),
            bottomLefts = floatArrayOf(0.0625f, 0.1205f, -0.0714f, -0.2411f),
            bottomRights = floatArrayOf(0.2366f, 0.2946f, 0.1295f, -0.1830f),
            opaqueHeights = floatArrayOf(0.6607f, 0.6250f, 0.5625f, 0.5848f),
            opaqueWidths = floatArrayOf(0.8170f, 0.8214f, 0.6741f, 0.7679f)
        )
        R.drawable.img_sheet_pedestrian_cross -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.0402f, 0.0402f, 0.0402f, 0.0402f, 0.0402f, 0.0402f, 0.0402f, 0.0402f),
            bottomLefts = floatArrayOf(0.1071f, -0.0893f, -0.2143f, -0.2232f, 0.1116f, -0.0893f, -0.2143f, -0.2232f),
            bottomRights = floatArrayOf(0.2232f, 0.0357f, -0.1250f, 0.2009f, 0.2232f, 0.0357f, -0.1250f, 0.2009f),
            opaqueHeights = floatArrayOf(0.8929f, 0.8929f, 0.8929f, 0.8929f, 0.8929f, 0.8929f, 0.8929f, 0.8929f),
            opaqueWidths = floatArrayOf(0.4955f, 0.3393f, 0.5000f, 0.5134f, 0.4955f, 0.3393f, 0.5000f, 0.5134f)
        )
        R.drawable.img_sheet_deer_cross -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.0402f, 0.0402f, 0.0402f, 0.0402f, 0.0402f, 0.0402f, 0.0402f, 0.0402f),
            bottomLefts = floatArrayOf(-0.1875f, -0.2054f, -0.4152f, -0.4375f, -0.4375f, -0.4420f, 0.2321f, 0.0268f),
            bottomRights = floatArrayOf(-0.1384f, -0.0536f, -0.0714f, -0.1205f, -0.1830f, -0.3170f, 0.2946f, 0.0982f),
            opaqueHeights = floatArrayOf(0.8795f, 0.8795f, 0.8929f, 0.8839f, 0.8929f, 0.8393f, 0.7679f, 0.8884f),
            opaqueWidths = floatArrayOf(0.8929f, 0.8884f, 0.8661f, 0.8929f, 0.8750f, 0.8884f, 0.8884f, 0.8929f)
        )
        R.drawable.img_sheet_pedestrian_hit -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.0402f, 0.0402f, 0.0402f, 0.0402f),
            bottomLefts = floatArrayOf(-0.1250f, 0.2366f, -0.2455f, -0.0089f),
            bottomRights = floatArrayOf(0.3036f, 0.3170f, -0.0268f, 0.2009f),
            opaqueHeights = floatArrayOf(0.8929f, 0.7321f, 0.5491f, 0.3750f),
            opaqueWidths = floatArrayOf(0.7143f, 0.8393f, 0.7500f, 0.9241f)
        )
        R.drawable.img_sheet_deer_hit -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.0402f, 0.0402f, 0.0402f, 0.0402f),
            bottomLefts = floatArrayOf(-0.3348f, -0.0491f, -0.2188f, -0.3929f),
            bottomRights = floatArrayOf(-0.0312f, 0.0223f, 0.1741f, 0.2991f),
            opaqueHeights = floatArrayOf(0.8661f, 0.6562f, 0.4955f, 0.3304f),
            opaqueWidths = floatArrayOf(0.6652f, 0.8750f, 0.7500f, 0.9330f)
        )
        R.drawable.img_sheet_player_lean -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.0357f, 0.0402f, 0.0357f, 0.0402f, 0.0357f, 0.0357f),
            bottomLefts = floatArrayOf(-0.0580f, -0.0893f, -0.1339f, -0.1830f, -0.2277f, -0.2723f),
            bottomRights = floatArrayOf(0.0536f, 0.0223f, -0.0223f, -0.0625f, -0.1161f, -0.1518f),
            opaqueHeights = floatArrayOf(0.8839f, 0.8705f, 0.8438f, 0.7857f, 0.7143f, 0.6652f),
            opaqueWidths = floatArrayOf(0.4107f, 0.4196f, 0.5000f, 0.5759f, 0.6339f, 0.7277f)
        )
        R.drawable.img_sheet_player_punch -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.0357f, 0.0357f, 0.0357f, 0.0357f),
            bottomLefts = floatArrayOf(-0.0536f, -0.0536f, -0.0580f, -0.0536f),
            bottomRights = floatArrayOf(0.0580f, 0.0580f, 0.0536f, 0.0580f),
            opaqueHeights = floatArrayOf(0.8839f, 0.8839f, 0.8839f, 0.8839f),
            opaqueWidths = floatArrayOf(0.4107f, 0.5759f, 0.5759f, 0.5759f)
        )
        R.drawable.img_sheet_player_kick -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.0357f, 0.0357f, 0.0357f, 0.0357f),
            bottomLefts = floatArrayOf(-0.0536f, -0.0536f, -0.0580f, -0.0536f),
            bottomRights = floatArrayOf(0.0580f, 0.0580f, 0.0536f, 0.0580f),
            opaqueHeights = floatArrayOf(0.8839f, 0.8795f, 0.8795f, 0.8750f),
            opaqueWidths = floatArrayOf(0.4107f, 0.6205f, 0.6205f, 0.6250f)
        )
        R.drawable.img_sheet_player_wheelie -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.0312f, 0.0312f, 0.0312f, 0.0312f),
            bottomLefts = floatArrayOf(-0.0580f, -0.0536f, -0.0536f, -0.0536f),
            bottomRights = floatArrayOf(0.0491f, 0.0580f, 0.0580f, 0.0580f),
            opaqueHeights = floatArrayOf(0.8661f, 0.9286f, 0.9509f, 0.9375f),
            opaqueWidths = floatArrayOf(0.4062f, 0.4286f, 0.4241f, 0.4286f)
        )
        R.drawable.img_sheet_player_tuck -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.0312f, 0.0312f, 0.0312f, 0.0312f),
            bottomLefts = floatArrayOf(-0.0580f, -0.0536f, -0.0580f, -0.0580f),
            bottomRights = floatArrayOf(0.0536f, 0.0536f, 0.0536f, 0.0536f),
            opaqueHeights = floatArrayOf(0.8750f, 0.8348f, 0.7946f, 0.7812f),
            opaqueWidths = floatArrayOf(0.4107f, 0.4152f, 0.4107f, 0.4107f)
        )
        R.drawable.img_sheet_player_brake -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.0312f, 0.0312f, 0.0491f, 0.0312f),
            bottomLefts = floatArrayOf(-0.0536f, -0.0580f, -0.0536f, -0.0580f),
            bottomRights = floatArrayOf(0.0580f, 0.0536f, 0.0580f, 0.0580f),
            opaqueHeights = floatArrayOf(0.8795f, 0.8661f, 0.8616f, 0.8571f),
            opaqueWidths = floatArrayOf(0.4152f, 0.4107f, 0.4107f, 0.4152f)
        )
        R.drawable.img_sheet_player_jump -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.0402f, 0.0491f, 0.0402f, 0.0491f),
            bottomLefts = floatArrayOf(-0.0536f, -0.0536f, -0.0580f, -0.0536f),
            bottomRights = floatArrayOf(0.0580f, 0.0536f, 0.0580f, 0.0580f),
            opaqueHeights = floatArrayOf(0.9286f, 0.9330f, 0.8348f, 0.8616f),
            opaqueWidths = floatArrayOf(0.4286f, 0.4062f, 0.4241f, 0.4107f)
        )
        R.drawable.img_sheet_player_weapon_chain -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.0312f, 0.0312f, 0.0312f, 0.0312f),
            bottomLefts = floatArrayOf(-0.0536f, -0.0580f, -0.0580f, -0.0580f),
            bottomRights = floatArrayOf(0.0580f, 0.0580f, 0.0580f, 0.0580f),
            opaqueHeights = floatArrayOf(0.9375f, 0.9464f, 0.9464f, 0.9464f),
            opaqueWidths = floatArrayOf(0.5134f, 0.5893f, 0.6205f, 0.5179f)
        )
        R.drawable.img_sheet_player_weapon_crowbar -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.0312f, 0.0312f, 0.0312f, 0.0312f),
            bottomLefts = floatArrayOf(-0.0536f, -0.0580f, -0.0625f, -0.0580f),
            bottomRights = floatArrayOf(0.0536f, 0.0580f, 0.0536f, 0.0580f),
            opaqueHeights = floatArrayOf(0.9420f, 0.9464f, 0.9464f, 0.9464f),
            opaqueWidths = floatArrayOf(0.4330f, 0.6295f, 0.7098f, 0.4420f)
        )
        R.drawable.img_sheet_player_weapon_baton -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.0312f, 0.0312f, 0.0312f, 0.0312f),
            bottomLefts = floatArrayOf(-0.0580f, -0.0580f, -0.0759f, -0.0580f),
            bottomRights = floatArrayOf(0.0536f, 0.0580f, 0.0402f, 0.0580f),
            opaqueHeights = floatArrayOf(0.9420f, 0.9464f, 0.9464f, 0.9420f),
            opaqueWidths = floatArrayOf(0.4688f, 0.6295f, 0.7232f, 0.4375f)
        )
        R.drawable.img_sheet_bike_wreck_player -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.0402f, 0.1607f, 0.0402f, 0.0402f),
            bottomLefts = floatArrayOf(-0.3616f, -0.2143f, -0.2768f, -0.3348f),
            bottomRights = floatArrayOf(-0.2054f, -0.0625f, -0.0804f, 0.4107f),
            opaqueHeights = floatArrayOf(0.7143f, 0.6830f, 0.5982f, 0.4688f),
            opaqueWidths = floatArrayOf(0.7545f, 0.7902f, 0.8259f, 0.8839f)
        )
        R.drawable.img_sheet_rival_lean_blue -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.0357f, 0.0402f, 0.0357f, 0.0402f, 0.0357f, 0.0357f),
            bottomLefts = floatArrayOf(-0.0580f, -0.0893f, -0.1339f, -0.1830f, -0.2277f, -0.2723f),
            bottomRights = floatArrayOf(0.0536f, 0.0223f, -0.0223f, -0.0625f, -0.1161f, -0.1518f),
            opaqueHeights = floatArrayOf(0.8839f, 0.8705f, 0.8438f, 0.7857f, 0.7143f, 0.6652f),
            opaqueWidths = floatArrayOf(0.4107f, 0.4196f, 0.5000f, 0.5759f, 0.6339f, 0.7277f)
        )
        R.drawable.img_sheet_rival_lean_green -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.0357f, 0.0402f, 0.0357f, 0.0402f, 0.0357f, 0.0357f),
            bottomLefts = floatArrayOf(-0.0580f, -0.0893f, -0.1339f, -0.1830f, -0.2277f, -0.2723f),
            bottomRights = floatArrayOf(0.0536f, 0.0223f, -0.0223f, -0.0625f, -0.1161f, -0.1518f),
            opaqueHeights = floatArrayOf(0.8839f, 0.8705f, 0.8438f, 0.7857f, 0.7143f, 0.6652f),
            opaqueWidths = floatArrayOf(0.4107f, 0.4196f, 0.5000f, 0.5759f, 0.6339f, 0.7277f)
        )
        R.drawable.img_sheet_rival_lean_orange -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.0357f, 0.0402f, 0.0357f, 0.0402f, 0.0357f, 0.0357f),
            bottomLefts = floatArrayOf(-0.0580f, -0.0893f, -0.1339f, -0.1830f, -0.2277f, -0.2723f),
            bottomRights = floatArrayOf(0.0536f, 0.0223f, -0.0223f, -0.0625f, -0.1161f, -0.1518f),
            opaqueHeights = floatArrayOf(0.8839f, 0.8705f, 0.8438f, 0.7857f, 0.7143f, 0.6652f),
            opaqueWidths = floatArrayOf(0.4107f, 0.4196f, 0.5000f, 0.5759f, 0.6339f, 0.7277f)
        )
        R.drawable.img_sheet_rival_lean_purple -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.0357f, 0.0402f, 0.0357f, 0.0402f, 0.0357f, 0.0357f),
            bottomLefts = floatArrayOf(-0.0580f, -0.0893f, -0.1339f, -0.1830f, -0.2277f, -0.2723f),
            bottomRights = floatArrayOf(0.0536f, 0.0223f, -0.0223f, -0.0625f, -0.1161f, -0.1518f),
            opaqueHeights = floatArrayOf(0.8839f, 0.8705f, 0.8438f, 0.7857f, 0.7143f, 0.6652f),
            opaqueWidths = floatArrayOf(0.4107f, 0.4196f, 0.5000f, 0.5759f, 0.6339f, 0.7277f)
        )
        R.drawable.img_sheet_rival_punch_blue -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.0357f, 0.0357f, 0.0357f, 0.0357f),
            bottomLefts = floatArrayOf(-0.0536f, -0.0536f, -0.0580f, -0.0536f),
            bottomRights = floatArrayOf(0.0580f, 0.0580f, 0.0536f, 0.0580f),
            opaqueHeights = floatArrayOf(0.8839f, 0.8839f, 0.8839f, 0.8839f),
            opaqueWidths = floatArrayOf(0.4107f, 0.5759f, 0.5759f, 0.5759f)
        )
        R.drawable.img_sheet_rival_punch_green -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.0357f, 0.0357f, 0.0357f, 0.0357f),
            bottomLefts = floatArrayOf(-0.0536f, -0.0536f, -0.0580f, -0.0536f),
            bottomRights = floatArrayOf(0.0580f, 0.0580f, 0.0536f, 0.0580f),
            opaqueHeights = floatArrayOf(0.8839f, 0.8839f, 0.8839f, 0.8839f),
            opaqueWidths = floatArrayOf(0.4107f, 0.5759f, 0.5759f, 0.5759f)
        )
        R.drawable.img_sheet_rival_punch_orange -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.0357f, 0.0357f, 0.0357f, 0.0357f),
            bottomLefts = floatArrayOf(-0.0536f, -0.0536f, -0.0580f, -0.0536f),
            bottomRights = floatArrayOf(0.0580f, 0.0580f, 0.0536f, 0.0580f),
            opaqueHeights = floatArrayOf(0.8839f, 0.8839f, 0.8839f, 0.8839f),
            opaqueWidths = floatArrayOf(0.4107f, 0.5759f, 0.5759f, 0.5759f)
        )
        R.drawable.img_sheet_rival_punch_purple -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.0357f, 0.0357f, 0.0357f, 0.0357f),
            bottomLefts = floatArrayOf(-0.0536f, -0.0536f, -0.0580f, -0.0536f),
            bottomRights = floatArrayOf(0.0580f, 0.0580f, 0.0536f, 0.0580f),
            opaqueHeights = floatArrayOf(0.8839f, 0.8839f, 0.8839f, 0.8839f),
            opaqueWidths = floatArrayOf(0.4107f, 0.5759f, 0.5759f, 0.5759f)
        )
        R.drawable.img_sheet_rival_kick_blue -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.0357f, 0.0357f, 0.0357f, 0.0357f),
            bottomLefts = floatArrayOf(-0.0536f, -0.0536f, -0.0580f, -0.0536f),
            bottomRights = floatArrayOf(0.0580f, 0.0580f, 0.0536f, 0.0580f),
            opaqueHeights = floatArrayOf(0.8839f, 0.8795f, 0.8795f, 0.8750f),
            opaqueWidths = floatArrayOf(0.4107f, 0.6205f, 0.6205f, 0.6250f)
        )
        R.drawable.img_sheet_rival_kick_green -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.0357f, 0.0357f, 0.0357f, 0.0357f),
            bottomLefts = floatArrayOf(-0.0536f, -0.0536f, -0.0580f, -0.0536f),
            bottomRights = floatArrayOf(0.0580f, 0.0580f, 0.0536f, 0.0580f),
            opaqueHeights = floatArrayOf(0.8839f, 0.8795f, 0.8795f, 0.8750f),
            opaqueWidths = floatArrayOf(0.4107f, 0.6205f, 0.6205f, 0.6250f)
        )
        R.drawable.img_sheet_rival_kick_orange -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.0357f, 0.0357f, 0.0357f, 0.0357f),
            bottomLefts = floatArrayOf(-0.0536f, -0.0536f, -0.0580f, -0.0536f),
            bottomRights = floatArrayOf(0.0580f, 0.0580f, 0.0536f, 0.0580f),
            opaqueHeights = floatArrayOf(0.8839f, 0.8795f, 0.8795f, 0.8750f),
            opaqueWidths = floatArrayOf(0.4107f, 0.6205f, 0.6205f, 0.6250f)
        )
        R.drawable.img_sheet_rival_kick_purple -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.0357f, 0.0357f, 0.0357f, 0.0357f),
            bottomLefts = floatArrayOf(-0.0536f, -0.0536f, -0.0580f, -0.0536f),
            bottomRights = floatArrayOf(0.0580f, 0.0580f, 0.0536f, 0.0580f),
            opaqueHeights = floatArrayOf(0.8839f, 0.8795f, 0.8795f, 0.8750f),
            opaqueWidths = floatArrayOf(0.4107f, 0.6205f, 0.6205f, 0.6250f)
        )
        R.drawable.img_sheet_rider_hit_player -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.0357f, 0.0357f, 0.0357f),
            bottomLefts = floatArrayOf(-0.0536f, -0.0580f, -0.0536f),
            bottomRights = floatArrayOf(0.0580f, 0.0536f, 0.0580f),
            opaqueHeights = floatArrayOf(0.8616f, 0.8527f, 0.8705f),
            opaqueWidths = floatArrayOf(0.4955f, 0.4777f, 0.5134f)
        )
        R.drawable.img_sheet_rider_hit_blue -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.0357f, 0.0357f, 0.0357f),
            bottomLefts = floatArrayOf(-0.0536f, -0.0580f, -0.0536f),
            bottomRights = floatArrayOf(0.0580f, 0.0536f, 0.0580f),
            opaqueHeights = floatArrayOf(0.8616f, 0.8527f, 0.8705f),
            opaqueWidths = floatArrayOf(0.4955f, 0.4777f, 0.5134f)
        )
        R.drawable.img_sheet_rider_hit_green -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.0357f, 0.0357f, 0.0357f),
            bottomLefts = floatArrayOf(-0.0536f, -0.0580f, -0.0536f),
            bottomRights = floatArrayOf(0.0580f, 0.0536f, 0.0580f),
            opaqueHeights = floatArrayOf(0.8616f, 0.8527f, 0.8705f),
            opaqueWidths = floatArrayOf(0.4955f, 0.4777f, 0.5134f)
        )
        R.drawable.img_sheet_rider_hit_orange -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.0357f, 0.0357f, 0.0357f),
            bottomLefts = floatArrayOf(-0.0536f, -0.0580f, -0.0536f),
            bottomRights = floatArrayOf(0.0580f, 0.0536f, 0.0580f),
            opaqueHeights = floatArrayOf(0.8616f, 0.8527f, 0.8705f),
            opaqueWidths = floatArrayOf(0.4955f, 0.4777f, 0.5134f)
        )
        R.drawable.img_sheet_rider_hit_purple -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.0357f, 0.0357f, 0.0357f),
            bottomLefts = floatArrayOf(-0.0536f, -0.0580f, -0.0536f),
            bottomRights = floatArrayOf(0.0580f, 0.0536f, 0.0580f),
            opaqueHeights = floatArrayOf(0.8616f, 0.8527f, 0.8705f),
            opaqueWidths = floatArrayOf(0.4955f, 0.4777f, 0.5134f)
        )
        R.drawable.img_sprite_bike_wreck_player -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.1116f),
            bottomLefts = floatArrayOf(-0.1920f),
            bottomRights = floatArrayOf(0.0000f),
            opaqueHeights = floatArrayOf(0.6384f),
            opaqueWidths = floatArrayOf(0.5982f)
        )
        R.drawable.img_sprite_bike_wreck_blue -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.1116f),
            bottomLefts = floatArrayOf(-0.1920f),
            bottomRights = floatArrayOf(0.0000f),
            opaqueHeights = floatArrayOf(0.6384f),
            opaqueWidths = floatArrayOf(0.5982f)
        )
        R.drawable.img_sprite_bike_wreck_green -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.1116f),
            bottomLefts = floatArrayOf(-0.1920f),
            bottomRights = floatArrayOf(0.0000f),
            opaqueHeights = floatArrayOf(0.6384f),
            opaqueWidths = floatArrayOf(0.5982f)
        )
        R.drawable.img_sprite_bike_wreck_orange -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.1116f),
            bottomLefts = floatArrayOf(-0.1920f),
            bottomRights = floatArrayOf(0.0000f),
            opaqueHeights = floatArrayOf(0.6384f),
            opaqueWidths = floatArrayOf(0.5982f)
        )
        R.drawable.img_sprite_bike_wreck_purple -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.1116f),
            bottomLefts = floatArrayOf(-0.1920f),
            bottomRights = floatArrayOf(0.0000f),
            opaqueHeights = floatArrayOf(0.6384f),
            opaqueWidths = floatArrayOf(0.5982f)
        )
        R.drawable.img_sheet_rider_tumble_player -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.2321f, 0.2188f, 0.2455f, 0.1786f, 0.1920f),
            bottomLefts = floatArrayOf(0.0089f, -0.1920f, -0.1786f, -0.0357f, -0.1607f),
            bottomRights = floatArrayOf(0.2009f, 0.2188f, -0.1161f, 0.0491f, -0.1161f),
            opaqueHeights = floatArrayOf(0.5357f, 0.5625f, 0.4955f, 0.6295f, 0.6161f),
            opaqueWidths = floatArrayOf(0.6250f, 0.4464f, 0.5938f, 0.5804f, 0.6295f)
        )
        R.drawable.img_sheet_rider_tumble_blue -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.2321f, 0.2188f, 0.2455f, 0.1786f, 0.1920f),
            bottomLefts = floatArrayOf(0.0089f, -0.1920f, -0.1786f, -0.0357f, -0.1607f),
            bottomRights = floatArrayOf(0.2009f, 0.2188f, -0.1161f, 0.0491f, -0.1161f),
            opaqueHeights = floatArrayOf(0.5357f, 0.5625f, 0.4955f, 0.6295f, 0.6161f),
            opaqueWidths = floatArrayOf(0.6250f, 0.4464f, 0.5938f, 0.5804f, 0.6295f)
        )
        R.drawable.img_sheet_rider_tumble_green -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.2321f, 0.2188f, 0.2455f, 0.1786f, 0.1920f),
            bottomLefts = floatArrayOf(0.0089f, -0.1920f, -0.1786f, -0.0357f, -0.1607f),
            bottomRights = floatArrayOf(0.2009f, 0.2188f, -0.1161f, 0.0491f, -0.1161f),
            opaqueHeights = floatArrayOf(0.5357f, 0.5625f, 0.4955f, 0.6295f, 0.6161f),
            opaqueWidths = floatArrayOf(0.6250f, 0.4464f, 0.5938f, 0.5804f, 0.6295f)
        )
        R.drawable.img_sheet_rider_tumble_orange -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.2321f, 0.2188f, 0.2455f, 0.1786f, 0.1920f),
            bottomLefts = floatArrayOf(0.0089f, -0.1920f, -0.1786f, -0.0357f, -0.1607f),
            bottomRights = floatArrayOf(0.2009f, 0.2188f, -0.1161f, 0.0491f, -0.1161f),
            opaqueHeights = floatArrayOf(0.5357f, 0.5625f, 0.4955f, 0.6295f, 0.6161f),
            opaqueWidths = floatArrayOf(0.6250f, 0.4464f, 0.5938f, 0.5804f, 0.6295f)
        )
        R.drawable.img_sheet_rider_tumble_purple -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.2321f, 0.2188f, 0.2455f, 0.1786f, 0.1920f),
            bottomLefts = floatArrayOf(0.0089f, -0.1920f, -0.1786f, -0.0357f, -0.1607f),
            bottomRights = floatArrayOf(0.2009f, 0.2188f, -0.1161f, 0.0491f, -0.1161f),
            opaqueHeights = floatArrayOf(0.5357f, 0.5625f, 0.4955f, 0.6295f, 0.6161f),
            opaqueWidths = floatArrayOf(0.6250f, 0.4464f, 0.5938f, 0.5804f, 0.6295f)
        )
        R.drawable.img_sheet_rider_remount_player -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.0402f, 0.0357f, 0.0357f, 0.0357f),
            bottomLefts = floatArrayOf(0.1562f, 0.1429f, -0.0580f, -0.0580f),
            bottomRights = floatArrayOf(0.2723f, 0.2545f, 0.0536f, 0.0536f),
            opaqueHeights = floatArrayOf(0.8393f, 0.8705f, 0.8884f, 0.8839f),
            opaqueWidths = floatArrayOf(0.6116f, 0.6250f, 0.5134f, 0.4107f)
        )
        R.drawable.img_sheet_rider_remount_blue -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.0402f, 0.0357f, 0.0357f, 0.0357f),
            bottomLefts = floatArrayOf(0.1562f, 0.1429f, -0.0580f, -0.0580f),
            bottomRights = floatArrayOf(0.2723f, 0.2545f, 0.0536f, 0.0536f),
            opaqueHeights = floatArrayOf(0.8393f, 0.8705f, 0.8884f, 0.8839f),
            opaqueWidths = floatArrayOf(0.6116f, 0.6250f, 0.5134f, 0.4107f)
        )
        R.drawable.img_sheet_rider_remount_green -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.0402f, 0.0357f, 0.0357f, 0.0357f),
            bottomLefts = floatArrayOf(0.1562f, 0.1429f, -0.0580f, -0.0580f),
            bottomRights = floatArrayOf(0.2723f, 0.2545f, 0.0536f, 0.0536f),
            opaqueHeights = floatArrayOf(0.8393f, 0.8705f, 0.8884f, 0.8839f),
            opaqueWidths = floatArrayOf(0.6116f, 0.6250f, 0.5134f, 0.4107f)
        )
        R.drawable.img_sheet_rider_remount_orange -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.0402f, 0.0357f, 0.0357f, 0.0357f),
            bottomLefts = floatArrayOf(0.1562f, 0.1429f, -0.0580f, -0.0580f),
            bottomRights = floatArrayOf(0.2723f, 0.2545f, 0.0536f, 0.0536f),
            opaqueHeights = floatArrayOf(0.8393f, 0.8705f, 0.8884f, 0.8839f),
            opaqueWidths = floatArrayOf(0.6116f, 0.6250f, 0.5134f, 0.4107f)
        )
        R.drawable.img_sheet_rider_remount_purple -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.0402f, 0.0357f, 0.0357f, 0.0357f),
            bottomLefts = floatArrayOf(0.1562f, 0.1429f, -0.0580f, -0.0580f),
            bottomRights = floatArrayOf(0.2723f, 0.2545f, 0.0536f, 0.0536f),
            opaqueHeights = floatArrayOf(0.8393f, 0.8705f, 0.8884f, 0.8839f),
            opaqueWidths = floatArrayOf(0.6116f, 0.6250f, 0.5134f, 0.4107f)
        )
        R.drawable.img_sheet_rider_run_player -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.0312f, 0.0491f, 0.0402f, 0.0312f, 0.0491f, 0.0402f),
            bottomLefts = floatArrayOf(-0.0625f, -0.0938f, 0.0223f, 0.0000f, 0.0268f, -0.0848f),
            bottomRights = floatArrayOf(0.0000f, -0.0268f, 0.0848f, 0.0625f, 0.0938f, -0.0223f),
            opaqueHeights = floatArrayOf(0.8482f, 0.8438f, 0.8482f, 0.8482f, 0.8438f, 0.8482f),
            opaqueWidths = floatArrayOf(0.3929f, 0.3884f, 0.3884f, 0.3929f, 0.3884f, 0.3884f)
        )
        R.drawable.img_sheet_rider_run_blue -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.0312f, 0.0491f, 0.0402f, 0.0312f, 0.0491f, 0.0402f),
            bottomLefts = floatArrayOf(-0.0625f, -0.0938f, 0.0223f, 0.0000f, 0.0268f, -0.0848f),
            bottomRights = floatArrayOf(0.0000f, -0.0268f, 0.0848f, 0.0625f, 0.0938f, -0.0223f),
            opaqueHeights = floatArrayOf(0.8482f, 0.8438f, 0.8482f, 0.8482f, 0.8438f, 0.8482f),
            opaqueWidths = floatArrayOf(0.3929f, 0.3884f, 0.3884f, 0.3929f, 0.3884f, 0.3884f)
        )
        R.drawable.img_sheet_rider_run_green -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.0312f, 0.0491f, 0.0402f, 0.0312f, 0.0491f, 0.0402f),
            bottomLefts = floatArrayOf(-0.0625f, -0.0938f, 0.0223f, 0.0000f, 0.0268f, -0.0848f),
            bottomRights = floatArrayOf(0.0000f, -0.0268f, 0.0848f, 0.0625f, 0.0938f, -0.0223f),
            opaqueHeights = floatArrayOf(0.8482f, 0.8438f, 0.8482f, 0.8482f, 0.8438f, 0.8482f),
            opaqueWidths = floatArrayOf(0.3929f, 0.3884f, 0.3884f, 0.3929f, 0.3884f, 0.3884f)
        )
        R.drawable.img_sheet_rider_run_orange -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.0312f, 0.0491f, 0.0402f, 0.0312f, 0.0491f, 0.0402f),
            bottomLefts = floatArrayOf(-0.0625f, -0.0938f, 0.0223f, 0.0000f, 0.0268f, -0.0848f),
            bottomRights = floatArrayOf(0.0000f, -0.0268f, 0.0848f, 0.0625f, 0.0938f, -0.0223f),
            opaqueHeights = floatArrayOf(0.8482f, 0.8438f, 0.8482f, 0.8482f, 0.8438f, 0.8482f),
            opaqueWidths = floatArrayOf(0.3929f, 0.3884f, 0.3884f, 0.3929f, 0.3884f, 0.3884f)
        )
        R.drawable.img_sheet_rider_run_purple -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.0312f, 0.0491f, 0.0402f, 0.0312f, 0.0491f, 0.0402f),
            bottomLefts = floatArrayOf(-0.0625f, -0.0938f, 0.0223f, 0.0000f, 0.0268f, -0.0848f),
            bottomRights = floatArrayOf(0.0000f, -0.0268f, 0.0848f, 0.0625f, 0.0938f, -0.0223f),
            opaqueHeights = floatArrayOf(0.8482f, 0.8438f, 0.8482f, 0.8482f, 0.8438f, 0.8482f),
            opaqueWidths = floatArrayOf(0.3929f, 0.3884f, 0.3884f, 0.3929f, 0.3884f, 0.3884f)
        )
        R.drawable.img_sheet_rider_run_back_player -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.0357f, 0.0536f, 0.0446f, 0.0357f, 0.0536f, 0.0446f),
            bottomLefts = floatArrayOf(0.0089f, -0.0089f, -0.0536f, -0.0670f, -0.0446f, 0.0000f),
            bottomRights = floatArrayOf(0.0670f, 0.0446f, 0.0000f, -0.0089f, 0.0089f, 0.0536f),
            opaqueHeights = floatArrayOf(0.8482f, 0.8482f, 0.8482f, 0.8482f, 0.8482f, 0.8482f),
            opaqueWidths = floatArrayOf(0.4375f, 0.4375f, 0.4375f, 0.4375f, 0.4375f, 0.4375f)
        )
        R.drawable.img_sheet_rider_run_back_blue -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.0357f, 0.0536f, 0.0446f, 0.0357f, 0.0536f, 0.0446f),
            bottomLefts = floatArrayOf(0.0089f, -0.0089f, -0.0536f, -0.0670f, -0.0446f, 0.0000f),
            bottomRights = floatArrayOf(0.0670f, 0.0446f, 0.0000f, -0.0089f, 0.0089f, 0.0536f),
            opaqueHeights = floatArrayOf(0.8482f, 0.8482f, 0.8482f, 0.8482f, 0.8482f, 0.8482f),
            opaqueWidths = floatArrayOf(0.4375f, 0.4375f, 0.4375f, 0.4375f, 0.4375f, 0.4375f)
        )
        R.drawable.img_sheet_rider_run_back_green -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.0357f, 0.0536f, 0.0446f, 0.0357f, 0.0536f, 0.0446f),
            bottomLefts = floatArrayOf(0.0089f, -0.0089f, -0.0536f, -0.0670f, -0.0446f, 0.0000f),
            bottomRights = floatArrayOf(0.0670f, 0.0446f, 0.0000f, -0.0089f, 0.0089f, 0.0536f),
            opaqueHeights = floatArrayOf(0.8482f, 0.8482f, 0.8482f, 0.8482f, 0.8482f, 0.8482f),
            opaqueWidths = floatArrayOf(0.4375f, 0.4375f, 0.4375f, 0.4375f, 0.4375f, 0.4375f)
        )
        R.drawable.img_sheet_rider_run_back_orange -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.0357f, 0.0536f, 0.0446f, 0.0357f, 0.0536f, 0.0446f),
            bottomLefts = floatArrayOf(0.0089f, -0.0089f, -0.0536f, -0.0670f, -0.0446f, 0.0000f),
            bottomRights = floatArrayOf(0.0670f, 0.0446f, 0.0000f, -0.0089f, 0.0089f, 0.0536f),
            opaqueHeights = floatArrayOf(0.8482f, 0.8482f, 0.8482f, 0.8482f, 0.8482f, 0.8482f),
            opaqueWidths = floatArrayOf(0.4375f, 0.4375f, 0.4375f, 0.4375f, 0.4375f, 0.4375f)
        )
        R.drawable.img_sheet_rider_run_back_purple -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.0357f, 0.0536f, 0.0446f, 0.0357f, 0.0536f, 0.0446f),
            bottomLefts = floatArrayOf(0.0089f, -0.0089f, -0.0536f, -0.0670f, -0.0446f, 0.0000f),
            bottomRights = floatArrayOf(0.0670f, 0.0446f, 0.0000f, -0.0089f, 0.0089f, 0.0536f),
            opaqueHeights = floatArrayOf(0.8482f, 0.8482f, 0.8482f, 0.8482f, 0.8482f, 0.8482f),
            opaqueWidths = floatArrayOf(0.4375f, 0.4375f, 0.4375f, 0.4375f, 0.4375f, 0.4375f)
        )
        R.drawable.img_sheet_rider_turn_slow_player -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.0357f, 0.0357f, 0.0357f),
            bottomLefts = floatArrayOf(-0.1295f, -0.1473f, -0.2143f),
            bottomRights = floatArrayOf(-0.0134f, -0.0312f, 0.2277f),
            opaqueHeights = floatArrayOf(0.8438f, 0.8214f, 0.7902f),
            opaqueWidths = floatArrayOf(0.5045f, 0.5268f, 0.5536f)
        )
        R.drawable.img_sheet_rider_turn_slow_blue -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.0357f, 0.0357f, 0.0357f),
            bottomLefts = floatArrayOf(-0.1295f, -0.1473f, -0.2143f),
            bottomRights = floatArrayOf(-0.0134f, -0.0312f, 0.2277f),
            opaqueHeights = floatArrayOf(0.8438f, 0.8214f, 0.7902f),
            opaqueWidths = floatArrayOf(0.5045f, 0.5268f, 0.5536f)
        )
        R.drawable.img_sheet_rider_turn_slow_green -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.0357f, 0.0357f, 0.0357f),
            bottomLefts = floatArrayOf(-0.1295f, -0.1473f, -0.2143f),
            bottomRights = floatArrayOf(-0.0134f, -0.0312f, 0.2277f),
            opaqueHeights = floatArrayOf(0.8438f, 0.8214f, 0.7902f),
            opaqueWidths = floatArrayOf(0.5045f, 0.5268f, 0.5536f)
        )
        R.drawable.img_sheet_rider_turn_slow_orange -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.0357f, 0.0357f, 0.0357f),
            bottomLefts = floatArrayOf(-0.1295f, -0.1473f, -0.2143f),
            bottomRights = floatArrayOf(-0.0134f, -0.0312f, 0.2277f),
            opaqueHeights = floatArrayOf(0.8438f, 0.8214f, 0.7902f),
            opaqueWidths = floatArrayOf(0.5045f, 0.5268f, 0.5536f)
        )
        R.drawable.img_sheet_rider_turn_slow_purple -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.0357f, 0.0357f, 0.0357f),
            bottomLefts = floatArrayOf(-0.1295f, -0.1473f, -0.2143f),
            bottomRights = floatArrayOf(-0.0134f, -0.0312f, 0.2277f),
            opaqueHeights = floatArrayOf(0.8438f, 0.8214f, 0.7902f),
            opaqueWidths = floatArrayOf(0.5045f, 0.5268f, 0.5536f)
        )
        R.drawable.img_sheet_rider_victory -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.0357f, 0.0357f, 0.0357f, 0.0357f),
            bottomLefts = floatArrayOf(-0.0580f, -0.0536f, -0.0580f, -0.0536f),
            bottomRights = floatArrayOf(0.0536f, 0.0580f, 0.0536f, 0.0580f),
            opaqueHeights = floatArrayOf(0.8839f, 0.9196f, 0.9107f, 0.9062f),
            opaqueWidths = floatArrayOf(0.4107f, 0.4107f, 0.4152f, 0.4152f)
        )
        R.drawable.img_sheet_rival_victory_blue -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.0357f, 0.0357f, 0.0357f, 0.0357f),
            bottomLefts = floatArrayOf(-0.0580f, -0.0536f, -0.0580f, -0.0536f),
            bottomRights = floatArrayOf(0.0536f, 0.0580f, 0.0536f, 0.0580f),
            opaqueHeights = floatArrayOf(0.8839f, 0.9196f, 0.9107f, 0.9062f),
            opaqueWidths = floatArrayOf(0.4107f, 0.4107f, 0.4152f, 0.4152f)
        )
        R.drawable.img_sheet_rival_victory_green -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.0357f, 0.0357f, 0.0357f, 0.0357f),
            bottomLefts = floatArrayOf(-0.0580f, -0.0536f, -0.0580f, -0.0536f),
            bottomRights = floatArrayOf(0.0536f, 0.0580f, 0.0536f, 0.0580f),
            opaqueHeights = floatArrayOf(0.8839f, 0.9196f, 0.9107f, 0.9062f),
            opaqueWidths = floatArrayOf(0.4107f, 0.4107f, 0.4152f, 0.4152f)
        )
        R.drawable.img_sheet_rival_victory_orange -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.0357f, 0.0357f, 0.0357f, 0.0357f),
            bottomLefts = floatArrayOf(-0.0580f, -0.0536f, -0.0580f, -0.0536f),
            bottomRights = floatArrayOf(0.0536f, 0.0580f, 0.0536f, 0.0580f),
            opaqueHeights = floatArrayOf(0.8839f, 0.9196f, 0.9107f, 0.9062f),
            opaqueWidths = floatArrayOf(0.4107f, 0.4107f, 0.4152f, 0.4152f)
        )
        R.drawable.img_sheet_rival_victory_purple -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.0357f, 0.0357f, 0.0357f, 0.0357f),
            bottomLefts = floatArrayOf(-0.0580f, -0.0536f, -0.0580f, -0.0536f),
            bottomRights = floatArrayOf(0.0536f, 0.0580f, 0.0536f, 0.0580f),
            opaqueHeights = floatArrayOf(0.8839f, 0.9196f, 0.9107f, 0.9062f),
            opaqueWidths = floatArrayOf(0.4107f, 0.4107f, 0.4152f, 0.4152f)
        )
        R.drawable.img_sheet_water_splash -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.0781f, 0.0625f, 0.0833f, 0.0625f),
            bottomLefts = floatArrayOf(-0.0833f, -0.1354f, -0.2344f, -0.4323f),
            bottomRights = floatArrayOf(0.0781f, 0.1250f, 0.2604f, 0.1719f),
            opaqueHeights = floatArrayOf(0.3438f, 0.6510f, 0.6823f, 0.5521f),
            opaqueWidths = floatArrayOf(0.4115f, 0.5312f, 0.7344f, 0.8229f)
        )
        R.drawable.img_sheet_spectator_cheer -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.0508f, 0.0898f, 0.0508f, 0.0469f),
            bottomLefts = floatArrayOf(-0.2617f, -0.2539f, -0.2617f, -0.2734f),
            bottomRights = floatArrayOf(-0.1523f, -0.0664f, -0.1523f, -0.1602f),
            opaqueHeights = floatArrayOf(0.7852f, 0.7656f, 0.8906f, 0.8164f),
            opaqueWidths = floatArrayOf(0.5508f, 0.5547f, 0.6016f, 0.5781f)
        )
        R.drawable.img_sheet_spectator_v1 -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.1042f, 0.1927f),
            bottomLefts = floatArrayOf(-0.0521f, -0.0573f),
            bottomRights = floatArrayOf(0.0833f, 0.0833f),
            opaqueHeights = floatArrayOf(0.7292f, 0.7552f),
            opaqueWidths = floatArrayOf(0.2448f, 0.2552f)
        )
        R.drawable.img_sheet_spectator_v2 -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.1042f, 0.1146f),
            bottomLefts = floatArrayOf(-0.0521f, -0.0521f),
            bottomRights = floatArrayOf(0.0833f, 0.0833f),
            opaqueHeights = floatArrayOf(0.7240f, 0.8125f),
            opaqueWidths = floatArrayOf(0.2292f, 0.2188f)
        )
        R.drawable.img_sheet_spectator_v3 -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.1042f, 0.1042f),
            bottomLefts = floatArrayOf(-0.0417f, -0.0417f),
            bottomRights = floatArrayOf(0.0833f, 0.0833f),
            opaqueHeights = floatArrayOf(0.8125f, 0.8646f),
            opaqueWidths = floatArrayOf(0.3333f, 0.2865f)
        )
        R.drawable.img_sheet_spectator_v4 -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.1250f, 0.1250f),
            bottomLefts = floatArrayOf(-0.1406f, -0.1406f),
            bottomRights = floatArrayOf(-0.0573f, -0.0573f),
            opaqueHeights = floatArrayOf(0.7188f, 0.7240f),
            opaqueWidths = floatArrayOf(0.3646f, 0.3750f)
        )
        R.drawable.img_sheet_spectator_v5 -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.1198f, 0.1198f),
            bottomLefts = floatArrayOf(-0.1094f, -0.1094f),
            bottomRights = floatArrayOf(0.1094f, 0.1094f),
            opaqueHeights = floatArrayOf(0.7031f, 0.6927f),
            opaqueWidths = floatArrayOf(0.3281f, 0.3906f)
        )
        R.drawable.img_sheet_marshal_wave -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.1250f, 0.1302f, 0.1250f, 0.1198f),
            bottomLefts = floatArrayOf(-0.1562f, -0.1562f, -0.1562f, -0.1562f),
            bottomRights = floatArrayOf(-0.0052f, -0.0052f, -0.0052f, -0.0052f),
            opaqueHeights = floatArrayOf(0.8281f, 0.7500f, 0.7292f, 0.7812f),
            opaqueWidths = floatArrayOf(0.4688f, 0.5625f, 0.4479f, 0.3438f)
        )
        R.drawable.img_sheet_car_sedan_rear -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.0952f, 0.0893f, 0.0893f, 0.0833f, 0.0893f, 0.0893f),
            bottomLefts = floatArrayOf(-0.2009f, -0.2411f, -0.2812f, -0.2054f, -0.2232f, -0.2277f),
            bottomRights = floatArrayOf(0.1607f, 0.1161f, 0.0714f, 0.0179f, -0.0223f, -0.0759f),
            opaqueHeights = floatArrayOf(0.6012f, 0.6071f, 0.6071f, 0.6131f, 0.6131f, 0.6131f),
            opaqueWidths = floatArrayOf(0.4152f, 0.4509f, 0.5045f, 0.5804f, 0.6429f, 0.7054f)
        )
        R.drawable.img_sheet_car_sedan_front -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.1012f, 0.0952f, 0.0893f, 0.0893f, 0.0952f, 0.1012f),
            bottomLefts = floatArrayOf(-0.2054f, -0.2366f, -0.2545f, -0.2366f, -0.2455f, -0.2634f),
            bottomRights = floatArrayOf(0.1607f, 0.1161f, 0.0670f, 0.0223f, -0.0223f, -0.0625f),
            opaqueHeights = floatArrayOf(0.6250f, 0.6310f, 0.6369f, 0.6369f, 0.6310f, 0.6250f),
            opaqueWidths = floatArrayOf(0.4196f, 0.4420f, 0.4911f, 0.5670f, 0.6384f, 0.7009f)
        )
        R.drawable.img_sheet_car_sports_rear -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.0893f, 0.0833f, 0.0774f, 0.0714f, 0.0714f, 0.0774f),
            bottomLefts = floatArrayOf(-0.2188f, -0.2545f, -0.2500f, -0.1964f, -0.1964f, -0.2143f),
            bottomRights = floatArrayOf(0.1875f, 0.1384f, 0.0893f, 0.0357f, -0.0134f, -0.0580f),
            opaqueHeights = floatArrayOf(0.5476f, 0.5536f, 0.5595f, 0.5655f, 0.5714f, 0.5655f),
            opaqueWidths = floatArrayOf(0.4598f, 0.4732f, 0.5268f, 0.5982f, 0.6607f, 0.7232f)
        )
        R.drawable.img_sheet_car_sports_front -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.0833f, 0.0774f, 0.0714f, 0.0655f, 0.0655f, 0.0714f),
            bottomLefts = floatArrayOf(-0.2098f, -0.2589f, -0.2500f, -0.1830f, -0.1830f, -0.2143f),
            bottomRights = floatArrayOf(0.1964f, 0.1429f, 0.0848f, 0.0312f, -0.0223f, -0.0759f),
            opaqueHeights = floatArrayOf(0.6310f, 0.6429f, 0.6488f, 0.6607f, 0.6548f, 0.6488f),
            opaqueWidths = floatArrayOf(0.4330f, 0.4598f, 0.5223f, 0.5938f, 0.6607f, 0.7188f)
        )
        R.drawable.img_sheet_car_suv_rear -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.1131f, 0.1071f, 0.1012f, 0.0952f, 0.0952f, 0.1012f),
            bottomLefts = floatArrayOf(-0.2321f, -0.2768f, -0.2634f, -0.1875f, -0.1875f, -0.2188f),
            bottomRights = floatArrayOf(0.1875f, 0.1429f, 0.1116f, 0.0670f, 0.0179f, -0.0223f),
            opaqueHeights = floatArrayOf(0.7024f, 0.7083f, 0.7143f, 0.7202f, 0.7202f, 0.7202f),
            opaqueWidths = floatArrayOf(0.4554f, 0.4821f, 0.5402f, 0.6027f, 0.6652f, 0.7277f)
        )
        R.drawable.img_sheet_car_suv_front -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.1071f, 0.1012f, 0.0952f, 0.0952f, 0.0952f, 0.1012f),
            bottomLefts = floatArrayOf(-0.2277f, -0.2723f, -0.2411f, -0.2188f, -0.2098f, -0.2321f),
            bottomRights = floatArrayOf(0.1830f, 0.1384f, 0.0893f, 0.0670f, 0.0179f, -0.0223f),
            opaqueHeights = floatArrayOf(0.7560f, 0.7619f, 0.7679f, 0.7679f, 0.7679f, 0.7560f),
            opaqueWidths = floatArrayOf(0.4554f, 0.4777f, 0.5402f, 0.6027f, 0.6696f, 0.7321f)
        )
        R.drawable.img_sheet_car_truck_rear -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.1548f, 0.1488f, 0.1488f, 0.1488f, 0.1488f, 0.1548f),
            bottomLefts = floatArrayOf(-0.1830f, -0.2143f, -0.2366f, -0.2188f, -0.1696f, -0.1920f),
            bottomRights = floatArrayOf(0.1607f, 0.1205f, 0.1027f, 0.0804f, 0.0580f, 0.0402f),
            opaqueHeights = floatArrayOf(0.7024f, 0.7083f, 0.7143f, 0.7143f, 0.7143f, 0.7083f),
            opaqueWidths = floatArrayOf(0.3750f, 0.4107f, 0.4866f, 0.5536f, 0.6116f, 0.6607f)
        )
        R.drawable.img_sheet_car_truck_front -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.1250f, 0.1190f, 0.1190f, 0.1190f, 0.1250f, 0.1310f),
            bottomLefts = floatArrayOf(-0.1741f, -0.2054f, -0.2277f, -0.2188f, -0.0804f, -0.1161f),
            bottomRights = floatArrayOf(0.1473f, 0.1205f, 0.0893f, 0.0625f, 0.0312f, 0.0000f),
            opaqueHeights = floatArrayOf(0.7798f, 0.7917f, 0.7917f, 0.7917f, 0.7857f, 0.7738f),
            opaqueWidths = floatArrayOf(0.4018f, 0.4018f, 0.4732f, 0.5357f, 0.5893f, 0.6384f)
        )
        R.drawable.img_sheet_car_pickup_rear -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.0893f, 0.0833f, 0.0714f, 0.0714f, 0.0714f, 0.0774f),
            bottomLefts = floatArrayOf(-0.2321f, -0.2723f, -0.2411f, -0.2054f, -0.2098f, -0.2366f),
            bottomRights = floatArrayOf(0.1875f, 0.1339f, 0.0759f, 0.0223f, -0.0357f, -0.0938f),
            opaqueHeights = floatArrayOf(0.7143f, 0.7202f, 0.7321f, 0.7321f, 0.7321f, 0.7262f),
            opaqueWidths = floatArrayOf(0.4688f, 0.5000f, 0.5580f, 0.6339f, 0.7098f, 0.7723f)
        )
        R.drawable.img_sheet_car_pickup_front -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.0833f, 0.0774f, 0.0714f, 0.0655f, 0.0714f, 0.0714f),
            bottomLefts = floatArrayOf(-0.2366f, -0.2679f, -0.2768f, -0.2054f, -0.2321f, -0.2366f),
            bottomRights = floatArrayOf(0.1875f, 0.1295f, 0.0759f, 0.0179f, -0.0446f, -0.1027f),
            opaqueHeights = floatArrayOf(0.7083f, 0.7143f, 0.7202f, 0.7262f, 0.7202f, 0.7202f),
            opaqueWidths = floatArrayOf(0.4688f, 0.5045f, 0.5580f, 0.6384f, 0.7143f, 0.7812f)
        )
        R.drawable.img_sheet_car_minibus_rear -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.0893f, 0.0833f, 0.0714f, 0.0714f, 0.0714f, 0.0774f),
            bottomLefts = floatArrayOf(-0.2277f, -0.2768f, -0.2321f, -0.1964f, -0.1964f, -0.2321f),
            bottomRights = floatArrayOf(0.1875f, 0.1339f, 0.0804f, 0.0268f, -0.0312f, -0.0848f),
            opaqueHeights = floatArrayOf(0.7619f, 0.7679f, 0.7857f, 0.7857f, 0.7857f, 0.7798f),
            opaqueWidths = floatArrayOf(0.4509f, 0.4911f, 0.5536f, 0.6205f, 0.6920f, 0.7545f)
        )
        R.drawable.img_sheet_car_minibus_front -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.0893f, 0.0774f, 0.0714f, 0.0714f, 0.0714f, 0.0774f),
            bottomLefts = floatArrayOf(-0.2232f, -0.2723f, -0.2321f, -0.2054f, -0.2054f, -0.2366f),
            bottomRights = floatArrayOf(0.1830f, 0.1295f, 0.0759f, 0.0223f, -0.0357f, -0.0893f),
            opaqueHeights = floatArrayOf(0.8095f, 0.8214f, 0.8274f, 0.8274f, 0.8274f, 0.8155f),
            opaqueWidths = floatArrayOf(0.4732f, 0.4821f, 0.5357f, 0.6161f, 0.6920f, 0.7589f)
        )
        R.drawable.img_sheet_car_taxi_rear -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.0952f, 0.0893f, 0.0833f, 0.0774f, 0.0833f, 0.0893f),
            bottomLefts = floatArrayOf(-0.2009f, -0.2500f, -0.2812f, -0.2009f, -0.2232f, -0.2411f),
            bottomRights = floatArrayOf(0.1652f, 0.1161f, 0.0625f, 0.0089f, -0.0357f, -0.0804f),
            opaqueHeights = floatArrayOf(0.6131f, 0.6250f, 0.6310f, 0.6369f, 0.6310f, 0.6250f),
            opaqueWidths = floatArrayOf(0.4107f, 0.4464f, 0.5045f, 0.5759f, 0.6429f, 0.7009f)
        )
        R.drawable.img_sheet_car_taxi_front -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.0952f, 0.0893f, 0.0893f, 0.0833f, 0.0893f, 0.0952f),
            bottomLefts = floatArrayOf(-0.2009f, -0.2366f, -0.2768f, -0.2232f, -0.2321f, -0.2545f),
            bottomRights = floatArrayOf(0.1562f, 0.1116f, 0.0625f, 0.0134f, -0.0312f, -0.0759f),
            opaqueHeights = floatArrayOf(0.6488f, 0.6548f, 0.6548f, 0.6607f, 0.6548f, 0.6488f),
            opaqueWidths = floatArrayOf(0.4152f, 0.4420f, 0.4955f, 0.5670f, 0.6429f, 0.7054f)
        )
        R.drawable.img_sheet_car_police_rear -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.0833f, 0.0774f, 0.0714f, 0.0714f, 0.0714f, 0.0774f),
            bottomLefts = floatArrayOf(-0.2054f, -0.2589f, -0.2589f, -0.2143f, -0.2098f, -0.2366f),
            bottomRights = floatArrayOf(0.1741f, 0.1205f, 0.0670f, 0.0134f, -0.0402f, -0.0848f),
            opaqueHeights = floatArrayOf(0.6310f, 0.6369f, 0.6429f, 0.6488f, 0.6488f, 0.6488f),
            opaqueWidths = floatArrayOf(0.4286f, 0.4598f, 0.5179f, 0.5893f, 0.6562f, 0.7188f)
        )
        R.drawable.img_sheet_car_police_front -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.0833f, 0.0833f, 0.0833f, 0.0893f, 0.0893f, 0.0952f),
            bottomLefts = floatArrayOf(-0.2054f, -0.2455f, -0.2411f, -0.2902f, -0.2768f, -0.2902f),
            bottomRights = floatArrayOf(0.1652f, 0.1161f, 0.0714f, 0.0312f, -0.0179f, -0.0580f),
            opaqueHeights = floatArrayOf(0.7560f, 0.6667f, 0.7798f, 0.6607f, 0.6607f, 0.7679f),
            opaqueWidths = floatArrayOf(0.4241f, 0.4554f, 0.5089f, 0.5848f, 0.6562f, 0.7232f)
        )
        R.drawable.img_sheet_car_sedan_rear_far -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.2500f, 0.2500f, 0.2500f, 0.2500f, 0.2593f, 0.2685f),
            bottomLefts = floatArrayOf(-0.2014f, -0.2500f, -0.2986f, -0.3472f, -0.3819f, -0.4097f),
            bottomRights = floatArrayOf(0.1736f, 0.1250f, 0.0903f, 0.0417f, 0.0278f, 0.0417f),
            opaqueHeights = floatArrayOf(0.4167f, 0.4167f, 0.4259f, 0.4259f, 0.4167f, 0.4074f),
            opaqueWidths = floatArrayOf(0.3819f, 0.4375f, 0.5347f, 0.6319f, 0.7153f, 0.7778f)
        )
        R.drawable.img_sheet_car_sedan_front_far -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.2593f, 0.2500f, 0.2500f, 0.2593f, 0.2593f, 0.2685f),
            bottomLefts = floatArrayOf(-0.2014f, -0.2500f, -0.2917f, -0.3403f, -0.3750f, -0.4028f),
            bottomRights = floatArrayOf(0.1736f, 0.1250f, 0.0833f, 0.0625f, 0.0278f, 0.0417f),
            opaqueHeights = floatArrayOf(0.4074f, 0.4167f, 0.4167f, 0.4074f, 0.4074f, 0.4074f),
            opaqueWidths = floatArrayOf(0.3889f, 0.4236f, 0.5278f, 0.6250f, 0.7153f, 0.7778f)
        )
        R.drawable.img_sheet_car_sports_rear_far -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.2500f, 0.2500f, 0.2500f, 0.2500f, 0.2500f, 0.2593f),
            bottomLefts = floatArrayOf(-0.2222f, -0.2639f, -0.3125f, -0.3681f, -0.3889f, -0.4028f),
            bottomRights = floatArrayOf(0.1944f, 0.1528f, 0.1111f, 0.0694f, 0.0208f, 0.0278f),
            opaqueHeights = floatArrayOf(0.3611f, 0.3611f, 0.3704f, 0.3704f, 0.3704f, 0.3611f),
            opaqueWidths = floatArrayOf(0.4236f, 0.4583f, 0.5486f, 0.6458f, 0.7292f, 0.7917f)
        )
        R.drawable.img_sheet_car_sports_front_far -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.2500f, 0.2407f, 0.2407f, 0.2407f, 0.2500f, 0.2593f),
            bottomLefts = floatArrayOf(-0.2083f, -0.2569f, -0.3125f, -0.3611f, -0.4028f, -0.4097f),
            bottomRights = floatArrayOf(0.1875f, 0.1458f, 0.0972f, 0.0417f, -0.0069f, 0.0278f),
            opaqueHeights = floatArrayOf(0.3704f, 0.3796f, 0.3796f, 0.3796f, 0.3704f, 0.3611f),
            opaqueWidths = floatArrayOf(0.4028f, 0.4514f, 0.5486f, 0.6528f, 0.7292f, 0.7847f)
        )
        R.drawable.img_sheet_car_suv_rear_far -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.2593f, 0.2593f, 0.2593f, 0.2593f, 0.2593f, 0.2685f),
            bottomLefts = floatArrayOf(-0.2153f, -0.2778f, -0.3264f, -0.3611f, -0.3889f, -0.4028f),
            bottomRights = floatArrayOf(0.1806f, 0.1389f, 0.1042f, 0.0556f, 0.0208f, 0.0486f),
            opaqueHeights = floatArrayOf(0.5278f, 0.5278f, 0.5278f, 0.5278f, 0.5278f, 0.5185f),
            opaqueWidths = floatArrayOf(0.4236f, 0.4722f, 0.5625f, 0.6597f, 0.7431f, 0.7917f)
        )
        R.drawable.img_sheet_car_suv_front_far -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.2593f, 0.2593f, 0.2500f, 0.2593f, 0.2593f, 0.2685f),
            bottomLefts = floatArrayOf(-0.2153f, -0.2778f, -0.3194f, -0.3611f, -0.3889f, -0.4097f),
            bottomRights = floatArrayOf(0.1806f, 0.1389f, 0.0972f, 0.0417f, 0.0000f, 0.0486f),
            opaqueHeights = floatArrayOf(0.5185f, 0.5185f, 0.5278f, 0.5185f, 0.5278f, 0.5185f),
            opaqueWidths = floatArrayOf(0.4236f, 0.4722f, 0.5625f, 0.6597f, 0.7431f, 0.7986f)
        )
        R.drawable.img_sheet_car_truck_rear_far -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.2593f, 0.2500f, 0.2500f, 0.2593f, 0.2593f, 0.2685f),
            bottomLefts = floatArrayOf(-0.1667f, -0.2014f, -0.2361f, -0.2639f, -0.2847f, -0.2917f),
            bottomRights = floatArrayOf(0.1458f, 0.1111f, 0.0833f, 0.0556f, 0.0208f, -0.0139f),
            opaqueHeights = floatArrayOf(0.5741f, 0.5833f, 0.5833f, 0.5741f, 0.5741f, 0.5648f),
            opaqueWidths = floatArrayOf(0.3333f, 0.4028f, 0.5000f, 0.5903f, 0.6528f, 0.7014f)
        )
        R.drawable.img_sheet_car_truck_front_far -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.2500f, 0.2407f, 0.2407f, 0.2500f, 0.2500f, 0.2593f),
            bottomLefts = floatArrayOf(-0.1667f, -0.2014f, -0.2361f, -0.2708f, -0.2986f, -0.3125f),
            bottomRights = floatArrayOf(0.1389f, 0.0972f, 0.0556f, 0.0139f, -0.0278f, -0.0694f),
            opaqueHeights = floatArrayOf(0.5648f, 0.5741f, 0.5741f, 0.5741f, 0.5741f, 0.5648f),
            opaqueWidths = floatArrayOf(0.3611f, 0.3958f, 0.4861f, 0.5625f, 0.6458f, 0.7014f)
        )
        R.drawable.img_sheet_car_pickup_rear_far -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.2500f, 0.2500f, 0.2500f, 0.2500f, 0.2500f, 0.2593f),
            bottomLefts = floatArrayOf(-0.2222f, -0.2847f, -0.3264f, -0.3819f, -0.4097f, -0.4236f),
            bottomRights = floatArrayOf(0.1875f, 0.1458f, 0.1042f, 0.0556f, 0.0069f, -0.0208f),
            opaqueHeights = floatArrayOf(0.5093f, 0.5093f, 0.5093f, 0.5093f, 0.5093f, 0.5000f),
            opaqueWidths = floatArrayOf(0.4306f, 0.4861f, 0.5903f, 0.7014f, 0.7847f, 0.8542f)
        )
        R.drawable.img_sheet_car_pickup_front_far -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.2500f, 0.2500f, 0.2407f, 0.2407f, 0.2500f, 0.2593f),
            bottomLefts = floatArrayOf(-0.2222f, -0.2847f, -0.3333f, -0.3750f, -0.4167f, -0.4375f),
            bottomRights = floatArrayOf(0.1875f, 0.1458f, 0.0903f, 0.0347f, -0.0139f, 0.0000f),
            opaqueHeights = floatArrayOf(0.5093f, 0.5093f, 0.5185f, 0.5185f, 0.5093f, 0.5000f),
            opaqueWidths = floatArrayOf(0.4375f, 0.4792f, 0.5903f, 0.7083f, 0.7917f, 0.8542f)
        )
        R.drawable.img_sheet_car_minibus_rear_far -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.2500f, 0.2500f, 0.2500f, 0.2500f, 0.2500f, 0.2593f),
            bottomLefts = floatArrayOf(-0.2153f, -0.2708f, -0.3264f, -0.3819f, -0.4028f, -0.4167f),
            bottomRights = floatArrayOf(0.1806f, 0.1319f, 0.0903f, 0.0417f, 0.0000f, -0.0278f),
            opaqueHeights = floatArrayOf(0.5648f, 0.5648f, 0.5648f, 0.5741f, 0.5741f, 0.5556f),
            opaqueWidths = floatArrayOf(0.4167f, 0.4792f, 0.5764f, 0.6806f, 0.7708f, 0.8333f)
        )
        R.drawable.img_sheet_car_minibus_front_far -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.2500f, 0.2500f, 0.2500f, 0.2500f, 0.2500f, 0.2593f),
            bottomLefts = floatArrayOf(-0.2083f, -0.2708f, -0.3264f, -0.3819f, -0.4028f, -0.4236f),
            bottomRights = floatArrayOf(0.1806f, 0.1319f, 0.0833f, 0.0278f, -0.0208f, -0.0278f),
            opaqueHeights = floatArrayOf(0.5556f, 0.5556f, 0.5556f, 0.5556f, 0.5556f, 0.5463f),
            opaqueWidths = floatArrayOf(0.4306f, 0.4583f, 0.5694f, 0.6806f, 0.7708f, 0.8333f)
        )
        R.drawable.img_sheet_car_taxi_rear_far -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.2500f, 0.2500f, 0.2500f, 0.2500f, 0.2593f, 0.2593f),
            bottomLefts = floatArrayOf(-0.2014f, -0.2569f, -0.3056f, -0.3611f, -0.3889f, -0.4028f),
            bottomRights = floatArrayOf(0.1736f, 0.1319f, 0.0903f, 0.0417f, 0.0000f, -0.0417f),
            opaqueHeights = floatArrayOf(0.4630f, 0.4630f, 0.4630f, 0.4630f, 0.4537f, 0.4537f),
            opaqueWidths = floatArrayOf(0.3819f, 0.4375f, 0.5347f, 0.6389f, 0.7153f, 0.7847f)
        )
        R.drawable.img_sheet_car_taxi_front_far -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.2593f, 0.2500f, 0.2500f, 0.2500f, 0.2593f, 0.2685f),
            bottomLefts = floatArrayOf(-0.2014f, -0.2500f, -0.2986f, -0.3472f, -0.3819f, -0.4028f),
            bottomRights = floatArrayOf(0.1736f, 0.1319f, 0.0833f, 0.0278f, 0.0000f, 0.0139f),
            opaqueHeights = floatArrayOf(0.4444f, 0.4537f, 0.4537f, 0.4630f, 0.4537f, 0.4444f),
            opaqueWidths = floatArrayOf(0.3889f, 0.4236f, 0.5278f, 0.6319f, 0.7153f, 0.7847f)
        )
        R.drawable.img_sheet_car_police_rear_far -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.2500f, 0.2500f, 0.2407f, 0.2500f, 0.2500f, 0.2593f),
            bottomLefts = floatArrayOf(-0.2083f, -0.2569f, -0.3125f, -0.3681f, -0.4028f, -0.4167f),
            bottomRights = floatArrayOf(0.1806f, 0.1319f, 0.0903f, 0.0486f, 0.0000f, -0.0278f),
            opaqueHeights = floatArrayOf(0.4537f, 0.5000f, 0.4630f, 0.4537f, 0.5000f, 0.4630f),
            opaqueWidths = floatArrayOf(0.3958f, 0.4444f, 0.5486f, 0.6528f, 0.7431f, 0.8056f)
        )
        R.drawable.img_sheet_car_police_front_far -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.2500f, 0.2500f, 0.2500f, 0.2500f, 0.2593f, 0.2685f),
            bottomLefts = floatArrayOf(-0.2083f, -0.2569f, -0.3056f, -0.3472f, -0.3958f, -0.4306f),
            bottomRights = floatArrayOf(0.1806f, 0.1319f, 0.0833f, 0.0278f, 0.0139f, 0.0208f),
            opaqueHeights = floatArrayOf(0.4537f, 0.4537f, 0.4537f, 0.4537f, 0.4444f, 0.4444f),
            opaqueWidths = floatArrayOf(0.3958f, 0.4375f, 0.5347f, 0.6458f, 0.7361f, 0.8056f)
        )
        R.drawable.img_sheet_car_sedan_rear_midfar -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.2000f, 0.1917f, 0.1917f, 0.1917f, 0.1917f, 0.2000f),
            bottomLefts = floatArrayOf(-0.2125f, -0.2500f, -0.3000f, -0.3187f, -0.2937f, -0.3187f),
            bottomRights = floatArrayOf(0.1625f, 0.1125f, 0.0875f, 0.0438f, -0.0062f, -0.0375f),
            opaqueHeights = floatArrayOf(0.4833f, 0.4917f, 0.4917f, 0.4917f, 0.4917f, 0.4833f),
            opaqueWidths = floatArrayOf(0.4000f, 0.4438f, 0.5375f, 0.6125f, 0.6875f, 0.7563f)
        )
        R.drawable.img_sheet_car_sedan_front_midfar -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.2000f, 0.1917f, 0.1917f, 0.1917f, 0.2000f, 0.2083f),
            bottomLefts = floatArrayOf(-0.2062f, -0.2500f, -0.2937f, -0.3125f, -0.3250f, -0.3438f),
            bottomRights = floatArrayOf(0.1688f, 0.1125f, 0.0938f, 0.0500f, 0.0062f, -0.0375f),
            opaqueHeights = floatArrayOf(0.4917f, 0.5000f, 0.5000f, 0.5000f, 0.4917f, 0.4833f),
            opaqueWidths = floatArrayOf(0.4000f, 0.4313f, 0.5188f, 0.6125f, 0.6875f, 0.7500f)
        )
        R.drawable.img_sheet_car_sports_rear_midfar -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.1917f, 0.1833f, 0.1833f, 0.1833f, 0.1833f, 0.1917f),
            bottomLefts = floatArrayOf(-0.2188f, -0.2625f, -0.3125f, -0.2875f, -0.2687f, -0.3063f),
            bottomRights = floatArrayOf(0.1813f, 0.1250f, 0.0750f, 0.0188f, -0.0375f, -0.0312f),
            opaqueHeights = floatArrayOf(0.4333f, 0.4417f, 0.4417f, 0.4417f, 0.4417f, 0.4333f),
            opaqueWidths = floatArrayOf(0.4438f, 0.4688f, 0.5500f, 0.6313f, 0.7125f, 0.7750f)
        )
        R.drawable.img_sheet_car_sports_front_midfar -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.1917f, 0.1833f, 0.1750f, 0.1750f, 0.1833f, 0.1917f),
            bottomLefts = floatArrayOf(-0.2062f, -0.2687f, -0.2937f, -0.2625f, -0.2875f, -0.3187f),
            bottomRights = floatArrayOf(0.1875f, 0.1188f, 0.0500f, -0.0125f, -0.0562f, -0.0312f),
            opaqueHeights = floatArrayOf(0.4500f, 0.4583f, 0.4667f, 0.4667f, 0.4583f, 0.4500f),
            opaqueWidths = floatArrayOf(0.4188f, 0.4625f, 0.5438f, 0.6375f, 0.7125f, 0.7750f)
        )
        R.drawable.img_sheet_car_suv_rear_midfar -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.2083f, 0.2000f, 0.2000f, 0.2000f, 0.2000f, 0.2083f),
            bottomLefts = floatArrayOf(-0.2250f, -0.2812f, -0.3312f, -0.3125f, -0.2875f, -0.3187f),
            bottomRights = floatArrayOf(0.1938f, 0.1438f, 0.1063f, 0.0625f, 0.0250f, -0.0062f),
            opaqueHeights = floatArrayOf(0.5833f, 0.5833f, 0.5917f, 0.5917f, 0.5917f, 0.5833f),
            opaqueWidths = floatArrayOf(0.4375f, 0.4813f, 0.5625f, 0.6438f, 0.7188f, 0.7750f)
        )
        R.drawable.img_sheet_car_suv_front_midfar -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.2000f, 0.2000f, 0.2000f, 0.1917f, 0.2000f, 0.2083f),
            bottomLefts = floatArrayOf(-0.2250f, -0.2750f, -0.3312f, -0.2750f, -0.3063f, -0.3250f),
            bottomRights = floatArrayOf(0.1938f, 0.1500f, 0.1063f, 0.0625f, 0.0188f, -0.0187f),
            opaqueHeights = floatArrayOf(0.6000f, 0.6000f, 0.6000f, 0.6083f, 0.6000f, 0.5917f),
            opaqueWidths = floatArrayOf(0.4375f, 0.4688f, 0.5625f, 0.6438f, 0.7188f, 0.7812f)
        )
        R.drawable.img_sheet_car_truck_rear_midfar -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.2167f, 0.2167f, 0.2167f, 0.2167f, 0.2167f, 0.2250f),
            bottomLefts = floatArrayOf(-0.1750f, -0.2125f, -0.2375f, -0.2687f, -0.2562f, -0.2625f),
            bottomRights = floatArrayOf(0.1438f, 0.1188f, 0.0938f, 0.0687f, 0.0375f, 0.0125f),
            opaqueHeights = floatArrayOf(0.5917f, 0.6083f, 0.6083f, 0.6083f, 0.6083f, 0.6000f),
            opaqueWidths = floatArrayOf(0.3500f, 0.4125f, 0.5000f, 0.5813f, 0.6438f, 0.6938f)
        )
        R.drawable.img_sheet_car_truck_front_midfar -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.2000f, 0.2000f, 0.1917f, 0.2000f, 0.2000f, 0.2083f),
            bottomLefts = floatArrayOf(-0.1687f, -0.2062f, -0.2375f, -0.2687f, -0.2625f, -0.2750f),
            bottomRights = floatArrayOf(0.1438f, 0.1063f, 0.0687f, 0.0250f, -0.0125f, -0.0437f),
            opaqueHeights = floatArrayOf(0.6167f, 0.6333f, 0.6417f, 0.6333f, 0.6333f, 0.6250f),
            opaqueWidths = floatArrayOf(0.3875f, 0.4000f, 0.4875f, 0.5625f, 0.6250f, 0.6813f)
        )
        R.drawable.img_sheet_car_pickup_rear_midfar -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.1917f, 0.1833f, 0.1833f, 0.1833f, 0.1833f, 0.1917f),
            bottomLefts = floatArrayOf(-0.2313f, -0.2875f, -0.3312f, -0.3125f, -0.2875f, -0.3312f),
            bottomRights = floatArrayOf(0.1938f, 0.1375f, 0.0875f, 0.0438f, -0.0062f, -0.0375f),
            opaqueHeights = floatArrayOf(0.5833f, 0.5917f, 0.5917f, 0.5917f, 0.5917f, 0.5833f),
            opaqueWidths = floatArrayOf(0.4500f, 0.4938f, 0.5813f, 0.6813f, 0.7688f, 0.8313f)
        )
        R.drawable.img_sheet_car_pickup_front_midfar -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.1917f, 0.1833f, 0.1750f, 0.1750f, 0.1833f, 0.1917f),
            bottomLefts = floatArrayOf(-0.2313f, -0.2937f, -0.3125f, -0.2812f, -0.3125f, -0.3438f),
            bottomRights = floatArrayOf(0.2000f, 0.1438f, 0.0813f, 0.0188f, 0.0062f, -0.0375f),
            opaqueHeights = floatArrayOf(0.5750f, 0.5833f, 0.5917f, 0.5917f, 0.5833f, 0.5750f),
            opaqueWidths = floatArrayOf(0.4500f, 0.4938f, 0.5875f, 0.6813f, 0.7688f, 0.8375f)
        )
        R.drawable.img_sheet_car_minibus_rear_midfar -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.1917f, 0.1833f, 0.1833f, 0.1833f, 0.1833f, 0.1917f),
            bottomLefts = floatArrayOf(-0.2250f, -0.2750f, -0.3375f, -0.3063f, -0.2875f, -0.3187f),
            bottomRights = floatArrayOf(0.1813f, 0.1188f, 0.0750f, 0.0250f, -0.0187f, -0.0500f),
            opaqueHeights = floatArrayOf(0.6083f, 0.6250f, 0.6333f, 0.6333f, 0.6333f, 0.6250f),
            opaqueWidths = floatArrayOf(0.4375f, 0.4875f, 0.5687f, 0.6625f, 0.7438f, 0.8125f)
        )
        R.drawable.img_sheet_car_minibus_front_midfar -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.1917f, 0.1833f, 0.1833f, 0.1833f, 0.1833f, 0.1917f),
            bottomLefts = floatArrayOf(-0.2188f, -0.2750f, -0.3312f, -0.3063f, -0.2937f, -0.3250f),
            bottomRights = floatArrayOf(0.1813f, 0.1250f, 0.0750f, 0.0500f, 0.0000f, -0.0437f),
            opaqueHeights = floatArrayOf(0.6167f, 0.6333f, 0.6333f, 0.6417f, 0.6333f, 0.6250f),
            opaqueWidths = floatArrayOf(0.4500f, 0.4688f, 0.5687f, 0.6688f, 0.7500f, 0.8125f)
        )
        R.drawable.img_sheet_car_taxi_rear_midfar -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.1917f, 0.1917f, 0.1833f, 0.1833f, 0.1917f, 0.2000f),
            bottomLefts = floatArrayOf(-0.2125f, -0.2562f, -0.3125f, -0.2812f, -0.3063f, -0.3312f),
            bottomRights = floatArrayOf(0.1625f, 0.1125f, 0.0500f, -0.0125f, -0.0062f, -0.0375f),
            opaqueHeights = floatArrayOf(0.5250f, 0.5250f, 0.5333f, 0.5333f, 0.5250f, 0.5167f),
            opaqueWidths = floatArrayOf(0.4000f, 0.4438f, 0.5312f, 0.6125f, 0.7000f, 0.7625f)
        )
        R.drawable.img_sheet_car_taxi_front_midfar -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.2000f, 0.1917f, 0.1917f, 0.1917f, 0.2000f, 0.2083f),
            bottomLefts = floatArrayOf(-0.2062f, -0.2500f, -0.3000f, -0.3250f, -0.3375f, -0.3562f),
            bottomRights = floatArrayOf(0.1625f, 0.1125f, 0.0938f, 0.0500f, 0.0062f, -0.0312f),
            opaqueHeights = floatArrayOf(0.5167f, 0.5250f, 0.5250f, 0.5250f, 0.5167f, 0.5083f),
            opaqueWidths = floatArrayOf(0.4000f, 0.4313f, 0.5188f, 0.6188f, 0.6938f, 0.7625f)
        )
        R.drawable.img_sheet_car_police_rear_midfar -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.1917f, 0.1833f, 0.1833f, 0.1833f, 0.1833f, 0.1917f),
            bottomLefts = floatArrayOf(-0.2125f, -0.2625f, -0.3187f, -0.3187f, -0.2937f, -0.3250f),
            bottomRights = floatArrayOf(0.1688f, 0.1125f, 0.0563f, 0.0000f, -0.0625f, -0.0500f),
            opaqueHeights = floatArrayOf(0.5167f, 0.5250f, 0.5250f, 0.5583f, 0.5250f, 0.5500f),
            opaqueWidths = floatArrayOf(0.4062f, 0.4563f, 0.5438f, 0.6313f, 0.7125f, 0.7812f)
        )
        R.drawable.img_sheet_car_police_front_midfar -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.1917f, 0.1917f, 0.1917f, 0.1917f, 0.2000f, 0.2083f),
            bottomLefts = floatArrayOf(-0.2125f, -0.2562f, -0.3063f, -0.3250f, -0.3688f, -0.3875f),
            bottomRights = floatArrayOf(0.1688f, 0.1375f, 0.1000f, 0.0563f, 0.0062f, -0.0312f),
            opaqueHeights = floatArrayOf(0.5250f, 0.5250f, 0.5250f, 0.5250f, 0.5167f, 0.5083f),
            opaqueWidths = floatArrayOf(0.4125f, 0.4438f, 0.5375f, 0.6375f, 0.7125f, 0.7812f)
        )
        R.drawable.img_sheet_car_sedan_rear_midnear -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.1458f, 0.1389f, 0.1389f, 0.1319f, 0.1389f, 0.1458f),
            bottomLefts = floatArrayOf(-0.2135f, -0.2448f, -0.2917f, -0.2344f, -0.2552f, -0.2760f),
            bottomRights = floatArrayOf(0.1615f, 0.1094f, 0.0625f, 0.0000f, -0.0417f, -0.0521f),
            opaqueHeights = floatArrayOf(0.5417f, 0.5486f, 0.5486f, 0.5556f, 0.5556f, 0.5486f),
            opaqueWidths = floatArrayOf(0.4062f, 0.4479f, 0.5260f, 0.5990f, 0.6719f, 0.7344f)
        )
        R.drawable.img_sheet_car_sedan_front_midnear -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.1458f, 0.1389f, 0.1389f, 0.1389f, 0.1458f, 0.1528f),
            bottomLefts = floatArrayOf(-0.2083f, -0.2396f, -0.2656f, -0.2708f, -0.2812f, -0.2969f),
            bottomRights = floatArrayOf(0.1615f, 0.1094f, 0.0573f, 0.0052f, 0.0208f, -0.0156f),
            opaqueHeights = floatArrayOf(0.5625f, 0.5694f, 0.5694f, 0.5694f, 0.5625f, 0.5556f),
            opaqueWidths = floatArrayOf(0.4062f, 0.4375f, 0.5104f, 0.5938f, 0.6667f, 0.7292f)
        )
        R.drawable.img_sheet_car_sports_rear_midnear -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.1389f, 0.1319f, 0.1250f, 0.1250f, 0.1250f, 0.1319f),
            bottomLefts = floatArrayOf(-0.2188f, -0.2604f, -0.2656f, -0.2240f, -0.2292f, -0.2552f),
            bottomRights = floatArrayOf(0.1875f, 0.1302f, 0.0781f, 0.0208f, -0.0312f, -0.0833f),
            opaqueHeights = floatArrayOf(0.4931f, 0.5000f, 0.5069f, 0.5069f, 0.5069f, 0.5069f),
            opaqueWidths = floatArrayOf(0.4479f, 0.4688f, 0.5417f, 0.6198f, 0.6875f, 0.7552f)
        )
        R.drawable.img_sheet_car_sports_front_midnear -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.1319f, 0.1250f, 0.1181f, 0.1181f, 0.1250f, 0.1319f),
            bottomLefts = floatArrayOf(-0.2083f, -0.2656f, -0.2396f, -0.2135f, -0.2396f, -0.2656f),
            bottomRights = floatArrayOf(0.1875f, 0.1302f, 0.0625f, 0.0000f, -0.0521f, -0.0990f),
            opaqueHeights = floatArrayOf(0.5486f, 0.5556f, 0.5694f, 0.5694f, 0.5556f, 0.5486f),
            opaqueWidths = floatArrayOf(0.4271f, 0.4583f, 0.5365f, 0.6146f, 0.6875f, 0.7552f)
        )
        R.drawable.img_sheet_car_suv_rear_midnear -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.1528f, 0.1528f, 0.1458f, 0.1458f, 0.1458f, 0.1528f),
            bottomLefts = floatArrayOf(-0.2292f, -0.2760f, -0.2917f, -0.2396f, -0.2344f, -0.2604f),
            bottomRights = floatArrayOf(0.1875f, 0.1510f, 0.0990f, 0.0625f, 0.0208f, -0.0104f),
            opaqueHeights = floatArrayOf(0.6458f, 0.6458f, 0.6597f, 0.6597f, 0.6597f, 0.6528f),
            opaqueWidths = floatArrayOf(0.4479f, 0.4792f, 0.5521f, 0.6198f, 0.6927f, 0.7552f)
        )
        R.drawable.img_sheet_car_suv_front_midnear -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.1528f, 0.1458f, 0.1458f, 0.1458f, 0.1458f, 0.1528f),
            bottomLefts = floatArrayOf(-0.2240f, -0.2760f, -0.2969f, -0.2604f, -0.2552f, -0.2708f),
            bottomRights = floatArrayOf(0.1823f, 0.1458f, 0.0990f, 0.0729f, 0.0365f, 0.0000f),
            opaqueHeights = floatArrayOf(0.6736f, 0.6875f, 0.6875f, 0.6875f, 0.6806f, 0.6736f),
            opaqueWidths = floatArrayOf(0.4479f, 0.4740f, 0.5521f, 0.6302f, 0.7031f, 0.7604f)
        )
        R.drawable.img_sheet_car_truck_rear_midnear -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.1875f, 0.1806f, 0.1806f, 0.1806f, 0.1806f, 0.1875f),
            bottomLefts = floatArrayOf(-0.1771f, -0.2135f, -0.2396f, -0.2448f, -0.2135f, -0.1615f),
            bottomRights = floatArrayOf(0.1615f, 0.1250f, 0.0990f, 0.0729f, 0.0469f, 0.0260f),
            opaqueHeights = floatArrayOf(0.6528f, 0.6597f, 0.6667f, 0.6667f, 0.6667f, 0.6597f),
            opaqueWidths = floatArrayOf(0.3646f, 0.4115f, 0.4948f, 0.5677f, 0.6302f, 0.6823f)
        )
        R.drawable.img_sheet_car_truck_front_midnear -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.1597f, 0.1597f, 0.1528f, 0.1597f, 0.1597f, 0.1667f),
            bottomLefts = floatArrayOf(-0.1771f, -0.2083f, -0.2344f, -0.2552f, -0.1042f, -0.1458f),
            bottomRights = floatArrayOf(0.1458f, 0.1146f, 0.0781f, 0.0469f, 0.0104f, -0.0260f),
            opaqueHeights = floatArrayOf(0.7083f, 0.7153f, 0.7222f, 0.7083f, 0.7083f, 0.7014f),
            opaqueWidths = floatArrayOf(0.3958f, 0.4010f, 0.4792f, 0.5469f, 0.6094f, 0.6615f)
        )
        R.drawable.img_sheet_car_pickup_rear_midnear -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.1389f, 0.1319f, 0.1250f, 0.1250f, 0.1250f, 0.1319f),
            bottomLefts = floatArrayOf(-0.2344f, -0.2760f, -0.2917f, -0.2500f, -0.2500f, -0.2760f),
            bottomRights = floatArrayOf(0.1823f, 0.1198f, 0.0573f, 0.0000f, -0.0625f, -0.0729f),
            opaqueHeights = floatArrayOf(0.6528f, 0.6597f, 0.6667f, 0.6667f, 0.6667f, 0.6597f),
            opaqueWidths = floatArrayOf(0.4635f, 0.5000f, 0.5729f, 0.6615f, 0.7396f, 0.8125f)
        )
        R.drawable.img_sheet_car_pickup_front_midnear -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.1319f, 0.1250f, 0.1181f, 0.1181f, 0.1250f, 0.1319f),
            bottomLefts = floatArrayOf(-0.2344f, -0.2865f, -0.2656f, -0.2396f, -0.2656f, -0.2969f),
            bottomRights = floatArrayOf(0.1823f, 0.1198f, 0.0521f, -0.0104f, -0.0208f, -0.0260f),
            opaqueHeights = floatArrayOf(0.6458f, 0.6528f, 0.6597f, 0.6597f, 0.6528f, 0.6458f),
            opaqueWidths = floatArrayOf(0.4688f, 0.5000f, 0.5729f, 0.6615f, 0.7448f, 0.8125f)
        )
        R.drawable.img_sheet_car_minibus_rear_midnear -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.1389f, 0.1319f, 0.1250f, 0.1250f, 0.1250f, 0.1319f),
            bottomLefts = floatArrayOf(-0.2240f, -0.2812f, -0.2812f, -0.2396f, -0.2396f, -0.2708f),
            bottomRights = floatArrayOf(0.1875f, 0.1250f, 0.0625f, 0.0052f, -0.0521f, -0.1094f),
            opaqueHeights = floatArrayOf(0.6944f, 0.7014f, 0.7083f, 0.7083f, 0.7083f, 0.7014f),
            opaqueWidths = floatArrayOf(0.4427f, 0.4896f, 0.5677f, 0.6458f, 0.7240f, 0.7917f)
        )
        R.drawable.img_sheet_car_minibus_front_midnear -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.1389f, 0.1319f, 0.1250f, 0.1250f, 0.1250f, 0.1319f),
            bottomLefts = floatArrayOf(-0.2188f, -0.2760f, -0.2865f, -0.2448f, -0.2448f, -0.2708f),
            bottomRights = floatArrayOf(0.1823f, 0.1198f, 0.0573f, 0.0052f, -0.0625f, -0.0833f),
            opaqueHeights = floatArrayOf(0.7222f, 0.7292f, 0.7361f, 0.7361f, 0.7292f, 0.7222f),
            opaqueWidths = floatArrayOf(0.4583f, 0.4792f, 0.5573f, 0.6458f, 0.7240f, 0.7865f)
        )
        R.drawable.img_sheet_car_taxi_rear_midnear -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.1458f, 0.1389f, 0.1319f, 0.1319f, 0.1319f, 0.1389f),
            bottomLefts = floatArrayOf(-0.2083f, -0.2552f, -0.2969f, -0.2552f, -0.2448f, -0.2708f),
            bottomRights = floatArrayOf(0.1615f, 0.1094f, 0.0521f, 0.0000f, -0.0573f, -0.1094f),
            opaqueHeights = floatArrayOf(0.5694f, 0.5764f, 0.5833f, 0.5833f, 0.5833f, 0.5764f),
            opaqueWidths = floatArrayOf(0.4062f, 0.4479f, 0.5156f, 0.5990f, 0.6667f, 0.7344f)
        )
        R.drawable.img_sheet_car_taxi_front_midnear -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.1458f, 0.1389f, 0.1389f, 0.1389f, 0.1389f, 0.1528f),
            bottomLefts = floatArrayOf(-0.2031f, -0.2448f, -0.2865f, -0.2812f, -0.2656f, -0.3073f),
            bottomRights = floatArrayOf(0.1615f, 0.1094f, 0.0573f, 0.0052f, -0.0521f, -0.0156f),
            opaqueHeights = floatArrayOf(0.5833f, 0.5903f, 0.5903f, 0.5903f, 0.5903f, 0.5764f),
            opaqueWidths = floatArrayOf(0.4062f, 0.4375f, 0.5052f, 0.5938f, 0.6719f, 0.7344f)
        )
        R.drawable.img_sheet_car_police_rear_midnear -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.1319f, 0.1250f, 0.1250f, 0.1250f, 0.1250f, 0.1319f),
            bottomLefts = floatArrayOf(-0.2083f, -0.2604f, -0.3021f, -0.2552f, -0.2448f, -0.2760f),
            bottomRights = floatArrayOf(0.1667f, 0.1094f, 0.0573f, 0.0000f, -0.0625f, -0.1146f),
            opaqueHeights = floatArrayOf(0.5833f, 0.5903f, 0.5903f, 0.5903f, 0.5903f, 0.5903f),
            opaqueWidths = floatArrayOf(0.4219f, 0.4583f, 0.5365f, 0.6146f, 0.6927f, 0.7604f)
        )
        R.drawable.img_sheet_car_police_front_midnear -> PrebakedSheetMetrics(
            bottomMargins = floatArrayOf(0.1389f, 0.1319f, 0.1319f, 0.1389f, 0.1458f, 0.1528f),
            bottomLefts = floatArrayOf(-0.2083f, -0.2500f, -0.2604f, -0.3073f, -0.3333f, -0.3438f),
            bottomRights = floatArrayOf(0.1667f, 0.1146f, 0.0625f, 0.0208f, 0.0312f, -0.0104f),
            opaqueHeights = floatArrayOf(0.5903f, 0.5972f, 0.5972f, 0.5903f, 0.6736f, 0.5764f),
            opaqueWidths = floatArrayOf(0.4219f, 0.4479f, 0.5208f, 0.6146f, 0.6875f, 0.7604f)
        )
        else -> null
    }
}
