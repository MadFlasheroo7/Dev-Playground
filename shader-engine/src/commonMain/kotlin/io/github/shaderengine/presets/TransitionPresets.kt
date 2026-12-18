package io.github.shaderengine.presets

import org.intellij.lang.annotations.Language

/**
 * High-level categories for organizing dual-input transitions.
 */
enum class TransitionCategory(val title: String) {
    FLUIDS("Fluids"),
    ORIGAMI_3D("3D & Origami"),
    WARPS_PHYSICS("Warps"),
    RETRO_GLITCH("Retro Glitch"),
    LIGHT_PYRO("Light & Pyro"),
    CANVAS("Canvas [API 21+]")
}

/**
 * Geometric algorithms for Pure Canvas transitions.
 */
enum class CanvasTransitionType {
    CIRCULAR_IRIS,
    CLOCK_RADAR_SWEEP,
    DIAGONAL_SLATS,
    DIAMOND_GRID,
    CURTAIN_SPLIT,
    MESH_LIQUID_RIPPLE,
    MESH_SWIRL_VORTEX,
    CHROMATIC_RGB_SPLIT,
    PIXEL_BAYER_DITHER,
    HALFTONE_DISSOLVE,
    SPIRAL_NAUTILUS,
    DOOR_SWING_3D,
    CONCENTRIC_RINGS,
    POLYGON_SHATTER,
    CUBE_PUSH_3D,
    CHECKERBOARD_FLIP_3D,
    STARBURST_IRIS,
    INK_BLOT_SPREAD,
    OPPOSITE_INTERLEAVED_BLINDS
}

/**
 * Production-grade Dual-Input Transition Presets (31 presets across 6 categories).
 *
 * Each AGSL shader declares:
 *   uniform shader imageA;
 *   uniform shader imageB;
 *   uniform float2 resolution;
 *   uniform float progress;
 *   uniform float time;
 *
 * Canvas presets run 100% shader-free down to Android API 21+.
 */
enum class TransitionPreset(
    val title: String,
    val category: TransitionCategory,
    val shaderCode: String,
    val isCanvas: Boolean = false,
    val canvasType: CanvasTransitionType? = null
) {
    // FLUIDS
    LIQUID_MELT("Liquid Melt", TransitionCategory.FLUIDS, LiquidMeltTransition.SHADER),
    DOOM_MELT_DRIP("Doom Melt Drip", TransitionCategory.FLUIDS, DoomMeltDripTransition.SHADER),
    WATER_DROPLET_RIPPLE("Water Droplets", TransitionCategory.FLUIDS, WaterDropletRippleTransition.SHADER),
    SLIME_VISCOUS_TEAR("Slime Viscous Tear", TransitionCategory.FLUIDS, SlimeViscousTearTransition.SHADER),
    THERMAL_HEAT_HAZE("Thermal Heat Haze", TransitionCategory.FLUIDS, ThermalHeatHazeTransition.SHADER),
    MERCURY_BLOB_MORPH("Mercury Metaballs", TransitionCategory.FLUIDS, MercuryBlobMorphTransition.SHADER),
    INK_WATER_DIFFUSION("Ink Water FBloom", TransitionCategory.FLUIDS, InkWaterDiffusionTransition.SHADER),
    FERROFLUID_SPIKES("Ferrofluid Spikes", TransitionCategory.FLUIDS, FerrofluidSpikesTransition.SHADER),
    OCEAN_WAVE_WASH("Ocean Surf Wash", TransitionCategory.FLUIDS, OceanWaveWashTransition.SHADER),
    OIL_SLICK_SWIRL("Oil Slick Swirl", TransitionCategory.FLUIDS, OilSlickSwirlTransition.SHADER),
    MAGMA_LAVA_FLOW("Magma Crust Flow", TransitionCategory.FLUIDS, MagmaLavaFlowTransition.SHADER),
    RAIN_WIPE_DROPS("Raindrop Clear", TransitionCategory.FLUIDS, RainWipeDropsTransition.SHADER),
    HONEY_GLAZE_POUR("Golden Honey Pour", TransitionCategory.FLUIDS, HoneyGlazePourTransition.SHADER),
    GLACIER_ICE_THAW("Glacier Ice Thaw", TransitionCategory.FLUIDS, GlacierIceThawTransition.SHADER),
    SOAP_FOAM_SUDS("Soap Bubble Suds", TransitionCategory.FLUIDS, SoapFoamSudsTransition.SHADER),
    WHIRLPOOL_DRAIN_FLUSH("Whirlpool Drain Vortex", TransitionCategory.FLUIDS, WhirlpoolDrainFlushTransition.SHADER),
    ACID_CORROSION_ETCH("Acid Etch Dissolve", TransitionCategory.FLUIDS, AcidCorrosionEtchTransition.SHADER),
    CHAMPAGNE_FIZZ_RISE("Champagne Fizz", TransitionCategory.FLUIDS, ChampagneFizzRiseTransition.SHADER),
    WAX_LAVA_LAMP("Wax Lava Lamp", TransitionCategory.FLUIDS, WaxLavaLampTransition.SHADER),
    LATTE_CREAM_SWIRL("Espresso Cream Swirl", TransitionCategory.FLUIDS, LatteCreamSwirlTransition.SHADER),
    CRIMSON_PLASMA_RUSH("Fluid Plasma Surge", TransitionCategory.FLUIDS, CrimsonPlasmaRushTransition.SHADER),

    // 3D & ORIGAMI
    PAGE_CURL_3D("Page Curl 3D", TransitionCategory.ORIGAMI_3D, PageCurl3DTransition.SHADER),
    HEXAGONAL_PRISM_WIPE("Hexagonal Prism", TransitionCategory.ORIGAMI_3D, HexagonalPrismWipeTransition.SHADER),
    ORIGAMI_TRIANGLE_FOLD("Origami Fold", TransitionCategory.ORIGAMI_3D, OrigamiTriangleFoldTransition.SHADER),
    VENETIAN_BLINDS_3D("Venetian Blinds", TransitionCategory.ORIGAMI_3D, VenetianBlinds3DTransition.SHADER),
    CIRCLE_IRIS_ZOOM("Circle Iris Zoom", TransitionCategory.ORIGAMI_3D, CircleIrisZoomTransition.SHADER),
    VORONOI_FRACTURE("Voronoi Fracture", TransitionCategory.ORIGAMI_3D, VoronoiFractureTransition.SHADER),
    CUBE_SPIN_3D("Cube Spin 3D", TransitionCategory.ORIGAMI_3D, CubeSpin3DTransition.SHADER),
    MOSAIC_TILE_FLIP_3D("Mosaic Tile Flip 3D", TransitionCategory.ORIGAMI_3D, MosaicTileFlip3DTransition.SHADER),

    // WARPS & PHYSICS
    DISPLACEMENT_WAVE("Displacement Wave", TransitionCategory.WARPS_PHYSICS, DisplacementWaveTransition.SHADER),
    RADIAL_SWIRL_VORTEX("Radial Swirl Vortex", TransitionCategory.WARPS_PHYSICS, RadialSwirlVortexTransition.SHADER),
    CROSS_ZOOM_WARP("Cross Zoom Warp", TransitionCategory.WARPS_PHYSICS, CrossZoomWarpTransition.SHADER),
    BLACK_HOLE_LENS("Black Hole Lens", TransitionCategory.WARPS_PHYSICS, BlackHoleLensTransition.SHADER),
    KALEIDOSCOPE_COLLAPSE("Kaleidoscope Collapse", TransitionCategory.WARPS_PHYSICS, KaleidoscopeCollapseTransition.SHADER),
    QUANTUM_WORMHOLE("Quantum Wormhole", TransitionCategory.WARPS_PHYSICS, QuantumWormholeTransition.SHADER),
    BOKEH_RACK_FOCUS("Bokeh Rack Focus", TransitionCategory.WARPS_PHYSICS, BokehRackFocusTransition.SHADER),
    WHIP_PAN_MOTION_BLUR("Whip Pan Blur", TransitionCategory.WARPS_PHYSICS, WhipPanMotionBlurTransition.SHADER),
    HYPERSPACE_STREAK("Hyperspace Streak", TransitionCategory.WARPS_PHYSICS, HyperspaceStreakTransition.SHADER),
    HOURGLASS_SAND_DROP("Hourglass Sand", TransitionCategory.WARPS_PHYSICS, HourglassSandDropTransition.SHADER),

    // RETRO & GLITCH
    CYBER_GLITCH_SLICE("Cyber Glitch Slice", TransitionCategory.RETRO_GLITCH, CyberGlitchSliceTransition.SHADER),
    PIXELATE_MOSAIC("Pixelate Mosaic", TransitionCategory.RETRO_GLITCH, PixelateMosaicTransition.SHADER),
    CRT_TV_OFF_COLLAPSE("CRT TV-Off", TransitionCategory.RETRO_GLITCH, CrtTvOffCollapseTransition.SHADER),
    MATRIX_DIGITAL_RAIN("Matrix Digital Rain", TransitionCategory.RETRO_GLITCH, MatrixDigitalRainTransition.SHADER),
    RGB_HOLOGRAM_DISSOLVE("RGB Hologram Dissolve", TransitionCategory.RETRO_GLITCH, RgbHologramDissolveTransition.SHADER),
    VHS_ANALOG_DRIFT("VHS Analog Drift", TransitionCategory.RETRO_GLITCH, VhsAnalogDriftTransition.SHADER),

    // LIGHT & PYRO
    FIRE_EMBERS_BURN("Fire Embers Burn", TransitionCategory.LIGHT_PYRO, FireEmbersBurnTransition.SHADER),
    LUMA_STARRY_WIPE("Luma Starry Wipe", TransitionCategory.LIGHT_PYRO, LumaStarryWipeTransition.SHADER),
    PRISM_RAINBOW_SPLIT("Prism Rainbow Split", TransitionCategory.LIGHT_PYRO, PrismRainbowSplitTransition.SHADER),
    SUPERNOVA_SHOCKWAVE("Supernova Shockwave", TransitionCategory.LIGHT_PYRO, SupernovaShockwaveTransition.SHADER),
    TORN_PAPER_RIP("Torn Paper Rip", TransitionCategory.LIGHT_PYRO, TornPaperRipTransition.SHADER),
    CHARRED_ASH_BURN("Charred Ash Burn", TransitionCategory.LIGHT_PYRO, CharredAshBurnTransition.SHADER),
    LENS_FLARE_SWIPE("Lens Flare Swipe", TransitionCategory.LIGHT_PYRO, LensFlareSwipeTransition.SHADER),

    // CANVAS [API 21+]
    CANVAS_CIRCULAR_IRIS("Canvas Circular Iris", TransitionCategory.CANVAS, "", isCanvas = true, canvasType = CanvasTransitionType.CIRCULAR_IRIS),
    CANVAS_CLOCK_RADAR("Canvas Clock Sweep", TransitionCategory.CANVAS, "", isCanvas = true, canvasType = CanvasTransitionType.CLOCK_RADAR_SWEEP),
    CANVAS_DIAGONAL_SLATS("Canvas Diagonal Slats", TransitionCategory.CANVAS, "", isCanvas = true, canvasType = CanvasTransitionType.DIAGONAL_SLATS),
    CANVAS_DIAMOND_GRID("Canvas Diamond Grid", TransitionCategory.CANVAS, "", isCanvas = true, canvasType = CanvasTransitionType.DIAMOND_GRID),
    CANVAS_CURTAIN_SPLIT("Canvas Curtain Split", TransitionCategory.CANVAS, "", isCanvas = true, canvasType = CanvasTransitionType.CURTAIN_SPLIT),
    CANVAS_MESH_RIPPLE("Canvas Mesh Ripple", TransitionCategory.CANVAS, "", isCanvas = true, canvasType = CanvasTransitionType.MESH_LIQUID_RIPPLE),
    CANVAS_MESH_SWIRL("Canvas Mesh Swirl", TransitionCategory.CANVAS, "", isCanvas = true, canvasType = CanvasTransitionType.MESH_SWIRL_VORTEX),
    CANVAS_RGB_SPLIT("Canvas RGB Split", TransitionCategory.CANVAS, "", isCanvas = true, canvasType = CanvasTransitionType.CHROMATIC_RGB_SPLIT),
    CANVAS_PIXEL_DITHER("Canvas Bayer Dither", TransitionCategory.CANVAS, "", isCanvas = true, canvasType = CanvasTransitionType.PIXEL_BAYER_DITHER),
    CANVAS_HALFTONE_DISSOLVE("Canvas Halftone Dot", TransitionCategory.CANVAS, "", isCanvas = true, canvasType = CanvasTransitionType.HALFTONE_DISSOLVE),
    CANVAS_SPIRAL_NAUTILUS("Canvas Spiral Sweep", TransitionCategory.CANVAS, "", isCanvas = true, canvasType = CanvasTransitionType.SPIRAL_NAUTILUS),
    CANVAS_DOOR_SWING("Canvas 3D Door Swing", TransitionCategory.CANVAS, "", isCanvas = true, canvasType = CanvasTransitionType.DOOR_SWING_3D),
    CANVAS_CONCENTRIC_RINGS("Canvas Ripple Rings", TransitionCategory.CANVAS, "", isCanvas = true, canvasType = CanvasTransitionType.CONCENTRIC_RINGS),
    CANVAS_POLYGON_SHATTER("Canvas Polygon Shatter", TransitionCategory.CANVAS, "", isCanvas = true, canvasType = CanvasTransitionType.POLYGON_SHATTER),
    CANVAS_CUBE_PUSH_3D("Canvas 3D Cube Push", TransitionCategory.CANVAS, "", isCanvas = true, canvasType = CanvasTransitionType.CUBE_PUSH_3D),
    CANVAS_CHECKERBOARD_FLIP("Canvas Checker Flip", TransitionCategory.CANVAS, "", isCanvas = true, canvasType = CanvasTransitionType.CHECKERBOARD_FLIP_3D),
    CANVAS_STARBURST_IRIS("Canvas Starburst Iris", TransitionCategory.CANVAS, "", isCanvas = true, canvasType = CanvasTransitionType.STARBURST_IRIS),
    CANVAS_INK_BLOT_SPREAD("Canvas Ink Blot", TransitionCategory.CANVAS, "", isCanvas = true, canvasType = CanvasTransitionType.INK_BLOT_SPREAD),
    CANVAS_OPPOSITE_BLINDS("Canvas Opposite Blinds", TransitionCategory.CANVAS, "", isCanvas = true, canvasType = CanvasTransitionType.OPPOSITE_INTERLEAVED_BLINDS)
}

// =============================================================================
// CATEGORY 1: FLUIDS
// =============================================================================

/**
 * Procedural fractal noise burn dissolve with glowing ember edge borders and chromatic dispersion.
 */
object LiquidMeltTransition {
    @Language("AGSL")
    const val SHADER = """
        uniform shader imageA;
        uniform shader imageB;
        uniform float2 resolution;
        uniform float progress;
        uniform float time;

        float hash21(float2 p) {
            float3 p3 = fract(float3(p.xyx) * 0.1031);
            p3 += float3(dot(p3, p3.yzx + 33.33));
            return fract((p3.x + p3.y) * p3.z);
        }

        float noise(float2 p) {
            float2 i = floor(p);
            float2 f = fract(p);
            float2 u = f * f * (3.0 - 2.0 * f);
            return mix(mix(hash21(i + float2(0.0, 0.0)), hash21(i + float2(1.0, 0.0)), u.x),
                       mix(hash21(i + float2(0.0, 1.0)), hash21(i + float2(1.0, 1.0)), u.x), u.y);
        }

        float fbm(float2 p) {
            float v = 0.0;
            v += 0.5000 * noise(p); p = p * 2.02;
            v += 0.2500 * noise(p); p = p * 2.03;
            v += 0.1250 * noise(p);
            return v;
        }

        half4 main(float2 fragCoord) {
            if (progress <= 0.0) return imageA.eval(fragCoord);
            if (progress >= 1.0) return imageB.eval(fragCoord);

            float2 uv = fragCoord / resolution;

            float n = fbm(uv * 7.0 + float2(0.0, time * 0.15));
            float melt = uv.y * 0.4 + n * 0.6;
            float threshold = progress * 1.4 - 0.2;

            float diff = melt - threshold;
            float edgeWidth = 0.07;
            float edgeFactor = 1.0 - clamp(abs(diff) / edgeWidth, 0.0, 1.0);

            float2 disp = float2(sin(diff * 40.0), cos(diff * 40.0)) * (edgeFactor * 16.0);
            float2 coordA = clamp(fragCoord + disp, float2(0.0, 0.0), resolution);
            float2 coordB = clamp(fragCoord - disp, float2(0.0, 0.0), resolution);

            half4 colA = imageA.eval(coordA);
            half4 colB = imageB.eval(coordB);

            half4 colB_R = imageB.eval(clamp(coordB + float2(edgeFactor * 6.0, 0.0), float2(0.0, 0.0), resolution));
            half4 colB_B = imageB.eval(clamp(coordB - float2(edgeFactor * 6.0, 0.0), float2(0.0, 0.0), resolution));
            half4 dispersedB = half4(colB_R.r, colB.g, colB_B.b, colB.a);

            float blend = smoothstep(0.0, 0.04, diff);
            half4 base = mix(dispersedB, colA, half(blend));

            half3 emberColor = half3(1.0, 0.55, 0.12) * half(edgeFactor * edgeFactor * 2.5);
            half3 finalRGB = base.rgb + emberColor * half(base.a);
            finalRGB = min(clamp(finalRGB, half3(0.0, 0.0, 0.0), half3(1.0, 1.0, 1.0)), half3(base.a));

            return half4(finalRGB, base.a);
        }
    """
}

