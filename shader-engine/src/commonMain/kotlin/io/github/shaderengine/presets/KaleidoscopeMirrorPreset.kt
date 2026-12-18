package io.github.shaderengine.presets

import org.intellij.lang.annotations.Language

/**
 * Kaleidoscope Mirror Lens Preset.
 *
 * Folds live UI composables or camera feeds into N-fold radial prism symmetry centered around
 * the active pointer coordinate with smooth angular rotation.
 */
object KaleidoscopeMirrorPreset {
    @Language("AGSL")
    const val SHADER = """
        uniform shader content;
        uniform float2 resolution;
        uniform float time;
        uniform float2 pointer;
        uniform float p1; // Symmetry Sectors (3.0 .. 12.0)
        uniform float p2; // Rotation Velocity (0.0 .. 2.0)
        uniform float p3; // Blend / Originality Mix (0.0 .. 1.0)

        const float PI = 3.14159265359;

        half4 main(float2 fragCoord) {
            float2 safeRes = max(resolution, float2(1.0));
            float2 center = (pointer.x > 1.0 || pointer.y > 1.0) ? pointer : (safeRes * 0.5);
            float2 delta = fragCoord - center;

            float r = length(delta);
            float angle = atan(delta.y, delta.x) + time * p2 * 0.35;

            float sectors = max(floor(p1 + 0.5), 3.0);
            float sectorAngle = (2.0 * PI) / sectors;

            // Mirror fold inside each wedge
            float a = mod(angle, sectorAngle);
            if (a > sectorAngle * 0.5) {
                a = sectorAngle - a;
            }
            a -= time * p2 * 0.15;

            float2 foldedOffset = float2(cos(a), sin(a)) * r;
            float2 sampleCoord = clamp(center + foldedOffset, float2(0.0), safeRes);

            half4 orig = content.eval(fragCoord);
            half4 kaleido = content.eval(sampleCoord);

            // Slight prism edge glow at fold seams
            float seamDist = min(mod(angle, sectorAngle), sectorAngle - mod(angle, sectorAngle));
            float seamGlow = smoothstep(0.04, 0.0, seamDist) * 0.12;

            half4 mixed = mix(kaleido, orig, half(clamp(p3, 0.0, 1.0)));
            half3 finalRgb = mixed.rgb + half3(0.45, 0.85, 1.0) * half(seamGlow) * mixed.a;
            return half4(clamp(min(finalRgb, half3(mixed.a)), half3(0.0), half3(1.0)), mixed.a);
        }
    """
}
