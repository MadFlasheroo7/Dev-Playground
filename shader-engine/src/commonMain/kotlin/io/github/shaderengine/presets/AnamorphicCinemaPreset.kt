package io.github.shaderengine.presets

import org.intellij.lang.annotations.Language

/**
 * Anamorphic Cinema Lens Preset.
 *
 * Applies subtle barrel lens curvature, warm halation bloom on highlights, horizontal cyan
 * anamorphic lens flare streaks, and luminance-aware film grain (smoothing gradient banding).
 */
object AnamorphicCinemaPreset {
    @Language("AGSL")
    const val SHADER = """
        uniform shader content;
        uniform float2 resolution;
        uniform float time;
        uniform float2 pointer;
        uniform float p1; // Anamorphic Flare Intensity (0.0 .. 1.5)
        uniform float p2; // Film Grain & Halation (0.0 .. 1.0)
        uniform float p3; // Cinema Vignette & Letterbox Crop (0.0 .. 1.0)

        float hash21(float2 p) {
            float3 p3 = fract(float3(p.xyx) * 0.1031);
            p3 += dot(p3, p3.yzx + 33.33);
            return fract((p3.x + p3.y) * p3.z);
        }

        half4 main(float2 fragCoord) {
            float2 safeRes = max(resolution, float2(1.0));
            float2 uv = fragCoord / safeRes;
            float2 centered = uv - 0.5;

            // Gentle anamorphic barrel warp
            float r2 = dot(centered, centered);
            float2 barrelUv = centered * (1.0 + r2 * 0.12) + 0.5;
            float2 sampleCoord = clamp(barrelUv * safeRes, float2(0.0), safeRes);

            half4 base = content.eval(sampleCoord);

            // Horizontal 5-tap anamorphic streak extraction from bright highlights
            half3 streak = half3(0.0);
            float spread = 14.0;
            for (int i = -2; i <= 2; i++) {
                float offset = float(i) * spread;
                half4 s = content.eval(clamp(sampleCoord + float2(offset, 0.0), float2(0.0), safeRes));
                float lum = dot(s.rgb, half3(0.299, 0.587, 0.114));
                float bright = smoothstep(0.62, 1.0, lum);
                streak += s.rgb * half(bright);
            }
            streak /= half(5.0);

            half3 anamorphicCyan = streak * half3(0.28, 0.72, 1.15) * half(max(p1, 0.0));
            half3 halationWarm = streak * half3(1.1, 0.45, 0.18) * half(clamp(p2, 0.0, 1.0) * 0.45);

            // Subtle cinema teal-and-orange split toning
            float baseLuma = dot(base.rgb, half3(0.299, 0.587, 0.114));
            half3 shadows = base.rgb * half3(0.88, 0.98, 1.08);
            half3 highlights = base.rgb * half3(1.06, 0.99, 0.92);
            half3 graded = mix(shadows, highlights, half(smoothstep(0.2, 0.8, baseLuma)));

            // Temporal film grain
            float grain = (hash21(fragCoord + fract(time * 24.0) * 197.0) - 0.5) * clamp(p2, 0.0, 1.0) * 0.07;

            // Optical vignette + subtle letterbox tinting
            float vig = 1.0 - r2 * (0.45 + clamp(p3, 0.0, 1.0) * 0.85);
            float barFactor = smoothstep(0.46, 0.48, abs(centered.y)) * clamp(p3, 0.0, 1.0);

            half3 col = (graded + anamorphicCyan + halationWarm) * half(max(vig, 0.15)) + half(grain) * base.a;
            col = mix(col, half3(0.0), half(barFactor * 0.92));

            return half4(clamp(min(col, half3(base.a)), half3(0.0), half3(1.0)), base.a);
        }
    """
}