/**
 * Classic Doom column melt with staggered drip timing and liquid bottom rims.
 */
object DoomMeltDripTransition {
    @Language("AGSL")
    const val SHADER = """
        uniform shader imageA;
        uniform shader imageB;
        uniform float2 resolution;
        uniform float progress;
        uniform float time;

        float hash11(float p) {
            p = fract(p * 0.1031);
            p *= p + 33.33;
            p *= p + p;
            return fract(p);
        }

        half4 main(float2 fragCoord) {
            if (progress <= 0.0) return imageA.eval(fragCoord);
            if (progress >= 1.0) return imageB.eval(fragCoord);

            float2 uv = fragCoord / resolution;

            float numColumns = 60.0;
            float col = floor(uv.x * numColumns);
            float delay = hash11(col + 1.37) * 0.45;
            float dropProgress = clamp((progress - delay) / 0.55, 0.0, 1.0);
            float dropDist = dropProgress * dropProgress * resolution.y * 1.35;

            float2 coordA = fragCoord - float2(0.0, dropDist);
            half4 colB = imageB.eval(fragCoord);

            if (coordA.y < 0.0) {
                return colB;
            }

            half4 colA = imageA.eval(coordA);

            float distFromBottom = coordA.y;
            float rim = 1.0 - clamp(distFromBottom / 14.0, 0.0, 1.0);
            half3 dripRim = half3(0.08, 0.04, 0.02) * half(rim * 0.7);

            half4 blended = mix(colB, colA, half(step(0.0, coordA.y)));
            half3 finalRGB = blended.rgb - dripRim * half(blended.a);
            finalRGB = min(clamp(finalRGB, half3(0.0, 0.0, 0.0), half3(1.0, 1.0, 1.0)), half3(blended.a));

            return half4(finalRGB, blended.a);
        }
    """
}

/**
 * Expanding concentric water droplet ripples with surface displacement and caustics.
 */
object WaterDropletRippleTransition {
    @Language("AGSL")
    const val SHADER = """
        uniform shader imageA;
        uniform shader imageB;
        uniform float2 resolution;
        uniform float progress;
        uniform float time;

        const float PI = 3.14159265359;

        half4 main(float2 fragCoord) {
            if (progress <= 0.0) return imageA.eval(fragCoord);
            if (progress >= 1.0) return imageB.eval(fragCoord);

            float2 uv = fragCoord / resolution;

            float2 c1 = float2(0.35, 0.38);
            float2 c2 = float2(0.68, 0.62);
            float2 c3 = float2(0.48, 0.80);

            float d1 = length(uv - c1);
            float d2 = length(uv - c2);
            float d3 = length(uv - c3);

            float2 dir1 = d1 > 0.0001 ? (uv - c1) / d1 : float2(0.0, 0.0);
            float2 dir2 = d2 > 0.0001 ? (uv - c2) / d2 : float2(0.0, 0.0);
            float2 dir3 = d3 > 0.0001 ? (uv - c3) / d3 : float2(0.0, 0.0);

            float p1 = clamp(progress * 1.3, 0.0, 1.0);
            float p2 = clamp(progress * 1.25 - 0.1, 0.0, 1.0);
            float p3 = clamp(progress * 1.2 - 0.2, 0.0, 1.0);

            float w1 = sin(clamp(d1 - p1 * 0.9, -0.2, 0.2) * 45.0 - time * 2.0) * exp(-d1 * 3.5) * (1.0 - p1);
            float w2 = sin(clamp(d2 - p2 * 0.9, -0.2, 0.2) * 50.0 - time * 2.0) * exp(-d2 * 3.5) * (1.0 - p2);
            float w3 = sin(clamp(d3 - p3 * 0.9, -0.2, 0.2) * 40.0 - time * 2.0) * exp(-d3 * 3.5) * (1.0 - p3);

            float totalWave = (w1 + w2 + w3) * sin(progress * PI);
            float2 totalDisp = (dir1 * w1 + dir2 * w2 + dir3 * w3) * (sin(progress * PI) * 55.0);

            float2 coordA = clamp(fragCoord + totalDisp, float2(0.0, 0.0), resolution);
            float2 coordB = clamp(fragCoord - totalDisp * 0.6, float2(0.0, 0.0), resolution);

            half4 colA = imageA.eval(coordA);
            half4 colB = imageB.eval(coordB);

            float waveThreshold = progress * 1.4 - 0.2;
            float distFromCenters = min(d1, min(d2, d3));
            float mask = smoothstep(waveThreshold - 0.08, waveThreshold + 0.08, distFromCenters);

            half4 blended = mix(colB, colA, half(mask));

            float caustic = pow(clamp(totalWave * 2.5, 0.0, 1.0), 2.0);
            half3 shimmer = half3(0.5, 0.85, 1.0) * half(caustic * 0.45);
            half3 finalRGB = min(clamp(blended.rgb + shimmer * half(blended.a), half3(0.0, 0.0, 0.0), half3(1.0, 1.0, 1.0)), half3(blended.a));

            return half4(finalRGB, blended.a);
        }
    """
}

/**
 * High-viscosity organic fluid tear with cellular surface tension and neon sheen.
 */
object SlimeViscousTearTransition {
    @Language("AGSL")
    const val SHADER = """
        uniform shader imageA;
        uniform shader imageB;
        uniform float2 resolution;
        uniform float progress;
        uniform float time;

        const float PI = 3.14159265359;

        float hash21(float2 p) {
            float3 p3 = fract(float3(p.xyx) * 0.1031);
            p3 += float3(dot(p3, p3.yzx + 33.33));
            return fract((p3.x + p3.y) * p3.z);
        }

        float cellular(float2 p) {
            float2 i = floor(p);
            float2 f = fract(p);
            float minDist = 1.0;
            for (int y = -1; y <= 1; y++) {
                for (int x = -1; x <= 1; x++) {
                    float2 neighbor = float2(float(x), float(y));
                    float2 pt = float2(hash21(i + neighbor), hash21(i + neighbor + float2(5.2, 5.2)));
                    pt = float2(0.5, 0.5) + float2(0.5, 0.5) * sin(float2(time * 0.8, time * 0.8) + float2(6.2831, 6.2831) * pt);
                    float2 diff = neighbor + pt - f;
                    minDist = min(minDist, length(diff));
                }
            }
            return minDist;
        }

        half4 main(float2 fragCoord) {
            if (progress <= 0.0) return imageA.eval(fragCoord);
            if (progress >= 1.0) return imageB.eval(fragCoord);

            float2 uv = fragCoord / resolution;

            float cell = cellular(uv * 5.0);
            float tear = cell * 0.7 + uv.y * 0.3;
            float threshold = progress * 1.3 - 0.15;
            float diff = tear - threshold;

            float edgeWidth = 0.06;
            float edge = 1.0 - clamp(abs(diff) / edgeWidth, 0.0, 1.0);

            float2 stretch = float2(sin(diff * 25.0), cos(diff * 25.0)) * (edge * 20.0);
            float2 coordA = clamp(fragCoord + stretch, float2(0.0, 0.0), resolution);
            float2 coordB = clamp(fragCoord - stretch * 0.5, float2(0.0, 0.0), resolution);

            half4 colA = imageA.eval(coordA);
            half4 colB = imageB.eval(coordB);

            float blend = smoothstep(-0.02, 0.02, diff);
            half4 mixedCol = mix(colB, colA, half(blend));

            half3 slimeColor = half3(0.2, 0.95, 0.4) * half(edge * edge * 1.8);
            half3 finalRGB = min(clamp(mixedCol.rgb + slimeColor * half(mixedCol.a), half3(0.0, 0.0, 0.0), half3(1.0, 1.0, 1.0)), half3(mixedCol.a));

            return half4(finalRGB, mixedCol.a);
        }
    """
}

// =============================================================================
// CATEGORY 2: 3D & ORIGAMI
// =============================================================================

/**
 * 3D cylindrical diagonal page curl with rolling surface coordinates and shadow cast.
 */
object PageCurl3DTransition {
    @Language("AGSL")
    const val SHADER = """
        uniform shader imageA;
        uniform shader imageB;
        uniform float2 resolution;
        uniform float progress;
        uniform float time;

        const float PI = 3.14159265359;

        half4 main(float2 fragCoord) {
            if (progress <= 0.0) return imageA.eval(fragCoord);
            if (progress >= 1.0) return imageB.eval(fragCoord);

            float2 uv = fragCoord / resolution;

            float2 curlDir = float2(0.707106, 0.707106);
            float origin = (1.0 - progress) * 1.8 - 0.4;
            float d = dot(uv, curlDir) - origin;

            float radius = 0.15;
            float cylinderLen = PI * radius;

            half4 colB = imageB.eval(fragCoord);

            if (d < 0.0) {
                return imageA.eval(fragCoord);
            } else if (d < cylinderLen) {
                float theta = d / radius;
                float proj = dot(uv, curlDir);
                float2 perp = uv - curlDir * proj;

                float curledProj = origin + sin(theta) * radius;
                float2 curledUV = perp + curlDir * curledProj;
                float2 coordA = clamp(curledUV * resolution, float2(0.0, 0.0), resolution);

                half4 colA = imageA.eval(coordA);

                float ridge = pow(clamp(sin(theta), 0.0, 1.0), 3.0);
                half3 specular = half3(1.0, 1.0, 1.0) * half(ridge * 0.45);

                half3 finalRGB = min(clamp(colA.rgb + specular * half(colA.a), half3(0.0, 0.0, 0.0), half3(1.0, 1.0, 1.0)), half3(colA.a));
                return half4(finalRGB, colA.a);
            } else {
                float shadowDist = d - cylinderLen;
                float shadow = smoothstep(0.0, 0.18, shadowDist);
                half3 shadedB = colB.rgb * half(0.65 + 0.35 * shadow);
                shadedB = min(clamp(shadedB, half3(0.0, 0.0, 0.0), half3(1.0, 1.0, 1.0)), half3(colB.a));
                return half4(shadedB, colB.a);
            }
        }
    """
}

/**
 * Hexagonal prism wipe rotating individual cells around their 3D axes with specular glint.
 */
object HexagonalPrismWipeTransition {
    @Language("AGSL")
    const val SHADER = """
        uniform shader imageA;
        uniform shader imageB;
        uniform float2 resolution;
        uniform float progress;
        uniform float time;

        const float PI = 3.14159265359;

        float2 hexCoord(float2 p) {
            float2 r = float2(1.0, 1.73205);
            float2 h = r * 0.5;
            float2 a = mod(p, r) - h;
            float2 b = mod(p - h, r) - h;
            return dot(a, a) < dot(b, b) ? a : b;
        }

        half4 main(float2 fragCoord) {
            if (progress <= 0.0) return imageA.eval(fragCoord);
            if (progress >= 1.0) return imageB.eval(fragCoord);

            float2 uv = fragCoord / resolution;

            float hexScale = 14.0;
            float2 hexP = uv * hexScale;
            float2 localH = hexCoord(hexP);
            float2 cellCenter = hexP - localH;

            float distFromCorner = length(cellCenter / hexScale);
            float delay = distFromCorner * 0.35;
            float localProgress = clamp((progress - delay) / 0.65, 0.0, 1.0);

            float angle = localProgress * PI;
            float cosA = cos(angle);

            float absCos = max(abs(cosA), 0.05);
            float2 rotLocal = float2(localH.x / absCos, localH.y);
            float2 sampledUV = (cellCenter + rotLocal) / hexScale;
            float2 sampledCoord = clamp(sampledUV * resolution, float2(0.0, 0.0), resolution);

            half4 col;
            if (cosA >= 0.0) {
                col = imageA.eval(sampledCoord);
            } else {
                col = imageB.eval(sampledCoord);
            }

            float shade = absCos * 0.7 + 0.3;
            float glint = pow(1.0 - abs(cosA), 4.0);
            half3 finalRGB = col.rgb * half(shade) + half3(0.6, 0.8, 1.0) * half(glint * 0.5);
            finalRGB = min(clamp(finalRGB, half3(0.0, 0.0, 0.0), half3(1.0, 1.0, 1.0)), half3(col.a));

            return half4(finalRGB, col.a);
        }
    """
}

/**
 * Diagonal origami paper fold with crease lighting and cast shadow underneath.
 */
object OrigamiTriangleFoldTransition {
    @Language("AGSL")
    const val SHADER = """
        uniform shader imageA;
        uniform shader imageB;
        uniform float2 resolution;
        uniform float progress;
        uniform float time;

        const float PI = 3.14159265359;

        half4 main(float2 fragCoord) {
            if (progress <= 0.0) return imageA.eval(fragCoord);
            if (progress >= 1.0) return imageB.eval(fragCoord);

            float2 uv = fragCoord / resolution;

            float2 foldNormal = float2(0.707106, 0.707106);
            float foldPos = progress * 1.8 - 0.4;
            float d = dot(uv, foldNormal) - foldPos;

            half4 colB = imageB.eval(fragCoord);

            if (d < 0.0) {
                return imageA.eval(fragCoord);
            }

            float2 reflectedUV = uv - foldNormal * (2.0 * d);
            float2 reflectedCoord = reflectedUV * resolution;

            bool inBounds = reflectedUV.x >= 0.0 && reflectedUV.x <= 1.0 &&
                            reflectedUV.y >= 0.0 && reflectedUV.y <= 1.0;

            if (inBounds && d < 0.35) {
                half4 colFlap = imageA.eval(clamp(reflectedCoord, float2(0.0, 0.0), resolution));
                float foldAngle = progress * PI;
                float shade = 0.55 + 0.45 * sin(foldAngle);
                half3 litFlap = colFlap.rgb * half(shade);
                litFlap = min(clamp(litFlap, half3(0.0, 0.0, 0.0), half3(1.0, 1.0, 1.0)), half3(colFlap.a));
                return half4(litFlap, colFlap.a);
            }

            float shadow = smoothstep(0.0, 0.12, d);
            half3 shadedB = colB.rgb * half(0.7 + 0.3 * shadow);
            shadedB = min(clamp(shadedB, half3(0.0, 0.0, 0.0), half3(1.0, 1.0, 1.0)), half3(colB.a));

            return half4(shadedB, colB.a);
        }
    """
}

/**
 * 3D venetian blinds with rotating slats and depth shading.
 */
object VenetianBlinds3DTransition {
    @Language("AGSL")
    const val SHADER = """
        uniform shader imageA;
        uniform shader imageB;
        uniform float2 resolution;
        uniform float progress;
        uniform float time;

        const float PI = 3.14159265359;

        half4 main(float2 fragCoord) {
            if (progress <= 0.0) return imageA.eval(fragCoord);
            if (progress >= 1.0) return imageB.eval(fragCoord);

            float2 uv = fragCoord / resolution;

            float numSlats = 18.0;
            float slatIndex = floor(uv.y * numSlats);
            float localY = fract(uv.y * numSlats) - 0.5;

            float delay = (slatIndex / numSlats) * 0.25;
            float localProgress = clamp((progress - delay) / 0.75, 0.0, 1.0);

            float angle = localProgress * PI;
            float cosA = cos(angle);
            float absCos = max(abs(cosA), 0.06);

            float slatCenterY = (slatIndex + 0.5) / numSlats;
            float sampledY = slatCenterY + (localY / absCos) / numSlats;
            float2 sampledCoord = clamp(float2(uv.x, sampledY) * resolution, float2(0.0, 0.0), resolution);

            half4 col;
            if (cosA >= 0.0) {
                col = imageA.eval(sampledCoord);
            } else {
                col = imageB.eval(sampledCoord);
            }

            float bevel = 1.0 - abs(localY * 2.0);
            float shade = (absCos * 0.75 + 0.25) * (0.8 + 0.2 * bevel);
            half3 finalRGB = col.rgb * half(shade);
            finalRGB = min(clamp(finalRGB, half3(0.0, 0.0, 0.0), half3(1.0, 1.0, 1.0)), half3(col.a));

            return half4(finalRGB, col.a);
        }
    """
}

