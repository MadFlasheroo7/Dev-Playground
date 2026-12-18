package io.github.shaderengine.presets

import org.intellij.lang.annotations.Language

/**
 * Underwater Snell's-Law Refraction & Caustics Lens Preset.
 *
 * Submerges the live UI hierarchy or camera stream beneath rippling water waves with
 * sinusoidal surface refraction, scrolling Voronoi caustic highlights, and teal depth tinting.
 */
object UnderwaterSnellPreset {
    @Language("AGSL")
    const val SHADER = """
        uniform shader content;
        uniform float2 resolution;
        uniform float time;
        uniform float2 pointer;
        uniform float p1; // Wave Refraction Strength (0.2 .. 2.0)
        uniform float p2; // Caustic Shimmer Opacity (0.0 .. 1.0)
        uniform float p3; // Aqua Depth Absorption (0.0 .. 0.8)

        float2 hash22(float2 p) {
            float3 p3 = fract(float3(p.xyx) * float3(0.1031, 0.1030, 0.0973));
            p3 += dot(p3, p3.yzx + 33.33);
            return fract((p3.xx + p3.yz) * p3.zy);
        }

        float voronoiCaustic(float2 uv, float t) {
            float2 i = floor(uv);
            float2 f = fract(uv);
            float md = 1.0;
            for (int y = -1; y <= 1; y++) {
                for (int x = -1; x <= 1; x++) {
                    float2 nb = float2(float(x), float(y));
                    float2 pt = 0.5 + 0.42 * sin(t + 6.2831 * hash22(i + nb));
                    md = min(md, length(nb + pt - f));
                }
            }
            return pow(clamp(md * 1.25, 0.0, 1.0), 3.0);
        }

        half4 main(float2 fragCoord) {
            float2 safeRes = max(resolution, float2(1.0));
            float2 uv = fragCoord / safeRes;

            // Gentle Snell refraction waves + pointer touch ripple
            float strength = max(p1, 0.1) * 9.0;
            float2 waveDisp = float2(
                sin(uv.y * 18.0 + time * 2.4) + cos(uv.x * 11.0 - time * 1.9),
                cos(uv.x * 16.0 - time * 2.1) + sin(uv.y * 13.0 + time * 1.7)
            ) * strength;

            float hasTouch = (pointer.x > 1.0 || pointer.y > 1.0) ? 1.0 : 0.0;
            float dTouch = length(fragCoord - pointer);
            float2 dir = (fragCoord - pointer) / max(dTouch, 1.0);
            waveDisp += dir * sin(dTouch * 0.07 - time * 8.0) * exp(-dTouch * 0.008) * strength * 1.8 * hasTouch;

            float2 refrCoord = clamp(fragCoord + waveDisp, float2(0.0), safeRes);
            half4 src = content.eval(refrCoord);

            // Overlay caustic light net
            float c1 = voronoiCaustic(uv * 5.0 + float2(time * 0.12, -time * 0.08), time * 1.1);
            float c2 = voronoiCaustic(uv * 7.2 - float2(time * 0.09, time * 0.11), time * 1.3);
            float caustic = (c1 + c2) * 0.5 * clamp(p2, 0.0, 1.0);

            half3 waterTint = mix(src.rgb, src.rgb * half3(0.45, 0.90, 1.05), half(clamp(p3, 0.0, 0.85)));
            half3 finalRgb = waterTint + half3(0.45, 0.92, 1.0) * half(caustic * 0.75 * src.a);

            return half4(clamp(min(finalRgb, half3(src.a)), half3(0.0), half3(1.0)), src.a);
        }
    """
}
