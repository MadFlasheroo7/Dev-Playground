package pro.jayeshseth.devcontrols.ui.visualfx

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Canvas as ComposeCanvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.shaderengine.camera.rememberCameraStreamSampler
import io.github.shaderengine.core.PlatformRuntimeShader
import io.github.shaderengine.core.rememberShaderController
import io.github.shaderengine.presets.ChromaticFerrofluidPreset
import io.github.shaderengine.presets.CyberpunkHologramPreset
import io.github.shaderengine.presets.LiquidGlassBevelPreset
import io.github.shaderengine.presets.RetroBayerLcdPreset
import io.github.shaderengine.presets.TransitionPreset
import pro.jayeshseth.devcontrols.camera.BindLiveCameraToSampler
import pro.jayeshseth.devcontrols.camera.CameraFacing
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin

const val PARTICLE_TEXT_OVERLAY_SHADER = """
    uniform shader content;
    uniform shader particleTex;
    uniform float2 resolution;
    uniform float2 particleRes;

    half4 main(float2 fragCoord) {
        half4 bg = content.eval(fragCoord);
        float2 uv = clamp(fragCoord / max(resolution, float2(1.0)), float2(0.0), float2(1.0));
        float2 pCoord = clamp(uv * particleRes, float2(0.0), max(particleRes - float2(0.5), float2(0.5)));
        half4 p = particleTex.eval(pCoord);
        half3 rgb = bg.rgb * (half(1.0) - p.a) + p.rgb;
        half a = max(bg.a, p.a);
        return half4(min(rgb, half3(a)), a);
    }
"""

private class MadParticle(
    val homeX: Float,
    val homeY: Float,
    val color: Color,
    val radius: Float,
    val phase: Float,
    var x: Float = homeX,
    var y: Float = homeY,
    var vx: Float = 0f,
    var vy: Float = 0f
)