/**
 * Camera iris aperture zoom with beveled glass ring and refractive dispersion.
 */
object CircleIrisZoomTransition {
    @Language("AGSL")
    const val SHADER = """
        uniform shader imageA;
        uniform shader imageB;
        uniform float2 resolution;
        uniform float progress;
        uniform float time;

        const float PI = 3.14159265359;

        half4 main(float2 fragCoord) {
            if (progress <= 0.0) return imageA.eval(fragCoord);
            if (progress >= 1.0) return imageB.eval(fragCoord);

            float2 uv = fragCoord / resolution;
            float2 center = float2(0.5, 0.5);
            float2 delta = uv - center;
            float r = length(delta);
            float angle = atan(delta.y, delta.x);

            float blades = 8.0;
            float bladeMod = cos(angle * blades) * 0.025 * (1.0 - progress);
            float maxR = 0.85;
            float irisR = progress * maxR;

            float dist = r - (irisR + bladeMod);

            float ringWidth = 0.045;
            float ringFactor = 1.0 - clamp(abs(dist) / ringWidth, 0.0, 1.0);

            float2 dir = r > 0.0001 ? delta / r : float2(0.0, 0.0);
            float2 disp = dir * (ringFactor * 22.0);

            float2 coordA = clamp(fragCoord + disp, float2(0.0, 0.0), resolution);
            float2 coordB = clamp(fragCoord - disp, float2(0.0, 0.0), resolution);

            half4 colA = imageA.eval(coordA);
            half4 colB = imageB.eval(coordB);

            float mask = smoothstep(-0.01, 0.01, dist);
            half4 blended = mix(colB, colA, half(mask));

            half3 rimGlint = half3(0.85, 0.95, 1.0) * half(pow(ringFactor, 3.0) * 0.65);
            half3 finalRGB = min(clamp(blended.rgb + rimGlint * half(blended.a), half3(0.0, 0.0, 0.0), half3(1.0, 1.0, 1.0)), half3(blended.a));

            return half4(finalRGB, blended.a);
        }
    """
}

// =============================================================================
// CATEGORY 3: WARPS & PHYSICS
// =============================================================================

/**
 * Directional sinusoidal ripple pushing outgoing content to reveal incoming content.
 */
object DisplacementWaveTransition {
    @Language("AGSL")
    const val SHADER = """
        uniform shader imageA;
        uniform shader imageB;
        uniform float2 resolution;
        uniform float progress;
        uniform float time;

        const float PI = 3.14159265359;

        half4 main(float2 fragCoord) {
            if (progress <= 0.0) return imageA.eval(fragCoord);
            if (progress >= 1.0) return imageB.eval(fragCoord);

            float2 uv = fragCoord / resolution;

            float diag = (uv.x + uv.y) * 0.5;
            float waveFront = progress * 1.5 - 0.25;
            float dist = diag - waveFront;

            float wave = sin(dist * 28.0 - time * 3.0) * exp(-abs(dist) * 9.0);
            float envelope = sin(progress * PI);
            float rippleIntensity = wave * envelope * 45.0;

            float2 dir = normalize(float2(1.0, 0.75));
            float2 disp = dir * rippleIntensity;

            float2 coordA = clamp(fragCoord + disp, float2(0.0, 0.0), resolution);
            float2 coordB = clamp(fragCoord - disp * 0.7, float2(0.0, 0.0), resolution);

            float caOffset = abs(rippleIntensity) * 0.35;
            half4 colA_R = imageA.eval(clamp(coordA + float2(caOffset, 0.0), float2(0.0, 0.0), resolution));
            half4 colA_G = imageA.eval(coordA);
            half4 colA_B = imageA.eval(clamp(coordA - float2(caOffset, 0.0), float2(0.0, 0.0), resolution));
            half4 colA = half4(colA_R.r, colA_G.g, colA_B.b, colA_G.a);

            half4 colB = imageB.eval(coordB);

            float mask = smoothstep(-0.06, 0.06, dist);
            half4 blended = mix(colB, colA, half(mask));

            float crest = pow(max(0.0, wave), 3.0) * envelope;
            half3 shimmer = half3(0.5, 0.85, 1.0) * half(crest * 0.6);
            half3 finalRGB = min(clamp(blended.rgb + shimmer * half(blended.a), half3(0.0, 0.0, 0.0), half3(1.0, 1.0, 1.0)), half3(blended.a));

            return half4(finalRGB, blended.a);
        }
    """
}

/**
 * Polar coordinate swirl vortex with counter-twisting dual scenes and core flash.
 */
object RadialSwirlVortexTransition {
    @Language("AGSL")
    const val SHADER = """
        uniform shader imageA;
        uniform shader imageB;
        uniform float2 resolution;
        uniform float progress;
        uniform float time;

        const float PI = 3.14159265359;

        half4 main(float2 fragCoord) {
            if (progress <= 0.0) return imageA.eval(fragCoord);
            if (progress >= 1.0) return imageB.eval(fragCoord);

            float2 uv = fragCoord / resolution;
            float2 center = float2(0.5, 0.5);
            float2 delta = uv - center;
            float r = length(delta);
            float angle = atan(delta.y, delta.x);

            float maxRadius = 0.75;
            float swirlStrength = sin(progress * PI) * 5.5;
            float falloff = clamp((maxRadius - r) / maxRadius, 0.0, 1.0);
            float twist = falloff * falloff * swirlStrength;

            float angleA = angle + twist * (1.0 - progress);
            float angleB = angle - twist * progress;

            float2 uvA = center + float2(cos(angleA), sin(angleA)) * r;
            float2 uvB = center + float2(cos(angleB), sin(angleB)) * r;

            float2 coordA = clamp(uvA * resolution, float2(0.0, 0.0), resolution);
            float2 coordB = clamp(uvB * resolution, float2(0.0, 0.0), resolution);

            half4 colA = imageA.eval(coordA);
            half4 colB = imageB.eval(coordB);

            float vortexCore = clamp(1.0 - r / 0.25, 0.0, 1.0) * sin(progress * PI);
            half4 blended = mix(colA, colB, half(progress));

            half3 coreGlow = half3(0.4, 0.8, 1.0) * half(vortexCore * 0.45);
            half3 finalRGB = min(clamp(blended.rgb + coreGlow * half(blended.a), half3(0.0, 0.0, 0.0), half3(1.0, 1.0, 1.0)), half3(blended.a));

            return half4(finalRGB, blended.a);
        }
    """
}

/**
 * Exponential focal zoom warp with radial multi-tap motion blur and central exposure flash.
 */
object CrossZoomWarpTransition {
    @Language("AGSL")
    const val SHADER = """
        uniform shader imageA;
        uniform shader imageB;
        uniform float2 resolution;
        uniform float progress;
        uniform float time;

        const float PI = 3.14159265359;

        half4 main(float2 fragCoord) {
            if (progress <= 0.0) return imageA.eval(fragCoord);
            if (progress >= 1.0) return imageB.eval(fragCoord);

            float2 uv = fragCoord / resolution;
            float2 center = float2(0.5, 0.5);
            float2 delta = uv - center;

            float zoomA = 1.0 + progress * 4.0;
            float zoomB = 0.2 + progress * 0.8;

            float blurAmount = sin(progress * PI) * 0.12;

            half4 accA = half4(0.0, 0.0, 0.0, 0.0);
            half4 accB = half4(0.0, 0.0, 0.0, 0.0);

            for (int i = 0; i < 5; i++) {
                float stepOffset = (float(i) / 4.0 - 0.5) * blurAmount;

                float2 sampleUvA = center + delta * (zoomA + stepOffset);
                float2 sampleUvB = center + delta * (zoomB + stepOffset);

                float2 coordA = clamp(sampleUvA * resolution, float2(0.0, 0.0), resolution);
                float2 coordB = clamp(sampleUvB * resolution, float2(0.0, 0.0), resolution);

                accA += imageA.eval(coordA);
                accB += imageB.eval(coordB);
            }

            half4 colA = accA * half(0.2);
            half4 colB = accB * half(0.2);

            half4 blended = mix(colA, colB, half(smoothstep(0.4, 0.6, progress)));

            float flash = sin(progress * PI) * 0.3;
            half3 finalRGB = min(clamp(blended.rgb + half3(flash, flash, flash) * half(blended.a), half3(0.0, 0.0, 0.0), half3(1.0, 1.0, 1.0)), half3(blended.a));

            return half4(finalRGB, blended.a);
        }
    """
}

/**
 * Einstein gravitational lensing around a central singularity with glowing accretion disk.
 */
object BlackHoleLensTransition {
    @Language("AGSL")
    const val SHADER = """
        uniform shader imageA;
        uniform shader imageB;
        uniform float2 resolution;
        uniform float progress;
        uniform float time;

        const float PI = 3.14159265359;

        half4 main(float2 fragCoord) {
            if (progress <= 0.0) return imageA.eval(fragCoord);
            if (progress >= 1.0) return imageB.eval(fragCoord);

            float2 uv = fragCoord / resolution;
            float2 center = float2(0.5, 0.5);
            float2 delta = uv - center;
            float r = length(delta);

            float rs = progress * 0.45;
            float re = rs * 1.5;

            float2 dir = r > 0.0001 ? delta / r : float2(0.0, 0.0);

            float deflection = (rs * 0.06) / (r * r + 0.004);
            float2 warpedUV = uv + dir * deflection;

            float2 coordA = clamp(warpedUV * resolution, float2(0.0, 0.0), resolution);
            float2 coordB = clamp(fragCoord, float2(0.0, 0.0), resolution);

            half4 colA = imageA.eval(coordA);
            half4 colB = imageB.eval(coordB);

            float horizonMask = smoothstep(rs - 0.04, rs + 0.04, r);
            half4 blended = mix(colB, colA, half(horizonMask));

            float ringDist = abs(r - re);
            float accretion = pow(clamp(1.0 - ringDist / 0.08, 0.0, 1.0), 3.0) * sin(progress * PI);
            half3 ringGlow = half3(1.0, 0.65, 0.25) * half(accretion * 1.2);

            half3 finalRGB = min(clamp(blended.rgb + ringGlow * half(blended.a), half3(0.0, 0.0, 0.0), half3(1.0, 1.0, 1.0)), half3(blended.a));
            return half4(finalRGB, blended.a);
        }
    """
}

/**
 * 8-fold polar symmetry kaleidoscope collapse with crystal facet edge highlights.
 */
object KaleidoscopeCollapseTransition {
    @Language("AGSL")
    const val SHADER = """
        uniform shader imageA;
        uniform shader imageB;
        uniform float2 resolution;
        uniform float progress;
        uniform float time;

        const float PI = 3.14159265359;

        half4 main(float2 fragCoord) {
            if (progress <= 0.0) return imageA.eval(fragCoord);
            if (progress >= 1.0) return imageB.eval(fragCoord);

            float2 uv = fragCoord / resolution;
            float2 center = float2(0.5, 0.5);
            float2 delta = uv - center;
            float r = length(delta);
            float angle = atan(delta.y, delta.x);

            float segments = 8.0;
            float segAngle = PI * 2.0 / segments;
            float env = sin(progress * PI);

            float modAngle = mod(angle + time * 0.2, segAngle);
            float foldAngle = abs(modAngle - segAngle * 0.5);

            float finalAngle = mix(angle, foldAngle, env);
            float2 kaleidoUV = center + float2(cos(finalAngle), sin(finalAngle)) * r;

            float2 coordA = clamp(kaleidoUV * resolution, float2(0.0, 0.0), resolution);
            float2 coordB = clamp(fragCoord, float2(0.0, 0.0), resolution);

            half4 colA = imageA.eval(coordA);
            half4 colB = imageB.eval(coordB);

            float facetEdge = sin(finalAngle * segments * 2.0);
            float facetHighlight = pow(clamp(facetEdge, 0.0, 1.0), 4.0) * env;

            half4 blended = mix(colA, colB, half(progress));
            half3 prismGlint = half3(0.7, 0.9, 1.0) * half(facetHighlight * 0.4);
            half3 finalRGB = min(clamp(blended.rgb + prismGlint * half(blended.a), half3(0.0, 0.0, 0.0), half3(1.0, 1.0, 1.0)), half3(blended.a));

            return half4(finalRGB, blended.a);
        }
    """
}

// =============================================================================
// CATEGORY 4: RETRO & GLITCH
// =============================================================================

/**
 * Horizontal digital scanline slice tearing with RGB channel split.
 */
object CyberGlitchSliceTransition {
    @Language("AGSL")
    const val SHADER = """
        uniform shader imageA;
        uniform shader imageB;
        uniform float2 resolution;
        uniform float progress;
        uniform float time;

        const float PI = 3.14159265359;

        float hash21(float2 p) {
            float3 p3 = fract(float3(p.xyx) * 0.1031);
            p3 += float3(dot(p3, p3.yzx + 33.33));
            return fract((p3.x + p3.y) * p3.z);
        }

        half4 main(float2 fragCoord) {
            if (progress <= 0.0) return imageA.eval(fragCoord);
            if (progress >= 1.0) return imageB.eval(fragCoord);

            float2 uv = fragCoord / resolution;

            float bands = 32.0;
            float bandId = floor(uv.y * bands);
            float sliceTime = floor(time * 12.0) + floor(progress * 16.0);
            float seed = hash21(float2(bandId, sliceTime));

            float env = sin(progress * PI);
            float isGlitched = step(0.4, seed);
            float sliceOffset = (seed - 0.5) * 85.0 * env * isGlitched;

            float jitter = (fract(sin(uv.y * 300.0 + time * 20.0) * 43758.5453) - 0.5) * 6.0 * env;
            float totalShift = sliceOffset + jitter;

            float rgbSplit = totalShift * 0.65 + env * 12.0 * (seed - 0.5);

            float2 coordR = clamp(fragCoord + float2(totalShift + rgbSplit, 0.0), float2(0.0, 0.0), resolution);
            float2 coordG = clamp(fragCoord + float2(totalShift, 0.0), float2(0.0, 0.0), resolution);
            float2 coordB = clamp(fragCoord + float2(totalShift - rgbSplit, 0.0), float2(0.0, 0.0), resolution);

            float wipeX = uv.x + (seed - 0.5) * 0.35 * env;
            float wipeThreshold = progress;

            half rA = imageA.eval(coordR).r;
            half gA = imageA.eval(coordG).g;
            half bA = imageA.eval(coordB).b;
            half aA = imageA.eval(coordG).a;
            half4 glitchA = half4(rA, gA, bA, aA);

            half rB = imageB.eval(coordR).r;
            half gB = imageB.eval(coordG).g;
            half bB = imageB.eval(coordB).b;
            half aB = imageB.eval(coordB).a;
            half4 glitchB = half4(rB, gB, bB, aB);

            float blend = smoothstep(wipeThreshold - 0.05, wipeThreshold + 0.05, wipeX);
            half4 result = mix(glitchB, glitchA, half(blend));

            float scanline = sin(uv.y * resolution.y * 1.5) * 0.5 + 0.5;
            result.rgb *= half(1.0 - scanline * 0.12 * env);

            if (isGlitched > 0.5 && env > 0.2) {
                half3 cyberGlow = mix(half3(0.0, 0.9, 1.0), half3(1.0, 0.0, 0.6), half(seed));
                result.rgb += cyberGlow * half(env * 0.18);
            }

            result.rgb = min(clamp(result.rgb, half3(0.0, 0.0, 0.0), half3(1.0, 1.0, 1.0)), half3(result.a));
            return result;
        }
    """
}

/**
 * 8-bit dynamic pixel mosaic downsampling with palette quantization.
 */
object PixelateMosaicTransition {
    @Language("AGSL")
    const val SHADER = """
        uniform shader imageA;
        uniform shader imageB;
        uniform float2 resolution;
        uniform float progress;
        uniform float time;

        half4 main(float2 fragCoord) {
            if (progress <= 0.0) return imageA.eval(fragCoord);
            if (progress >= 1.0) return imageB.eval(fragCoord);

            float peak = 1.0 - abs(progress - 0.5) * 2.0;
            float tileSize = 1.0 + peak * 32.0;

            float2 blockCoord = floor(fragCoord / tileSize) * tileSize + float2(tileSize * 0.5, tileSize * 0.5);
            blockCoord = clamp(blockCoord, float2(0.0, 0.0), resolution);

            half4 colA = imageA.eval(blockCoord);
            half4 colB = imageB.eval(blockCoord);

            half4 blended = mix(colA, colB, half(step(0.5, progress)));
            if (peak > 0.4) {
                blended.rgb = floor(blended.rgb * half(8.0)) / half(8.0);
            }

            float2 cellUv = fract(fragCoord / tileSize);
            float border = step(0.06, cellUv.x) * step(0.06, cellUv.y);
            blended.rgb *= half(0.85 + 0.15 * border);

            blended.rgb = min(clamp(blended.rgb, half3(0.0, 0.0, 0.0), half3(1.0, 1.0, 1.0)), half3(blended.a));
            return blended;
        }
    """
}

