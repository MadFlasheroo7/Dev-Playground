package io.github.shaderengine.presets

import org.intellij.lang.annotations.Language

/**
 * Polar Aurora Borealis Generative Canvas Preset.
 *
 * Domain-warped fBm ribbon curtains drifting across a parallax twilight starfield.
 * Pointer drags bend magnetic field curtains while [uTilt] offsets star depth parallax.
 */
object AuroraBorealisPreset {
    @Language("AGSL")
    const val SHADER = """
        uniform float2 resolution;
        uniform float time;
        uniform float2 pointer;
        uniform float pointerStrength;
        uniform float2 uTilt;
        uniform float uSpecularBoost;
        uniform float p1; // Curtain Intensity (0.5 .. 2.0)
        uniform float p2; // Ribbon Curl / Warp (0.2 .. 1.8)
        uniform float p3; // Drift Speed (0.2 .. 2.0)

        float hash21(float2 p) {
            float3 p3 = fract(float3(p.xyx) * 0.1031);
            p3 += dot(p3, p3.yzx + 33.33);
            return fract((p3.x + p3.y) * p3.z);
        }

        float noise(float2 p) {
            float2 i = floor(p);
            float2 f = fract(p);
            float2 u = f * f * (3.0 - 2.0 * f);
            return mix(
                mix(hash21(i + float2(0.0, 0.0)), hash21(i + float2(1.0, 0.0)), u.x),
                mix(hash21(i + float2(0.0, 1.0)), hash21(i + float2(1.0, 1.0)), u.x),
                u.y
            );
        }

        float fbm(float2 p) {
            float v = 0.0;
            float a = 0.5;
            for (int i = 0; i < 5; i++) {
                v += a * noise(p);
                p = float2(0.8 * p.x - 0.6 * p.y, 0.6 * p.x + 0.8 * p.y) * 2.03;
                a *= 0.5;
            }
            return v;
        }

        half4 main(float2 fragCoord) {
            float minRes = max(min(resolution.x, resolution.y), 1.0);
            float2 uv = (fragCoord - resolution * 0.5) / minRes;
            float2 touchUv = (pointer - resolution * 0.5) / minRes;
            float t = time * max(p3, 0.1) * 0.45;

            // Night sky gradient
            float skyY = clamp(fragCoord.y / max(resolution.y, 1.0), 0.0, 1.0);
            float3 col = mix(float3(0.02, 0.08, 0.14), float3(0.01, 0.02, 0.06), skyY);

            // Parallax stars with twinkle
            float2 starUv = (uv + uTilt * 0.08) * 18.0;
            float2 starId = floor(starUv);
            float2 starF = fract(starUv) - 0.5;
            float starSeed = hash21(starId);
            if (starSeed > 0.86) {
                float d = length(starF - (float2(starSeed, fract(starSeed * 17.3)) - 0.5) * 0.5);
                float twinkle = 0.55 + 0.45 * sin(t * 5.0 + starSeed * 62.0);
                float star = smoothstep(0.09, 0.0, d) * twinkle;
                col += float3(0.75, 0.88, 1.0) * star;
            }

            // Pointer magnetic deflection
            float2 toTouch = uv - touchUv;
            float touchDist = length(toTouch);
            float deflect = exp(-touchDist * 3.0) * (0.35 + pointerStrength * 0.45);
            float2 warpedUv = uv + float2(toTouch.y, -toTouch.x) * deflect;

            // Multi-layered aurora ribbons
            float intensity = max(p1, 0.2) * max(uSpecularBoost, 1.0) * 0.55;
            float curl = max(p2, 0.1);
            float3 auroraAcc = float3(0.0);

            for (int i = 0; i < 6; i++) {
                float fi = float(i);
                float yOffset = -0.15 + fi * 0.09;
                float n = fbm(float2(warpedUv.x * 2.2 + t + fi * 1.7, warpedUv.y * 0.8 - t * 0.35) * curl);
                float wave = sin(warpedUv.x * 3.1 + n * 4.5 + t * 1.4 + fi) * 0.18;
                float bandDist = abs(warpedUv.y - yOffset + wave);
                float ribbon = exp(-bandDist * 14.0) * (0.4 + 0.6 * n);
                // Vertical aurora ray streaks
                float rays = 0.6 + 0.4 * noise(float2(warpedUv.x * 16.0 + n * 3.0, t * 1.8));
                float3 ribbonCol = mix(
                    float3(0.08, 0.95, 0.58),
                    float3(0.55, 0.25, 0.98),
                    clamp(fi / 5.0 + (n - 0.4) * 0.5, 0.0, 1.0)
                );
                auroraAcc += ribbonCol * ribbon * rays * (0.28 + 0.1 * sin(fi + t));
            }

            // Distant horizon silhouette reflection
            float horizon = smoothstep(0.32, 0.48, uv.y);
            col += auroraAcc * intensity * (1.0 - horizon * 0.65);

            return half4(clamp(half3(col), half3(0.0), half3(1.0)), half(1.0));
        }
    """
}
