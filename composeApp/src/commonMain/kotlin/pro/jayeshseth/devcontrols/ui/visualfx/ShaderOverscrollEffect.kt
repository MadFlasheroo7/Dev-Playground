package pro.jayeshseth.devcontrols.ui.visualfx

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.spring
import androidx.compose.foundation.OverscrollEffect
import androidx.compose.foundation.OverscrollFactory
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.pointer.PointerEvent
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.LayoutModifierNode
import androidx.compose.ui.node.PointerInputModifierNode
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.node.updateLayerBlock
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.Velocity
import io.github.shaderengine.core.PlatformRuntimeShader
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.intellij.lang.annotations.Language
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sign

/**
 * Visual styling algorithm for shader-driven edge overscroll.
 */
enum class OverscrollEffectStyle(
    val label: String,
    val shaderIndex: Float,
    val defaultAccent: Color
) {
    MAGNETIC_JELLY_BEND("🧲 Magnetic Jelly", 0f, Color(0xFF38BDF8)),
    LIQUID_CHROMATIC_STRETCH("💧 Liquid Stretch", 1f, Color(0xFF22D3EE)),
    FLUID_EDGE_SLOSH("🌊 Fluid Slosh", 2f, Color(0xFF10B981)),
    CYBER_EDGE_TEAR("👾 Cyber Tear", 3f, Color(0xFFF43F5E)),
    PRISM_EDGE_SHATTER("💎 Prism Shatter", 4f, Color(0xFFA855F7)),
    EDGE_SINGULARITY("🕳️ Singularity", 5f, Color(0xFFF59E0B)),
    PAGE_CURL_FOLD("📄 Page Curl", 6f, Color(0xFFE2E8F0)),
    EDGE_SHOCKWAVE_RING("💫 Shockwave Ring", 7f, Color(0xFF06B6D4)),
    MOSAIC_EDGE_DISSOLVE("🟦 Pixel Mosaic", 8f, Color(0xFF818CF8)),
    THERMAL_EDGE_HAZE("🔥 Thermal Haze", 9f, Color(0xFFF97316)),
    EDGE_MIRROR_FOLD("🪞 Mirror Fold", 10f, Color(0xFFEC4899)),
    CRT_WARP_REBOUND("📺 CRT Bow", 11f, Color(0xFF22C55E))
}