/**
 * Cathode ray tube power-off beam collapse into a high-intensity horizontal streak and bloom.
 */
object CrtTvOffCollapseTransition {
    @Language("AGSL")
    const val SHADER = """
        uniform shader imageA;
        uniform shader imageB;
        uniform float2 resolution;
        uniform float progress;
        uniform float time;

        const float PI = 3.14159265359;

        half4 main(float2 fragCoord) {
            if (progress <= 0.0) return imageA.eval(fragCoord);
            if (progress >= 1.0) return imageB.eval(fragCoord);

            float2 uv = fragCoord / resolution;

            float p1 = clamp(progress / 0.65, 0.0, 1.0);
            float p2 = clamp((progress - 0.65) / 0.30, 0.0, 1.0);
            float p3 = clamp((progress - 0.90) / 0.10, 0.0, 1.0);

            float scaleY = max(0.003, 1.0 - p1);
            float scaleX = max(0.003, 1.0 - p2);

            float2 center = float2(0.5, 0.5);
            float2 delta = uv - center;

            float2 crtUV = center + float2(delta.x / scaleX, delta.y / scaleY);
            float2 coordA = clamp(crtUV * resolution, float2(0.0, 0.0), resolution);

            half4 colA = imageA.eval(coordA);
            half4 colB = imageB.eval(fragCoord);

            float intensity = 1.0 + (p1 + p2) * 4.0;
            half3 beamRGB = colA.rgb * half(intensity);

            bool insideBeam = abs(delta.x) <= (scaleX * 0.5) && abs(delta.y) <= (scaleY * 0.5);
            half3 resultRGB = insideBeam ? beamRGB : half3(0.0, 0.0, 0.0);

            float glow = exp(-abs(delta.y) * (40.0 * scaleY + 2.0)) * (1.0 - p3);
            resultRGB += half3(0.7, 0.9, 1.0) * half(glow * 0.6);

            half3 finalRGB = mix(resultRGB, colB.rgb, half(p3));
            finalRGB = min(clamp(finalRGB, half3(0.0, 0.0, 0.0), half3(1.0, 1.0, 1.0)), half3(colB.a));

            return half4(finalRGB, colB.a);
        }
    """
}

/**
 * Matrix digital rain cascade with phosphor glyph trails and streaming columns.
 */
object MatrixDigitalRainTransition {
    @Language("AGSL")
    const val SHADER = """
        uniform shader imageA;
        uniform shader imageB;
        uniform float2 resolution;
        uniform float progress;
        uniform float time;

        float hash11(float p) {
            p = fract(p * 0.1031);
            p *= p + 33.33;
            p *= p + p;
            return fract(p);
        }

        half4 main(float2 fragCoord) {
            if (progress <= 0.0) return imageA.eval(fragCoord);
            if (progress >= 1.0) return imageB.eval(fragCoord);

            float2 uv = fragCoord / resolution;

            float numColumns = 45.0;
            float col = floor(uv.x * numColumns);
            float speed = 0.8 + hash11(col * 3.17) * 0.6;
            float dropPos = progress * 1.5 * speed - hash11(col * 7.41) * 0.3;

            float dist = uv.y - dropPos;

            half4 colA = imageA.eval(fragCoord);
            half4 colB = imageB.eval(fragCoord);

            float trailLen = 0.35;
            float trail = clamp(-dist / trailLen, 0.0, 1.0);

            float row = floor(uv.y * 60.0);
            float glyphNoise = hash11(col * 9.1 + row * 13.7 + floor(time * 15.0));
            float glyph = step(0.4, glyphNoise);

            half3 matrixGreen = half3(0.1, 1.0, 0.4) * half(trail * glyph * 1.6);
            half3 headWhite = half3(1.0, 1.0, 1.0) * half(smoothstep(0.04, 0.0, abs(dist)) * 2.0);

            float mask = step(0.0, -dist);
            half4 blended = mix(colA, colB, half(mask));

            half3 finalRGB = blended.rgb + (matrixGreen + headWhite) * half(blended.a);
            finalRGB = min(clamp(finalRGB, half3(0.0, 0.0, 0.0), half3(1.0, 1.0, 1.0)), half3(blended.a));

            return half4(finalRGB, blended.a);
        }
    """
}

/**
 * Holographic transmission interference with decoupled RGB phase distortion and cyan edge glow.
 */
object RgbHologramDissolveTransition {
    @Language("AGSL")
    const val SHADER = """
        uniform shader imageA;
        uniform shader imageB;
        uniform float2 resolution;
        uniform float progress;
        uniform float time;

        const float PI = 3.14159265359;

        float hash21(float2 p) {
            float3 p3 = fract(float3(p.xyx) * 0.1031);
            p3 += float3(dot(p3, p3.yzx + 33.33));
            return fract((p3.x + p3.y) * p3.z);
        }

        half4 main(float2 fragCoord) {
            if (progress <= 0.0) return imageA.eval(fragCoord);
            if (progress >= 1.0) return imageB.eval(fragCoord);

            float2 uv = fragCoord / resolution;
            float env = sin(progress * PI);

            float fringe = sin(uv.y * 180.0 + time * 12.0) * env * 25.0;
            float jitter = (hash21(float2(floor(uv.y * 40.0), floor(time * 8.0))) - 0.5) * env * 30.0;

            float2 dispR = float2(fringe + jitter, 0.0);
            float2 dispG = float2(-fringe * 0.5, 0.0);
            float2 dispB = float2(-fringe - jitter, 0.0);

            float2 coordR = clamp(fragCoord + dispR, float2(0.0, 0.0), resolution);
            float2 coordG = clamp(fragCoord + dispG, float2(0.0, 0.0), resolution);
            float2 coordB = clamp(fragCoord + dispB, float2(0.0, 0.0), resolution);

            half rA = imageA.eval(coordR).r;
            half gA = imageA.eval(coordG).g;
            half bA = imageA.eval(coordB).b;
            half aA = imageA.eval(coordG).a;
            half4 holoA = half4(rA, gA, bA, aA);

            half rB = imageB.eval(coordR).r;
            half gB = imageB.eval(coordG).g;
            half bB = imageB.eval(coordB).b;
            half aB = imageB.eval(coordG).a;
            half4 holoB = half4(rB, gB, bB, aB);

            float scanline = sin(uv.y * resolution.y * 2.0) * 0.5 + 0.5;
            half4 blended = mix(holoA, holoB, half(progress));
            blended.rgb *= half(0.85 + 0.15 * scanline);

            half3 cyanGlow = half3(0.0, 0.85, 1.0) * half(env * abs(fringe) * 0.04);
            half3 finalRGB = min(clamp(blended.rgb + cyanGlow * half(blended.a), half3(0.0, 0.0, 0.0), half3(1.0, 1.0, 1.0)), half3(blended.a));

            return half4(finalRGB, blended.a);
        }
    """
}

// =============================================================================
// CATEGORY 5: LIGHT & PYRO
// =============================================================================

/**
 * Turbulent flame front eating through scene with heat haze refraction and rising embers.
 */
object FireEmbersBurnTransition {
    @Language("AGSL")
    const val SHADER = """
        uniform shader imageA;
        uniform shader imageB;
        uniform float2 resolution;
        uniform float progress;
        uniform float time;

        float hash21(float2 p) {
            float3 p3 = fract(float3(p.xyx) * 0.1031);
            p3 += float3(dot(p3, p3.yzx + 33.33));
            return fract((p3.x + p3.y) * p3.z);
        }

        float noise(float2 p) {
            float2 i = floor(p);
            float2 f = fract(p);
            float2 u = f * f * (3.0 - 2.0 * f);
            return mix(mix(hash21(i + float2(0.0, 0.0)), hash21(i + float2(1.0, 0.0)), u.x),
                       mix(hash21(i + float2(0.0, 1.0)), hash21(i + float2(1.0, 1.0)), u.x), u.y);
        }

        float fbm(float2 p) {
            float v = 0.0;
            v += 0.5000 * noise(p); p = p * 2.01;
            v += 0.2500 * noise(p); p = p * 2.02;
            v += 0.1250 * noise(p);
            return v;
        }

        half4 main(float2 fragCoord) {
            if (progress <= 0.0) return imageA.eval(fragCoord);
            if (progress >= 1.0) return imageB.eval(fragCoord);

            float2 uv = fragCoord / resolution;

            float n = fbm(uv * 5.0 - float2(0.0, time * 1.5));
            float burnThreshold = progress * 1.4 - 0.2;
            float burnDist = (1.0 - uv.y) * 0.45 + n * 0.55 - burnThreshold;

            float flameProximity = 1.0 - clamp(abs(burnDist) / 0.12, 0.0, 1.0);
            float2 heatHaze = float2(sin(uv.y * 30.0 + time * 5.0), cos(uv.x * 30.0 + time * 5.0)) * (flameProximity * 8.0);

            float2 coordA = clamp(fragCoord + heatHaze, float2(0.0, 0.0), resolution);
            float2 coordB = clamp(fragCoord - heatHaze * 0.5, float2(0.0, 0.0), resolution);

            half4 colA = imageA.eval(coordA);
            half4 colB = imageB.eval(coordB);

            half3 fireCore = half3(1.0, 1.0, 0.8);
            half3 fireMid  = half3(1.0, 0.5, 0.0);
            half3 fireEdge = half3(0.8, 0.05, 0.0);

            float flameGrad = clamp((0.08 - abs(burnDist)) / 0.08, 0.0, 1.0);
            half3 flameColor = mix(fireEdge, fireMid, half(flameGrad));
            flameColor = mix(flameColor, fireCore, half(pow(flameGrad, 3.0)));

            float sparkNoise = hash21(floor(uv * 60.0) + float2(0.0, floor(time * 20.0)));
            float isSpark = step(0.96, sparkNoise) * flameProximity;
            half3 sparkColor = half3(1.0, 0.9, 0.5) * half(isSpark * 2.0);

            float mask = smoothstep(-0.02, 0.02, burnDist);
            half4 blended = mix(colB, colA, half(mask));

            half3 finalRGB = blended.rgb + (flameColor * half(flameGrad * 1.8) + sparkColor) * half(blended.a);
            finalRGB = min(clamp(finalRGB, half3(0.0, 0.0, 0.0), half3(1.0, 1.0, 1.0)), half3(blended.a));

            return half4(finalRGB, blended.a);
        }
    """
}

/**
 * Luminance-driven threshold dissolve with glittering starburst glares.
 */
object LumaStarryWipeTransition {
    @Language("AGSL")
    const val SHADER = """
        uniform shader imageA;
        uniform shader imageB;
        uniform float2 resolution;
        uniform float progress;
        uniform float time;

        const float PI = 3.14159265359;

        float hash21(float2 p) {
            float3 p3 = fract(float3(p.xyx) * 0.1031);
            p3 += float3(dot(p3, p3.yzx + 33.33));
            return fract((p3.x + p3.y) * p3.z);
        }

        half4 main(float2 fragCoord) {
            if (progress <= 0.0) return imageA.eval(fragCoord);
            if (progress >= 1.0) return imageB.eval(fragCoord);

            float2 uv = fragCoord / resolution;

            half4 colA = imageA.eval(fragCoord);
            half4 colB = imageB.eval(fragCoord);

            float lumaA = dot(colA.rgb, half3(0.299, 0.587, 0.114));
            float wipeLuma = uv.x * 0.3 + lumaA * 0.7;
            float threshold = progress * 1.3 - 0.15;
            float diff = wipeLuma - threshold;

            float edge = 1.0 - clamp(abs(diff) / 0.08, 0.0, 1.0);

            float2 cell = floor(fragCoord / 32.0);
            float2 cellLocal = fract(fragCoord / 32.0) - float2(0.5, 0.5);
            float starSeed = hash21(cell);
            float hasStar = step(0.65, starSeed) * edge;

            float spike = max(0.0, 1.0 - abs(cellLocal.x) * 12.0) * max(0.0, 1.0 - abs(cellLocal.y) * 2.0)
                        + max(0.0, 1.0 - abs(cellLocal.y) * 12.0) * max(0.0, 1.0 - abs(cellLocal.x) * 2.0);
            float twinkle = sin(time * 8.0 + starSeed * 6.28) * 0.5 + 0.5;
            half3 starGlow = half3(0.9, 0.95, 1.0) * half(spike * hasStar * twinkle * 2.2);

            float mask = smoothstep(-0.02, 0.02, diff);
            half4 blended = mix(colB, colA, half(mask));

            half3 finalRGB = min(clamp(blended.rgb + starGlow * half(blended.a), half3(0.0, 0.0, 0.0), half3(1.0, 1.0, 1.0)), half3(blended.a));
            return half4(finalRGB, blended.a);
        }
    """
}

/**
 * Optical prism chromatic dispersion separating wavelengths with rainbow sweep crest.
 */
object PrismRainbowSplitTransition {
    @Language("AGSL")
    const val SHADER = """
        uniform shader imageA;
        uniform shader imageB;
        uniform float2 resolution;
        uniform float progress;
        uniform float time;

        const float PI = 3.14159265359;

        half4 main(float2 fragCoord) {
            if (progress <= 0.0) return imageA.eval(fragCoord);
            if (progress >= 1.0) return imageB.eval(fragCoord);

            float2 uv = fragCoord / resolution;

            float env = sin(progress * PI);
            float maxDisp = env * 45.0;
            float2 prismDir = float2(0.866025, 0.5);

            float2 offR = prismDir * maxDisp;
            float2 offG = float2(0.0, 0.0);
            float2 offB = -prismDir * maxDisp;

            float2 coordR = clamp(fragCoord + offR, float2(0.0, 0.0), resolution);
            float2 coordG = clamp(fragCoord + offG, float2(0.0, 0.0), resolution);
            float2 coordB = clamp(fragCoord + offB, float2(0.0, 0.0), resolution);

            half4 colA_R = imageA.eval(coordR);
            half4 colA_G = imageA.eval(coordG);
            half4 colA_B = imageA.eval(coordB);
            half4 prismA = half4(colA_R.r, colA_G.g, colA_B.b, colA_G.a);

            half4 colB_R = imageB.eval(coordR);
            half4 colB_G = imageB.eval(coordG);
            half4 colB_B = imageB.eval(coordB);
            half4 prismB = half4(colB_R.r, colB_G.g, colB_B.b, colB_G.a);

            float sweep = (uv.x * 0.8 + uv.y * 0.6) * 0.5;
            float threshold = progress * 1.4 - 0.2;
            float mask = smoothstep(threshold - 0.1, threshold + 0.1, sweep);

            half4 blended = mix(prismB, prismA, half(mask));

            float crest = 1.0 - clamp(abs(sweep - threshold) / 0.08, 0.0, 1.0);
            half3 rainbow = half3(
                sin(crest * 3.14 + 0.0) * 0.5 + 0.5,
                sin(crest * 3.14 + 2.09) * 0.5 + 0.5,
                sin(crest * 3.14 + 4.18) * 0.5 + 0.5
            ) * half(crest * env * 0.6);

            half3 finalRGB = min(clamp(blended.rgb + rainbow * half(blended.a), half3(0.0, 0.0, 0.0), half3(1.0, 1.0, 1.0)), half3(blended.a));
            return half4(finalRGB, blended.a);
        }
    """
}

object VoronoiFractureTransition {
    @Language("AGSL")
    const val SHADER = """
        uniform shader imageA;
        uniform shader imageB;
        uniform float2 resolution;
        uniform float progress;
        uniform float time;

        float2 hash22(float2 p) {
            float3 p3 = fract(float3(p.xyx) * float3(0.1031, 0.1030, 0.0973));
            p3 += dot(p3, p3.yzx + 33.33);
            return fract((p3.xx + p3.yz) * p3.zy);
        }

        half4 main(float2 fragCoord) {
            if (progress <= 0.0) return imageA.eval(fragCoord);
            if (progress >= 1.0) return imageB.eval(fragCoord);

            float2 uv = fragCoord / resolution;
            float scale = 6.0;
            float2 st = uv * scale;
            float2 i_st = floor(st);
            float2 f_st = fract(st);

            float m_dist = 10.0;
            float2 m_point = float2(0.0);
            float2 cell_id = float2(0.0);

            for (int y = -1; y <= 1; y++) {
                for (int x = -1; x <= 1; x++) {
                    float2 neighbor = float2(float(x), float(y));
                    float2 pt = hash22(i_st + neighbor);
                    float2 diff = neighbor + pt - f_st;
                    float dist = length(diff);
                    if (dist < m_dist) {
                        m_dist = dist;
                        m_point = pt;
                        cell_id = i_st + neighbor;
                    }
                }
            }

            float cellRandom = hash22(cell_id).x;
            float falloff = smoothstep(0.0, 1.0, progress * 1.5 - cellRandom * 0.5);

            // Shard 3D tumble displacement
            float angle = falloff * (cellRandom - 0.5) * 4.0;
            float2 dir = normalize(cell_id - float2(scale * 0.5) + float2(0.001));
            float2 offset = dir * (falloff * falloff * 150.0);

            float s = sin(angle);
            float c = cos(angle);
            float2 localCoord = fragCoord - (cell_id / scale) * resolution;
            float2 rotatedLocal = float2(localCoord.x * c - localCoord.y * s, localCoord.x * s + localCoord.y * c);
            float2 sampleA = (cell_id / scale) * resolution + rotatedLocal + offset;

            half4 colA = imageA.eval(clamp(sampleA, float2(0.0), resolution));
            half4 colB = imageB.eval(fragCoord);

            float alphaA = clamp(1.0 - falloff * 1.2, 0.0, 1.0);
            return mix(colB, colA, half(alphaA));
        }
    """
}

