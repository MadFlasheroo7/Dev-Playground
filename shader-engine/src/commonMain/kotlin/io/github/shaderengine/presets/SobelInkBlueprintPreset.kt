package io.github.shaderengine.presets

import org.intellij.lang.annotations.Language

/**
 * Sobel Ink & CAD Blueprint Edge-Detection Lens Preset.
 *
 * Uses 4-tap neighbor gradient sampling via [content.eval] to convert live Compose UI
 * or CameraX viewfinder feeds into glowing cyan wireframe blueprints or crisp ink sketches.
 */
object SobelInkBlueprintPreset {
    @Language("AGSL")
    const val SHADER = """
        uniform shader content;
        uniform float2 resolution;
        uniform float time;
        uniform float2 pointer;
        uniform float p1; // Edge Sensitivity Gain (0.5 .. 4.0)
        uniform float p2; // Blueprint vs White-Paper Ink Mix (0.0 .. 1.0)
        uniform float p3; // Scanline Sweep Intensity (0.0 .. 1.0)

        float luma(half4 c) {
            return dot(c.rgb, half3(0.299, 0.587, 0.114));
        }

        half4 main(float2 fragCoord) {
            float stepPx = 1.5;
            half4 center = content.eval(fragCoord);

            float cL = luma(content.eval(clamp(fragCoord + float2(-stepPx, 0.0), float2(0.0), resolution)));
            float cR = luma(content.eval(clamp(fragCoord + float2( stepPx, 0.0), float2(0.0), resolution)));
            float cU = luma(content.eval(clamp(fragCoord + float2(0.0, -stepPx), float2(0.0), resolution)));
            float cD = luma(content.eval(clamp(fragCoord + float2(0.0,  stepPx), float2(0.0), resolution)));

            float gx = cR - cL;
            float gy = cD - cU;
            float edge = sqrt(gx * gx + gy * gy) * max(p1, 0.2) * 3.0;
            edge = smoothstep(0.15, 0.85, edge);

            // Subtle architectural blueprint grid
            float gridX = smoothstep(0.95, 1.0, abs(cos(fragCoord.x * 0.065)));
            float gridY = smoothstep(0.95, 1.0, abs(cos(fragCoord.y * 0.065)));
            float grid = max(gridX, gridY) * 0.22;

            // Moving laser scan sweep synced to pointer/time
            float scanY = fract(time * 0.22) * max(resolution.y, 1.0);
            float scan = exp(-abs(fragCoord.y - scanY) * 0.04) * clamp(p3, 0.0, 1.0);

            // Blueprint mode (0.0): deep navy + glowing cyan lines
            half3 blueprintBg = half3(0.02, 0.09, 0.22) + half3(0.08, 0.25, 0.45) * half(grid);
            half3 blueprintCol = blueprintBg + half3(0.25, 0.90, 1.0) * half(edge + scan * 0.55);

            // Ink sketch mode (1.0): warm paper + dark graphite ink lines
            half3 paperBg = half3(0.96, 0.94, 0.89);
            half3 inkCol = mix(paperBg, half3(0.08, 0.09, 0.12), half(edge)) - half3(0.0, 0.1, 0.15) * half(scan * 0.2);

            half3 modeCol = mix(blueprintCol, inkCol, half(clamp(p2, 0.0, 1.0)));

            // Interactive spotlight reveal near pointer showing raw original colors
            float hasPointer = (pointer.x > 1.0 || pointer.y > 1.0) ? 1.0 : 0.0;
            float reveal = smoothstep(130.0, 70.0, length(fragCoord - pointer)) * hasPointer;
            half3 finalRgb = mix(modeCol * center.a, center.rgb, half(reveal));

            return half4(clamp(min(finalRgb, half3(center.a)), half3(0.0), half3(1.0)), center.a);
        }
    """
}
