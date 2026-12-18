package pro.jayeshseth.devcontrols.ui.visualfx

import androidx.compose.foundation.Indication
import androidx.compose.foundation.IndicationNodeFactory
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.LayoutModifierNode
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.node.updateLayerBlock
import androidx.compose.ui.unit.Constraints
import io.github.shaderengine.core.PlatformRuntimeShader
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.sin

/**
 * Operating mode for the shader liquid ripple effect.
 */
enum class RippleMode {
    /**
     * Physical shockwave pulse that rapidly expands while pressed and undergoes
     * smooth exponential decay upon pointer release.
     */
    PHYSICAL_DECAY,

    /**
     * Continuously radiating rhythmic harmonic wave crests emitted from the touch point
     * for as long as the pointer is held down, fading out smoothly upon release.
     */
    CONTINUOUS_PULSE
}

/**
 * Visual styling algorithm for the shader touch indication.
 */
enum class IndicationEffectStyle {
    /**
     * Caustic liquid ripples with multi-frequency dispersion and realistic water droplet sheen.
     */
    WATER_DROPLET,

    /**
     * Convective mirage turbulence with atmospheric heat shimmer and fiery thermal glow.
     */
    THERMAL_HEAT_HAZE,

    /**
     * Crystalline honeycomb prism cells with 3D rotation and prismatic facet glints.
     */
    HEXAGONAL_PRISM,

    /**
     * Irregular Voronoi crystal shards that tilt and fracture along razor-sharp refractive seams.
     */
    VORONOI_CRYSTAL_SHATTER,

    /**
     * Kinetic pressure wave with localized prismatic RGB chromatic dispersion inside the ring crest.
     */
    CHROMA_SHOCKWAVE,

    /**
     * Retro quantized mosaic pixel blocks & horizontal sync glitch along the expanding wavefront.
     */
    GLITCH_PIXEL_PULSE,

    /**
     * Organic domain-warped liquid ink splatter with viscous edge tension refraction.
     */
    LIQUID_INK_BLOOM,

    /**
     * Inverse-square gravitational singularity pinch with an illuminated event horizon ring.
     */
    GRAVITY_BLACK_HOLE,

    /**
     * Six-point anisotropic diffraction spikes & glowing lens-flare streaks from tap origin.
     */
    ANISOTROPIC_STAR_GLINT
}

/**
 * High-performance, zero-recomposition touch [Indication] powered by runtime procedural shaders.
 *
 * Implements [IndicationNodeFactory] creating a [ShaderRippleIndicationNode] that refracts
 * and displaces child Composable content (text, icons, background) using hardware GPU shaders
 * and [androidx.compose.ui.graphics.RenderEffect].
 * Automatically falls back to high-fidelity Pure Canvas rendering on legacy devices (API < 33).
 *
 * @param color Tint color for the liquid ripple wavefronts.
 * @param mode [RippleMode.PHYSICAL_DECAY] for single pulse or [RippleMode.CONTINUOUS_PULSE] for oscillating waves.
 * @param effectStyle [IndicationEffectStyle] selecting between water droplets, thermal heat haze, and hexagonal prism.
 * @param speed Expansion and animation velocity multiplier (defaults to 1.0f).
 * @param ringWidth Thickness of the Gaussian wave crest in physical pixels (defaults to 12f).
 */
class ShaderRippleIndication(
    val color: Color = Color(0xFF38BDF8),
    val mode: RippleMode = RippleMode.PHYSICAL_DECAY,
    val effectStyle: IndicationEffectStyle = IndicationEffectStyle.WATER_DROPLET,
    val speed: Float = 1.0f,
    val ringWidth: Float = 12f
) : IndicationNodeFactory {

    override fun create(interactionSource: InteractionSource): DelegatableNode {
        return ShaderRippleIndicationNode(
            interactionSource = interactionSource,
            color = color,
            mode = mode,
            effectStyle = effectStyle,
            speed = speed,
            ringWidth = ringWidth
        )
    }

    override fun hashCode(): Int {
        var result = color.hashCode()
        result = 31 * result + mode.hashCode()
        result = 31 * result + effectStyle.hashCode()
        result = 31 * result + speed.hashCode()
        result = 31 * result + ringWidth.hashCode()
        return result
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is ShaderRippleIndication) return false
        return color == other.color &&
               mode == other.mode &&
               effectStyle == other.effectStyle &&
               speed == other.speed &&
               ringWidth == other.ringWidth
    }
}

/**
 * Remembers a [ShaderRippleIndication] instance with the specified parameters.
 */
