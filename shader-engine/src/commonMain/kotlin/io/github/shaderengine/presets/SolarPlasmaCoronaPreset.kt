package io.github.shaderengine.presets

import org.intellij.lang.annotations.Language

/**
 * Solar Plasma & Corona Generative Canvas Preset.
 *
 * Animated 3D spherical granulation plasma with blazing coronal prominence flares,
 * tilt-responsive perspective shift, and pointer solar-flare eruptions.
 */
object SolarPlasmaCoronaPreset {
    @Language("AGSL")
    const val SHADER = """
        uniform float2 resolution;
        uniform float time;
        uniform float2 pointer;
        uniform float pointerStrength;
        uniform float2 uTilt;
        uniform float uSpecularBoost;
        uniform float p1; // Corona Flare Intensity (0.5 .. 2.0)
        uniform float p2; // Granulation Scale (2.0 .. 8.0)
        uniform float p3; // Rotation & Boil Speed (0.2 .. 2.0)

        float hash31(float3 p) {
            p = fract(p * 0.1031);
            p += dot(p, p.yzx + 33.33);
            return fract((p.x + p.y) * p.z);
        }

        float noise3(float3 p) {
            float3 i = floor(p);
            float3 f = fract(p);
            f = f * f * (3.0 - 2.0 * f);
            float n000 = hash31(i + float3(0.0, 0.0, 0.0));
            float n100 = hash31(i + float3(1.0, 0.0, 0.0));
            float n010 = hash31(i + float3(0.0, 1.0, 0.0));
            float n110 = hash31(i + float3(1.0, 1.0, 0.0));
            float n001 = hash31(i + float3(0.0, 0.0, 1.0));
            float n101 = hash31(i + float3(1.0, 0.0, 1.0));
            float n011 = hash31(i + float3(0.0, 1.0, 1.0));
            float n111 = hash31(i + float3(1.0, 1.0, 1.0));
            float nx00 = mix(n000, n100, f.x);
            float nx10 = mix(n010, n110, f.x);
            float nx01 = mix(n001, n101, f.x);
            float nx11 = mix(n011, n111, f.x);
            return mix(mix(nx00, nx10, f.y), mix(nx01, nx11, f.y), f.z);
        }

        float fbm3(float3 p) {
            float v = 0.0;
            float a = 0.5;
            for (int i = 0; i < 4; i++) {
                v += a * noise3(p);
                p = p * 2.04 + float3(0.3, -0.2, 0.15);
                a *= 0.5;
            }
            return v;
        }

        half4 main(float2 fragCoord) {
            float minRes = max(min(resolution.x, resolution.y), 1.0);
            float2 uv = (fragCoord - resolution * 0.5) / minRes;
            float2 touchUv = (pointer - resolution * 0.5) / minRes;
            float t = time * max(p3, 0.1) * 0.5;

            float2 center = uTilt * 0.08;
            float2 d = uv - center;
            float r = length(d);
            float sunRadius = 0.30;

            float3 col = float3(0.015, 0.008, 0.02);
            float flareGain = max(p1, 0.2) * max(uSpecularBoost, 1.0);

            // Outer volumetric corona rays
            float ang = atan(d.y, d.x);
            float coronaNoise = fbm3(float3(cos(ang) * 2.2, sin(ang) * 2.2, t * 0.8));
            float corona = exp(-max(r - sunRadius, 0.0) * (6.5 - coronaNoise * 3.0)) * coronaNoise * flareGain;
            col += float3(1.0, 0.36, 0.06) * corona * 0.9;

            // Interactive coronal mass ejection pulled toward touch
            float touchBoost = exp(-length(uv - touchUv) * 5.0) * (0.2 + pointerStrength * 0.65);
            col += float3(1.0, 0.68, 0.22) * touchBoost * coronaNoise;

            // Solar photosphere sphere
            if (r < sunRadius) {
                float z = sqrt(max(0.0, sunRadius * sunRadius - r * r));
                float3 nrm = float3(d, z) / sunRadius;
                float c = cos(t * 0.45);
                float s = sin(t * 0.45);
                float3 rotNrm = float3(nrm.x * c - nrm.z * s, nrm.y, nrm.x * s + nrm.z * c);

                float scale = max(p2, 1.5);
                float gran = fbm3(rotNrm * scale + float3(0.0, t * 0.3, 0.0));
                float limbDarkening = pow(max(nrm.z, 0.001), 0.45);
                float heat = clamp(gran * 1.45 * limbDarkening + 0.15, 0.0, 1.2);

                float3 darkSpot = float3(0.45, 0.06, 0.01);
                float3 midPlasma = float3(1.0, 0.42, 0.05);
                float3 hotCore = float3(1.0, 0.94, 0.65);
                float3 sunCol = mix(darkSpot, midPlasma, clamp(heat, 0.0, 1.0));
                sunCol = mix(sunCol, hotCore, clamp((heat - 0.55) * 1.8, 0.0, 1.0));
                float rimEdge = smoothstep(sunRadius, sunRadius - 0.012, r);
                col = mix(col, sunCol * (1.0 + pointerStrength * 0.25), rimEdge);
            }

            return half4(clamp(half3(col), half3(0.0), half3(1.0)), half(1.0));
        }
    """
}
