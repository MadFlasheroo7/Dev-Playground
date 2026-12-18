package io.github.shaderengine.presets

import org.intellij.lang.annotations.Language

/**
 * Outrun Synthwave Horizon Grid Generative Canvas Preset.
 *
 * Perspective ray-plane neon laser grid, sliced retro sunset orb, and procedural
 * silhouette mountains driven by pointer steering and device tilt pitch.
 */
object OutrunHorizonGridPreset {
    @Language("AGSL")
    const val SHADER = """
        uniform float2 resolution;
        uniform float time;
        uniform float2 pointer;
        uniform float pointerStrength;
        uniform float2 uTilt;
        uniform float uSpecularBoost;
        uniform float p1; // Grid Glow Intensity (0.5 .. 2.0)
        uniform float p2; // Sun Slice Density (4.0 .. 14.0)
        uniform float p3; // Forward Cruise Speed (0.2 .. 2.5)

        float hash11(float p) {
            p = fract(p * 0.1031);
            p *= p + 33.33;
            p *= p + p;
            return fract(p);
        }

        float ridge(float x) {
            float i = floor(x);
            float f = fract(x);
            float u = f * f * (3.0 - 2.0 * f);
            return mix(hash11(i), hash11(i + 1.0), u);
        }

        half4 main(float2 fragCoord) {
            float minRes = max(min(resolution.x, resolution.y), 1.0);
            float2 uv = (fragCoord - resolution * 0.5) / minRes;
            float2 touchUv = (pointer - resolution * 0.5) / minRes;
            float t = time * max(p3, 0.1);

            float horizonY = clamp(0.04 + uTilt.y * 0.18, -0.25, 0.25);
            float steerX = clamp(touchUv.x * (0.4 + pointerStrength * 0.4) + uTilt.x * 0.2, -0.5, 0.5);

            // Upper sky gradient (twilight magenta -> deep indigo)
            float skyT = clamp((-uv.y + horizonY + 0.5) * 1.1, 0.0, 1.0);
            float3 col = mix(float3(0.04, 0.01, 0.12), float3(0.26, 0.03, 0.28), skyT);

            // Retro sliced sunset orb
            float2 sunCenter = float2(steerX * 0.35, horizonY - 0.18);
            float dSun = length(uv - sunCenter);
            float sunRadius = 0.22;
            if (dSun < sunRadius && uv.y < horizonY + 0.04) {
                float sunGrad = clamp((uv.y - (sunCenter.y - sunRadius)) / (sunRadius * 2.0), 0.0, 1.0);
                float3 sunCol = mix(float3(1.0, 0.92, 0.25), float3(1.0, 0.12, 0.48), sunGrad);
                float sliceFreq = max(p2, 4.0);
                float sliceMask = step(0.22 * sunGrad, fract((uv.y - horizonY) * sliceFreq));
                col = mix(col, sunCol * max(uSpecularBoost, 1.0), sliceMask * smoothstep(sunRadius, sunRadius - 0.008, dSun));
            }

            // Star speckles above horizon
            if (uv.y < horizonY) {
                float2 sId = floor(uv * 32.0);
                float h = hash11(sId.x * 13.7 + sId.y * 91.3);
                if (h > 0.93) {
                    col += float3(0.9, 0.95, 1.0) * (0.5 + 0.5 * sin(t * 4.0 + h * 40.0)) * 0.7;
                }
            }

            // Procedural jagged neon horizon mountain range
            float mtnH = (ridge(uv.x * 4.5 + steerX * 2.0) * 0.11 + ridge(uv.x * 11.0) * 0.04) * smoothstep(0.0, 0.45, abs(uv.x) + 0.12);
            if (uv.y < horizonY && uv.y > horizonY - mtnH) {
                col = float3(0.04, 0.01, 0.10);
                float crest = smoothstep(0.012, 0.0, abs(uv.y - (horizonY - mtnH)));
                col += float3(0.98, 0.24, 0.76) * crest * 1.1;
            }

            // Perspective ground laser grid below horizon
            if (uv.y >= horizonY) {
                float py = max(uv.y - horizonY, 0.012);
                float z = 0.28 / py;
                float gx = (uv.x - steerX * 0.25) * z;
                float gz = z + t * 2.2;

                float lineX = abs(fract(gx * 1.4 - 0.5) - 0.5) / max(0.012 * z, 0.012);
                float lineZ = abs(fract(gz * 1.2 - 0.5) - 0.5) / max(0.015 * z, 0.015);
                float grid = max(smoothstep(1.4, 0.0, lineX), smoothstep(1.4, 0.0, lineZ));
                float fade = exp(-z * 0.16);

                float3 ground = float3(0.03, 0.01, 0.08);
                float3 neon = mix(float3(0.0, 0.92, 1.0), float3(1.0, 0.18, 0.72), clamp(fade, 0.0, 1.0));
                col = ground + neon * grid * fade * max(p1, 0.3) * max(uSpecularBoost, 1.0);
            }

            // Horizon glow bloom line
            float hGlow = exp(-abs(uv.y - horizonY) * 28.0);
            col += float3(1.0, 0.25, 0.78) * hGlow * 0.55;

            return half4(clamp(half3(col), half3(0.0), half3(1.0)), half(1.0));
        }
    """
}