object SupernovaShockwaveTransition {
    @Language("AGSL")
    const val SHADER = """
        uniform shader imageA;
        uniform shader imageB;
        uniform float2 resolution;
        uniform float progress;
        uniform float time;

        half4 main(float2 fragCoord) {
            if (progress <= 0.0) return imageA.eval(fragCoord);
            if (progress >= 1.0) return imageB.eval(fragCoord);

            float2 uv = fragCoord / resolution;
            float2 center = float2(0.5, 0.5);
            float aspect = resolution.x / resolution.y;
            float2 delta = (uv - center) * float2(aspect, 1.0);
            float dist = length(delta);
            float maxDist = length(float2(aspect, 1.0) * 0.5) * 1.25;

            float waveRadius = progress * maxDist;
            float waveWidth = 0.15;
            float waveDiff = dist - waveRadius;

            // Chromatic flare shockwave
            float shock = 1.0 - clamp(abs(waveDiff) / waveWidth, 0.0, 1.0);
            shock = pow(shock, 2.0);

            float2 dir = normalize(delta + float2(0.0001));
            float2 disp = dir * (shock * 30.0);

            half4 colA = imageA.eval(clamp(fragCoord + disp, float2(0.0), resolution));
            half4 colB = imageB.eval(clamp(fragCoord - disp * 0.5, float2(0.0), resolution));

            half3 flareColor = half3(1.0, 0.75, 0.4) * half(shock * 2.2);

            float mask = smoothstep(waveRadius - waveWidth * 0.5, waveRadius + waveWidth * 0.5, dist);
            half4 finalCol = mix(colB, colA, half(mask));
            finalCol.rgb += flareColor * finalCol.a;

            return clamp(finalCol, half4(0.0), half4(1.0));
        }
    """
}

object QuantumWormholeTransition {
    @Language("AGSL")
    const val SHADER = """
        uniform shader imageA;
        uniform shader imageB;
        uniform float2 resolution;
        uniform float progress;
        uniform float time;

        half4 main(float2 fragCoord) {
            if (progress <= 0.0) return imageA.eval(fragCoord);
            if (progress >= 1.0) return imageB.eval(fragCoord);

            float2 uv = fragCoord / resolution;
            float2 center = float2(0.5, 0.5);
            float2 delta = uv - center;
            float r = length(delta);
            float theta = atan(delta.y, delta.x);

            // Relativistic gravitational frame-dragging
            float warpFactor = progress * 6.0;
            float twistedTheta = theta + (warpFactor / max(r * 2.0 + 0.1, 0.2));
            float contractedR = r * (1.0 + progress * 2.5);

            float2 warpedUV = center + float2(cos(twistedTheta), sin(twistedTheta)) * contractedR;
            float2 sampleA = clamp(warpedUV * resolution, float2(0.0), resolution);

            float blueShift = smoothstep(0.4, 0.0, r) * progress;
            half4 colA = imageA.eval(sampleA);
            colA.rgb += half3(0.1, 0.4, 1.0) * half(blueShift);

            float singularityRadius = progress * 0.85;
            float coreMask = smoothstep(singularityRadius - 0.08, singularityRadius + 0.08, r);

            half4 colB = imageB.eval(fragCoord);
            return mix(colB, colA, half(coreMask));
        }
    """
}

object ThermalHeatHazeTransition {
    @Language("AGSL")
    const val SHADER = """
        uniform shader imageA;
        uniform shader imageB;
        uniform float2 resolution;
        uniform float progress;
        uniform float time;

        const float PI = 3.14159265359;

        half4 main(float2 fragCoord) {
            if (progress <= 0.0) return imageA.eval(fragCoord);
            if (progress >= 1.0) return imageB.eval(fragCoord);

            float2 uv = fragCoord / resolution;

            float wave1 = sin(uv.x * 24.0 + time * 6.0 + uv.y * 12.0);
            float wave2 = cos(uv.x * 48.0 - time * 9.0 + uv.y * 20.0);
            float heatDisplacement = (wave1 + wave2 * 0.5) * sin(progress * PI) * 18.0;

            float2 displacedCoordA = clamp(fragCoord + float2(heatDisplacement * 0.5, heatDisplacement), float2(0.0), resolution);
            float2 displacedCoordB = clamp(fragCoord - float2(heatDisplacement * 0.3, heatDisplacement * 0.6), float2(0.0), resolution);

            half4 colA = imageA.eval(displacedCoordA);
            half4 colB = imageB.eval(displacedCoordB);

            float meltLine = (1.0 - uv.y) * 0.7 + (wave1 * 0.15);
            float threshold = progress * 1.3 - 0.15;
            float blendMask = smoothstep(threshold - 0.15, threshold + 0.15, meltLine);

            return mix(colB, colA, half(blendMask));
        }
    """
}

object VhsAnalogDriftTransition {
    @Language("AGSL")
    const val SHADER = """
        uniform shader imageA;
        uniform shader imageB;
        uniform float2 resolution;
        uniform float progress;
        uniform float time;

        float hash11(float p) {
            p = fract(p * 0.1031);
            p *= p + 33.33;
            p *= p + p;
            return fract(p);
        }

        half4 main(float2 fragCoord) {
            if (progress <= 0.0) return imageA.eval(fragCoord);
            if (progress >= 1.0) return imageB.eval(fragCoord);

            float2 uv = fragCoord / resolution;

            float bandY = fract(time * 0.7);
            float inBand = smoothstep(0.12, 0.0, abs(uv.y - bandY));
            float trackingJitter = (hash11(floor(fragCoord.y * 0.25) + time * 100.0) - 0.5) * inBand * progress * 60.0;

            float syncTear = sin(progress * 3.14159) * (hash11(time * 40.0) - 0.5) * 25.0;
            float totalShift = trackingJitter + syncTear;

            float chromaOffset = progress * 14.0;
            float2 coordR = clamp(fragCoord + float2(totalShift + chromaOffset, 0.0), float2(0.0), resolution);
            float2 coordG = clamp(fragCoord + float2(totalShift, 0.0), float2(0.0), resolution);
            float2 coordB = clamp(fragCoord + float2(totalShift - chromaOffset, 0.0), float2(0.0), resolution);

            half4 colA = half4(imageA.eval(coordR).r, imageA.eval(coordG).g, imageA.eval(coordB).b, 1.0);
            half4 colB = half4(imageB.eval(coordR).r, imageB.eval(coordG).g, imageB.eval(coordB).b, 1.0);

            float staticNoise = hash11(fragCoord.x * 0.1 + fragCoord.y * 3.7 + time * 80.0) * inBand * 0.25;

            half4 blended = mix(colA, colB, half(progress));
            blended.rgb += half3(staticNoise);

            return clamp(blended, half4(0.0), half4(1.0));
        }
    """
}


// =============================================================================
// EXPANDED PRESETS: 3D, OPTICAL, MATERIAL & SCI-FI
// =============================================================================

/**
 * 3D Perspective Cube Spin between outgoing (front face) and incoming (adjacent face) screens
 * with dynamic face-angle darkening and edge rim highlight.
 */
object CubeSpin3DTransition {
    @Language("AGSL")
    const val SHADER = """
        uniform shader imageA;
        uniform shader imageB;
        uniform float2 resolution;
        uniform float progress;
        uniform float time;

        half4 main(float2 fragCoord) {
            if (progress <= 0.0) return imageA.eval(fragCoord);
            if (progress >= 1.0) return imageB.eval(fragCoord);

            float2 uv = fragCoord / max(resolution, float2(1.0));
            float split = 1.0 - progress;

            // Perspective vertical squeeze simulation along the turning cube hinge
            float persp = 0.22;
            float2 coord = uv;
            half4 col = half4(0.0);

            if (uv.x < split) {
                float faceW = max(split, 0.001);
                float u = uv.x / faceW;
                float tilt = (1.0 - split);
                float scaleY = mix(1.0, 1.0 - persp * tilt, u);
                float yCentered = (uv.y - 0.5) / max(scaleY, 0.05) + 0.5;
                if (yCentered >= 0.0 && yCentered <= 1.0) {
                    coord = float2(u, yCentered) * resolution;
                    half4 sA = imageA.eval(clamp(coord, float2(0.0), resolution));
                    float shade = mix(1.0, 0.38, tilt * (0.4 + 0.6 * u));
                    col = half4(sA.rgb * half(shade), sA.a);
                }
            } else {
                float faceW = max(1.0 - split, 0.001);
                float u = (uv.x - split) / faceW;
                float tilt = split;
                float scaleY = mix(1.0 - persp * tilt, 1.0, u);
                float yCentered = (uv.y - 0.5) / max(scaleY, 0.05) + 0.5;
                if (yCentered >= 0.0 && yCentered <= 1.0) {
                    coord = float2(u, yCentered) * resolution;
                    half4 sB = imageB.eval(clamp(coord, float2(0.0), resolution));
                    float shade = mix(0.38, 1.0, 1.0 - tilt * (1.0 - u));
                    col = half4(sB.rgb * half(shade), sB.a);
                }
            }

            // Crisp corner seam highlight along the rotating cube edge
            float seam = exp(-abs(uv.x - split) * 90.0) * sin(progress * 3.14159);
            col.rgb += half3(0.45, 0.78, 1.0) * half(seam * 0.45);
            return clamp(col, half4(0.0), half4(1.0));
        }
    """
}

/**
 * Staggered grid of square 3D tiles flipping 180 degrees around local Y-axes from A to B.
 */
object MosaicTileFlip3DTransition {
    @Language("AGSL")
    const val SHADER = """
        uniform shader imageA;
        uniform shader imageB;
        uniform float2 resolution;
        uniform float progress;
        uniform float time;

        const float PI = 3.14159265359;

        half4 main(float2 fragCoord) {
            if (progress <= 0.0) return imageA.eval(fragCoord);
            if (progress >= 1.0) return imageB.eval(fragCoord);

            float2 safeRes = max(resolution, float2(1.0));
            float2 uv = fragCoord / safeRes;
            float aspect = safeRes.x / safeRes.y;

            float2 grid = float2(8.0 * aspect, 8.0);
            float2 cellId = floor(uv * grid);
            float2 local = fract(uv * grid) - 0.5;
            float2 cellCenterUv = (cellId + 0.5) / grid;

            float diagonalDelay = (cellCenterUv.x * 0.55 + cellCenterUv.y * 0.45) * 0.55;
            float localP = clamp((progress - diagonalDelay) / 0.45, 0.0, 1.0);

            float angle = localP * PI;
            float cosA = cos(angle);
            float absCos = max(abs(cosA), 0.04);

            float2 flippedLocal = float2(local.x / absCos, local.y);
            if (abs(flippedLocal.x) > 0.5) {
                return half4(0.02, 0.03, 0.06, 1.0);
            }

            float2 sampleUv = cellCenterUv + flippedLocal / grid;
            float2 sampleCoord = clamp(sampleUv * safeRes, float2(0.0), safeRes);

            half4 col = (cosA >= 0.0) ? imageA.eval(sampleCoord) : imageB.eval(sampleCoord);
            float shade = absCos * 0.65 + 0.35;
            float edgeFlash = pow(max(1.0 - abs(cosA), 0.0001), 4.0) * 0.45;
            half3 rgb = min(col.rgb * half(shade) + half3(0.55, 0.85, 1.0) * half(edgeFlash * col.a), half3(col.a));
            return half4(rgb, col.a);
        }
    """
}

/**
 * Optical Cinema Rack-Focus Bokeh Cross-Dissolve.
 * Defocuses imageA into luminous circular bokeh discs as imageB snaps cleanly into sharp focus.
 */
object BokehRackFocusTransition {
    @Language("AGSL")
    const val SHADER = """
        uniform shader imageA;
        uniform shader imageB;
        uniform float2 resolution;
        uniform float progress;
        uniform float time;

        half4 main(float2 fragCoord) {
            if (progress <= 0.0) return imageA.eval(fragCoord);
            if (progress >= 1.0) return imageB.eval(fragCoord);

            float2 safeRes = max(resolution, float2(1.0));
            float maxBlur = min(safeRes.x, safeRes.y) * 0.045;
            float blurA = progress * maxBlur;
            float blurB = (1.0 - progress) * maxBlur;

            half4 colA = half4(0.0);
            if (blurA < 0.5) {
                colA = imageA.eval(fragCoord);
            } else {
                float angleStep = 0.785398;
                for (int i = 0; i < 8; i++) {
                    float a = float(i) * angleStep;
                    float2 off = float2(cos(a), sin(a)) * blurA;
                    colA += imageA.eval(clamp(fragCoord + off, float2(0.0), safeRes));
                    colA += imageA.eval(clamp(fragCoord + off * 0.55, float2(0.0), safeRes));
                }
                colA /= half(16.0);
            }

            half4 colB = half4(0.0);
            if (blurB < 0.5) {
                colB = imageB.eval(fragCoord);
            } else {
                float angleStep = 0.785398;
                for (int i = 0; i < 8; i++) {
                    float a = float(i) * angleStep;
                    float2 off = float2(cos(a), sin(a)) * blurB;
                    colB += imageB.eval(clamp(fragCoord + off, float2(0.0), safeRes));
                    colB += imageB.eval(clamp(fragCoord + off * 0.55, float2(0.0), safeRes));
                }
                colB /= half(16.0);
            }

            float blend = smoothstep(0.1, 0.9, progress);
            return mix(colA, colB, half(blend));
        }
    """
}

/**
 * High-speed camera Whip-Pan horizontal directional motion blur between screens.
 */
object WhipPanMotionBlurTransition {
    @Language("AGSL")
    const val SHADER = """
        uniform shader imageA;
        uniform shader imageB;
        uniform float2 resolution;
        uniform float progress;
        uniform float time;

        half4 main(float2 fragCoord) {
            if (progress <= 0.0) return imageA.eval(fragCoord);
            if (progress >= 1.0) return imageB.eval(fragCoord);

            float2 safeRes = max(resolution, float2(1.0));
            float vel = sin(progress * 3.14159);
            float streakPx = vel * safeRes.x * 0.09;

            float slideA = -progress * safeRes.x;
            float slideB = (1.0 - progress) * safeRes.x;

            half4 acc = half4(0.0);
            for (int i = -3; i <= 3; i++) {
                float fi = float(i) / 3.0;
                float sampleX = fragCoord.x + fi * streakPx;

                float xA = sampleX - slideA * 0.35;
                float xB = sampleX - slideB * 0.35;
                half4 cA = imageA.eval(clamp(float2(xA, fragCoord.y), float2(0.0), safeRes));
                half4 cB = imageB.eval(clamp(float2(xB, fragCoord.y), float2(0.0), safeRes));
                acc += mix(cA, cB, half(smoothstep(0.25, 0.75, progress)));
            }
            return acc / half(7.0);
        }
    """
}

/**
 * Hyperspace Star-Streak Warp pulling imageA into radial light speed before snapping out into imageB.
 */
object HyperspaceStreakTransition {
    @Language("AGSL")
    const val SHADER = """
        uniform shader imageA;
        uniform shader imageB;
        uniform float2 resolution;
        uniform float progress;
        uniform float time;

        half4 main(float2 fragCoord) {
            if (progress <= 0.0) return imageA.eval(fragCoord);
            if (progress >= 1.0) return imageB.eval(fragCoord);

            float2 safeRes = max(resolution, float2(1.0));
            float2 center = safeRes * 0.5;
            float2 delta = fragCoord - center;

            float warp = sin(progress * 3.14159);
            half4 accA = half4(0.0);
            half4 accB = half4(0.0);

            for (int i = 0; i < 6; i++) {
                float fi = float(i) / 5.0;
                float zoomA = 1.0 - warp * fi * 0.48;
                float zoomB = 1.0 + warp * fi * 0.42;
                accA += imageA.eval(clamp(center + delta * zoomA, float2(0.0), safeRes));
                accB += imageB.eval(clamp(center + delta * zoomB, float2(0.0), safeRes));
            }
            accA /= half(6.0);
            accB /= half(6.0);

            float cut = smoothstep(0.35, 0.65, progress);
            half4 res = mix(accA, accB, half(cut));
            float centerFlash = exp(-length(delta) / max(safeRes.x * 0.25, 1.0)) * warp * 0.55;
            res.rgb = min(res.rgb + half3(0.45, 0.88, 1.0) * half(centerFlash), half3(res.a));
            return res;
        }
    """
}