@Composable
fun rememberShaderRippleIndication(
    color: Color = Color(0xFF38BDF8),
    mode: RippleMode = RippleMode.PHYSICAL_DECAY,
    effectStyle: IndicationEffectStyle = IndicationEffectStyle.WATER_DROPLET,
    speed: Float = 1.0f,
    ringWidth: Float = 12f
): Indication {
    return remember(color, mode, effectStyle, speed, ringWidth) {
        ShaderRippleIndication(
            color = color,
            mode = mode,
            effectStyle = effectStyle,
            speed = speed,
            ringWidth = ringWidth
        )
    }
}

/**
 * Internal state representation for a single active wavefront.
 */
private class ActiveWave(
    val press: PressInteraction.Press,
    val origin: Offset,
    var radius: Float = 0f,
    var alpha: Float = 1.0f,
    var isPressed: Boolean = true,
    var ageSeconds: Float = 0f
)

/**
 * Modifier node responsible for driving the ripple lifecycle and hardware shader rendering.
 */
private class ShaderRippleIndicationNode(
    private val interactionSource: InteractionSource,
    private val color: Color,
    private val mode: RippleMode,
    private val effectStyle: IndicationEffectStyle,
    private val speed: Float,
    private val ringWidth: Float
) : Modifier.Node(), LayoutModifierNode, DrawModifierNode {

    private val maxActiveWaves = 5
    private val waves = mutableListOf<ActiveWave>()

    private var interactionJob: Job? = null
    private var animationJob: Job? = null
    private var totalTimeSeconds: Float = 0f
    private var componentSize: Size = Size.Zero

    private var isRenderEffectActive = false

    private val runtimeShader: PlatformRuntimeShader? by lazy {
        try {
            PlatformRuntimeShader(RIPPLE_SHADER_SRC)
        } catch (_: Throwable) {
            null
        }
    }

    private val isShaderSupported: Boolean
        get() = runtimeShader != null

    private val layerBlock: GraphicsLayerScope.() -> Unit = {
        componentSize = size
        if (waves.isNotEmpty() && isShaderSupported) {
            val shader = runtimeShader
            if (shader != null) {
                updateUniforms(shader, size.width, size.height)
                val effect = shader.toRenderEffect("content")
                renderEffect = effect
                isRenderEffectActive = (effect != null)
            } else {
                renderEffect = null
                isRenderEffectActive = false
            }
        } else {
            renderEffect = null
            isRenderEffectActive = false
        }
    }

    override fun onAttach() {
        super.onAttach()
        interactionJob = coroutineScope.launch {
            interactionSource.interactions.collect { interaction ->
                when (interaction) {
                    is PressInteraction.Press -> onTouchPress(interaction)
                    is PressInteraction.Release -> onTouchRelease(interaction.press)
                    is PressInteraction.Cancel -> onTouchCancel(interaction.press)
                }
            }
        }
    }

    override fun onDetach() {
        super.onDetach()
        interactionJob?.cancel()
        interactionJob = null
        animationJob?.cancel()
        animationJob = null
        waves.clear()
        isRenderEffectActive = false
        updateLayerBlock(layerBlock)
    }

    private fun onTouchPress(press: PressInteraction.Press) {
        // Enforce maximum of 5 concurrent active wavefronts for rapid taps / multi-touch
        if (waves.size >= maxActiveWaves) {
            val releasedIdx = waves.indexOfFirst { !it.isPressed }
            if (releasedIdx >= 0) {
                waves.removeAt(releasedIdx)
            } else {
                waves.removeAt(0)
            }
        }

        waves.add(
            ActiveWave(
                press = press,
                origin = press.pressPosition,
                radius = 0f,
                alpha = 1.0f,
                isPressed = true,
                ageSeconds = 0f
            )
        )
        startAnimationLoopIfNeeded()
        updateLayerBlock(layerBlock)
        invalidateDraw()
    }

    private fun onTouchRelease(press: PressInteraction.Press) {
        waves.find { it.press == press }?.let { wave ->
            wave.isPressed = false
        }
        updateLayerBlock(layerBlock)
        invalidateDraw()
    }

    private fun onTouchCancel(press: PressInteraction.Press) {
        waves.find { it.press == press }?.let { wave ->
            wave.isPressed = false
            // Aggressive damping on touch cancellation
            wave.alpha *= 0.35f
        }
        updateLayerBlock(layerBlock)
        invalidateDraw()
    }

    private fun startAnimationLoopIfNeeded() {
        if (animationJob?.isActive == true) return
        animationJob = coroutineScope.launch {
            var lastNanos = 0L
            while (isActive && waves.isNotEmpty()) {
                withFrameNanos { nowNanos ->
                    if (lastNanos == 0L) lastNanos = nowNanos
                    val dt = ((nowNanos - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                    lastNanos = nowNanos

                    val safeSpeed = max(0.01f, speed)
                    totalTimeSeconds += dt * safeSpeed
                    updatePhysics(dt)
                    updateLayerBlock(layerBlock)
                    invalidateDraw()
                }
            }
            // Final frame tick to clear RenderEffect once all waves decay
            updateLayerBlock(layerBlock)
            invalidateDraw()
            animationJob = null
        }
    }

    private fun updatePhysics(dt: Float) {
        val safeSpeed = max(0.01f, speed)
        val expansionVelocity = 750f * safeSpeed
        val maxRadius = if (componentSize.width > 0f && componentSize.height > 0f) {
            kotlin.math.hypot(componentSize.width, componentSize.height) + ringWidth * 2f
        } else {
            2500f
        }
        val iterator = waves.iterator()

        while (iterator.hasNext()) {
            val wave = iterator.next()
            wave.ageSeconds += dt
            wave.radius = (wave.radius + expansionVelocity * dt).coerceAtMost(maxRadius)

            if (wave.isPressed) {
                if (mode == RippleMode.CONTINUOUS_PULSE) {
                    wave.alpha = (0.85f + 0.15f * sin(wave.ageSeconds * 6f * safeSpeed)).coerceIn(0f, 1f)
                } else {
                    wave.alpha = 1.0f
                }
            } else {
                // Exponential decay once released
                val decayRate = if (mode == RippleMode.CONTINUOUS_PULSE) 4.2f * safeSpeed else 3.8f * safeSpeed
                wave.alpha *= exp(-decayRate * dt)
            }

            if (wave.alpha < 0.01f) {
                iterator.remove()
            }
        }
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

    private fun updateUniforms(shader: PlatformRuntimeShader, width: Float, height: Float) {
        shader.setFloatUniform("uResolution", width, height)
        shader.setFloatUniform("uColor", color.red, color.green, color.blue, color.alpha)
        shader.setFloatUniform("uRingWidth", ringWidth)
        shader.setFloatUniform("uMode", if (mode == RippleMode.CONTINUOUS_PULSE) 1.0f else 0.0f)
        shader.setFloatUniform("uEffectStyle", when (effectStyle) {
            IndicationEffectStyle.WATER_DROPLET -> 0.0f
            IndicationEffectStyle.THERMAL_HEAT_HAZE -> 1.0f
            IndicationEffectStyle.HEXAGONAL_PRISM -> 2.0f
            IndicationEffectStyle.VORONOI_CRYSTAL_SHATTER -> 3.0f
            IndicationEffectStyle.CHROMA_SHOCKWAVE -> 4.0f
            IndicationEffectStyle.GLITCH_PIXEL_PULSE -> 5.0f
            IndicationEffectStyle.LIQUID_INK_BLOOM -> 6.0f
            IndicationEffectStyle.GRAVITY_BLACK_HOLE -> 7.0f
            IndicationEffectStyle.ANISOTROPIC_STAR_GLINT -> 8.0f
        })
        shader.setFloatUniform("uTime", totalTimeSeconds)

        for (i in 0 until maxActiveWaves) {
            val wave = waves.getOrNull(i)
            val uniformName = "uWave$i"
            if (wave != null && wave.alpha > 0.001f) {
                shader.setFloatUniform(uniformName, wave.origin.x, wave.origin.y, wave.radius, wave.alpha)
            } else {
                shader.setFloatUniform(uniformName, 0f, 0f, 0f, 0f)
            }
        }
    }

    override fun ContentDrawScope.draw() {
        // Draw underlying child composable
        drawContent()

        // Pure Canvas fallback when RenderEffect is not active / supported (e.g. Android API < 33)
        if (waves.isNotEmpty() && (!isShaderSupported || !isRenderEffectActive)) {
            clipRect(0f, 0f, size.width, size.height) {
                drawCanvasFallback()
            }
        }
    }

    private fun DrawScope.drawCanvasFallback() {
        for (wave in waves) {
            if (wave.alpha <= 0.001f || wave.radius <= 0f) continue
            val effAlpha = (wave.alpha * color.alpha).coerceIn(0f, 1f)

            when (effectStyle) {
                IndicationEffectStyle.WATER_DROPLET -> {
                    // Concentric caustic ripples with varying strokes
                    drawCircle(
                        color = color.copy(alpha = effAlpha),
                        radius = wave.radius,
                        center = wave.origin,
                        style = Stroke(width = ringWidth)
                    )
                    if (wave.radius > ringWidth * 2f) {
                        drawCircle(
                            color = color.copy(alpha = effAlpha * 0.5f),
                            radius = max(1f, wave.radius - ringWidth * 1.5f),
                            center = wave.origin,
                            style = Stroke(width = ringWidth * 0.6f)
                        )
                    }
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                color.copy(alpha = effAlpha * 0.35f),
                                color.copy(alpha = effAlpha * 0.10f),
                                Color.Transparent
                            ),
                            center = wave.origin,
                            radius = max(wave.radius, 1f)
                        ),
                        radius = wave.radius,
                        center = wave.origin
                    )
                }

                IndicationEffectStyle.THERMAL_HEAT_HAZE -> {
                    // Fiery / convective mirage glow with warm pulsating rings
                    val pulse = (1f + 0.2f * sin(totalTimeSeconds * 12f)).coerceIn(0.8f, 1.2f)
                    drawCircle(
                        color = color.copy(alpha = effAlpha * 0.85f),
                        radius = wave.radius * pulse,
                        center = wave.origin,
                        style = Stroke(width = ringWidth * 1.4f)
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                color.copy(alpha = effAlpha * 0.45f),
                                color.copy(alpha = effAlpha * 0.18f),
                                Color.Transparent
                            ),
                            center = wave.origin,
                            radius = max(wave.radius * 1.2f, 1f)
                        ),
                        radius = wave.radius * 1.2f,
                        center = wave.origin
                    )
                }

                IndicationEffectStyle.HEXAGONAL_PRISM,
                IndicationEffectStyle.VORONOI_CRYSTAL_SHATTER -> {
                    // Crystalline stepped facet rings with prismatic diamond sheen
                    drawCircle(
                        color = color.copy(alpha = effAlpha),
                        radius = wave.radius,
                        center = wave.origin,
                        style = Stroke(width = ringWidth)
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = effAlpha * 0.45f),
                        radius = max(1f, wave.radius - ringWidth * 0.5f),
                        center = wave.origin,
                        style = Stroke(width = ringWidth * 0.35f)
                    )
                }

                IndicationEffectStyle.CHROMA_SHOCKWAVE -> {
                    drawCircle(
                        color = Color(0xFFFF3878).copy(alpha = effAlpha * 0.7f),
                        radius = wave.radius + ringWidth * 0.35f,
                        center = wave.origin,
                        style = Stroke(width = ringWidth * 0.65f)
                    )
                    drawCircle(
                        color = Color(0xFF22D3EE).copy(alpha = effAlpha * 0.7f),
                        radius = max(1f, wave.radius - ringWidth * 0.35f),
                        center = wave.origin,
                        style = Stroke(width = ringWidth * 0.65f)
                    )
                }

                IndicationEffectStyle.GLITCH_PIXEL_PULSE,
                IndicationEffectStyle.LIQUID_INK_BLOOM,
                IndicationEffectStyle.GRAVITY_BLACK_HOLE,
                IndicationEffectStyle.ANISOTROPIC_STAR_GLINT -> {
                    drawCircle(
                        color = color.copy(alpha = effAlpha * 0.85f),
                        radius = wave.radius,
                        center = wave.origin,
                        style = Stroke(width = ringWidth * 0.9f)
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                color.copy(alpha = effAlpha * 0.3f),
                                Color.Transparent
                            ),
                            center = wave.origin,
                            radius = max(wave.radius, 1f)
                        ),
                        radius = wave.radius,
                        center = wave.origin
                    )
                }
            }

            // Continuous pulse harmonic concentric rings
            if (mode == RippleMode.CONTINUOUS_PULSE) {
                val wavelength = ringWidth * 4f
                val phaseOffset = (totalTimeSeconds * 60f * speed) % wavelength
                var r = wave.radius - wavelength + phaseOffset
                var harmonicCount = 0
                while (r > 0f && harmonicCount < 4) {
                    val falloff = (1f - (r / max(wave.radius, 1f))).coerceIn(0f, 1f)
                    drawCircle(
                        color = color.copy(alpha = effAlpha * falloff * 0.7f),
                        radius = r,
                        center = wave.origin,
                        style = Stroke(width = ringWidth * 0.75f)
                    )
                    r -= wavelength
                    harmonicCount++
                }
            }
        }
    }
}

