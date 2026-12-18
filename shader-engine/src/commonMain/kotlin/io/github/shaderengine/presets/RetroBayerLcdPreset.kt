package io.github.shaderengine.presets

import org.intellij.lang.annotations.Language

/**
 * Retro Bayer 4x4 Ordered Dithering & Classic Handheld LCD Lens Preset.
 *
 * Quantizes UI composables into crisp 4-tone GameBoy Olive or Amber CRT phosphor palettes
 * using a 4x4 Bayer dithering matrix with authentic physical LCD pixel gaps.
 */
object RetroBayerLcdPreset {
    @Language("AGSL")
    const val SHADER = """
        uniform shader content;
        uniform float2 resolution;
        uniform float time;
        uniform float2 pointer;
        uniform float p1; // Virtual Pixel Block Size (2.0 .. 10.0)
        uniform float p2; // Palette Mode: 0.0 = Pocket Olive, 1.0 = Amber Phosphor
        uniform float p3; // LCD Pixel Grid Gap Darkness (0.0 .. 0.6)

        float bayer4x4(float2 p) {
            float x = mod(floor(p.x), 4.0);
            float y = mod(floor(p.y), 4.0);
            float idx = y * 4.0 + x;
            if (idx < 0.5) return 0.0 / 16.0;
            if (idx < 1.5) return 8.0 / 16.0;
            if (idx < 2.5) return 2.0 / 16.0;
            if (idx < 3.5) return 10.0 / 16.0;
            if (idx < 4.5) return 12.0 / 16.0;
            if (idx < 5.5) return 4.0 / 16.0;
            if (idx < 6.5) return 14.0 / 16.0;
            if (idx < 7.5) return 6.0 / 16.0;
            if (idx < 8.5) return 3.0 / 16.0;
            if (idx < 9.5) return 11.0 / 16.0;
            if (idx < 10.5) return 1.0 / 16.0;
            if (idx < 11.5) return 9.0 / 16.0;
            if (idx < 12.5) return 15.0 / 16.0;
            if (idx < 13.5) return 7.0 / 16.0;
            if (idx < 14.5) return 13.0 / 16.0;
            return 5.0 / 16.0;
        }

        half3 olivePalette(float q) {
            if (q < 0.16) return half3(0.06, 0.22, 0.06);
            if (q < 0.50) return half3(0.19, 0.38, 0.19);
            if (q < 0.83) return half3(0.55, 0.67, 0.06);
            return half3(0.61, 0.74, 0.06);
        }

        half3 amberPalette(float q) {
            if (q < 0.16) return half3(0.04, 0.02, 0.01);
            if (q < 0.50) return half3(0.32, 0.14, 0.02);
            if (q < 0.83) return half3(0.76, 0.42, 0.04);
            return half3(1.00, 0.78, 0.22);
        }

        half4 main(float2 fragCoord) {
            float px = max(floor(p1 + 0.5), 2.0);
            float2 cell = floor(fragCoord / px);
            float2 snapped = clamp((cell + 0.5) * px, float2(0.0), max(resolution, float2(1.0)));

            half4 src = content.eval(snapped);
            float luma = dot(src.rgb, half3(0.299, 0.587, 0.114));

            float dither = bayer4x4(cell) - 0.5;
            float quantized = clamp(floor((luma + dither * 0.28) * 3.99) / 3.0, 0.0, 1.0);

            half3 retroCol = mix(
                olivePalette(quantized),
                amberPalette(quantized),
                half(clamp(p2, 0.0, 1.0))
            );

            // LCD subpixel grid borders
            float2 cellFract = fract(fragCoord / px);
            float gap = step(0.12, cellFract.x) * step(0.12, cellFract.y);
            float gridDim = mix(1.0 - clamp(p3, 0.0, 0.75), 1.0, gap);

            half3 finalRgb = retroCol * half(gridDim) * src.a;
            return half4(clamp(min(finalRgb, half3(src.a)), half3(0.0), half3(1.0)), src.a);
        }
    """
}