/**
 * Granular Hourglass Sand Dissolve dropping imageA downwards into golden sand grains revealing imageB.
 */
object HourglassSandDropTransition {
    @Language("AGSL")
    const val SHADER = """
        uniform shader imageA;
        uniform shader imageB;
        uniform float2 resolution;
        uniform float progress;
        uniform float time;

        float hash21(float2 p) {
            float3 p3 = fract(float3(p.xyx) * 0.1031);
            p3 += dot(p3, p3.yzx + 33.33);
            return fract((p3.x + p3.y) * p3.z);
        }

        half4 main(float2 fragCoord) {
            if (progress <= 0.0) return imageA.eval(fragCoord);
            if (progress >= 1.0) return imageB.eval(fragCoord);

            float2 safeRes = max(resolution, float2(1.0));
            float2 uv = fragCoord / safeRes;
            float grain = hash21(floor(fragCoord / 3.0));

            // Bottom-up sand drain curve with per-grain gravity lag
            float threshold = (1.0 - uv.y) * 0.72 + grain * 0.28;
            float fallShift = max(0.0, progress - threshold * 0.7) * safeRes.y * 0.35;

            if (progress > threshold) {
                return imageB.eval(fragCoord);
            }

            float2 shifted = clamp(fragCoord - float2(sin(grain * 6.28 + progress * 8.0) * fallShift * 0.08, fallShift), float2(0.0), safeRes);
            half4 colA = imageA.eval(shifted);

            float rim = smoothstep(0.10, 0.0, threshold - progress);
            half3 sandSparkle = half3(1.0, 0.82, 0.45) * half(rim * (0.4 + grain * 0.8));
            return half4(min(colA.rgb + sandSparkle * colA.a, half3(colA.a)), colA.a);
        }
    """
}

/**
 * Torn Paper Rip along diagonal procedural fiber noise with crisp paper edge shadow onto imageB.
 */
object TornPaperRipTransition {
    @Language("AGSL")
    const val SHADER = """
        uniform shader imageA;
        uniform shader imageB;
        uniform float2 resolution;
        uniform float progress;
        uniform float time;

        float hash21(float2 p) {
            float3 p3 = fract(float3(p.xyx) * 0.1031);
            p3 += dot(p3, p3.yzx + 33.33);
            return fract((p3.x + p3.y) * p3.z);
        }

        float noise(float2 p) {
            float2 i = floor(p);
            float2 f = fract(p);
            float2 u = f * f * (3.0 - 2.0 * f);
            return mix(
                mix(hash21(i + float2(0.0, 0.0)), hash21(i + float2(1.0, 0.0)), u.x),
                mix(hash21(i + float2(0.0, 1.0)), hash21(i + float2(1.0, 1.0)), u.x),
                u.y
            );
        }

        half4 main(float2 fragCoord) {
            if (progress <= 0.0) return imageA.eval(fragCoord);
            if (progress >= 1.0) return imageB.eval(fragCoord);

            float2 safeRes = max(resolution, float2(1.0));
            float2 uv = fragCoord / safeRes;

            float jagged = noise(uv * 22.0) * 0.055 + noise(uv * 75.0) * 0.018;
            float seam = (uv.x * 0.72 + uv.y * 0.28) + jagged;
            float cut = progress * 1.15 - 0.05;

            if (seam < cut) {
                half4 colB = imageB.eval(fragCoord);
                // Soft cast drop shadow from lifted torn edge onto imageB
                float shadowDist = cut - seam;
                float shadow = smoothstep(0.045, 0.0, shadowDist) * 0.45;
                return half4(colB.rgb * half(1.0 - shadow), colB.a);
            }

            half4 colA = imageA.eval(fragCoord);
            float paperBorder = smoothstep(0.018, 0.0, seam - cut);
            half3 rgb = mix(colA.rgb, half3(0.95, 0.94, 0.91) * colA.a, half(paperBorder * 0.9));
            return half4(rgb, colA.a);
        }
    """
}

/**
 * Charred Ash Burn igniting a darkened soot boundary + glowing orange ember rim that eats A away.
 */
object CharredAshBurnTransition {
    @Language("AGSL")
    const val SHADER = """
        uniform shader imageA;
        uniform shader imageB;
        uniform float2 resolution;
        uniform float progress;
        uniform float time;

        float hash21(float2 p) {
            float3 p3 = fract(float3(p.xyx) * 0.1031);
            p3 += dot(p3, p3.yzx + 33.33);
            return fract((p3.x + p3.y) * p3.z);
        }

        float noise(float2 p) {
            float2 i = floor(p);
            float2 f = fract(p);
            float2 u = f * f * (3.0 - 2.0 * f);
            return mix(
                mix(hash21(i + float2(0.0, 0.0)), hash21(i + float2(1.0, 0.0)), u.x),
                mix(hash21(i + float2(0.0, 1.0)), hash21(i + float2(1.0, 1.0)), u.x),
                u.y
            );
        }

        float fbm(float2 p) {
            float v = 0.0;
            v += 0.5 * noise(p); p *= 2.03;
            v += 0.25 * noise(p); p *= 2.02;
            v += 0.125 * noise(p);
            return v;
        }

        half4 main(float2 fragCoord) {
            if (progress <= 0.0) return imageA.eval(fragCoord);
            if (progress >= 1.0) return imageB.eval(fragCoord);

            float2 safeRes = max(resolution, float2(1.0));
            float2 uv = fragCoord / safeRes;

            float burnField = length(uv - float2(0.5)) * 0.65 + fbm(uv * 8.0 + float2(0.0, time * 0.2)) * 0.55;
            float threshold = progress * 1.25 - 0.12;
            float diff = burnField - threshold;

            if (diff < 0.0) {
                half4 colB = imageB.eval(fragCoord);
                float afterglow = exp(diff * 35.0) * 0.45;
                half3 emberSmoke = colB.rgb + half3(1.0, 0.35, 0.05) * half(afterglow * colB.a);
                return half4(min(emberSmoke, half3(colB.a)), colB.a);
            }

            half4 colA = imageA.eval(fragCoord);
            float charZone = smoothstep(0.09, 0.012, diff);
            float emberRim = smoothstep(0.025, 0.0, abs(diff - 0.012));

            half3 charred = mix(colA.rgb, half3(0.05, 0.03, 0.02) * colA.a, half(charZone * 0.92));
            half3 finalRgb = charred + half3(1.0, 0.42, 0.06) * half(emberRim * 1.35 * colA.a);
            return half4(min(finalRgb, half3(colA.a)), colA.a);
        }
    """
}

/**
 * Volumetric Anamorphic Lens Flare Sweep across the diagonal exposing imageB in its wake.
 */
object LensFlareSwipeTransition {
    @Language("AGSL")
    const val SHADER = """
        uniform shader imageA;
        uniform shader imageB;
        uniform float2 resolution;
        uniform float progress;
        uniform float time;

        half4 main(float2 fragCoord) {
            if (progress <= 0.0) return imageA.eval(fragCoord);
            if (progress >= 1.0) return imageB.eval(fragCoord);

            float2 safeRes = max(resolution, float2(1.0));
            float2 uv = fragCoord / safeRes;
            float sweep = progress * 1.3 - 0.15;
            float diag = uv.x * 0.75 + uv.y * 0.25;

            half4 colA = imageA.eval(fragCoord);
            half4 colB = imageB.eval(fragCoord);
            float mask = smoothstep(sweep - 0.05, sweep + 0.05, diag);
            half4 base = mix(colB, colA, half(mask));

            // Intense anamorphic horizontal beam + diagonal core bloom
            float beam = exp(-abs(diag - sweep) * 26.0);
            float coreY = exp(-abs(uv.y - 0.5) * 4.5);
            float hStreak = exp(-abs(uv.y - (0.5 + (sweep - 0.5) * 0.35)) * 18.0) * sin(progress * 3.14159);

            half3 flare = half3(0.45, 0.88, 1.0) * half(beam * (0.45 + coreY * 0.75))
                        + half3(0.85, 0.96, 1.0) * half(hStreak * 0.65);

            return half4(min(base.rgb + flare * base.a, half3(base.a)), base.a);
        }
    """
}

// =============================================================================
// EXPANDED FLUID TRANSITIONS
// =============================================================================

/**
 * Cohesive Liquid Mercury Metaballs merging via smooth-minimum SDF blending with chrome
 * specular highlights and convex glass refraction over imageB.
 */
object MercuryBlobMorphTransition {
    @Language("AGSL")
    const val SHADER = """
        uniform shader imageA;
        uniform shader imageB;
        uniform float2 resolution;
        uniform float progress;
        uniform float time;

        float smin(float a, float b, float k) {
            float h = clamp(0.5 + 0.5 * (b - a) / max(k, 0.001), 0.0, 1.0);
            return mix(b, a, h) - k * h * (1.0 - h);
        }

        float blobField(float2 p, float prog, float t) {
            float rScale = prog * 1.45;
            float2 c0 = float2(0.5, 0.5) + float2(sin(t * 0.7), cos(t * 0.6)) * 0.04;
            float2 c1 = mix(float2(0.15, 0.25), float2(0.45, 0.48), smoothstep(0.0, 0.9, prog));
            float2 c2 = mix(float2(0.85, 0.28), float2(0.55, 0.45), smoothstep(0.05, 0.92, prog));
            float2 c3 = mix(float2(0.22, 0.80), float2(0.48, 0.56), smoothstep(0.08, 0.95, prog));
            float2 c4 = mix(float2(0.82, 0.78), float2(0.52, 0.54), smoothstep(0.10, 0.96, prog));

            float d = length(p - c0) - rScale * 0.42;
            d = smin(d, length(p - c1) - rScale * 0.38, 0.14);
            d = smin(d, length(p - c2) - rScale * 0.36, 0.14);
            d = smin(d, length(p - c3) - rScale * 0.38, 0.14);
            d = smin(d, length(p - c4) - rScale * 0.40, 0.14);
            return d;
        }

        half4 main(float2 fragCoord) {
            if (progress <= 0.0) return imageA.eval(fragCoord);
            if (progress >= 1.0) return imageB.eval(fragCoord);

            float2 safeRes = max(resolution, float2(1.0));
            float minDim = min(safeRes.x, safeRes.y);
            float2 p = (fragCoord - safeRes * 0.5) / minDim + 0.5;

            float d = blobField(p, progress, time);
            float eps = 0.004;
            float nx = blobField(p + float2(eps, 0.0), progress, time) -
                       blobField(p - float2(eps, 0.0), progress, time);
            float ny = blobField(p + float2(0.0, eps), progress, time) -
                       blobField(p - float2(0.0, eps), progress, time);
            float2 nrm = normalize(float2(nx, ny) + float2(0.0001));

            // Meniscus rim zone around boundary d == 0
            float rim = exp(-abs(d) * 55.0);
            float inB = smoothstep(0.012, -0.012, d);

            float2 dispB = -nrm * rim * 22.0;
            float2 dispA = nrm * rim * 14.0;

            half4 colA = imageA.eval(clamp(fragCoord + dispA, float2(0.0), safeRes));
            half4 colB = imageB.eval(clamp(fragCoord + dispB, float2(0.0), safeRes));

            half4 base = mix(colA, colB, half(inB));
            // Chrome specular highlight + thin silver meniscus rim
            float spec = pow(max(0.0, dot(nrm, normalize(float2(-0.6, -0.8)))), 5.0) * rim;
            half3 chromeRim = half3(0.85, 0.93, 1.0) * half(spec * 1.45 + rim * 0.25);

            half3 finalRgb = min(base.rgb + chromeRim * base.a, half3(base.a));
            return half4(finalRgb, base.a);
        }
    """
}

/**
 * Ink-in-Water Curl Bloom: iterative domain-warped fBm tendrils gently diffusing imageB
 * outward with feathered liquid dispersion.
 */
object InkWaterDiffusionTransition {
    @Language("AGSL")
    const val SHADER = """
        uniform shader imageA;
        uniform shader imageB;
        uniform float2 resolution;
        uniform float progress;
        uniform float time;

        float hash21(float2 p) {
            float3 p3 = fract(float3(p.xyx) * 0.1031);
            p3 += dot(p3, p3.yzx + 33.33);
            return fract((p3.x + p3.y) * p3.z);
        }

        float noise(float2 p) {
            float2 i = floor(p);
            float2 f = fract(p);
            float2 u = f * f * (3.0 - 2.0 * f);
            return mix(
                mix(hash21(i + float2(0.0, 0.0)), hash21(i + float2(1.0, 0.0)), u.x),
                mix(hash21(i + float2(0.0, 1.0)), hash21(i + float2(1.0, 1.0)), u.x),
                u.y
            );
        }

        float fbm(float2 p) {
            float v = 0.0;
            float a = 0.5;
            for (int i = 0; i < 4; i++) {
                v += a * noise(p);
                p = float2(0.8 * p.x - 0.6 * p.y, 0.6 * p.x + 0.8 * p.y) * 2.02;
                a *= 0.5;
            }
            return v;
        }

        half4 main(float2 fragCoord) {
            if (progress <= 0.0) return imageA.eval(fragCoord);
            if (progress >= 1.0) return imageB.eval(fragCoord);

            float2 safeRes = max(resolution, float2(1.0));
            float2 uv = fragCoord / safeRes;
            float2 center = uv - float2(0.5);

            float q = fbm(uv * 4.5 + float2(time * 0.08, -time * 0.06));
            float r = fbm(uv * 5.0 + float2(q * 2.1, -q * 1.9));

            // Ink diffusion front expanding organically from center
            float dist = length(center) * 0.85;
            float inkField = dist - r * 0.42 + 0.12;
            float cut = progress * 1.05 - 0.15;

            float feather = smoothstep(cut + 0.12, cut - 0.12, inkField);
            float swirlMask = exp(-abs(inkField - cut) * 18.0);

            float2 curl = float2(r - 0.5, q - 0.5) * swirlMask * 42.0;
            half4 colA = imageA.eval(clamp(fragCoord + curl, float2(0.0), safeRes));
            half4 colB = imageB.eval(clamp(fragCoord - curl * 0.7, float2(0.0), safeRes));

            half4 mixed = mix(colA, colB, half(feather));
            half3 inkTint = half3(0.08, 0.28, 0.55) * half(swirlMask * 0.35 * mixed.a);
            return half4(min(mixed.rgb + inkTint, half3(mixed.a)), mixed.a);
        }
    """
}

/**
 * Magnetic Ferrofluid Spikes: polar Rosensweig harmonic needles erupting radially with
 * iridescent thin-film sheen at the fluid boundary.
 */
object FerrofluidSpikesTransition {
    @Language("AGSL")
    const val SHADER = """
        uniform shader imageA;
        uniform shader imageB;
        uniform float2 resolution;
        uniform float progress;
        uniform float time;

        float hash21(float2 p) {
            float3 p3 = fract(float3(p.xyx) * 0.1031);
            p3 += dot(p3, p3.yzx + 33.33);
            return fract((p3.x + p3.y) * p3.z);
        }

        float noise(float2 p) {
            float2 i = floor(p);
            float2 f = fract(p);
            float2 u = f * f * (3.0 - 2.0 * f);
            return mix(
                mix(hash21(i + float2(0.0, 0.0)), hash21(i + float2(1.0, 0.0)), u.x),
                mix(hash21(i + float2(0.0, 1.0)), hash21(i + float2(1.0, 1.0)), u.x),
                u.y
            );
        }

        half4 main(float2 fragCoord) {
            if (progress <= 0.0) return imageA.eval(fragCoord);
            if (progress >= 1.0) return imageB.eval(fragCoord);

            float2 safeRes = max(resolution, float2(1.0));
            float minDim = min(safeRes.x, safeRes.y);
            float2 p = (fragCoord - safeRes * 0.5) / minDim;

            float dist = length(p);
            float angle = atan(p.y, p.x);

            // Harmonic magnetic Rosensweig spike profile modulated by noise
            float spikeEnv = sin(progress * 3.14159);
            float spikes = abs(cos(angle * 11.0 + time * 1.8)) * 0.14
                         + abs(sin(angle * 23.0 - time * 2.4)) * 0.07
                         + noise(float2(angle * 4.0, dist * 5.0)) * 0.08;

            float radius = progress * 1.15 - spikes * spikeEnv;
            float diff = dist - radius;
            float rim = exp(-abs(diff) * 42.0);

            float2 dir = dist > 0.001 ? p / dist : float2(0.0);
            float2 disp = dir * (rim * 26.0 * spikeEnv);

            half4 colA = imageA.eval(clamp(fragCoord + disp, float2(0.0), safeRes));
            half4 colB = imageB.eval(clamp(fragCoord - disp * 0.8, float2(0.0), safeRes));

            float inB = smoothstep(0.025, -0.025, diff);
            half4 mixed = mix(colA, colB, half(inB));

            // Thin-film iridescent ferrofluid sheen along spike rim
            float3 irid = 0.5 + 0.5 * cos(float3(0.0, 2.1, 4.2) + angle * 3.0 + diff * 45.0 + time);
            half3 ferroRim = half3(irid) * half(rim * 0.95 * mixed.a);
            half3 darkBody = mixed.rgb * half(1.0 - rim * 0.45);
            return half4(min(darkBody + ferroRim, half3(mixed.a)), mixed.a);
        }
    """
}