/**
 * Procedural AGSL/SkSL liquid ripple shader with Water Droplets, Thermal Heat Haze, and Hexagonal Prism modes.
 */
internal const val RIPPLE_SHADER_SRC = """
    uniform shader content;
    uniform float2 uResolution;
    uniform float4 uColor;
    uniform float uRingWidth;
    uniform float uMode;
    uniform float uEffectStyle;
    uniform float uTime;
    uniform float4 uWave0;
    uniform float4 uWave1;
    uniform float4 uWave2;
    uniform float4 uWave3;
    uniform float4 uWave4;

    const float PI = 3.14159265359;

    float2 hash22(float2 p) {
        float3 p3 = fract(float3(p.xyx) * float3(0.1031, 0.1030, 0.0973));
        p3 += dot(p3, p3.yzx + 33.33);
        return fract((p3.xx + p3.yz) * p3.zy);
    }

    float hash21(float2 p) {
        float3 p3 = fract(float3(p.xyx) * 0.1031);
        p3 += dot(p3, p3.yzx + 33.33);
        return fract((p3.x + p3.y) * p3.z);
    }

    float noise2(float2 p) {
        float2 i = floor(p);
        float2 f = fract(p);
        float2 u = f * f * (3.0 - 2.0 * f);
        return mix(
            mix(hash21(i + float2(0.0, 0.0)), hash21(i + float2(1.0, 0.0)), u.x),
            mix(hash21(i + float2(0.0, 1.0)), hash21(i + float2(1.0, 1.0)), u.x),
            u.y
        );
    }

    float2 hexCoord(float2 p) {
        float2 r = float2(1.0, 1.73205);
        float2 h = r * 0.5;
        float2 a = mod(p, r) - h;
        float2 b = mod(p - h, r) - h;
        return dot(a, a) < dot(b, b) ? a : b;
    }

    // Returns float4(cellCenter.x, cellCenter.y, minDist, borderDist) in scaled grid space
    float4 voronoiCell(float2 x) {
        float2 n = floor(x);
        float2 f = fract(x);
        float md1 = 8.0;
        float md2 = 8.0;
        float2 bestPt = float2(0.0);
        for (int j = -1; j <= 1; j++) {
            for (int i = -1; i <= 1; i++) {
                float2 g = float2(float(i), float(j));
                float2 o = hash22(n + g);
                float2 r = g + o - f;
                float d = dot(r, r);
                if (d < md1) {
                    md2 = md1;
                    md1 = d;
                    bestPt = n + g + o;
                } else if (d < md2) {
                    md2 = d;
                }
            }
        }
        float d1 = sqrt(md1);
        float d2 = sqrt(md2);
        return float4(bestPt.x, bestPt.y, d1, d2 - d1);
    }

    float4 evalWave(float2 fragCoord, float4 wave, float ringW, float mode, float time, float effectStyle) {
        if (wave.w <= 0.001 || wave.z <= 0.0) return float4(0.0);
        float dist = distance(fragCoord, wave.xy);
        float diff = dist - wave.z;
        float halfWidth = max(ringW * 0.5, 1.0);

        if (effectStyle < 0.5) {
            // 1. WATER DROPLET EFFECT (Caustic liquid refraction + wave dispersion)
            float2 dir = dist > 0.001 ? (fragCoord - wave.xy) / dist : float2(0.0);
            float normalizedDiff = diff / halfWidth;
            float crest = exp(-0.5 * normalizedDiff * normalizedDiff);

            float waveFreq = 28.0 / max(ringW, 4.0);
            float harmonic = sin(clamp(diff, -ringW * 2.5, ringW * 2.5) * waveFreq - time * 8.0);
            harmonic *= exp(-abs(diff) / (ringW * 1.8));

            float waveShape = crest - harmonic * 0.55;

            if (mode > 0.5 && dist <= wave.z + halfWidth) {
                float waveLength = max(ringW * 3.5, 20.0);
                float phase = (dist / waveLength) * 6.2831853 - time * 12.0;
                float pulse = pow(max(0.0, cos(phase)), 2.5);
                float falloff = exp(-dist / max(wave.z * 1.5, 80.0));
                waveShape = max(waveShape, pulse * falloff);
            }

            float intensity = clamp(waveShape, 0.0, 1.0) * wave.w;
            float dispMagnitude = waveShape * (ringW * 1.6) * wave.w;
            float2 disp = dir * dispMagnitude;
            float caustic = pow(clamp(intensity * 1.8, 0.0, 1.0), 2.2);
            return float4(disp.x, disp.y, intensity, caustic);

        } else if (effectStyle < 1.5) {
            // 2. THERMAL HEAT HAZE EFFECT (Convective mirage turbulence + rising heat glow)
            float thermalEnvelope = exp(-0.35 * pow(diff / max(ringW * 1.2, 4.0), 2.0));
            if (dist < wave.z) {
                thermalEnvelope = max(thermalEnvelope, 0.35 * (1.0 - dist / max(wave.z, 1.0)));
            }

            float2 uv = fragCoord / max(ringW * 8.0, 40.0);
            float wave1 = sin(dist * 0.08 - time * 7.0 + uv.y * 8.0);
            float wave2 = cos(dist * 0.16 + time * 10.0 + uv.x * 12.0);
            float heatHaze = (wave1 + wave2 * 0.5);

            float intensity = clamp(thermalEnvelope * (0.65 + 0.35 * heatHaze), 0.0, 1.0) * wave.w;
            float heatDisp = (wave1 + wave2 * 0.5) * thermalEnvelope * (ringW * 1.4) * wave.w;
            float2 disp = float2(heatDisp * 0.5, -abs(heatDisp) * 0.85);
            float glow = pow(intensity, 2.5);
            return float4(disp.x, disp.y, intensity, glow);

        } else if (effectStyle < 2.5) {
            // 3. HEXAGONAL PRISM EFFECT (3D rotating honeycomb cells with diamond facet glints)
            float hexScale = max(ringW * 3.8, 52.0);
            float2 hexP = (fragCoord - wave.xy) / hexScale;
            float2 localH = hexCoord(hexP);
            float2 cellCenter = (hexP - localH) * hexScale + wave.xy;
            float cellDist = distance(cellCenter, wave.xy);

            float waveFront = max(ringW * 4.0, 56.0);
            float waveDist = wave.z - cellDist;

            float angle = 0.0;
            if (waveDist >= 0.0 && waveDist <= waveFront) {
                float localProgress = waveDist / waveFront;
                angle = localProgress * PI;
            } else if (mode > 0.5 && waveDist > waveFront) {
                float harmonicPhase = (cellDist / max(ringW * 4.0, 56.0)) * 6.2831853 - time * 9.0;
                float harmonicPulse = pow(max(0.0, cos(harmonicPhase)), 2.5);
                float falloff = exp(-cellDist / max(wave.z * 1.5, 120.0));
                angle = harmonicPulse * falloff * PI;
            }

            float cosA = cos(angle);
            float absCos = max(abs(cosA), 0.08);

            float2 pAbs = abs(localH);
            float hexDist = max(pAbs.x, dot(pAbs, float2(0.5, 0.8660254)));

            float hexMask = smoothstep(0.50, 0.48, hexDist);
            float hexSeam = smoothstep(0.43, 0.49, hexDist);

            float2 rotLocal = float2(localH.x / absCos, localH.y);
            float2 cellSampledCoord = cellCenter + rotLocal * hexScale;
            float2 disp = (cellSampledCoord - fragCoord) * hexMask * wave.w;

            float glint = pow(1.0 - abs(cosA), 4.0) * (1.0 - hexSeam * 0.4);
            float edgeGleam = hexSeam * glint * 1.5;

            float intensity = clamp(((1.0 - absCos) * 0.75 + glint * 0.9) * hexMask * wave.w, 0.0, 1.0);
            float specular = (glint * 0.8 + edgeGleam) * hexMask * wave.w;
            return float4(disp.x, disp.y, intensity, specular);

        } else if (effectStyle < 3.5) {
            // 4. VORONOI CRYSTAL SHATTER (Irregular crystal shard shatter & tilt along wave)
            float cellScale = max(ringW * 4.2, 48.0);
            float4 vc = voronoiCell((fragCoord - wave.xy) / cellScale);
            float2 cellCenter = vc.xy * cellScale + wave.xy;
            float cellDist = distance(cellCenter, wave.xy);

            float waveFront = max(ringW * 4.5, 64.0);
            float shardPhase = clamp(1.0 - abs(cellDist - wave.z) / waveFront, 0.0, 1.0);
            if (mode > 0.5 && cellDist < wave.z) {
                float pWave = 0.5 + 0.5 * cos((cellDist / cellScale) * 2.2 - time * 8.0);
                shardPhase = max(shardPhase, pWave * exp(-cellDist / max(wave.z * 1.4, 110.0)) * 0.85);
            }

            float2 seed = hash22(floor(vc.xy * 13.7));
            float2 pushDir = (cellCenter - wave.xy) / max(cellDist, 1.0);
            float2 shardDisp = (pushDir * 14.0 + (seed - 0.5) * 22.0) * shardPhase * wave.w;
            float seam = smoothstep(0.09, 0.0, vc.w);
            float intensity = clamp((shardPhase * 0.75 + seam * shardPhase * 0.65) * wave.w, 0.0, 1.0);
            float crystalGlint = (seam * 1.15 + shardPhase * seed.x * 0.65) * shardPhase * wave.w;
            return float4(shardDisp.x, shardDisp.y, intensity, crystalGlint);

        } else if (effectStyle < 4.5) {
            // 5. CHROMA SHOCKWAVE (Radial bulge + RGB chromatic dispersion on crest)
            float2 dir = dist > 0.001 ? (fragCoord - wave.xy) / dist : float2(0.0);
            float normDiff = diff / max(ringW * 0.85, 4.0);
            float crest = exp(-0.5 * normDiff * normDiff);
            if (mode > 0.5 && dist < wave.z) {
                float p = pow(max(0.0, cos((dist / max(ringW * 3.5, 28.0)) * 6.2831 - time * 11.0)), 3.0);
                crest = max(crest, p * exp(-dist / max(wave.z * 1.5, 90.0)) * 0.85);
            }
            float intensity = clamp(crest, 0.0, 1.0) * wave.w;
            float2 disp = dir * (-crest * ringW * 1.8) * wave.w;
            return float4(disp.x, disp.y, intensity, intensity);

        } else if (effectStyle < 5.5) {
            // 6. GLITCH PIXEL PULSE (Mosaic pixel block quantization + horizontal sync tear)
            float band = exp(-0.5 * pow(diff / max(ringW * 1.4, 8.0), 2.0));
            if (mode > 0.5 && dist < wave.z) {
                float harmonic = 0.5 + 0.5 * sin(dist * 0.14 - time * 14.0);
                band = max(band, harmonic * exp(-dist / max(wave.z * 1.4, 90.0)) * 0.65);
            }
            float pxSize = max(floor(ringW * 0.9 * band), 1.0);
            float2 snapped = floor(fragCoord / pxSize) * pxSize + pxSize * 0.5;
            float rowHash = hash21(float2(floor(fragCoord.y / max(ringW * 0.6, 6.0)), floor(time * 24.0))) - 0.5;
            float jitterX = rowHash * ringW * 2.2 * band * wave.w;
            float2 disp = (snapped - fragCoord) * band * wave.w + float2(jitterX, 0.0);
            float intensity = clamp(band * 0.95, 0.0, 1.0) * wave.w;
            float glitchSpark = step(0.35, abs(rowHash)) * band * wave.w;
            return float4(disp.x, disp.y, intensity, glitchSpark);

        } else if (effectStyle < 6.5) {
            // 7. LIQUID INK BLOOM (Domain-warped fBm organic ink splatter + edge meniscus)
            float2 uv = (fragCoord - wave.xy) / max(ringW * 5.0, 48.0);
            float n1 = noise2(uv * 2.6 + float2(time * 0.6, -time * 0.4));
            float n2 = noise2(uv * 5.2 + float2(n1 * 2.2, -n1 * 1.8));
            float organicR = wave.z * (0.72 + n2 * 0.56);
            float inBlob = smoothstep(organicR + ringW, organicR - ringW * 0.6, dist);
            float meniscus = smoothstep(ringW * 1.4, 0.0, abs(dist - organicR));
            float2 dir = dist > 0.001 ? (fragCoord - wave.xy) / dist : float2(0.0);
            float2 warp = float2(n1 - 0.5, n2 - 0.5) * ringW * 1.6 * inBlob * wave.w;
            float2 disp = warp + dir * (meniscus * ringW * 1.1 * wave.w);
            float intensity = clamp((inBlob * 0.55 + meniscus * 0.85) * wave.w, 0.0, 1.0);
            return float4(disp.x, disp.y, intensity, meniscus * wave.w);

        } else if (effectStyle < 7.5) {
            // 8. GRAVITY BLACK HOLE (Inward gravitational lensing pinch + accretion horizon rim)
            float horizonR = max(min(wave.z * 0.42, ringW * 3.8), 18.0);
            float influenceR = max(wave.z, horizonR * 2.2);
            float mask = smoothstep(influenceR + ringW, horizonR * 0.4, dist);
            float2 dir = dist > 0.001 ? (fragCoord - wave.xy) / dist : float2(0.0);
            float pull = (horizonR / max(dist, horizonR * 0.45)) * mask;
            // Swirl tangential component + inward pull
            float2 swirl = float2(-dir.y, dir.x) * pull * ringW * 0.55;
            float2 disp = (dir * (pull * ringW * 1.4) + swirl) * wave.w;
            float horizonRing = exp(-abs(dist - horizonR) / max(ringW * 0.55, 5.0));
            float coreDark = smoothstep(horizonR * 1.05, horizonR * 0.25, dist);
            float intensity = clamp(max(mask * 0.7, horizonRing) * wave.w, 0.0, 1.0);
            return float4(disp.x, disp.y, intensity, (horizonRing * 1.2 + coreDark * 0.5) * wave.w);

        } else {
            // 9. ANISOTROPIC STAR GLINT (6-point prismatic flare streaks + radial emboss)
            float2 delta = fragCoord - wave.xy;
            float theta = atan(delta.y, delta.x) - time * 0.9;
            float spikes = pow(abs(cos(theta * 3.0)), 14.0);
            float rayLen = max(wave.z, ringW * 4.0);
            float radialDecay = exp(-dist / max(rayLen * 0.55, 24.0));
            float crest = exp(-0.5 * pow(diff / max(halfWidth * 1.2, 4.0), 2.0));
            float flare = spikes * radialDecay;
            float2 dir = dist > 0.001 ? delta / dist : float2(0.0);
            float2 disp = dir * ((crest + flare * 0.65) * ringW * 1.2 * wave.w);
            float intensity = clamp((crest * 0.7 + flare * 0.95) * wave.w, 0.0, 1.0);
            float spec = clamp((flare * 1.4 + crest * 0.6) * wave.w, 0.0, 1.5);
            return float4(disp.x, disp.y, intensity, spec);
        }
    }

    half4 main(float2 fragCoord) {
        float4 e0 = evalWave(fragCoord, uWave0, uRingWidth, uMode, uTime, uEffectStyle);
        float4 e1 = evalWave(fragCoord, uWave1, uRingWidth, uMode, uTime, uEffectStyle);
        float4 e2 = evalWave(fragCoord, uWave2, uRingWidth, uMode, uTime, uEffectStyle);
        float4 e3 = evalWave(fragCoord, uWave3, uRingWidth, uMode, uTime, uEffectStyle);
        float4 e4 = evalWave(fragCoord, uWave4, uRingWidth, uMode, uTime, uEffectStyle);

        float totalIntensity = clamp(e0.z + e1.z + e2.z + e3.z + e4.z, 0.0, 1.0);
        float2 totalDisp = e0.xy + e1.xy + e2.xy + e3.xy + e4.xy;
        float totalSpec = e0.w + e1.w + e2.w + e3.w + e4.w;

        if (totalIntensity <= 0.001) {
            return content.eval(fragCoord);
        }

        // Sample underlying child content at refracted coordinates
        float2 displacedCoord = clamp(fragCoord + totalDisp, float2(0.0), uResolution);
        half4 contentCol = content.eval(displacedCoord);

        if (uEffectStyle > 1.5 && uEffectStyle < 2.5) {
            // Hexagonal Prism: 3D rotating facet shading + diamond specular reflections
            float shade = clamp(1.0 - totalIntensity * 0.5, 0.35, 1.0);
            float3 prismSpecular = float3(0.65, 0.85, 1.0) * totalSpec * 1.5;
            float3 finalRgb = contentCol.rgb * shade + prismSpecular * contentCol.a;
            finalRgb = min(finalRgb, float3(contentCol.a));
            return half4(half3(finalRgb), contentCol.a);
        }

        if (uEffectStyle > 2.5 && uEffectStyle < 3.5) {
            // Voronoi Crystal Shatter: faceted shading + razor-sharp crystal seams
            float shade = clamp(1.0 - totalIntensity * 0.38, 0.45, 1.0);
            float3 crystalSpec = mix(uColor.rgb, float3(0.85, 0.96, 1.0), 0.65) * totalSpec * 1.15;
            float3 finalRgb = min(contentCol.rgb * shade + crystalSpec * contentCol.a, float3(contentCol.a));
            return half4(half3(finalRgb), contentCol.a);
        }

        if (uEffectStyle > 3.5 && uEffectStyle < 4.5) {
            // Chroma Shockwave: true radial RGB dispersion on displaced coordinates
            float2 chromaShift = totalDisp * 0.42;
            half r = content.eval(clamp(displacedCoord + chromaShift, float2(0.0), uResolution)).r;
            half b = content.eval(clamp(displacedCoord - chromaShift, float2(0.0), uResolution)).b;
            float3 chromaRgb = float3(float(r), float(contentCol.g), float(b));
            float3 spec = uColor.rgb * totalSpec * 0.35;
            float3 finalRgb = min(chromaRgb + spec * float(contentCol.a), float3(float(contentCol.a)));
            return half4(half3(finalRgb), contentCol.a);
        }

        if (uEffectStyle > 6.5 && uEffectStyle < 7.5) {
            // Gravity Black Hole: accretion rim + gravity darkening
            float horizonGlow = clamp(totalSpec * 0.75, 0.0, 1.4);
            float3 accretionCol = mix(uColor.rgb, float3(1.0, 0.55, 0.15), 0.45) * horizonGlow;
            float dim = clamp(1.0 - totalIntensity * 0.45, 0.25, 1.0);
            float3 finalRgb = min(contentCol.rgb * dim + accretionCol * contentCol.a, float3(contentCol.a));
            return half4(half3(finalRgb), contentCol.a);
        }

        // Compute specular highlight for remaining styles
        float3 specularRgb;
        if (uEffectStyle < 0.5) {
            // Water Droplet: caustic cyan-white refraction glints
            specularRgb = float3(0.5, 0.85, 1.0) * totalSpec * 0.9;
        } else if (uEffectStyle < 1.5) {
            // Thermal Heat Haze: fiery amber-gold heat glow
            specularRgb = float3(1.0, 0.62, 0.22) * totalSpec * 0.85;
        } else if (uEffectStyle < 5.5) {
            // Glitch Pixel Pulse: cyan/magenta digital spark
            specularRgb = float3(0.35, 0.95, 1.0) * totalSpec * 0.95;
        } else if (uEffectStyle < 6.5) {
            // Liquid Ink Bloom: glossy ink meniscus rim
            specularRgb = uColor.rgb * totalSpec * 0.95;
        } else {
            // Anisotropic Star Glint: bright white-gold prismatic streaks
            specularRgb = mix(uColor.rgb, float3(1.0, 0.96, 0.88), 0.6) * totalSpec * 1.1;
        }

        float tintFactor = clamp(totalIntensity * 0.3 * uColor.a, 0.0, 0.7);
        float3 tintedContent = mix(contentCol.rgb, uColor.rgb * contentCol.a, tintFactor);
        float3 finalRgb = min(tintedContent + specularRgb * contentCol.a, float3(contentCol.a));
        return half4(half3(finalRgb), contentCol.a);
    }
"""