@Language("AGSL")
const val SHADER_OVERSCROLL_CODE = """
    uniform shader content;
    uniform float2 resolution;
    uniform float2 overscroll;
    uniform float2 touchPoint;
    uniform float time;
    uniform float intensity;
    uniform float4 accentColor;
    uniform float effectStyle;

    float hash11(float p) {
        p = fract(p * 0.1031);
        p *= p + 33.33;
        p *= p + p;
        return fract(p);
    }

    float hash21(float2 p) {
        float3 p3 = fract(float3(p.xyx) * 0.1031);
        p3 += dot(p3, p3.yzx + 33.33);
        return fract((p3.x + p3.y) * p3.z);
    }

    half4 main(float2 fragCoord) {
        float2 res = max(resolution, float2(1.0));
        float2 uv = fragCoord / res;

        float absY = abs(overscroll.y);
        float absX = abs(overscroll.x);
        float useY = absY >= absX ? 1.0 : 0.0;

        float pullRaw = useY > 0.5 ? overscroll.y : overscroll.x;
        float axisRes = useY > 0.5 ? res.y : res.x;
        float axisUv = useY > 0.5 ? uv.y : uv.x;
        float perpUv = useY > 0.5 ? uv.x : uv.y;
        float touchAxis = useY > 0.5 ? (touchPoint.y / res.y) : (touchPoint.x / res.x);
        float touchPerp = useY > 0.5 ? (touchPoint.x / res.x) : (touchPoint.y / res.y);

        // pullSign: +1 means pulling from start edge (top/left, uv=0); -1 means end edge (bottom/right, uv=1)
        float pullSign = pullRaw >= 0.0 ? 1.0 : -1.0;
        float edgeDist = pullSign > 0.0 ? axisUv : (1.0 - axisUv); // 0 at hit edge, 1 at far edge
        float edgeWeight = pow(clamp(1.0 - edgeDist, 0.0, 1.0), 1.65);

        float pullNorm = clamp((abs(pullRaw) / max(axisRes * 0.32, 1.0)) * intensity, 0.0, 1.35);
        if (pullNorm < 0.002) {
            return content.eval(clamp(fragCoord, float2(0.0), res));
        }

        float perpDelta = perpUv - clamp(touchPerp, 0.05, 0.95);
        float fingerFocus = exp(-perpDelta * perpDelta * 7.0);

        float2 sampleCoord = fragCoord;
        half3 glowTint = half3(0.0);
        float darkCore = 1.0;

        if (effectStyle < 0.5) {
            // 0. MAGNETIC JELLY BEND: local silicone curve anchored at finger X/Y
            float bend = pullNorm * (0.35 + 0.85 * fingerFocus) * edgeWeight * axisRes * 0.24;
            float2 disp = useY > 0.5 ? float2(-perpDelta * bend * 0.35 * pullSign, -pullSign * bend)
                                     : float2(-pullSign * bend, -perpDelta * bend * 0.35 * pullSign);
            sampleCoord = fragCoord + disp;
            float crest = smoothstep(0.35, 0.95, edgeWeight * (0.4 + 0.6 * fingerFocus));
            glowTint = accentColor.rgb * half(crest * pullNorm * 0.26);
        } else if (effectStyle < 1.5) {
            // 1. LIQUID CHROMATIC STRETCH: viscous glass stretch + RGB dispersion along edge
            float stretch = pow(clamp(1.0 - edgeDist, 0.0, 1.0), 1.9) * pullNorm * axisRes * 0.26;
            float ca = stretch * 0.16;
            float2 dir = useY > 0.5 ? float2(0.0, -pullSign) : float2(-pullSign, 0.0);
            float2 baseC = fragCoord + dir * stretch;
            half r = content.eval(clamp(baseC + dir * ca, float2(0.0), res)).r;
            half4 gCol = content.eval(clamp(baseC, float2(0.0), res));
            half b = content.eval(clamp(baseC - dir * ca, float2(0.0), res)).b;
            float rim = smoothstep(0.65, 1.0, 1.0 - edgeDist) * pullNorm * 0.42;
            half3 rgb = half3(r, gCol.g, b) + accentColor.rgb * half(rim * gCol.a);
            return half4(clamp(min(rgb, half3(gCol.a)), half3(0.0), half3(1.0)), gCol.a);
        } else if (effectStyle < 2.5) {
            // 2. FLUID EDGE SLOSH: damped traveling caustic wave radiating from hit edge
            float wave = sin(edgeDist * 26.0 - time * 13.0) * exp(-edgeDist * 4.2);
            float ripple = wave * pullNorm * axisRes * 0.065;
            float2 disp = useY > 0.5 ? float2(perpDelta * ripple * 0.4, -pullSign * ripple)
                                     : float2(-pullSign * ripple, perpDelta * ripple * 0.4);
            sampleCoord = fragCoord + disp;
            float caustic = max(wave, 0.0) * pullNorm * 0.65;
            glowTint = accentColor.rgb * half(caustic);
        } else if (effectStyle < 3.5) {
            // 3. CYBER GLITCH / SYNC TEAR: horizontal scanline slices + RGB split
            float band = floor((useY > 0.5 ? fragCoord.y : fragCoord.x) / 14.0);
            float rnd = hash11(band + floor(time * 24.0) * 0.37) - 0.5;
            float tearMask = step(0.35, fract(rnd * 7.13)) * edgeWeight;
            float shift = rnd * pullNorm * tearMask * 90.0;
            float2 tearDisp = useY > 0.5 ? float2(shift, -pullSign * pullNorm * edgeWeight * 24.0)
                                         : float2(-pullSign * pullNorm * edgeWeight * 24.0, shift);
            float ca = (4.0 + pullNorm * 14.0) * edgeWeight;
            float2 baseC = fragCoord + tearDisp;
            half r = content.eval(clamp(baseC + float2(ca, 0.0), float2(0.0), res)).r;
            half4 gCol = content.eval(clamp(baseC, float2(0.0), res));
            half b = content.eval(clamp(baseC - float2(ca, 0.0), float2(0.0), res)).b;
            half3 rgb = half3(r, gCol.g, b) + accentColor.rgb * half(tearMask * pullNorm * 0.25 * gCol.a);
            return half4(clamp(min(rgb, half3(gCol.a)), half3(0.0), half3(1.0)), gCol.a);
        } else if (effectStyle < 4.5) {
            // 4. PRISM / HEX EDGE FRACTURE: faceted refractive blocks near the hit edge
            float cellSize = 34.0;
            float2 cellId = floor(fragCoord / cellSize);
            float rnd = hash21(cellId) - 0.5;
            float rndY = hash21(cellId + 17.3) - 0.5;
            float facetWeight = smoothstep(0.15, 0.95, edgeWeight);
            float2 facetOffset = float2(rnd, rndY) * facetWeight * pullNorm * 44.0;
            float2 cellFract = fract(fragCoord / cellSize) - 0.5;
            float edgeLine = smoothstep(0.38, 0.5, max(abs(cellFract.x), abs(cellFract.y)));
            sampleCoord = fragCoord + facetOffset;
            glowTint = accentColor.rgb * half(edgeLine * facetWeight * pullNorm * 0.55);
        } else if (effectStyle < 5.5) {
            // 5. EDGE SINGULARITY PINCH: localized gravitational warp at the edge touch point
            float2 holeCenter = useY > 0.5
                ? float2(clamp(touchPoint.x, res.x * 0.12, res.x * 0.88), pullSign > 0.0 ? 0.0 : res.y)
                : float2(pullSign > 0.0 ? 0.0 : res.x, clamp(touchPoint.y, res.y * 0.12, res.y * 0.88));
            float2 toHole = fragCoord - holeCenter;
            float minDim = min(res.x, res.y);
            float dist = length(toHole) / max(minDim, 1.0);
            float radius = 0.08 + pullNorm * 0.34;
            float pullField = exp(-dist * dist / max(radius * radius * 0.45, 0.002));
            float angle = pullField * pullNorm * 0.95;
            float cs = cos(angle);
            float sn = sin(angle);
            float2 rotated = float2(toHole.x * cs - toHole.y * sn, toHole.x * sn + toHole.y * cs);
            sampleCoord = holeCenter + rotated * (1.0 - pullField * 0.38 * clamp(pullNorm, 0.0, 1.0));
            float horizon = smoothstep(radius * 0.18, radius * 0.35, dist);
            float rim = exp(-pow((dist - radius * 0.32) / max(radius * 0.12, 0.01), 2.0));
            darkCore = mix(0.25, 1.0, horizon);
            glowTint = accentColor.rgb * half(rim * pullNorm * 0.85);
        } else if (effectStyle < 6.5) {
            // 6. PAGE CURL / ORIGAMI FOLD: lifts & curls edge with crease highlight + drop shadow
            float curlDepth = clamp(pullNorm * 0.36, 0.0, 0.45);
            if (edgeDist < curlDepth) {
                float foldDist = curlDepth - edgeDist;
                float mirroredDist = curlDepth + foldDist * 0.65;
                float2 foldCoord = fragCoord;
                if (useY > 0.5) {
                    foldCoord.y = (pullSign > 0.0 ? mirroredDist : 1.0 - mirroredDist) * res.y;
                } else {
                    foldCoord.x = (pullSign > 0.0 ? mirroredDist : 1.0 - mirroredDist) * res.x;
                }
                half4 backTex = content.eval(clamp(foldCoord, float2(0.0), res));
                float shade = mix(0.55, 0.92, clamp(foldDist / max(curlDepth, 0.01), 0.0, 1.0));
                float crease = exp(-pow((edgeDist - curlDepth) / 0.018, 2.0));
                half3 paperCol = mix(backTex.rgb * half(shade), accentColor.rgb, half(0.18)) + accentColor.rgb * half(crease * 0.55);
                return half4(clamp(min(paperCol, half3(backTex.a)), half3(0.0), half3(1.0)), backTex.a);
            } else {
                float shadow = smoothstep(curlDepth, curlDepth + 0.07, edgeDist);
                darkCore = mix(0.42, 1.0, shadow);
            }
        } else if (effectStyle < 7.5) {
            // 7. EDGE SHOCKWAVE RING: circular refractive pulse radiating from edge impact point
            float2 impact = useY > 0.5
                ? float2(clamp(touchPoint.x, res.x * 0.08, res.x * 0.92), pullSign > 0.0 ? 0.0 : res.y)
                : float2(pullSign > 0.0 ? 0.0 : res.x, clamp(touchPoint.y, res.y * 0.08, res.y * 0.92));
            float2 dVec = fragCoord - impact;
            float minDim = max(min(res.x, res.y), 1.0);
            float dist = length(dVec) / minDim;
            float ringRadius = 0.06 + pullNorm * 0.72;
            float ringDist = dist - ringRadius;
            float ringProfile = exp(-(ringDist * ringDist) / 0.0045) * sin(ringDist * 45.0);
            float2 dir = dist > 0.001 ? dVec / (dist * minDim) : float2(0.0);
            sampleCoord = fragCoord + dir * ringProfile * pullNorm * 34.0;
            float rim = exp(-(ringDist * ringDist) / 0.0028) * pullNorm;
            glowTint = accentColor.rgb * half(rim * 0.75);
        } else if (effectStyle < 8.5) {
            // 8. PIXEL MOSAIC QUANTIZE: progressively larger pixel blocks near the pulled edge
            float blockScale = 1.0 + floor(edgeWeight * pullNorm * 28.0);
            if (blockScale > 1.5) {
                sampleCoord = (floor(fragCoord / blockScale) + 0.5) * blockScale;
                glowTint = accentColor.rgb * half(edgeWeight * pullNorm * 0.16);
            }
        } else if (effectStyle < 9.5) {
            // 9. THERMAL MIRAGE HAZE: rising convective shimmer + warm amber thermal glow
            float shimmer = sin(uv.y * 42.0 - time * 11.0 + uv.x * 16.0) * edgeWeight * pullNorm;
            float shimmerY = cos(uv.x * 34.0 + time * 8.0) * edgeWeight * pullNorm;
            sampleCoord = fragCoord + float2(shimmer * 18.0, shimmerY * 14.0);
            half3 heatCol = mix(half3(1.0, 0.35, 0.05), half3(1.0, 0.85, 0.2), half(edgeWeight));
            glowTint = heatCol * half(edgeWeight * pullNorm * 0.45);
        } else if (effectStyle < 10.5) {
            // 10. INFINITY MIRROR FOLD: symmetrical kaleidoscope reflection across overscroll band
            float band = clamp(pullNorm * 0.28, 0.0, 0.38);
            if (edgeDist < band) {
                float folded = band - edgeDist;
                if (useY > 0.5) {
                    sampleCoord.y = (pullSign > 0.0 ? band + folded : 1.0 - (band + folded)) * res.y;
                } else {
                    sampleCoord.x = (pullSign > 0.0 ? band + folded : 1.0 - (band + folded)) * res.x;
                }
                float seam = exp(-pow((edgeDist - band) / 0.012, 2.0));
                glowTint = accentColor.rgb * half(seam * 0.65);
            }
        } else {
            // 11. CRT TUBE BOW: retro curved barrel distortion + scanline phosphor bloom
            float2 centered = uv - 0.5;
            float r2 = dot(centered, centered);
            float bow = pullNorm * edgeWeight * 0.55;
            float2 warpedUv = centered * (1.0 + r2 * bow * 2.2) + 0.5;
            sampleCoord = warpedUv * res;
            float scan = sin(fragCoord.y * 1.4 + time * 10.0) * 0.5 + 0.5;
            darkCore = 1.0 - scan * edgeWeight * pullNorm * 0.28;
            glowTint = accentColor.rgb * half(edgeWeight * pullNorm * 0.22);
        }

        half4 tex = content.eval(clamp(sampleCoord, float2(0.0), res));
        half3 finalRgb = tex.rgb * half(darkCore) + glowTint * tex.a;
        return half4(clamp(min(finalRgb, half3(tex.a)), half3(0.0), half3(1.0)), tex.a);
    }
"""

