package io.github.shaderengine.presets

import org.intellij.lang.annotations.Language

/**
 * GPU-native chromatic smoke trail & fluid plasma simulation.
 *
 * Demonstrates:
 * - 100% Hardware-accelerated GPU fragment simulation running via [Modifier.generativeShaderCanvas].
 * - Double domain-warped fractal Brownian motion (fBm) fluid turbulence.
 * - Interactive pointer velocity shearing and touch wake dissipation.
 * - Physical device tilt [uTilt] gravity drift.
 */
object NeonSmokeTrailPreset {

    @Language("AGSL")
    const val SHADER = """
        uniform float2 resolution;
        uniform float time;
        uniform float2 pointer;
        uniform float2 velocity;
        uniform float pointerStrength;
        uniform float2 uTilt;
        uniform float decay;
        uniform float brushSize;
        uniform float vorticity;

        const float PI = 3.14159265359;

        // Fast procedural noise
        float hash(float2 p) {
            p = fract(p * float2(234.34, 435.345));
            p += dot(p, p + 34.23);
            return fract(p.x * p.y);
        }

        float noise(float2 p) {
            float2 i = floor(p);
            float2 f = fract(p);
            float2 u = f * f * (3.0 - 2.0 * f);
            return mix(
                mix(hash(i), hash(i + float2(1.0, 0.0)), u.x),
                mix(hash(i + float2(0.0, 1.0)), hash(i + float2(1.0, 1.0)), u.x),
                u.y
            );
        }

        float fbm(float2 p) {
            float v = 0.0;
            float a = 0.5;
            float2 shift = float2(100.0);
            float2x2 rot = float2x2(cos(0.5), sin(0.5), -sin(0.5), cos(0.5));
            for (int i = 0; i < 4; ++i) {
                v += a * noise(p);
                p = rot * p * 2.0 + shift;
                a *= 0.5;
            }
            return v;
        }

        half4 main(float2 fragCoord) {
            float minDim = min(resolution.x, resolution.y);
            float2 uv = (fragCoord - resolution * 0.5) / minDim;
            float2 touchUv = (pointer - resolution * 0.5) / minDim;

            // 1. Fluid smoke domain warping driven by velocity & tilt
            float speed = length(velocity) * 0.001;
            float2 drift = uTilt * 0.6;
            float2 flow = uv * 3.2 - float2(0.0, time * 0.35) + drift;

            // Double domain warp: fbm(p + fbm(p + fbm(p)))
            float2 q = float2(
                fbm(flow + float2(0.0, 0.0)),
                fbm(flow + float2(5.2, 1.3))
            );
            float2 r = float2(
                fbm(flow + 4.0 * q + float2(1.7, 9.2) + float2(time * 0.12)),
                fbm(flow + 4.0 * q + float2(8.3, 2.8) - float2(time * 0.10))
            );
            float smokeFbm = fbm(flow + 4.0 * r * (vorticity * 0.5 + 0.5));

            // 2. Interactive touch wake & plasma core
            float distToTouch = length(uv - touchUv);
            float radius = (0.10 * brushSize) + (pointerStrength * 0.12) + (speed * 0.08);
            
            // Trailing wake dissipation
            float wake = smoothstep(radius * 2.8, 0.0, distToTouch);
            float core = smoothstep(radius * 0.7, 0.0, distToTouch);

            // 3. Smoke density modulation with decay persistence
            float density = smokeFbm * 0.55 + wake * (1.3 + pointerStrength * 1.5) + core * 2.0;
            density = pow(density * decay, 1.35);

            // 4. Vivid chromatic neon coloration
            float hue = time * 0.7 + smokeFbm * 2.2 + speed * 0.4;
            half3 c1 = half3(0.05, 0.85, 1.0);  // Cyan
            half3 c2 = half3(0.95, 0.15, 0.85); // Magenta
            half3 c3 = half3(1.0, 0.65, 0.1);   // Amber neon
            
            half3 neon = mix(c1, c2, half(sin(hue) * 0.5 + 0.5));
            neon = mix(neon, c3, half(r.x));
            neon += half3(1.0, 1.0, 1.0) * half(core * 1.6); // Hot white core

            half3 finalColor = neon * half(density);

            return half4(finalColor, half(clamp(density, 0.0, 1.0)));
        }
    """
}