/**
 * Tidal Ocean Surf Wash: diagonal turquoise wave with bubbly seafoam crest, Snell refraction,
 * and fading underwater caustics revealing imageB.
 */
object OceanWaveWashTransition {
    @Language("AGSL")
    const val SHADER = """
        uniform shader imageA;
        uniform shader imageB;
        uniform float2 resolution;
        uniform float progress;
        uniform float time;

        float hash21(float2 p) {
            float3 p3 = fract(float3(p.xyx) * 0.1031);
            p3 += dot(p3, p3.yzx + 33.33);
            return fract((p3.x + p3.y) * p3.z);
        }

        float noise(float2 p) {
            float2 i = floor(p);
            float2 f = fract(p);
            float2 u = f * f * (3.0 - 2.0 * f);
            return mix(
                mix(hash21(i + float2(0.0, 0.0)), hash21(i + float2(1.0, 0.0)), u.x),
                mix(hash21(i + float2(0.0, 1.0)), hash21(i + float2(1.0, 1.0)), u.x),
                u.y
            );
        }

        half4 main(float2 fragCoord) {
            if (progress <= 0.0) return imageA.eval(fragCoord);
            if (progress >= 1.0) return imageB.eval(fragCoord);

            float2 safeRes = max(resolution, float2(1.0));
            float2 uv = fragCoord / safeRes;

            float waveShape = sin(uv.y * 12.0 + time * 3.0) * 0.035 + noise(uv * 18.0 + float2(time * 0.4, 0.0)) * 0.055;
            float diag = uv.x * 0.78 + uv.y * 0.22 + waveShape;
            float sweep = progress * 1.32 - 0.16;
            float diff = diag - sweep;

            // Bubbly white seafoam along leading edge diff in [-0.07, 0.02]
            float foamNoise = noise(uv * 42.0 - float2(time * 1.4, time * 0.6));
            float foamBand = smoothstep(0.06, 0.0, abs(diff)) * smoothstep(0.32, 0.72, foamNoise);

            // Water refraction band behind wave crest
            float waterMask = smoothstep(-0.22, -0.02, diff) * smoothstep(0.02, -0.02, diff);
            float2 refractDisp = float2(sin(uv.y * 28.0 + time * 6.0), cos(uv.x * 24.0 - time * 5.0)) * (waterMask * 16.0);

            half4 colA = imageA.eval(clamp(fragCoord + float2(foamBand * 8.0, 0.0), float2(0.0), safeRes));
            half4 colB = imageB.eval(clamp(fragCoord + refractDisp, float2(0.0), safeRes));

            float showB = smoothstep(0.02, -0.02, diff);
            half4 base = mix(colA, colB, half(showB));

            half3 aquaTint = mix(base.rgb, base.rgb * half3(0.42, 0.92, 1.05), half(waterMask * 0.55));
            half3 foamCol = half3(0.92, 0.98, 1.0) * half(foamBand * 0.92 * base.a);
            return half4(min(aquaTint + foamCol, half3(base.a)), base.a);
        }
    """
}

/**
 * Oil-on-Water Iridescent Slick: fluid curl shear with thin-film pearlescent rainbow interference.
 */
object OilSlickSwirlTransition {
    @Language("AGSL")
    const val SHADER = """
        uniform shader imageA;
        uniform shader imageB;
        uniform float2 resolution;
        uniform float progress;
        uniform float time;

        float hash21(float2 p) {
            float3 p3 = fract(float3(p.xyx) * 0.1031);
            p3 += dot(p3, p3.yzx + 33.33);
            return fract((p3.x + p3.y) * p3.z);
        }

        float noise(float2 p) {
            float2 i = floor(p);
            float2 f = fract(p);
            float2 u = f * f * (3.0 - 2.0 * f);
            return mix(
                mix(hash21(i + float2(0.0, 0.0)), hash21(i + float2(1.0, 0.0)), u.x),
                mix(hash21(i + float2(0.0, 1.0)), hash21(i + float2(1.0, 1.0)), u.x),
                u.y
            );
        }

        half4 main(float2 fragCoord) {
            if (progress <= 0.0) return imageA.eval(fragCoord);
            if (progress >= 1.0) return imageB.eval(fragCoord);

            float2 safeRes = max(resolution, float2(1.0));
            float2 uv = fragCoord / safeRes;

            float n1 = noise(uv * 5.0 + float2(time * 0.2, -time * 0.15));
            float n2 = noise(uv * 9.0 + float2(n1 * 2.5, -n1 * 2.0));
            float slick = n1 * 0.55 + n2 * 0.45;

            float cut = progress * 1.25 - 0.125;
            float diff = slick - cut;
            float band = exp(-abs(diff) * 18.0);

            float2 shear = float2(cos(n2 * 6.2831), sin(n2 * 6.2831)) * (band * 32.0);
            half4 colA = imageA.eval(clamp(fragCoord + shear, float2(0.0), safeRes));
            half4 colB = imageB.eval(clamp(fragCoord - shear, float2(0.0), safeRes));

            float showB = smoothstep(0.04, -0.04, diff);
            half4 base = mix(colA, colB, half(showB));

            // Soap-bubble / oil-film cosine spectral rainbow interference
            float3 rainbow = 0.5 + 0.5 * cos(float3(0.0, 2.094, 4.188) + slick * 16.0 + diff * 24.0 + time * 1.5);
            half3 oilGlow = half3(rainbow) * half(band * 0.65 * base.a);
            return half4(min(base.rgb + oilGlow, half3(base.a)), base.a);
        }
    """
}

/**
 * Molten Magma Crust Fracture: Voronoi basalt plates fracture along glowing lava rivers
 * before cooling into imageB.
 */
object MagmaLavaFlowTransition {
    @Language("AGSL")
    const val SHADER = """
        uniform shader imageA;
        uniform shader imageB;
        uniform float2 resolution;
        uniform float progress;
        uniform float time;

        float2 hash22(float2 p) {
            float3 p3 = fract(float3(p.xyx) * float3(0.1031, 0.1030, 0.0973));
            p3 += dot(p3, p3.yzx + 33.33);
            return fract((p3.xx + p3.yz) * p3.zy);
        }

        half4 main(float2 fragCoord) {
            if (progress <= 0.0) return imageA.eval(fragCoord);
            if (progress >= 1.0) return imageB.eval(fragCoord);

            float2 safeRes = max(resolution, float2(1.0));
            float2 uv = fragCoord / safeRes;
            float aspect = safeRes.x / safeRes.y;
            float2 p = float2(uv.x * aspect, uv.y) * 5.0;

            float2 n = floor(p);
            float2 f = fract(p);
            float md1 = 8.0;
            float md2 = 8.0;
            float2 bestCell = float2(0.0);

            for (int j = -1; j <= 1; j++) {
                for (int i = -1; i <= 1; i++) {
                    float2 g = float2(float(i), float(j));
                    float2 pt = hash22(n + g);
                    float2 r = g + pt - f;
                    float d = dot(r, r);
                    if (d < md1) {
                        md2 = md1;
                        md1 = d;
                        bestCell = pt;
                    } else if (d < md2) {
                        md2 = d;
                    }
                }
            }

            float edgeDist = sqrt(md2) - sqrt(md1);
            float plateThresh = progress * 1.25 - (bestCell.x * 0.25);

            // Magma widens from Voronoi fissures (edgeDist == 0) inward into each plate
            float inB = smoothstep(plateThresh + 0.08, plateThresh - 0.04, edgeDist);
            float lavaRim = smoothstep(0.14, 0.0, abs(edgeDist - plateThresh));

            float2 heatWarp = float2(sin(uv.y * 30.0 + time * 8.0), cos(uv.x * 24.0)) * (lavaRim * 8.0);
            half4 colA = imageA.eval(clamp(fragCoord + heatWarp, float2(0.0), safeRes));
            half4 colB = imageB.eval(clamp(fragCoord - heatWarp * 0.5, float2(0.0), safeRes));

            half4 base = mix(colA, colB, half(inB));
            half3 crustDark = mix(base.rgb, base.rgb * half3(0.25), half(smoothstep(0.20, 0.02, abs(edgeDist - plateThresh)) * 0.65));
            half3 magma = half3(1.0, 0.35, 0.04) * half(lavaRim * 1.6) + half3(1.0, 0.85, 0.25) * half(lavaRim * lavaRim * 1.4);

            return half4(min(crustDark + magma * base.a, half3(base.a)), base.a);
        }
    """
}

/**
 * Condensation Raindrop Wipe: steamed-glass imageA cleared away by heavy downward raindrops
 * whose spherical droplet heads refract and magnify crisp imageB.
 */
object RainWipeDropsTransition {
    @Language("AGSL")
    const val SHADER = """
        uniform shader imageA;
        uniform shader imageB;
        uniform float2 resolution;
        uniform float progress;
        uniform float time;

        float hash11(float p) {
            p = fract(p * 0.1031);
            p *= p + 33.33;
            p *= p + p;
            return fract(p);
        }

        half4 main(float2 fragCoord) {
            if (progress <= 0.0) return imageA.eval(fragCoord);
            if (progress >= 1.0) return imageB.eval(fragCoord);

            float2 safeRes = max(resolution, float2(1.0));
            float2 uv = fragCoord / safeRes;

            float wipedMask = 0.0;
            float2 dropNormal = float2(0.0);
            float inDropHead = 0.0;

            float cols = 12.0;
            float colW = 1.0 / cols;
            for (int i = 0; i < 12; i++) {
                float fi = float(i);
                float seed = hash11(fi * 17.3 + 4.1);
                float delay = seed * 0.32;
                float speedScale = 1.0 + hash11(fi * 31.7) * 0.45;
                float dropY = clamp((progress - delay) * speedScale / 0.68, 0.0, 1.35) - 0.05;

                float centerX = (fi + 0.5 + (seed - 0.5) * 0.35) * colW;
                float radiusX = colW * (0.68 + 0.25 * hash11(fi * 7.9));
                float dx = (uv.x - centerX) / max(radiusX, 0.001);

                // Wiped clear trail above droplet head
                if (uv.y < dropY && abs(dx) < 1.0) {
                    float trackW = smoothstep(1.0, 0.65, abs(dx));
                    wipedMask = max(wipedMask, trackW);
                }

                // Spherical droplet head at (centerX, dropY)
                float dy = (uv.y - dropY) / max(radiusX * (safeRes.x / safeRes.y), 0.001);
                float dHead = length(float2(dx, dy));
                if (dHead < 1.05) {
                    float headMask = smoothstep(1.05, 0.78, dHead);
                    wipedMask = max(wipedMask, headMask);
                    inDropHead = max(inDropHead, headMask);
                    dropNormal += float2(dx, dy) * headMask;
                }
            }

            // Slightly fogged imageA outside wiped rain tracks
            half4 colA = imageA.eval(fragCoord);
            half4 mistBlur = (
                imageA.eval(clamp(fragCoord + float2(4.0, 4.0), float2(0.0), safeRes)) +
                imageA.eval(clamp(fragCoord - float2(4.0, 4.0), float2(0.0), safeRes))
            ) * half(0.5);
            half4 foggedA = mix(colA, mix(mistBlur, half4(0.75, 0.85, 0.92, colA.a), half(0.18)), half(sin(progress * 3.14159) * 0.7));

            // Magnified imageB inside droplet head, crystal clear imageB in wiped trail
            float2 refractCoord = clamp(fragCoord - dropNormal * 18.0, float2(0.0), safeRes);
            half4 colB = imageB.eval(refractCoord);

            half4 blended = mix(foggedA, colB, half(wipedMask));
            float dropSpec = smoothstep(0.45, 0.95, inDropHead) * 0.32;
            return half4(min(blended.rgb + half3(dropSpec) * blended.a, half3(blended.a)), blended.a);
        }
    """
}

/**
 * Viscous Golden Honey Pour: thick amber syrup cascading downward with rounded capillary
 * lobes, stretching imageA slightly while refracting crisp imageB inside the glaze.
 */
object HoneyGlazePourTransition {
    @Language("AGSL")
    const val SHADER = """
        uniform shader imageA;
        uniform shader imageB;
        uniform float2 resolution;
        uniform float progress;
        uniform float time;

        half4 main(float2 fragCoord) {
            if (progress <= 0.0) return imageA.eval(fragCoord);
            if (progress >= 1.0) return imageB.eval(fragCoord);

            float2 safeRes = max(resolution, float2(1.0));
            float2 uv = fragCoord / safeRes;

            float lobes = sin(uv.x * 16.0 + time * 1.4) * 0.06
                        + cos(uv.x * 29.0 - time * 0.9) * 0.035
                        + sin(uv.x * 7.0) * 0.05;
            float pourY = progress * 1.28 - 0.14 + lobes;
            float diff = uv.y - pourY;

            // Thick glossy meniscus along boundary
            float meniscus = exp(-abs(diff) * 28.0);
            float inHoney = smoothstep(0.03, -0.03, diff);

            // Downward viscous drag
            float2 dragA = clamp(fragCoord - float2(0.0, meniscus * 24.0), float2(0.0), safeRes);
            float2 refractB = clamp(fragCoord + float2(cos(uv.x * 16.0) * meniscus * 14.0, -meniscus * 16.0), float2(0.0), safeRes);

            half4 colA = imageA.eval(dragA);
            half4 colB = imageB.eval(refractB);

            half4 base = mix(colA, colB, half(inHoney));
            half3 goldenGlaze = mix(base.rgb, base.rgb * half3(1.08, 0.85, 0.38), half(meniscus * 0.55));
            half3 honeySpec = half3(1.0, 0.86, 0.35) * half(meniscus * meniscus * 0.72 * base.a);

            return half4(min(goldenGlaze + honeySpec, half3(base.a)), base.a);
        }
    """
}

// =============================================================================
// BATCH 2 FLUID TRANSITIONS
// =============================================================================

/**
 * Glacier Ice Thaw: crystalline frost facets melt along dendritic cold streams into clear
 * thaw water revealing imageB with crisp cyan ice specular glints.
 */
object GlacierIceThawTransition {
    @Language("AGSL")
    const val SHADER = """
        uniform shader imageA;
        uniform shader imageB;
        uniform float2 resolution;
        uniform float progress;
        uniform float time;

        float hash21(float2 p) {
            float3 p3 = fract(float3(p.xyx) * 0.1031);
            p3 += dot(p3, p3.yzx + 33.33);
            return fract((p3.x + p3.y) * p3.z);
        }

        float noise(float2 p) {
            float2 i = floor(p);
            float2 f = fract(p);
            float2 u = f * f * (3.0 - 2.0 * f);
            return mix(
                mix(hash21(i + float2(0.0, 0.0)), hash21(i + float2(1.0, 0.0)), u.x),
                mix(hash21(i + float2(0.0, 1.0)), hash21(i + float2(1.0, 1.0)), u.x),
                u.y
            );
        }

        float fbm(float2 p) {
            float v = 0.0;
            v += 0.5 * noise(p); p *= 2.05;
            v += 0.25 * noise(p); p *= 2.02;
            v += 0.125 * noise(p);
            return v;
        }

        half4 main(float2 fragCoord) {
            if (progress <= 0.0) return imageA.eval(fragCoord);
            if (progress >= 1.0) return imageB.eval(fragCoord);

            float2 safeRes = max(resolution, float2(1.0));
            float2 uv = fragCoord / safeRes;

            float dendrite = fbm(uv * 11.0 + float2(fbm(uv * 5.0) * 1.4, 0.0));
            float meltField = uv.y * 0.35 + dendrite * 0.65;
            float threshold = progress * 1.32 - 0.16;
            float diff = meltField - threshold;

            // Frost crystal rim & icy refraction
            float frostBand = exp(-abs(diff) * 28.0);
            float crystal = noise(uv * 48.0);
            float2 waterWarp = float2(sin(uv.y * 26.0 + time * 3.0), cos(uv.x * 22.0)) * (frostBand * 12.0);

            half4 colA = imageA.eval(clamp(fragCoord + (crystal - 0.5) * frostBand * 10.0, float2(0.0), safeRes));
            half4 colB = imageB.eval(clamp(fragCoord + waterWarp, float2(0.0), safeRes));

            float showB = smoothstep(0.03, -0.03, diff);
            half4 base = mix(colA, colB, half(showB));

            half3 frostTint = half3(0.70, 0.94, 1.0) * half(frostBand * (0.45 + crystal * 0.65) * base.a);
            return half4(min(base.rgb + frostTint, half3(base.a)), base.a);
        }
    """
}