/**
 * Custom Compose [OverscrollEffect] backed by an AGSL/SkSL [PlatformRuntimeShader]
 * applied as a layer [RenderEffect] when the user swipes or flings past a scrollable edge.
 */
class ShaderOverscrollEffect(
    private val scope: CoroutineScope,
    style: OverscrollEffectStyle = OverscrollEffectStyle.MAGNETIC_JELLY_BEND,
    intensity: Float = 1.0f,
    springStiffness: Float = 260f,
    accentColor: Color = style.defaultAccent
) : OverscrollEffect {

    private var currentStyle: OverscrollEffectStyle = style
    private var currentIntensity: Float = intensity
    private var currentStiffness: Float = springStiffness
    private var currentAccentColor: Color = accentColor

    private val overscrollOffset = Animatable(Offset.Zero, Offset.VectorConverter)
    private var lastTouchPoint: Offset = Offset.Unspecified
    private var componentSize: Size = Size.Zero
    private var timeSeconds: Float = 0f
    private var settleJob: Job? = null

    private val shaderNode = ShaderOverscrollNode()

    val currentOverscrollPx: Float
        get() = overscrollOffset.value.getDistance()

    val currentOverscrollOffset: Offset
        get() = overscrollOffset.value

    override val isInProgress: Boolean
        get() = overscrollOffset.value.getDistanceSquared() > 0.25f || overscrollOffset.isRunning

    override val node: DelegatableNode
        get() = shaderNode

    fun updateConfig(
        style: OverscrollEffectStyle,
        intensity: Float,
        springStiffness: Float,
        accentColor: Color
    ) {
        currentStyle = style
        currentIntensity = intensity
        currentStiffness = springStiffness
        currentAccentColor = accentColor
        shaderNode.refreshLayer()
    }

    override fun applyToScroll(
        delta: Offset,
        source: NestedScrollSource,
        performScroll: (Offset) -> Offset
    ): Offset {
        val current = overscrollOffset.value
        var consumedByOverscroll = Offset.Zero

        // Pull back toward zero first if user reverses scroll direction while overscrolled
        val updatedX = if (current.x != 0f && delta.x != 0f && sign(current.x) != sign(delta.x)) {
            val next = current.x + delta.x
            if (sign(next) != sign(current.x)) {
                consumedByOverscroll = consumedByOverscroll.copy(x = -current.x)
                0f
            } else {
                consumedByOverscroll = consumedByOverscroll.copy(x = delta.x)
                next
            }
        } else {
            current.x
        }

        val updatedY = if (current.y != 0f && delta.y != 0f && sign(current.y) != sign(delta.y)) {
            val next = current.y + delta.y
            if (sign(next) != sign(current.y)) {
                consumedByOverscroll = consumedByOverscroll.copy(y = -current.y)
                0f
            } else {
                consumedByOverscroll = consumedByOverscroll.copy(y = delta.y)
                next
            }
        } else {
            current.y
        }

        val remainingDelta = delta - consumedByOverscroll
        val consumedByScroll = performScroll(remainingDelta)
        val unconsumed = remainingDelta - consumedByScroll

        var nextX = updatedX
        var nextY = updatedY

        if (source == NestedScrollSource.UserInput) {
            val maxPullX = max(componentSize.width * 0.42f, 220f)
            val maxPullY = max(componentSize.height * 0.42f, 260f)
            if (abs(unconsumed.x) > 0.01f) {
                val resistance = 1f / (1f + abs(nextX) / maxPullX)
                nextX += unconsumed.x * 0.55f * resistance
            }
            if (abs(unconsumed.y) > 0.01f) {
                val resistance = 1f / (1f + abs(nextY) / maxPullY)
                nextY += unconsumed.y * 0.55f * resistance
            }
        }

        val nextOffset = Offset(nextX, nextY)
        if (nextOffset != current) {
            settleJob?.cancel()
            scope.launch {
                overscrollOffset.snapTo(nextOffset)
            }
            shaderNode.onOverscrollChanged(animate = nextOffset.getDistanceSquared() > 0.25f)
        }

        return consumedByOverscroll + consumedByScroll
    }

    override suspend fun applyToFling(
        velocity: Velocity,
        performFling: suspend (Velocity) -> Velocity
    ) {
        val consumed = performFling(velocity)
        val leftover = velocity - consumed

        if (abs(leftover.x) > 20f || abs(leftover.y) > 20f || isInProgress) {
            settleJob?.cancel()
            shaderNode.ensureTickerRunning()
            val kick = Offset(
                x = (leftover.x * 0.035f).coerceIn(-160f, 160f),
                y = (leftover.y * 0.035f).coerceIn(-160f, 160f)
            )
            if (kick.getDistanceSquared() > 1f && overscrollOffset.value.getDistanceSquared() < 4f) {
                overscrollOffset.snapTo(overscrollOffset.value + kick)
            }
            overscrollOffset.animateTo(
                targetValue = Offset.Zero,
                animationSpec = spring(
                    dampingRatio = 0.58f,
                    stiffness = currentStiffness.coerceIn(80f, 800f)
                ),
                initialVelocity = Offset(
                    x = (leftover.x * 0.30f).coerceIn(-2400f, 2400f),
                    y = (leftover.y * 0.30f).coerceIn(-2400f, 2400f)
                )
            )
            shaderNode.refreshLayer()
        }
    }

    private inner class ShaderOverscrollNode :
        Modifier.Node(),
        LayoutModifierNode,
        DrawModifierNode,
        PointerInputModifierNode {

        private var tickerJob: Job? = null
        private var isRenderEffectActive = false

        private val runtimeShader: PlatformRuntimeShader? by lazy {
            runCatching {
                val shader = PlatformRuntimeShader(SHADER_OVERSCROLL_CODE)
                if (shader.toBrush() is ShaderBrush) shader else null
            }.getOrNull()
        }

        private val layerBlock: GraphicsLayerScope.() -> Unit = {
            componentSize = size
            val offset = overscrollOffset.value
            val active = offset.getDistanceSquared() > 0.25f
            val shader = runtimeShader
            if (active && shader != null && size.width > 0f && size.height > 0f) {
                val tp = if (lastTouchPoint == Offset.Unspecified) {
                    Offset(size.width * 0.5f, size.height * 0.5f)
                } else {
                    lastTouchPoint
                }
                shader.setFloatUniform("resolution", size.width, size.height)
                shader.setFloatUniform("overscroll", offset.x, offset.y)
                shader.setFloatUniform("touchPoint", tp.x, tp.y)
                shader.setFloatUniform("time", timeSeconds)
                shader.setFloatUniform("intensity", currentIntensity)
                shader.setFloatUniform(
                    "accentColor",
                    currentAccentColor.red,
                    currentAccentColor.green,
                    currentAccentColor.blue,
                    currentAccentColor.alpha
                )
                shader.setFloatUniform("effectStyle", currentStyle.shaderIndex)
                val fx = shader.toRenderEffect("content")
                renderEffect = fx
                isRenderEffectActive = (fx != null)
            } else {
                renderEffect = null
                isRenderEffectActive = false
            }
        }

        fun refreshLayer() {
            if (!isAttached) return
            updateLayerBlock(layerBlock)
            invalidateDraw()
        }

        fun onOverscrollChanged(animate: Boolean) {
            if (animate) {
                ensureTickerRunning()
            }
            refreshLayer()
        }

        fun ensureTickerRunning() {
            if (!isAttached || tickerJob?.isActive == true) return
            tickerJob = coroutineScope.launch {
                var lastNanos = 0L
                while (isActive && isInProgress) {
                    androidx.compose.runtime.withFrameNanos { nowNanos ->
                        if (lastNanos == 0L) lastNanos = nowNanos
                        val dt = ((nowNanos - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                        lastNanos = nowNanos
                        timeSeconds += dt
                        updateLayerBlock(layerBlock)
                        invalidateDraw()
                    }
                }
                updateLayerBlock(layerBlock)
                invalidateDraw()
                tickerJob = null
            }
        }

        override fun onDetach() {
            tickerJob?.cancel()
            tickerJob = null
            settleJob?.cancel()
            settleJob = null
            super.onDetach()
        }

        override fun MeasureScope.measure(
            measurable: Measurable,
            constraints: Constraints
        ): MeasureResult {
            val placeable = measurable.measure(constraints)
            return layout(placeable.width, placeable.height) {
                placeable.placeWithLayer(0, 0, layerBlock = layerBlock)
            }
        }

        override fun ContentDrawScope.draw() {
            drawContent()
            // Legacy Canvas fallback (API 30-32 where RenderEffect is unavailable)
            val offset = overscrollOffset.value
            if (!isRenderEffectActive && offset.getDistanceSquared() > 1f) {
                val normY = (abs(offset.y) / max(size.height * 0.25f, 1f)).coerceIn(0f, 1f)
                val normX = (abs(offset.x) / max(size.width * 0.25f, 1f)).coerceIn(0f, 1f)
                val alpha = (max(normX, normY) * 0.45f * currentIntensity).coerceIn(0f, 0.7f)
                if (abs(offset.y) >= abs(offset.x)) {
                    val h = min(size.height * 0.22f, abs(offset.y) * 0.85f)
                    val topY = if (offset.y > 0f) 0f else size.height - h
                    drawRect(
                        color = currentAccentColor.copy(alpha = alpha),
                        topLeft = Offset(0f, topY),
                        size = Size(size.width, h)
                    )
                } else {
                    val w = min(size.width * 0.22f, abs(offset.x) * 0.85f)
                    val leftX = if (offset.x > 0f) 0f else size.width - w
                    drawRect(
                        color = currentAccentColor.copy(alpha = alpha),
                        topLeft = Offset(leftX, 0f),
                        size = Size(w, size.height)
                    )
                }
            }
        }

        override fun onPointerEvent(
            pointerEvent: PointerEvent,
            pass: PointerEventPass,
            bounds: IntSize
        ) {
            val pos = pointerEvent.changes.firstOrNull()?.position ?: return
            lastTouchPoint = pos
        }

        override fun onCancelPointerInput() {
            // Keep last touch point until next gesture
        }
    }
}

@Immutable
class ShaderOverscrollFactory(
    private val scope: CoroutineScope,
    private val style: OverscrollEffectStyle = OverscrollEffectStyle.MAGNETIC_JELLY_BEND,
    private val intensity: Float = 1.0f,
    private val springStiffness: Float = 260f,
    private val accentColor: Color = style.defaultAccent
) : OverscrollFactory {
    override fun createOverscrollEffect(): OverscrollEffect = ShaderOverscrollEffect(
        scope = scope,
        style = style,
        intensity = intensity,
        springStiffness = springStiffness,
        accentColor = accentColor
    )

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is ShaderOverscrollFactory) return false
        return style == other.style &&
            intensity == other.intensity &&
            springStiffness == other.springStiffness &&
            accentColor == other.accentColor
    }

    override fun hashCode(): Int {
        var result = style.hashCode()
        result = 31 * result + intensity.hashCode()
        result = 31 * result + springStiffness.hashCode()
        result = 31 * result + accentColor.hashCode()
        return result
    }
}

@Composable
fun rememberShaderOverscrollEffect(
    style: OverscrollEffectStyle = OverscrollEffectStyle.MAGNETIC_JELLY_BEND,
    intensity: Float = 1.0f,
    springStiffness: Float = 260f,
    accentColor: Color = style.defaultAccent
): ShaderOverscrollEffect {
    val scope = rememberCoroutineScope()
    val effect = remember(scope) {
        ShaderOverscrollEffect(
            scope = scope,
            style = style,
            intensity = intensity,
            springStiffness = springStiffness,
            accentColor = accentColor
        )
    }
    effect.updateConfig(
        style = style,
        intensity = intensity,
        springStiffness = springStiffness,
        accentColor = accentColor
    )
    return effect
}
