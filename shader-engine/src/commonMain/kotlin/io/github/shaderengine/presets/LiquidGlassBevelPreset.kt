package io.github.shaderengine.presets

import org.intellij.lang.annotations.Language

/**
 * Liquid Glass Perimeter Bevel Lens Preset.
 *
 * Keeps the central UI crisp and 100% readable while applying thick curved capsule-SDF
 * edge refraction, subtle perimeter RGB dispersion, and [uTilt]-driven Fresnel specular sheen
 * around a floating pill centered on the pointer.
 */
object LiquidGlassBevelPreset {
    @Language("AGSL")
    const val SHADER = """
        uniform shader content;
        uniform float2 resolution;
        uniform float time;
        uniform float2 pointer;
        uniform float2 uTilt;
        uniform float uSpecularBoost;
        uniform float p1; // Bevel Refraction Strength (0.2 .. 2.0)
        uniform float p2; // Pill Half-Size Scale (0.15 .. 0.45)
        uniform float p3; // Chromatic Edge Dispersion (0.0 .. 1.0)

        float sdRoundedBox(float2 p, float2 b, float r) {
            float2 q = abs(p) - b + r;
            return min(max(q.x, q.y), 0.0) + length(max(q, 0.0)) - r;
        }

        half4 main(float2 fragCoord) {
            float minDim = max(min(resolution.x, resolution.y), 1.0);
            float2 center = (pointer.x > 1.0 || pointer.y > 1.0) ? pointer : (resolution * 0.5);

            float sizeScale = clamp(p2, 0.12, 0.48);
            float2 halfSize = float2(minDim * sizeScale * 1.35, minDim * sizeScale * 0.72);
            float cornerR = halfSize.y * 0.45;

            float2 delta = fragCoord - center;
            float sdf = sdRoundedBox(delta, halfSize, cornerR);

            // Outside floating liquid glass capsule -> crisp pass-through
            if (sdf > 0.0) {
                return content.eval(fragCoord);
            }

            // Perimeter bevel thickness (thick glass curve only near the rim; center stays crisp)
            float bevelW = max(minDim * 0.09, 12.0);
            float rimT = clamp(1.0 - (-sdf) / bevelW, 0.0, 1.0);
            float bevelCurve = rimT * rimT;

            // Numeric SDF gradient normal for beveled refraction
            float eps = 2.0;
            float nx = sdRoundedBox(delta + float2(eps, 0.0), halfSize, cornerR) -
                       sdRoundedBox(delta - float2(eps, 0.0), halfSize, cornerR);
            float ny = sdRoundedBox(delta + float2(0.0, eps), halfSize, cornerR) -
                       sdRoundedBox(delta - float2(0.0, eps), halfSize, cornerR);
            float2 nrm = normalize(float2(nx, ny) + float2(0.0001));

            float bend = max(p1, 0.1) * bevelW * 0.65 * bevelCurve;
            float2 refrCoord = clamp(fragCoord - nrm * bend, float2(0.0), resolution);

            // Chromatic split along bevel rim
            float disp = clamp(p3, 0.0, 1.0) * bevelCurve * 8.0;
            half4 baseCol = content.eval(refrCoord);
            half4 rCol = content.eval(clamp(refrCoord + nrm * disp, float2(0.0), resolution));
            half4 bCol = content.eval(clamp(refrCoord - nrm * disp, float2(0.0), resolution));
            half3 refrRgb = half3(rCol.r, baseCol.g, bCol.b);

            // Specular highlight rotated dynamically by uTilt + slow shimmer
            float2 lightVec = normalize(float2(-0.55 + uTilt.x * 0.6, -0.75 - uTilt.y * 0.6));
            float rimAlign = max(0.0, dot(nrm, lightVec));
            float fresnel = pow(rimT, 2.2) * (0.35 + 0.65 * rimAlign) * max(uSpecularBoost, 1.0);
            float innerFrost = mix(0.04, 0.12, rimT);

            half3 glassTint = mix(refrRgb, half3(0.85, 0.95, 1.0) * baseCol.a, half(innerFrost));
            half3 finalRgb = glassTint + half3(0.75, 0.92, 1.0) * half(fresnel * 0.48 * baseCol.a);
            finalRgb = min(finalRgb, half3(baseCol.a));
            return half4(finalRgb, baseCol.a);
        }
    """
}
