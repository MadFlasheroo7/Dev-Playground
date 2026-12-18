package io.github.shaderengine.presets

import org.intellij.lang.annotations.Language

/**
 * Ocean Caustics Generative Canvas Preset.
 *
 * Dual-layer cellular Voronoi phase interference producing shimmering underwater
 * light webs, rising micro-bubbles, and radial pointer pressure ripples.
 */
object OceanCausticsPreset {
    @Language("AGSL")
    const val SHADER = """
        uniform float2 resolution;
        uniform float time;
        uniform float2 pointer;
        uniform float pointerStrength;
        uniform float2 uTilt;
        uniform float uSpecularBoost;
        uniform float p1; // Caustic Web Sharpness (0.5 .. 2.5)
        uniform float p2; // Tile Scale (2.0 .. 8.0)
        uniform float p3; // Water Drift Speed (0.2 .. 2.0)

        float2 hash22(float2 p) {
            float3 p3 = fract(float3(p.xyx) * float3(0.1031, 0.1030, 0.0973));
            p3 += dot(p3, p3.yzx + 33.33);
            return fract((p3.xx + p3.yz) * p3.zy);
        }

        float causticLayer(float2 uv, float t) {
            float2 i = floor(uv);
            float2 f = fract(uv);
            float minDist = 1.0;
            for (int y = -1; y <= 1; y++) {
                for (int x = -1; x <= 1; x++) {
                    float2 neighbor = float2(float(x), float(y));
                    float2 pt = hash22(i + neighbor);
                    pt = 0.5 + 0.45 * sin(t + 6.2831 * pt);
                    float d = length(neighbor + pt - f);
                    minDist = min(minDist, d);
                }
            }
            return minDist;
        }

        half4 main(float2 fragCoord) {
            float minRes = max(min(resolution.x, resolution.y), 1.0);
            float2 uv = (fragCoord - resolution * 0.5) / minRes;
            float2 touchUv = (pointer - resolution * 0.5) / minRes;
            float t = time * max(p3, 0.1) * 1.2;

            // Pointer radial pressure wave
            float dTouch = length(uv - touchUv);
            float ripple = sin(dTouch * 28.0 - t * 6.0) * exp(-dTouch * 4.5) * (0.04 + pointerStrength * 0.06);
            float2 dir = (uv - touchUv) / max(dTouch, 0.001);
            float2 pUv = uv + dir * ripple + uTilt * 0.12;

            float scale = max(p2, 1.5);
            float c1 = causticLayer(pUv * scale + float2(t * 0.12, -t * 0.08), t);
            float c2 = causticLayer(pUv * scale * 1.35 + float2(-t * 0.1, t * 0.14), t * 1.15);

            float sharp = max(p1, 0.4) * 2.8;
            float web = pow(clamp((c1 + c2) * 0.55, 0.0, 1.0), sharp);
            float brightCrest = pow(clamp(web * 1.45, 0.0, 1.0), 2.2);

            float depth = clamp(0.65 - uv.y * 0.55, 0.0, 1.0);
            float3 deep = float3(0.01, 0.11, 0.24);
            float3 shallow = float3(0.03, 0.36, 0.56);
            float3 col = mix(deep, shallow, depth);

            col += float3(0.35, 0.90, 1.0) * web * 0.65 * max(uSpecularBoost, 1.0);
            col += float3(0.85, 0.98, 1.0) * brightCrest * 0.45 * max(uSpecularBoost, 1.0);

            return half4(clamp(half3(col), half3(0.0), half3(1.0)), half(1.0));
        }
    """
}