private class MadParticleField(
    val width: Int = 360,
    val height: Int = 640
) {
    val bitmap = ImageBitmap(width, height)
    private val canvas = ComposeCanvas(bitmap)
    private val clearPaint = Paint().apply { blendMode = BlendMode.Clear }
    private val particlePaint = Paint().apply { isAntiAlias = true }
    private val particles: List<MadParticle>
    private var implosionElapsed: Float = 2.0f

    init {
        val mRows = arrayOf(
            "10001",
            "11011",
            "10101",
            "10101",
            "10001",
            "10001",
            "10001"
        )
        val aRows = arrayOf(
            "01110",
            "10001",
            "10001",
            "11111",
            "10001",
            "10001",
            "10001"
        )
        val dRows = arrayOf(
            "11110",
            "10001",
            "10001",
            "10001",
            "10001",
            "10001",
            "11110"
        )
        val glyphs = listOf(mRows, aRows, dRows)
        val totalCols = 5 * 3 + 2 // 17 columns
        val totalRows = 7
        val black = Color(0xFF000000)
        val list = ArrayList<MadParticle>(420)

        for (gIdx in glyphs.indices) {
            val rows = glyphs[gIdx]
            val colOffset = gIdx * 6
            for (r in 0 until totalRows) {
                for (c in 0 until 5) {
                    if (rows[r][c] == '1') {
                        val gridCol = colOffset + c
                        for (sy in 0..1) {
                            for (sx in 0..1) {
                                val u = (gridCol + 0.25f + sx * 0.5f) / totalCols.toFloat()
                                val v = (r + 0.25f + sy * 0.5f) / totalRows.toFloat()
                                val hx = 0.23f + u * 0.54f
                                val hy = 0.36f + v * 0.165f
                                list.add(
                                    MadParticle(
                                        homeX = hx,
                                        homeY = hy,
                                        color = black,
                                        radius = 2.0f + ((gridCol + r + sx + sy) % 3) * 0.55f,
                                        phase = (gridCol * 0.7f + r * 1.1f)
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }
        particles = list
    }

    fun resetForImplosion() {
        implosionElapsed = 0f
        val cx = 0.50f
        val cy = 0.4425f
        for (p in particles) {
            val dx = p.homeX - cx
            val dy = p.homeY - cy
            val len = hypot(dx, dy).coerceAtLeast(0.001f)
            val baseAngle = kotlin.math.atan2(dy, dx)
            val angle = baseAngle + sin(p.phase * 1.7f) * 0.45f
            val scatterDist = 0.55f + (len * 2.2f) + (sin(p.phase * 3.1f) * 0.5f + 0.5f) * 0.35f
            p.x = (cx + cos(angle) * scatterDist).coerceIn(-0.25f, 1.25f)
            p.y = (cy + sin(angle) * scatterDist).coerceIn(-0.25f, 1.25f)
            p.vx = 0f
            p.vy = 0f
        }
    }

    fun stepAndRender(
        dtSeconds: Float,
        timeSeconds: Float,
        handDetected: Boolean,
        handNorm: Offset,
        handVelNorm: Offset
    ) {
        val dt = dtSeconds.coerceIn(0.001f, 0.05f)
        implosionElapsed += dt
        val implosionT = (implosionElapsed / 1.35f).coerceIn(0f, 1f)
        val baseSpringK = 6.5f + implosionT * 20.0f
        val damping = if (implosionT < 1f) 0.87f else 0.84f
        val anchorX = if (handDetected && implosionT > 0.35f) handNorm.x.coerceIn(0.22f, 0.78f) else 0.50f
        val anchorY = if (handDetected && implosionT > 0.35f) handNorm.y.coerceIn(0.18f, 0.80f) else 0.4425f

        for (p in particles) {
            val offsetX = p.homeX - 0.50f
            val offsetY = p.homeY - 0.4425f
            val targetX = anchorX + offsetX + sin(timeSeconds * 2.2f + p.phase) * 0.003f
            val targetY = anchorY + offsetY + sin(timeSeconds * 1.8f + p.phase * 1.3f) * 0.004f
            val particleSpring = baseSpringK * (0.82f + 0.34f * (sin(p.phase) * 0.5f + 0.5f))

            var ax = (targetX - p.x) * particleSpring
            var ay = (targetY - p.y) * particleSpring

            if (handDetected && implosionT > 0.5f) {
                ax += handVelNorm.x * 1.15f
                ay += handVelNorm.y * 1.15f
            }

            p.vx = (p.vx + ax * dt) * damping
            p.vy = (p.vy + ay * dt) * damping
            p.x += p.vx * dt
            p.y += p.vy * dt
            if (implosionT >= 1f) {
                p.x = p.x.coerceIn(0.02f, 0.98f)
                p.y = p.y.coerceIn(0.02f, 0.98f)
            }
        }

        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), clearPaint)
        for (p in particles) {
            if (p.x < 0f || p.x > 1f || p.y < 0f || p.y > 1f) continue
            val cx = p.x * width
            val cy = p.y * height
            particlePaint.color = p.color.copy(alpha = 0.28f)
            canvas.drawCircle(Offset(cx, cy), p.radius * 1.75f, particlePaint)
            particlePaint.color = p.color.copy(alpha = 0.98f)
            canvas.drawCircle(Offset(cx, cy), p.radius, particlePaint)
        }
    }
}

/**
 * Clean full-screen camera + shader stage tailored for the live conference talk demo:
 * - Face detected (1s delay) -> [RetroBayerLcdPreset]
 * - Hand detected -> takes priority with [ChromaticFerrofluidPreset]
 * - Closed-fist cycles -> [LiquidGlassBevelPreset] -> `"MAD"` purple-green [PARTICLE_TEXT_OVERLAY_SHADER]
 * - 2-finger peace sign -> latches full-screen [CyberpunkHologramPreset] glitch until recording stops
 * - Every state change transitions through [TransitionPreset.WAX_LAVA_LAMP]
 * - Clean shader-only video + mic audio recording via [rememberTalkVideoRecorder]
 */
@Composable
fun TalkDemoStage(
    modifier: Modifier = Modifier
) {
    var cameraFacing by remember { mutableStateOf(CameraFacing.FRONT) }
    var stageSize by remember { mutableStateOf(IntSize(720, 1280)) }

    val cameraSampler = rememberCameraStreamSampler(width = 640, height = 480, generateSynthetic = true)
    val handTracker = rememberPlatformHandTracker(enabled = true)
    val faceTracker = rememberPlatformFaceGlassesTracker(enabled = true)
    val videoRecorder = rememberTalkVideoRecorder()

    BindLiveCameraToSampler(
        sampler = cameraSampler,
        enabled = true,
        facing = cameraFacing,
        onBitmapFrame = { frame ->
            handTracker.processFrame(frame)
            faceTracker.processFrame(frame)
        }
    )

    val rawCameraShader = remember { PlatformRuntimeShader(CAMERA_ASPECT_FILL_SHADER) }
    val bayerShader = remember { PlatformRuntimeShader(RetroBayerLcdPreset.SHADER) }
    val ferroShader = remember { PlatformRuntimeShader(ChromaticFerrofluidPreset.SHADER) }
    val liquidGlassShader = remember { PlatformRuntimeShader(LiquidGlassBevelPreset.SHADER) }
    val particleOverlayShader = remember { PlatformRuntimeShader(PARTICLE_TEXT_OVERLAY_SHADER) }
    val glitchShader = remember { PlatformRuntimeShader(CyberpunkHologramPreset.SHADER) }
    val waxTransitionShader = remember { PlatformRuntimeShader(TransitionPreset.WAX_LAVA_LAMP.shaderCode) }
    val madParticles = remember { MadParticleField() }

    val physicsController = rememberShaderController(ChromaticFerrofluidPreset.SHADER)
    val isRuntimeShaderSupported = remember {
        PlatformRuntimeShader("half4 main(float2 fragCoord) { return half4(1.0); }").toBrush() is ShaderBrush
    }

    val stateMachine = remember { TalkDemoStateMachine() }
    var targetEffect by remember { mutableStateOf(TalkEffectState.RAW) }
    var fromEffect by remember { mutableStateOf(TalkEffectState.RAW) }
    var toEffect by remember { mutableStateOf(TalkEffectState.RAW) }
    val transitionProgress = remember { Animatable(1f) }
    var timeSeconds by remember { mutableFloatStateOf(0f) }
    var wasRecording by remember { mutableStateOf(false) }

    LaunchedEffect(videoRecorder.isRecording) {
        if (wasRecording && !videoRecorder.isRecording && (stateMachine.isGlitchLatched || stateMachine.isParticleLatched)) {
            stateMachine.reset()
            targetEffect = TalkEffectState.RAW
        }
        wasRecording = videoRecorder.isRecording
    }

    val handFrame = handTracker.frameData
    val faceState = faceTracker.state
    val currentCamFrame = cameraSampler.currentFrame
    val camW = (currentCamFrame?.width ?: cameraSampler.width).toFloat()
    val camH = (currentCamFrame?.height ?: cameraSampler.height).toFloat()

    // Drive spring-smoothed pointer physics from HandKinematics
    LaunchedEffect(physicsController, handFrame.timestampNanos, handFrame.isHandDetected, stageSize, camW, camH) {
        if (handFrame.isHandDetected && stageSize.width > 0 && stageSize.height > 0) {
            val sw = stageSize.width.toFloat()
            val sh = stageSize.height.toFloat()
            val stagePos = mapCameraNormalizedToStage(
                normPos = handFrame.palmCenter,
                camWidth = camW,
                camHeight = camH,
                stageWidth = sw,
                stageHeight = sh,
                fitMode = false
            )
            val scale = max(sw / camW.coerceAtLeast(1f), sh / camH.coerceAtLeast(1f))
            val stageVel = Offset(
                x = (handFrame.velocityPxPerSec.x / camW.coerceAtLeast(1f)) * (camW * scale),
                y = (handFrame.velocityPxPerSec.y / camH.coerceAtLeast(1f)) * (camH * scale)
            )
            physicsController.updatePointer(
                position = stagePos,
                velocity = stageVel,
                isPressed = true
            )
        } else {
            physicsController.onPointerUp()
        }
    }

    // Continuous frame clock + deterministic state machine evaluation
    LaunchedEffect(Unit) {
        val startNanos = withFrameNanos { it }
        var prevNanos = startNanos
        while (true) {
            withFrameNanos { nowNanos ->
                val dt = ((nowNanos - prevNanos) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                prevNanos = nowNanos
                timeSeconds = (nowNanos - startNanos) / 1_000_000_000f
                val nowMs = nowNanos / 1_000_000L
                val hand = handTracker.frameData
                val face = faceTracker.state
                val next = stateMachine.update(
                    isFaceDetected = face.isFaceDetected,
                    isHandDetected = hand.isHandDetected,
                    openSpread = hand.openSpread,
                    isPeaceSign = hand.isPeaceSign,
                    nowMs = nowMs,
                    handTimestampNanos = hand.timestampNanos
                )
                if (next != targetEffect) {
                    targetEffect = next
                }
                if (fromEffect == TalkEffectState.PARTICLE_TEXT || toEffect == TalkEffectState.PARTICLE_TEXT) {
                    val sw = stageSize.width.toFloat().coerceAtLeast(1f)
                    val sh = stageSize.height.toFloat().coerceAtLeast(1f)
                    val trackingHand = hand.isHandDetected || physicsController.pointerStrength > 0.01f
                    val handNorm = if (trackingHand) {
                        Offset(
                            x = (physicsController.smoothPointer.x / sw).coerceIn(0f, 1f),
                            y = (physicsController.smoothPointer.y / sh).coerceIn(0f, 1f)
                        )
                    } else {
                        Offset(0.50f, 0.4425f)
                    }
                    val velNorm = Offset(
                        x = physicsController.pointerVelocity.x / sw,
                        y = physicsController.pointerVelocity.y / sh
                    )
                    madParticles.stepAndRender(
                        dtSeconds = dt,
                        timeSeconds = timeSeconds,
                        handDetected = trackingHand,
                        handNorm = handNorm,
                        handVelNorm = velNorm
                    )
                }
            }
        }
    }

    // Animate every state transition 0f -> 1f through Wax Lava Lamp
    LaunchedEffect(targetEffect) {
        if (targetEffect != toEffect) {
            if (targetEffect == TalkEffectState.PARTICLE_TEXT) {
                madParticles.resetForImplosion()
            }
            fromEffect = if (transitionProgress.value > 0.5f) toEffect else fromEffect
            toEffect = targetEffect
            transitionProgress.snapTo(0f)
            transitionProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 650)
            )
            fromEffect = toEffect
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF050811))
            .onSizeChanged { stageSize = it }
    ) {
        // 1. Full-Screen Aspect-Fill Camera + Dual-Layer Wax Transition Shader Stage
        Canvas(modifier = Modifier.fillMaxSize()) {
            val frame = cameraSampler.currentFrame ?: return@Canvas
            val fw = frame.width.toFloat().coerceAtLeast(1f)
            val fh = frame.height.toFloat().coerceAtLeast(1f)

            if (isRuntimeShaderSupported) {
                rawCameraShader.setInputBitmap("camTex", frame)
                rawCameraShader.setFloatUniform("uResolution", size.width, size.height)
                rawCameraShader.setFloatUniform("uCamResolution", fw, fh)
                rawCameraShader.setFloatUniform("uFitMode", 0f)

                val ptr = if (handFrame.isHandDetected || physicsController.pointerStrength > 0.01f) {
                    physicsController.smoothPointer
                } else {
                    Offset(size.width * 0.5f, size.height * 0.5f)
                }
                val strength = if (handFrame.isHandDetected) {
                    physicsController.pointerStrength.coerceAtLeast(0.45f)
                } else {
                    0f
                }

                fun configureEffectShader(effect: TalkEffectState): PlatformRuntimeShader {
                    return when (effect) {
                        TalkEffectState.RAW -> rawCameraShader
                        TalkEffectState.RETRO_BAYER_LCD -> {
                            bayerShader.setInputShader("content", rawCameraShader)
                            bayerShader.setFloatUniform("resolution", size.width, size.height)
                            bayerShader.setFloatUniform("time", timeSeconds)
                            bayerShader.setFloatUniform("pointer", ptr.x, ptr.y)
                            bayerShader.setFloatUniform("p1", 4.0f)
                            bayerShader.setFloatUniform("p2", 0.0f)
                            bayerShader.setFloatUniform("p3", 0.0f)
                            bayerShader
                        }
                        TalkEffectState.FERROFLUID -> {
                            ferroShader.setInputShader("content", rawCameraShader)
                            ferroShader.setFloatUniform("resolution", size.width, size.height)
                            ferroShader.setFloatUniform("time", timeSeconds)
                            ferroShader.setFloatUniform("pointer", ptr.x, ptr.y)
                            ferroShader.setFloatUniform("velocity", physicsController.pointerVelocity.x, physicsController.pointerVelocity.y)
                            ferroShader.setFloatUniform("pointerStrength", strength)
                            ferroShader.setFloatUniform("dispersion", 0.55f)
                            ferroShader.setFloatUniform("warpIntensity", 0.15f)
                            ferroShader.setFloatUniform("surfaceTension", 0.10f)
                            ferroShader.setFloatUniform("uSpecularBoost", 2.5f)
                            ferroShader
                        }
                        TalkEffectState.LIQUID_GLASS_BEVEL -> {
                            liquidGlassShader.setInputShader("content", rawCameraShader)
                            liquidGlassShader.setFloatUniform("resolution", size.width, size.height)
                            liquidGlassShader.setFloatUniform("time", timeSeconds)
                            liquidGlassShader.setFloatUniform("pointer", ptr.x, ptr.y)
                            liquidGlassShader.setFloatUniform("uTilt", handFrame.tiltVec.x, handFrame.tiltVec.y)
                            liquidGlassShader.setFloatUniform("uSpecularBoost", 2.5f)
                            liquidGlassShader.setFloatUniform("p1", 1.15f)
                            liquidGlassShader.setFloatUniform("p2", 0.30f)
                            liquidGlassShader.setFloatUniform("p3", 0.55f)
                            liquidGlassShader
                        }
                        TalkEffectState.PARTICLE_TEXT -> {
                            particleOverlayShader.setInputShader("content", rawCameraShader)
                            particleOverlayShader.setInputBitmap("particleTex", madParticles.bitmap)
                            particleOverlayShader.setFloatUniform("resolution", size.width, size.height)
                            particleOverlayShader.setFloatUniform("particleRes", madParticles.width.toFloat(), madParticles.height.toFloat())
                            particleOverlayShader
                        }
                        TalkEffectState.GLITCH -> {
                            glitchShader.setInputShader("content", rawCameraShader)
                            glitchShader.setFloatUniform("resolution", size.width, size.height)
                            glitchShader.setFloatUniform("time", timeSeconds)
                            glitchShader.setFloatUniform("pointer", ptr.x, ptr.y)
                            glitchShader.setFloatUniform("pointerStrength", strength)
                            glitchShader.setFloatUniform("barrelWarp", 0.25f)
                            glitchShader.setFloatUniform("scanlineDark", 0.55f)
                            glitchShader.setFloatUniform("glitchRate", 0.90f)
                            glitchShader.setFloatUniform("uSpecularBoost", 2.0f)
                            glitchShader
                        }
                    }
                }

                val progress = transitionProgress.value.coerceIn(0f, 1f)
                val activeShader = if (fromEffect != toEffect && progress < 0.999f) {
                    val shaderA = configureEffectShader(fromEffect)
                    val shaderB = configureEffectShader(toEffect)
                    waxTransitionShader.setInputShader("imageA", shaderA)
                    waxTransitionShader.setInputShader("imageB", shaderB)
                    waxTransitionShader.setFloatUniform("resolution", size.width, size.height)
                    waxTransitionShader.setFloatUniform("progress", progress)
                    waxTransitionShader.setFloatUniform("time", timeSeconds)
                    waxTransitionShader
                } else {
                    configureEffectShader(toEffect)
                }

                val brush = activeShader.toBrush()
                if (brush is ShaderBrush) {
                    drawRect(brush = brush)
                    videoRecorder.drawFrameIfRecording(size.width, size.height, activeShader)
                } else {
                    val scale = max(size.width / fw, size.height / fh)
                    val dstW = (fw * scale).roundToInt()
                    val dstH = (fh * scale).roundToInt()
                    val offX = ((size.width - dstW) * 0.5f).roundToInt()
                    val offY = ((size.height - dstH) * 0.5f).roundToInt()
                    drawImage(frame, dstOffset = IntOffset(offX, offY), dstSize = IntSize(dstW, dstH))
                }
            } else {
                val scale = max(size.width / fw, size.height / fh)
                val dstW = (fw * scale).roundToInt()
                val dstH = (fh * scale).roundToInt()
                val offX = ((size.width - dstW) * 0.5f).roundToInt()
                val offY = ((size.height - dstH) * 0.5f).roundToInt()
                drawImage(frame, dstOffset = IntOffset(offX, offY), dstSize = IntSize(dstW, dstH))
            }
        }

        // 2. Subtle Status Indicator (Top-Start)
        val statusColor = when (toEffect) {
            TalkEffectState.RAW -> Color(0xFF94A3B8)
            TalkEffectState.RETRO_BAYER_LCD -> Color(0xFF84CC16)
            TalkEffectState.FERROFLUID -> Color(0xFF22D3EE)
            TalkEffectState.LIQUID_GLASS_BEVEL -> Color(0xFFA855F7)
            TalkEffectState.PARTICLE_TEXT -> Color(0xFF10B981)
            TalkEffectState.GLITCH -> Color(0xFFEF4444)
        }
        Row(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(horizontal = 14.dp, vertical = 12.dp)
                .background(Color(0x9907090E), RoundedCornerShape(10.dp))
                .border(1.dp, statusColor.copy(alpha = 0.65f), RoundedCornerShape(10.dp))
                .padding(horizontal = 10.dp, vertical = 5.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(statusColor)
            )
            Text(
                text = toEffect.label,
                color = Color.White,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp
            )
        }

        // 3. Minimal Front / Back Camera Switch + Glitch Reset (Top-End)
        Row(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (stateMachine.isGlitchLatched || stateMachine.isParticleLatched) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0x9907090E))
                        .border(1.dp, Color(0xFFEF4444).copy(alpha = 0.8f), RoundedCornerShape(10.dp))
                        .clickable {
                            stateMachine.reset()
                            targetEffect = TalkEffectState.RAW
                        }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "RESET",
                        color = Color(0xFFEF4444),
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp
                    )
                }
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0x9907090E))
                    .border(1.dp, Color(0xFF38BDF8).copy(alpha = 0.7f), RoundedCornerShape(10.dp))
                    .clickable {
                        cameraFacing = if (cameraFacing == CameraFacing.FRONT) {
                            CameraFacing.BACK
                        } else {
                            CameraFacing.FRONT
                        }
                    }
                    .padding(horizontal = 11.dp, vertical = 6.dp)
            ) {
                Text(
                    text = if (cameraFacing == CameraFacing.FRONT) "FRONT" else "BACK",
                    color = Color(0xFF38BDF8),
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp
                )
            }
        }

        // 4. Record / Stop Button + Timer (Bottom-Center)
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (videoRecorder.isRecording) {
                val mins = (videoRecorder.elapsedSeconds / 60L).toString().padStart(2, '0')
                val secs = (videoRecorder.elapsedSeconds % 60L).toString().padStart(2, '0')
                Row(
                    modifier = Modifier
                        .background(Color(0xB807090E), RoundedCornerShape(12.dp))
                        .border(1.dp, Color(0xFFEF4444), RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFEF4444))
                    )
                    Text(
                        text = "REC $mins:$secs",
                        color = Color.White,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                }
            } else if (!videoRecorder.statusMessage.isNullOrBlank()) {
                Text(
                    text = videoRecorder.statusMessage.orEmpty(),
                    color = Color(0xFFE2E8F0),
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.sp,
                    modifier = Modifier
                        .background(Color(0xB807090E), RoundedCornerShape(8.dp))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }

            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(Color(0x8807090E))
                    .border(3.dp, Color.White, CircleShape)
                    .clickable {
                        videoRecorder.toggleRecording(stageSize.width, stageSize.height)
                    },
                contentAlignment = Alignment.Center
            ) {
                if (videoRecorder.isRecording) {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color(0xFFEF4444))
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFEF4444))
                    )
                }
            }
        }
    }
}
