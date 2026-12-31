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
        dofStrength: Float = 0.40f,
        themeOrdinal: Int = 0
    ): RenderEffect? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return null
        val s = shader ?: return null
        if (widthPx < 32f || heightPx < 32f) return null
        return updateAndCreateEffect(s, widthPx, heightPx, vpXNorm, vpYNorm, blurStrength, chromaStrength, dofStrength, themeOrdinal)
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
        dofStrength: Float,
        themeOrdinal: Int
    ): RenderEffect {
        // Per-biome Cinematic Split-Tone LUT parameters (Shadow RGB, Highlight RGB, Vibrance, Threshold Bloom)
        val shR: Float
        val shG: Float
        val shB: Float
        val hiR: Float
        val hiG: Float
        val hiB: Float
        val vibrance: Float
        val bloom: Float
        when (themeOrdinal) {
            1 -> { // PACIFIC_COAST: OutRun golden-hour sun + turquoise coastal shadow lift
                shR = 0.91f; shG = 1.01f; shB = 1.07f
                hiR = 1.08f; hiG = 1.03f; hiB = 0.93f
                vibrance = 1.13f; bloom = 0.34f
            }
            2 -> { // DESERT_CANYON: Warm sunset amber highlights + cool deep indigo canyon shadows
                shR = 0.95f; shG = 0.93f; shB = 1.05f
                hiR = 1.10f; hiG = 1.01f; hiB = 0.89f
                vibrance = 1.11f; bloom = 0.32f
            }
            3 -> { // NEON_TOKYO: Crushed midnight navy shadows + crisp electric neon highlight pop + strong HDR bloom
                shR = 0.87f; shG = 0.93f; shB = 1.08f
                hiR = 1.05f; hiG = 1.06f; hiB = 1.14f
                vibrance = 1.18f; bloom = 0.56f
            }
            else -> { // ALPINE_VALLEY: Crisp cool mountain shadows + fresh sunlit highlights
                shR = 0.94f; shG = 0.99f; shB = 1.06f
                hiR = 1.04f; hiG = 1.02f; hiB = 0.97f
                vibrance = 1.10f; bloom = 0.28f
            }
        }
        s.setFloatUniform("uRes", widthPx, heightPx)
        s.setFloatUniform("uCenter", vpXNorm.coerceIn(0.25f, 0.75f), vpYNorm.coerceIn(0.30f, 0.55f))
        s.setFloatUniform("uBlur", blurStrength.coerceIn(0f, 1f))
        s.setFloatUniform("uChroma", chromaStrength.coerceIn(0f, 1f))
        s.setFloatUniform("uDof", dofStrength.coerceIn(0f, 1f))
        s.setFloatUniform("uShadowTint", shR, shG, shB)
        s.setFloatUniform("uHighTint", hiR, hiG, hiB)
        s.setFloatUniform("uVibrance", vibrance)
        s.setFloatUniform("uBloom", bloom)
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
            uniform float3 uShadowTint;
            uniform float3 uHighTint;
            uniform float uVibrance;
            uniform float uBloom;

            half3 brightPass(half3 c) {
                half luma = dot(c, half3(0.299, 0.587, 0.114));
                half w = smoothstep(half(0.72), half(1.0), luma);
                return c * w;
            }

            half3 acesApprox(half3 x) {
                half3 num = x * (half(2.51) * x + half(0.03));
                half3 den = x * (half(2.43) * x + half(0.59)) + half(0.14);
                return clamp(num / den, half(0.0), half(1.0));
            }

            half4 main(float2 fragCoord) {
                float2 uv = fragCoord / uRes;
                float2 delta = uv - uCenter;
                float dist = length(delta);

                // 1. Peripheral Radial Motion Blur (central 36% racing corridor stays 100% razor-sharp)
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

                // 2. Horizon-Only Depth of Field strictly above horizonY (never blurs road/actors)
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

                // 3. Brief outer-edge Chromatic Aberration on Nitro / heavy impact shake
                float chromaAmt = uChroma * edgeMask * 0.0042;
                if (chromaAmt > 0.0002) {
                    float2 cOff = delta * chromaAmt * uRes;
                    half rCh = uContent.eval(fragCoord + cOff).r;
                    half bCh = uContent.eval(fragCoord - cOff).b;
                    acc.r = mix(acc.r, rCh, 0.65);
                    acc.b = mix(acc.b, bCh, 0.65);
                }

                // 4. Optical Threshold Emissive Bloom (4-tap wide bright-pass glow on headlights, sparks, Nitro, neon)
                if (uBloom > 0.02) {
                    float br = 5.2 + uBlur * 2.2;
                    half3 bSum = brightPass(uContent.eval(fragCoord + float2(br, br)).rgb)
                               + brightPass(uContent.eval(fragCoord + float2(-br, br)).rgb)
                               + brightPass(uContent.eval(fragCoord + float2(br, -br)).rgb)
                               + brightPass(uContent.eval(fragCoord + float2(-br, -br)).rgb);
                    acc.rgb += bSum * half(0.25 * uBloom);
                }

                // 5. Cinematic Per-Biome Split-Tone Color Grading + Vibrance + ACES Filmic Tone-Mapping
                half3 c = acc.rgb;
                half luma = dot(c, half3(0.299, 0.587, 0.114));
                half3 gradeTint = mix(half3(uShadowTint), half3(uHighTint), smoothstep(half(0.18), half(0.82), luma));
                c *= gradeTint;
                half3 gray = half3(dot(c, half3(0.299, 0.587, 0.114)));
                c = mix(gray, c, half(uVibrance));
                half3 aces = acesApprox(c * half(1.06));
                acc.rgb = clamp(mix(c, aces, half(0.32)), half(0.0), half(1.0));
                return acc;
            }
        """
    }
}
