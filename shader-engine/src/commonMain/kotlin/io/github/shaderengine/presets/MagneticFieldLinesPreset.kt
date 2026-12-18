package io.github.shaderengine.presets

import org.intellij.lang.annotations.Language

/**
 * Magnetic Field Lines Generative Canvas Preset.
 *
 * Plots real-time electromagnetic equipotential & dipole flux contours between orbital
 * poles and the user's active touch dipole, complete with plasma arc filaments.
 */
object MagneticFieldLinesPreset {
    @Language("AGSL")
    const val SHADER = """
        uniform float2 resolution;
        uniform float time;
        uniform float2 pointer;
        uniform float pointerStrength;
        uniform float2 uTilt;
        uniform float uSpecularBoost;
        uniform float p1; // Contour Line Density (6.0 .. 28.0)
        uniform float p2; // Dipole Separation (0.1 .. 0.45)
        uniform float p3; // Flux Oscillation Speed (0.2 .. 2.0)

        half4 main(float2 fragCoord) {
            float minRes = max(min(resolution.x, resolution.y), 1.0);
            float2 uv = (fragCoord - resolution * 0.5) / minRes;
            float2 touchUv = (pointer - resolution * 0.5) / minRes;
            float t = time * max(p3, 0.1);

            // Fixed orbiting north/south poles + interactive pointer pole
            float sep = clamp(p2, 0.1, 0.45);
            float2 poleA = float2(-sep * cos(t * 0.4), sep * 0.5 * sin(t * 0.35)) + uTilt * 0.08;
            float2 poleB = float2(sep * cos(t * 0.4), -sep * 0.5 * sin(t * 0.35)) + uTilt * 0.08;
            float hasTouch = (pointer.x > 1.0 || pointer.y > 1.0) ? 1.0 : 0.0;
            float2 poleC = mix(float2(0.0, 0.0), touchUv, hasTouch);

            float2 dA = uv - poleA;
            float2 dB = uv - poleB;
            float2 dC = uv - poleC;

            float rA = max(length(dA), 0.015);
            float rB = max(length(dB), 0.015);
            float rC = max(length(dC), 0.015);

            // Dipole angular flux stream function: sum of signed angles (GLSL atan(y, x))
            float thetaA = atan(dA.y, dA.x);
            float thetaB = atan(dB.y, dB.x);
            float thetaC = atan(dC.y, dC.x);
            float touchWeight = (0.8 + pointerStrength * 0.8) * hasTouch;
            float flux = thetaA - thetaB + thetaC * touchWeight;

            // Equipotential scalar field
            float potential = (1.0 / rA) - (1.0 / rB) + (touchWeight * 0.65 / rC);

            float freq = max(p1, 4.0);
            float fluxLines = abs(sin(flux * freq * 0.5 - t * 2.5));
            float isoLines = abs(sin(potential * freq * 0.35));

            float lineMask = smoothstep(0.18, 0.02, fluxLines);
            float potMask = smoothstep(0.12, 0.02, isoLines) * 0.35;

            float3 bg = float3(0.02, 0.03, 0.07);
            float3 fluxCol = mix(float3(0.15, 0.72, 1.0), float3(0.85, 0.35, 1.0), clamp(abs(potential) * 0.12, 0.0, 1.0));
            float3 col = bg + fluxCol * (lineMask * 0.85 + potMask) * max(uSpecularBoost, 1.0);

            // Glowing pole cores
            col += float3(0.25, 0.85, 1.0) * exp(-rA * 18.0) * 1.2;
            col += float3(1.0, 0.35, 0.55) * exp(-rB * 18.0) * 1.2;
            if (hasTouch > 0.5) {
                col += float3(0.4, 1.0, 0.82) * exp(-rC * 16.0) * (1.0 + pointerStrength * 0.8);
            }

            return half4(clamp(half3(col), half3(0.0), half3(1.0)), half(1.0));
        }
    """
}
