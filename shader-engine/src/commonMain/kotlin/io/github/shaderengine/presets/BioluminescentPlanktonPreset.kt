package io.github.shaderengine.presets

import org.intellij.lang.annotations.Language

/**
 * Bioluminescent Plankton Generative Canvas Preset.
 *
 * Deep-sea fluid curl turbulence that remains dimly ambient until stirred by pointer
 * velocity and press impulses, igniting swirling cyan-emerald dinoflagellate wakes.
 */
object BioluminescentPlanktonPreset {
    @Language("AGSL")
    const val SHADER = """
        uniform float2 resolution;
        uniform float time;
        uniform float2 pointer;
        uniform float2 velocity;
        uniform float pointerStrength;
        uniform float2 uTilt;
        uniform float uSpecularBoost;
        uniform float p1; // Wake Glow Intensity (0.5 .. 2.0)
        uniform float p2; // Plankton Swarm Scale (0.5 .. 2.0)
        uniform float p3; // Curl Swirl Speed (0.2 .. 2.0)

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
            for (int i = 0; i < 4; i++) {
                v += a * noise(p);
                p = float2(0.8 * p.x - 0.6 * p.y, 0.6 * p.x + 0.8 * p.y) * 2.05;
                a *= 0.5;
            }
            return v;
        }

        half4 main(float2 fragCoord) {
            float minRes = max(min(resolution.x, resolution.y), 1.0);
            float2 uv = (fragCoord - resolution * 0.5) / minRes;
            float2 touchUv = (pointer - resolution * 0.5) / minRes;
            float t = time * max(p3, 0.1) * 0.6;

            // Abyssal water background
            float3 col = mix(float3(0.01, 0.03, 0.07), float3(0.02, 0.06, 0.11), clamp(0.5 - uv.y, 0.0, 1.0));

            // Pointer wake disturbance & velocity streak
            float speedMag = clamp(length(velocity) / 900.0, 0.0, 2.0);
            float2 velDir = velocity / max(length(velocity), 1.0);
            float2 rel = uv - touchUv;
            float dTouch = length(rel);
            float wakeProj = dot(rel, -velDir);
            float wakeMask = exp(-dTouch * 4.2) * (0.4 + pointerStrength * 0.7 + speedMag * 0.8);
            float streak = exp(-length(rel - velDir * clamp(wakeProj, -0.35, 0.0)) * 8.0) * speedMag;
            float energy = clamp(wakeMask + streak * 0.9, 0.0, 1.8);

            // Swirling curl field modulated by disturbance
            float swarm = max(p2, 0.3) * 5.0;
            float2 q = uv * swarm + uTilt * 0.25;
            float f1 = fbm(q + float2(t * 0.35, -t * 0.25));
            float f2 = fbm(q + float2(f1 * 2.4 + energy * 1.4, -f1 * 2.1 + t * 0.4));

            // Microscopic bioluminescent cells
            float2 cellUv = uv * (swarm * 4.5) + float2(f1, f2) * 1.8;
            float2 cellId = floor(cellUv);
            float2 cellF = fract(cellUv) - 0.5;
            float seed = hash21(cellId);
            float sparkle = smoothstep(0.28, 0.02, length(cellF - (float2(seed, fract(seed * 29.1)) - 0.5) * 0.5));
            float pulse = 0.5 + 0.5 * sin(t * 4.0 + seed * 31.4);

            // Combine ambient slow drift + pointer-ignited surge
            float filament = pow(clamp(f2, 0.0, 1.0), 2.5);
            float bio = (filament * (0.28 + energy * 1.45) + sparkle * (0.12 + energy * 1.2) * pulse) * max(p1, 0.2);

            float3 glowCol = mix(float3(0.0, 0.65, 1.0), float3(0.15, 1.0, 0.78), clamp(f1 * 1.3, 0.0, 1.0));
            col += glowCol * bio * max(uSpecularBoost, 1.0);

            // Subtle core bloom directly around active touch
            col += float3(0.35, 0.95, 1.0) * exp(-dTouch * 12.0) * (0.25 + pointerStrength * 0.45);

            return half4(clamp(half3(col), half3(0.0), half3(1.0)), half(1.0));
        }
    """
}