/**
 * Soap Bubble Suds: overlapping iridescent Voronoi soap bubbles inflate across imageA,
 * magnifying and refracting imageB inside convex bubble lenses before popping cleanly.
 */
object SoapFoamSudsTransition {
    @Language("AGSL")
    const val SHADER = """
        uniform shader imageA;
        uniform shader imageB;
        uniform float2 resolution;
        uniform float progress;
        uniform float time;

        float2 hash22(float2 p) {
            float3 p3 = fract(float3(p.xyx) * float3(0.1031, 0.1030, 0.0973));
            p3 += dot(p3, p3.yzx + 33.33);
            return fract((p3.xx + p3.yz) * p3.zy);
        }

        half4 main(float2 fragCoord) {
            if (progress <= 0.0) return imageA.eval(fragCoord);
            if (progress >= 1.0) return imageB.eval(fragCoord);

            float2 safeRes = max(resolution, float2(1.0));
            float2 uv = fragCoord / safeRes;
            float aspect = safeRes.x / safeRes.y;
            float2 p = float2(uv.x * aspect, uv.y) * 5.5;

            float2 n = floor(p);
            float2 f = fract(p);
            float md = 8.0;
            float2 bestDiff = float2(0.0);
            float2 bestSeed = float2(0.0);

            for (int j = -1; j <= 1; j++) {
                for (int i = -1; i <= 1; i++) {
                    float2 g = float2(float(i), float(j));
                    float2 seed = hash22(n + g);
                    float2 pt = 0.5 + 0.35 * sin(time * 0.9 + 6.2831 * seed);
                    float2 r = g + pt - f;
                    float d = length(r);
                    if (d < md) {
                        md = d;
                        bestDiff = r;
                        bestSeed = seed;
                    }
                }
            }

            float delay = bestSeed.x * 0.38;
            float localP = clamp((progress - delay) / 0.62, 0.0, 1.0);
            float bubbleR = smoothstep(0.0, 0.65, localP) * 0.85;

            half4 colA = imageA.eval(fragCoord);
            float inBubble = smoothstep(bubbleR, bubbleR - 0.04, md);
            float bubblePop = smoothstep(0.65, 1.0, localP);

            // Convex bubble lens distortion inside active soap dome
            float lensCurve = (1.0 - bubblePop) * inBubble;
            float2 lensOff = bestDiff * (lensCurve * 26.0);
            half4 colB = imageB.eval(clamp(fragCoord - lensOff, float2(0.0), safeRes));

            float showB = max(inBubble, bubblePop);
            half4 base = mix(colA, colB, half(showB));

            // Soap-film iridescent rim around inflating bubble edge
            float rim = exp(-abs(md - bubbleR) * 28.0) * (1.0 - bubblePop);
            float3 rainbow = 0.5 + 0.5 * cos(float3(0.0, 2.094, 4.188) + md * 12.0 + bestSeed.y * 6.28 + time * 2.0);
            half3 bubbleGlow = half3(rainbow) * half(rim * 0.85 * base.a);

            return half4(min(base.rgb + bubbleGlow, half3(base.a)), base.a);
        }
    """
}

/**
 * Whirlpool Drain Vortex: spiraling liquid drain pulls imageA into frothy white spiral ribs
 * while swirling imageB smoothly out of the abyss.
 */
object WhirlpoolDrainFlushTransition {
    @Language("AGSL")
    const val SHADER = """
        uniform shader imageA;
        uniform shader imageB;
        uniform float2 resolution;
        uniform float progress;
        uniform float time;

        half4 main(float2 fragCoord) {
            if (progress <= 0.0) return imageA.eval(fragCoord);
            if (progress >= 1.0) return imageB.eval(fragCoord);

            float2 safeRes = max(resolution, float2(1.0));
            float minDim = min(safeRes.x, safeRes.y);
            float2 center = safeRes * 0.5;
            float2 delta = fragCoord - center;
            float r = length(delta) / minDim;
            float angle = atan(delta.y, delta.x);

            float swirlEnv = sin(progress * 3.14159);
            float twistA = angle + (1.0 / max(r + 0.18, 0.18)) * progress * 2.6;
            float twistB = angle - (1.0 / max(r + 0.22, 0.22)) * (1.0 - progress) * 2.1;

            float pullA = r * (1.0 + progress * 0.45);
            float pullB = r * (1.0 - (1.0 - progress) * 0.28);

            float2 coordA = center + float2(cos(twistA), sin(twistA)) * (pullA * minDim);
            float2 coordB = center + float2(cos(twistB), sin(twistB)) * (pullB * minDim);

            half4 colA = imageA.eval(clamp(coordA, float2(0.0), safeRes));
            half4 colB = imageB.eval(clamp(coordB, float2(0.0), safeRes));

            float funnel = clamp(progress * 1.35 - r * 0.55, 0.0, 1.0);
            half4 base = mix(colA, colB, half(smoothstep(0.25, 0.75, funnel)));

            // Frothy white-cyan spiral wake ribs
            float spiralFoam = pow(max(0.0, sin(angle * 5.0 - r * 24.0 + progress * 14.0)), 4.0) * swirlEnv * exp(-r * 1.4);
            half3 foam = half3(0.75, 0.96, 1.0) * half(spiralFoam * 0.55 * base.a);
            return half4(min(base.rgb + foam, half3(base.a)), base.a);
        }
    """
}

/**
 * Acid Corrosion Etch: fizzy neon lime/amber micro-bubbles etch organic pockets through imageA
 * directly into imageB.
 */
object AcidCorrosionEtchTransition {
    @Language("AGSL")
    const val SHADER = """
        uniform shader imageA;
        uniform shader imageB;
        uniform float2 resolution;
        uniform float progress;
        uniform float time;

        float hash21(float2 p) {
            float3 p3 = fract(float3(p.xyx) * 0.1031);
            p3 += dot(p3, p3.yzx + 33.33);
            return fract((p3.x + p3.y) * p3.z);
        }

        float noise(float2 p) {
            float2 i = floor(p);
            float2 f = fract(p);
            float2 u = f * f * (3.0 - 2.0 * f);
            return mix(
                mix(hash21(i + float2(0.0, 0.0)), hash21(i + float2(1.0, 0.0)), u.x),
                mix(hash21(i + float2(0.0, 1.0)), hash21(i + float2(1.0, 1.0)), u.x),
                u.y
            );
        }

        half4 main(float2 fragCoord) {
            if (progress <= 0.0) return imageA.eval(fragCoord);
            if (progress >= 1.0) return imageB.eval(fragCoord);

            float2 safeRes = max(resolution, float2(1.0));
            float2 uv = fragCoord / safeRes;

            float n1 = noise(uv * 6.5);
            float n2 = noise(uv * 16.0 + float2(0.0, time * 1.8));
            float etch = n1 * 0.7 + n2 * 0.3;
            float threshold = progress * 1.25 - 0.125;
            float diff = etch - threshold;

            float fizzBand = exp(-abs(diff) * 32.0);
            float fizzBubbles = smoothstep(0.62, 0.92, noise(uv * 60.0 - float2(0.0, time * 6.0))) * fizzBand;

            float2 warp = float2(n2 - 0.5, n1 - 0.5) * (fizzBand * 18.0);
            half4 colA = imageA.eval(clamp(fragCoord + warp, float2(0.0), safeRes));
            half4 colB = imageB.eval(clamp(fragCoord - warp * 0.5, float2(0.0), safeRes));

            float showB = smoothstep(0.025, -0.025, diff);
            half4 base = mix(colA, colB, half(showB));

            half3 acidRim = half3(0.45, 1.0, 0.12) * half((fizzBand * 0.75 + fizzBubbles * 1.2) * base.a);
            return half4(min(base.rgb + acidRim, half3(base.a)), base.a);
        }
    """
}

/**
 * Champagne Fizz Rise: sparkling golden micro-bubbles nucleate from bottom and race upward
 * in buoyant plumes dissolving imageA cleanly into imageB.
 */
object ChampagneFizzRiseTransition {
    @Language("AGSL")
    const val SHADER = """
        uniform shader imageA;
        uniform shader imageB;
        uniform float2 resolution;
        uniform float progress;
        uniform float time;

        float hash21(float2 p) {
            float3 p3 = fract(float3(p.xyx) * 0.1031);
            p3 += dot(p3, p3.yzx + 33.33);
            return fract((p3.x + p3.y) * p3.z);
        }

        half4 main(float2 fragCoord) {
            if (progress <= 0.0) return imageA.eval(fragCoord);
            if (progress >= 1.0) return imageB.eval(fragCoord);

            float2 safeRes = max(resolution, float2(1.0));
            float2 uv = fragCoord / safeRes;

            // Rising bubble curtain threshold (bottom y=1 up toward top y=0)
            float2 cell = floor(float2(uv.x * 36.0, uv.y * 22.0 + progress * 14.0));
            float2 gv = fract(float2(uv.x * 36.0, uv.y * 22.0 + progress * 14.0)) - 0.5;
            float seed = hash21(cell);

            float riseLine = (1.0 - uv.y) * 0.72 + seed * 0.28;
            float cut = progress * 1.28 - 0.14;
            float diff = riseLine - cut;

            float fizzZone = exp(-abs(diff) * 20.0);
            float bubble = smoothstep(0.32, 0.05, length(gv - (float2(seed, fract(seed * 19.3)) - 0.5) * 0.4)) * fizzZone;

            float2 lift = float2(0.0, bubble * 14.0 + fizzZone * 6.0);
            half4 colA = imageA.eval(clamp(fragCoord + lift, float2(0.0), safeRes));
            half4 colB = imageB.eval(clamp(fragCoord - lift * 0.4, float2(0.0), safeRes));

            float showB = smoothstep(0.04, -0.04, diff);
            half4 base = mix(colA, colB, half(showB));

            half3 champagneSparkle = half3(1.0, 0.88, 0.45) * half((bubble * 1.35 + fizzZone * 0.22) * base.a);
            return half4(min(base.rgb + champagneSparkle, half3(base.a)), base.a);
        }
    """
}

/**
 * Wax Lava Lamp: buoyant vertically rising translucent wax capsules merging smoothly with smin
 * and warm subsurface glow.
 */
object WaxLavaLampTransition {
    @Language("AGSL")
    const val SHADER = """
        uniform shader imageA;
        uniform shader imageB;
        uniform float2 resolution;
        uniform float progress;
        uniform float time;

        float smin(float a, float b, float k) {
            float h = clamp(0.5 + 0.5 * (b - a) / max(k, 0.001), 0.0, 1.0);
            return mix(b, a, h) - k * h * (1.0 - h);
        }

        half4 main(float2 fragCoord) {
            if (progress <= 0.0) return imageA.eval(fragCoord);
            if (progress >= 1.0) return imageB.eval(fragCoord);

            float2 safeRes = max(resolution, float2(1.0));
            float minDim = min(safeRes.x, safeRes.y);
            float2 p = (fragCoord - safeRes * 0.5) / minDim + 0.5;

            float rGrow = progress * 1.4;
            float2 b1 = float2(0.28 + 0.05 * sin(time * 0.8), 1.1 - progress * 1.15);
            float2 b2 = float2(0.72 - 0.05 * cos(time * 0.7), 1.2 - progress * 1.25);
            float2 b3 = float2(0.50, 0.95 - progress * 0.85);
            float2 b4 = float2(0.42, 0.25 + progress * 0.35);

            float d = length(p - b1) - rGrow * 0.42;
            d = smin(d, length(p - b2) - rGrow * 0.38, 0.16);
            d = smin(d, length(p - b3) - rGrow * 0.46, 0.18);
            d = smin(d, length(p - b4) - rGrow * 0.34, 0.16);

            float rim = exp(-abs(d) * 32.0);
            float inB = smoothstep(0.02, -0.02, d);

            float2 refract = float2(sin(p.y * 14.0), cos(p.x * 14.0)) * (rim * 18.0);
            half4 colA = imageA.eval(clamp(fragCoord + refract, float2(0.0), safeRes));
            half4 colB = imageB.eval(clamp(fragCoord - refract * 0.8, float2(0.0), safeRes));

            half4 base = mix(colA, colB, half(inB));
            half3 waxGlow = mix(half3(1.0, 0.35, 0.55), half3(1.0, 0.72, 0.22), half(p.y)) * half(rim * 0.75 * base.a);
            return half4(min(base.rgb + waxGlow, half3(base.a)), base.a);
        }
    """
}

/**
 * Espresso Latte Cream Swirl: silky logarithmic cream ribbons pouring and spiraling smoothly
 * across imageA before settling cleanly into imageB.
 */
object LatteCreamSwirlTransition {
    @Language("AGSL")
    const val SHADER = """
        uniform shader imageA;
        uniform shader imageB;
        uniform float2 resolution;
        uniform float progress;
        uniform float time;

        half4 main(float2 fragCoord) {
            if (progress <= 0.0) return imageA.eval(fragCoord);
            if (progress >= 1.0) return imageB.eval(fragCoord);

            float2 safeRes = max(resolution, float2(1.0));
            float minDim = min(safeRes.x, safeRes.y);
            float2 p = (fragCoord - safeRes * 0.5) / minDim;
            float r = length(p);
            float angle = atan(p.y, p.x);

            float spiral = angle + r * 6.5 - progress * 5.0;
            float ribbon = sin(spiral * 3.0 + time * 0.9) * 0.14;
            float front = progress * 1.18 - r * 0.72 + ribbon;

            float swirlRim = exp(-abs(front - 0.35) * 16.0);
            float showB = smoothstep(0.28, 0.42, front);

            float2 flow = float2(-p.y, p.x) * (swirlRim * 28.0);
            half4 colA = imageA.eval(clamp(fragCoord + flow, float2(0.0), safeRes));
            half4 colB = imageB.eval(clamp(fragCoord - flow * 0.6, float2(0.0), safeRes));

            half4 base = mix(colA, colB, half(showB));
            half3 crema = half3(0.96, 0.87, 0.74) * half(swirlRim * 0.52 * base.a);
            return half4(min(base.rgb + crema, half3(base.a)), base.a);
        }
    """
}

/**
 * Fluid Plasma Surge: deep crimson-violet fluid currents surging along domain-warped ribbons
 * with glossy liquid highlights.
 */
object CrimsonPlasmaRushTransition {
    @Language("AGSL")
    const val SHADER = """
        uniform shader imageA;
        uniform shader imageB;
        uniform float2 resolution;
        uniform float progress;
        uniform float time;

        float hash21(float2 p) {
            float3 p3 = fract(float3(p.xyx) * 0.1031);
            p3 += dot(p3, p3.yzx + 33.33);
            return fract((p3.x + p3.y) * p3.z);
        }

        float noise(float2 p) {
            float2 i = floor(p);
            float2 f = fract(p);
            float2 u = f * f * (3.0 - 2.0 * f);
            return mix(
                mix(hash21(i + float2(0.0, 0.0)), hash21(i + float2(1.0, 0.0)), u.x),
                mix(hash21(i + float2(0.0, 1.0)), hash21(i + float2(1.0, 1.0)), u.x),
                u.y
            );
        }

        half4 main(float2 fragCoord) {
            if (progress <= 0.0) return imageA.eval(fragCoord);
            if (progress >= 1.0) return imageB.eval(fragCoord);

            float2 safeRes = max(resolution, float2(1.0));
            float2 uv = fragCoord / safeRes;

            float wave1 = noise(uv * 5.0 + float2(-time * 0.4, time * 0.2));
            float wave2 = noise(uv * 10.0 + float2(wave1 * 2.0, -wave1 * 1.5));
            float current = uv.x * 0.45 + wave2 * 0.55;
            float threshold = progress * 1.3 - 0.15;
            float diff = current - threshold;

            float crest = exp(-abs(diff) * 24.0);
            float2 surge = float2(cos(wave2 * 6.28), sin(wave1 * 6.28)) * (crest * 24.0);

            half4 colA = imageA.eval(clamp(fragCoord + surge, float2(0.0), safeRes));
            half4 colB = imageB.eval(clamp(fragCoord - surge * 0.7, float2(0.0), safeRes));

            float showB = smoothstep(0.04, -0.04, diff);
            half4 base = mix(colA, colB, half(showB));

            half3 rubySheen = mix(half3(0.85, 0.10, 0.35), half3(0.55, 0.18, 0.95), half(wave1)) * half(crest * 0.95 * base.a);
            return half4(min(base.rgb + rubySheen, half3(base.a)), base.a);
        }
    """
}
