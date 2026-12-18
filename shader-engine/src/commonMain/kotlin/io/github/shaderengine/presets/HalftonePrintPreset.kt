package io.github.shaderengine.presets

import org.intellij.lang.annotations.Language

/**
 * Halftone Pop-Art Print Lens Preset.
 *
 * Screens underlying UI content into rotated CMYK / monochrome halftone dot grids based on
 * local pixel luminance, with interactive zoom focus around the pointer.
 */
object HalftonePrintPreset {
    @Language("AGSL")
    const val SHADER = """
        uniform shader content;
        uniform float2 resolution;
        uniform float time;
        uniform float2 pointer;
        uniform float p1; // Dot Grid Density / Pitch (4.0 .. 18.0 px)
        uniform float p2; // Color vs Monochrome Pop-Art Ink (0.0 .. 1.0)
        uniform float p3; // Contrast & Paper Brightness (0.5 .. 1.5)

        float2 rotate2d(float2 v, float a) {
            float c = cos(a);
            float s = sin(a);
            return float2(c * v.x - s * v.y, s * v.x + c * v.y);
        }

        float dotMask(float2 p, float pitch, float angle, float radiusRatio) {
            float2 r = rotate2d(p, angle) / pitch;
            float2 gv = fract(r) - 0.5;
            return smoothstep(radiusRatio + 0.06, radiusRatio - 0.06, length(gv));
        }

        half4 main(float2 fragCoord) {
            half4 src = content.eval(fragCoord);
            float pitch = max(p1, 4.0);

            // Boost halftone cell size slightly near active touch for tactile inspection
            float hasTouch = (pointer.x > 1.0 || pointer.y > 1.0) ? 1.0 : 0.0;
            float zoom = 1.0 + exp(-length(fragCoord - pointer) * 0.008) * 0.45 * hasTouch;
            float effPitch = pitch * zoom;

            half3 boosted = clamp(src.rgb * half(max(p3, 0.4)), half3(0.0), half3(1.0));
            float lum = dot(boosted, half3(0.299, 0.587, 0.114));

            // Monochrome comic ink grid (45 degrees)
            float monoDot = dotMask(fragCoord, effPitch, 0.785398, (1.0 - lum) * 0.62);
            half3 paperCol = half3(0.96, 0.94, 0.89);
            half3 monoResult = mix(paperCol, half3(0.07, 0.08, 0.12), half(monoDot));

            // Multi-angle RGB / Neon Pop-Art screening
            float rDot = dotMask(fragCoord, effPitch, 0.261799, float(boosted.r) * 0.58);
            float gDot = dotMask(fragCoord, effPitch, 1.308997, float(boosted.g) * 0.58);
            float bDot = dotMask(fragCoord, effPitch, 0.785398, float(boosted.b) * 0.58);
            half3 popResult = half3(rDot, gDot, bDot) * half(0.92) + half3(0.04, 0.05, 0.08);

            half3 finalRgb = mix(popResult, monoResult, half(clamp(p2, 0.0, 1.0))) * src.a;
            return half4(clamp(min(finalRgb, half3(src.a)), half3(0.0), half3(1.0)), src.a);
        }
    """
}
