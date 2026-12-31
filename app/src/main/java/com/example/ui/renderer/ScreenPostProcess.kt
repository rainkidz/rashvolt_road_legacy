package com.example.ui.renderer

import android.graphics.RenderEffect as AndroidRenderEffect
import android.graphics.RuntimeShader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.ui.graphics.RenderEffect
import androidx.compose.ui.graphics.asComposeRenderEffect

/**
 * Hardware-accelerated Android 13+ (API 33+) AGSL Post-Processing Shader applied strictly
 * to the 3D playfield Canvas (never the HUD, so telemetry text stays 100% crisp):
 *  - Peripheral Radial Motion Blur anchored to the road vanishing point (center 36% untouched
 *    for instant 0.3s opponent/hazard readability; outer peripheral vision streaks smoothly with speed & Nitro).
 *  - Brief radial Chromatic Aberration edge split during Nitro boost or heavy impact shake.
 *  - Subtle filmic S-curve micro-contrast pop unifying highlights and shadows.
 */
internal class PlayfieldPostProcessShader {
    private val shader: RuntimeShader? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        try {
            createAgslShader()
        } catch (_: Throwable) {
            null
        }
    } else {
        null
    }

    fun buildRenderEffect(
        widthPx: Float,
        heightPx: Float,
        vpXNorm: Float,
        vpYNorm: Float,
        blurStrength: Float,
        chromaStrength: Float,
        dofStrength: Float = 0.40f
    ): RenderEffect? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return null
        val s = shader ?: return null
        if (widthPx < 32f || heightPx < 32f) return null
        // Skip shader pass only if every single effect is effectively zero
        if (blurStrength < 0.015f && chromaStrength < 0.005f && dofStrength < 0.015f) return null
        return updateAndCreateEffect(s, widthPx, heightPx, vpXNorm, vpYNorm, blurStrength, chromaStrength, dofStrength)
    }

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    private fun createAgslShader(): RuntimeShader = RuntimeShader(AGSL_SOURCE)

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    private fun updateAndCreateEffect(
        s: RuntimeShader,
        widthPx: Float,
        heightPx: Float,
        vpXNorm: Float,
        vpYNorm: Float,
        blurStrength: Float,
        chromaStrength: Float,
        dofStrength: Float
    ): RenderEffect {
        s.setFloatUniform("uRes", widthPx, heightPx)
        s.setFloatUniform("uCenter", vpXNorm.coerceIn(0.25f, 0.75f), vpYNorm.coerceIn(0.30f, 0.55f))
        s.setFloatUniform("uBlur", blurStrength.coerceIn(0f, 1f))
        s.setFloatUniform("uChroma", chromaStrength.coerceIn(0f, 1f))
        s.setFloatUniform("uDof", dofStrength.coerceIn(0f, 1f))
        return AndroidRenderEffect.createRuntimeShaderEffect(s, "uContent").asComposeRenderEffect()
    }

    companion object {
        private const val AGSL_SOURCE = """
            uniform shader uContent;
            uniform float2 uRes;
            uniform float2 uCenter;
            uniform float uBlur;
            uniform float uChroma;
            uniform float uDof;

            half4 main(float2 fragCoord) {
                float2 uv = fragCoord / uRes;
                float2 delta = uv - uCenter;
                float dist = length(delta);

                // Keep central 36% racing corridor 100% razor-sharp for instant readability
                float edgeMask = smoothstep(0.34, 0.92, dist);
                float blurAmt = uBlur * edgeMask * 0.022;

                half4 acc = uContent.eval(fragCoord);
                if (blurAmt > 0.0004) {
                    float2 stepPx = delta * blurAmt * uRes;
                    half4 s1 = uContent.eval(fragCoord - stepPx * 0.35);
                    half4 s2 = uContent.eval(fragCoord - stepPx * 0.70);
                    half4 s3 = uContent.eval(fragCoord - stepPx * 1.05);
                    half4 s4 = uContent.eval(fragCoord - stepPx * 1.40);
                    acc = acc * 0.34 + s1 * 0.24 + s2 * 0.19 + s3 * 0.14 + s4 * 0.09;
                }

                // Subtle Horizon-Only Depth of Field strictly above horizonY (softens distant mountains/skyline,
                // never touches highway asphalt, vehicles, or opponents below horizonY)
                float skyMask = smoothstep(uCenter.y + 0.008, uCenter.y - 0.14, uv.y);
                float dofPx = uDof * skyMask * 2.4;
                if (dofPx > 0.25) {
                    half4 d1 = uContent.eval(fragCoord + float2(dofPx, dofPx * 0.5));
                    half4 d2 = uContent.eval(fragCoord + float2(-dofPx, dofPx * 0.5));
                    half4 d3 = uContent.eval(fragCoord + float2(dofPx * 0.5, -dofPx));
                    half4 d4 = uContent.eval(fragCoord + float2(-dofPx * 0.5, -dofPx));
                    half4 bokeh = (acc + d1 + d2 + d3 + d4) * 0.20;
                    acc = mix(acc, bokeh, half(skyMask * 0.78));
                }

                // Subtle radial RGB fringe on outer edges only during Nitro or heavy hits
                float chromaAmt = uChroma * edgeMask * 0.0042;
                if (chromaAmt > 0.0002) {
                    float2 cOff = delta * chromaAmt * uRes;
                    half rCh = uContent.eval(fragCoord + cOff).r;
                    half bCh = uContent.eval(fragCoord - cOff).b;
                    acc.r = mix(acc.r, rCh, 0.65);
                    acc.b = mix(acc.b, bCh, 0.65);
                }

                // Subtle filmic S-curve contrast lift (6%) for crisp arcade pop without clipping HUD
                half3 c = acc.rgb;
                half3 filmic = c * c * (3.0 - 2.0 * c);
                acc.rgb = mix(c, filmic, half(0.06 + uBlur * 0.05));
                return acc;
            }
        """
    }
}
