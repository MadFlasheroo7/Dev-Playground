package pro.jayeshseth.devcontrols.ui.visualfx

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.shaderengine.camera.rememberCameraStreamSampler
import io.github.shaderengine.core.PlatformRuntimeShader
import io.github.shaderengine.core.UniformBuffer
import io.github.shaderengine.core.rememberShaderController
import io.github.shaderengine.presets.TransitionPreset
import pro.jayeshseth.devcontrols.camera.BindLiveCameraToSampler
import pro.jayeshseth.devcontrols.camera.CameraFacing
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Aspect-fit / aspect-fill camera sampler shader mapping raw camera texture into stage pixel space.
 */
const val CAMERA_ASPECT_FILL_SHADER = """
    uniform shader camTex;
    uniform float2 uResolution;
    uniform float2 uCamResolution;
    uniform float uFitMode;

    half4 main(float2 fragCoord) {
        float2 stageRes = max(uResolution, float2(1.0));
        float2 camRes = uCamResolution.x > 0.5 ? uCamResolution : stageRes;
        float sx = stageRes.x / camRes.x;
        float sy = stageRes.y / camRes.y;
        float scale = uFitMode > 0.5 ? min(sx, sy) : max(sx, sy);
        float2 scaledCam = camRes * scale;
        float2 offset = (stageRes - scaledCam) * 0.5;
        float2 rawCoord = (fragCoord - offset) / scale;
        if (uFitMode > 0.5 && (rawCoord.x < 0.0 || rawCoord.y < 0.0 || rawCoord.x >= camRes.x || rawCoord.y >= camRes.y)) {
            return half4(0.02, 0.03, 0.07, 1.0);
        }
        float2 camCoord = clamp(rawCoord, float2(0.0), max(camRes - float2(0.5), float2(0.5)));
        return camTex.eval(camCoord);
    }
"""

/**
 * Cross-platform (AGSL + SkSL compatible) hand-masked composite shader.
 * Blends [rawCamera] and [effectedCamera] strictly inside [handMask] using aspect-aligned UVs,
 * with a glowing silhouette edge along the mask boundary and premultiplied alpha clamping.
 */
const val HAND_MASK_COMPOSITE_SHADER = """
    uniform shader rawCamera;
    uniform shader effectedCamera;
    uniform shader handMask;
    uniform float2 uResolution;
    uniform float2 uCamResolution;
    uniform float2 uMaskResolution;
    uniform float uInvertMask;
    uniform float uEffectMix;
    uniform float uRimGlow;
    uniform float4 uRimColor;
    uniform float uFitMode;

    half4 main(float2 fragCoord) {
        half4 raw = rawCamera.eval(fragCoord);
        half4 fx = effectedCamera.eval(fragCoord);

        float2 stageRes = max(uResolution, float2(1.0));
        float2 camRes = uCamResolution.x > 0.5 ? uCamResolution : stageRes;
        float sx = stageRes.x / camRes.x;
        float sy = stageRes.y / camRes.y;
        float scale = uFitMode > 0.5 ? min(sx, sy) : max(sx, sy);
        float2 scaledCam = camRes * scale;
        float2 offset = (stageRes - scaledCam) * 0.5;
        float2 camUv = (fragCoord - offset) / max(scaledCam, float2(1.0));
        float inBounds = (camUv.x >= 0.0 && camUv.y >= 0.0 && camUv.x <= 1.0 && camUv.y <= 1.0) ? 1.0 : 0.0;

        float2 maskRes = max(uMaskResolution, float2(1.0));
        float2 maskCoord = clamp(camUv * maskRes, float2(0.0), max(maskRes - float2(0.5), float2(0.5)));
        float m = clamp(float(handMask.eval(maskCoord).r), 0.0, 1.0);
        if (uInvertMask > 0.5) {
            m = 1.0 - m;
        }
        m *= inBounds;

        float mixAmount = clamp(uEffectMix, 0.0, 1.0);
        float activeMask = clamp(m * mixAmount, 0.0, 1.0);
        float edge = clamp(m * (1.0 - m) * 4.0, 0.0, 1.0) * mixAmount;

        half4 blended = mix(raw, fx, half(activeMask));
        half3 rim = half3(uRimColor.rgb) * half(edge * uRimGlow * float(blended.a));
        half3 finalRgb = min(clamp(blended.rgb + rim, half3(0.0), half3(1.0)), half3(blended.a));
        return half4(finalRgb, blended.a);
    }
"""

data class HandCameraTelemetry(
    val isHandDetected: Boolean = false,
    val fieldMode: SelectedFieldMode = SelectedFieldMode.HAND_ONLY,
    val triggerMode: TransitionTriggerMode = TransitionTriggerMode.AUTO_ON_HAND,
    val pinchRatio: Float = 0f,
    val fps: Int = 0,
    val trackerStatus: String = "INITIALIZING",
    val isLiveCamera: Boolean = false
)

internal fun mapCameraNormalizedToStage(
    normPos: Offset,
    camWidth: Float,
    camHeight: Float,
    stageWidth: Float,
    stageHeight: Float,
    fitMode: Boolean = false
): Offset {
    val cw = camWidth.coerceAtLeast(1f)
    val ch = camHeight.coerceAtLeast(1f)
    val sw = stageWidth.coerceAtLeast(1f)
    val sh = stageHeight.coerceAtLeast(1f)
    val scale = if (fitMode) min(sw / cw, sh / ch) else max(sw / cw, sh / ch)
    val scaledW = cw * scale
    val scaledH = ch * scale
    val offsetX = (sw - scaledW) * 0.5f
    val offsetY = (sh - scaledH) * 0.5f
    return Offset(
        x = offsetX + normPos.x * scaledW,
        y = offsetY + normPos.y * scaledH
    )
}

internal fun mapStageToCameraNormalized(
    stagePos: Offset,
    camWidth: Float,
    camHeight: Float,
    stageWidth: Float,
    stageHeight: Float,
    fitMode: Boolean = false
): Offset {
    val cw = camWidth.coerceAtLeast(1f)
    val ch = camHeight.coerceAtLeast(1f)
    val sw = stageWidth.coerceAtLeast(1f)
    val sh = stageHeight.coerceAtLeast(1f)
    val scale = if (fitMode) min(sw / cw, sh / ch) else max(sw / cw, sh / ch)
    val scaledW = cw * scale
    val scaledH = ch * scale
    val offsetX = (sw - scaledW) * 0.5f
    val offsetY = (sh - scaledH) * 0.5f
    return Offset(
        x = ((stagePos.x - offsetX) / scaledW).coerceIn(0f, 1f),
        y = ((stagePos.y - offsetY) / scaledH).coerceIn(0f, 1f)
    )
}

@Composable
fun HandCameraShaderStage(
    modifier: Modifier = Modifier,
    onTelemetryChange: ((HandCameraTelemetry) -> Unit)? = null
) {
    val lensPresets = remember { StudioPreset.entries.filter { it.isFilterMode } }
    val featuredTransitions = remember {
        val priority = listOf(
            TransitionPreset.LIQUID_MELT,
            TransitionPreset.FERROFLUID_SPIKES,
            TransitionPreset.MERCURY_BLOB_MORPH,
            TransitionPreset.HEXAGONAL_PRISM_WIPE
        ).filter { !it.isCanvas }
        priority + TransitionPreset.entries.filter { !it.isCanvas && it !in priority }
    }

    var cameraFacing by remember { mutableStateOf(CameraFacing.FRONT) }
    var fieldMode by remember { mutableStateOf(SelectedFieldMode.HAND_ONLY) }
    var triggerMode by remember { mutableStateOf(TransitionTriggerMode.AUTO_ON_HAND) }
    var selectedLens by remember { mutableStateOf(StudioPreset.FERROFLUID) }
    var selectedTransition by remember { mutableStateOf<TransitionPreset?>(TransitionPreset.LIQUID_MELT) }

    var showSkeletonDebug by remember { mutableStateOf(false) }
    var showControlsPanel by remember { mutableStateOf(true) }
    var showLensTuning by remember { mutableStateOf(false) }
    var specularBoost by remember { mutableStateOf(true) }
    var fitToStage by remember { mutableStateOf(true) }

    var maskPadding by remember { mutableFloatStateOf(0.15f) }
    var maskFeather by remember { mutableFloatStateOf(0.45f) }
    var rimGlow by remember { mutableFloatStateOf(0.55f) }
    var manualProgress by remember { mutableFloatStateOf(0.65f) }

    var lensP1 by remember { mutableFloatStateOf(0.55f) }
    var lensP2 by remember { mutableFloatStateOf(0.15f) }
    var lensP3 by remember { mutableFloatStateOf(0.10f) }

    var stageSize by remember { mutableStateOf(IntSize(640, 480)) }
    var measuredFps by remember { mutableIntStateOf(0) }

    val cameraSampler = rememberCameraStreamSampler(width = 640, height = 480, generateSynthetic = true)
    val handTracker = rememberPlatformHandTracker(enabled = true)

    BindLiveCameraToSampler(
        sampler = cameraSampler,
        enabled = true,
        facing = cameraFacing,
        onBitmapFrame = { frame ->
            handTracker.processFrame(frame)
        }
    )

    val rawCameraShader = remember { PlatformRuntimeShader(CAMERA_ASPECT_FILL_SHADER) }
    val compositeShader = remember { PlatformRuntimeShader(HAND_MASK_COMPOSITE_SHADER) }
    val lensController = rememberShaderController(selectedLens.shaderCode)
    val transitionShader = remember(selectedTransition) {
        selectedTransition?.takeIf { !it.isCanvas }?.let { PlatformRuntimeShader(it.shaderCode) }
    }
    val maskRasterizer = remember { HandMaskRasterizer(width = 160, height = 120) }
    val isRuntimeShaderSupported = remember {
        PlatformRuntimeShader("half4 main(float2 fragCoord) { return half4(1.0); }").toBrush() is ShaderBrush
    }

    // FPS counter updated once per second
    LaunchedEffect(Unit) {
        var frames = 0
        var windowStart = -1L
        while (true) {
            withFrameNanos { now ->
                if (windowStart < 0L) windowStart = now
                frames++
                val elapsed = now - windowStart
                if (elapsed >= 1_000_000_000L) {
                    measuredFps = ((frames * 1_000_000_000L) / elapsed).toInt()
                    frames = 0
                    windowStart = now
                }
            }
        }
    }

    val handFrame = handTracker.frameData
    val currentCamFrame = cameraSampler.currentFrame
    val camW = (currentCamFrame?.width ?: cameraSampler.width).toFloat()
    val camH = (currentCamFrame?.height ?: cameraSampler.height).toFloat()

    // Drive ShaderController pointer physics from HandKinematics
    LaunchedEffect(lensController, handFrame.timestampNanos, handFrame.isHandDetected, stageSize, camW, camH, fitToStage) {
        if (handFrame.isHandDetected && stageSize.width > 0 && stageSize.height > 0) {
            val sw = stageSize.width.toFloat()
            val sh = stageSize.height.toFloat()
            val stagePos = mapCameraNormalizedToStage(handFrame.palmCenter, camW, camH, sw, sh, fitMode = fitToStage)
            val scale = if (fitToStage) {
                min(sw / camW.coerceAtLeast(1f), sh / camH.coerceAtLeast(1f))
            } else {
                max(sw / camW.coerceAtLeast(1f), sh / camH.coerceAtLeast(1f))
            }
            val stageVel = Offset(
                x = (handFrame.velocityPxPerSec.x / camW.coerceAtLeast(1f)) * (camW * scale),
                y = (handFrame.velocityPxPerSec.y / camH.coerceAtLeast(1f)) * (camH * scale)
            )
            lensController.updatePointer(
                position = stagePos,
                velocity = stageVel,
                isPressed = true
            )
        } else {
            lensController.onPointerUp()
        }
    }

    // Smoothly animate transition progress / effect mix according to selected trigger mode
    val targetProgress = when (triggerMode) {
        TransitionTriggerMode.AUTO_ON_HAND -> if (handFrame.isHandDetected) 1f else 0f
        TransitionTriggerMode.PINCH_TO_MORPH -> if (handFrame.isHandDetected) handFrame.pinchRatio else 0f
        TransitionTriggerMode.OPEN_PALM_BURST -> if (handFrame.isHandDetected) handFrame.openSpread else 0f
        TransitionTriggerMode.MANUAL_SCRUB -> manualProgress
    }
    val animatedProgress = remember { Animatable(0f) }
    LaunchedEffect(targetProgress, triggerMode) {
        when (triggerMode) {
            TransitionTriggerMode.MANUAL_SCRUB -> animatedProgress.snapTo(targetProgress)
            TransitionTriggerMode.AUTO_ON_HAND -> animatedProgress.animateTo(
                targetValue = targetProgress,
                animationSpec = tween(durationMillis = 360)
            )
            TransitionTriggerMode.PINCH_TO_MORPH,
            TransitionTriggerMode.OPEN_PALM_BURST -> animatedProgress.animateTo(
                targetValue = targetProgress,
                animationSpec = spring(dampingRatio = 0.78f, stiffness = 340f)
            )
        }
    }

    // Publish live telemetry up to ShaderEngineStudioScreen HUD
    LaunchedEffect(
        handFrame.isHandDetected,
        handFrame.pinchRatio,
        fieldMode,
        triggerMode,
        measuredFps,
        handTracker.statusText,
        cameraSampler.isExternalFeedActive
    ) {
        onTelemetryChange?.invoke(
            HandCameraTelemetry(
                isHandDetected = handFrame.isHandDetected,
                fieldMode = fieldMode,
                triggerMode = triggerMode,
                pinchRatio = handFrame.pinchRatio,
                fps = measuredFps,
                trackerStatus = handTracker.statusText,
                isLiveCamera = cameraSampler.isExternalFeedActive
            )
        )
    }

    val rimColor = when (fieldMode) {
        SelectedFieldMode.HAND_ONLY -> Color(0xFF22D3EE)
        SelectedFieldMode.BACKGROUND_ONLY -> Color(0xFFA855F7)
        SelectedFieldMode.PINCH_SPOTLIGHT -> Color(0xFF10B981)
        SelectedFieldMode.FULL_FRAME -> Color(0xFF38BDF8)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF050811))
            .onSizeChanged { stageSize = it }
    ) {
        // 1. Live GPU-composited Camera + Hand-Masked Shader Stage
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(camW, camH, stageSize, fitToStage) {
                    awaitEachGesture {
                        try {
                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull() ?: break
                                if (change.pressed) {
                                    val norm = mapStageToCameraNormalized(
                                        stagePos = change.position,
                                        camWidth = camW,
                                        camHeight = camH,
                                        stageWidth = size.width.toFloat(),
                                        stageHeight = size.height.toFloat(),
                                        fitMode = fitToStage
                                    )
                                    handTracker.setPointerOverride(norm, isPressed = true)
                                } else {
                                    handTracker.setPointerOverride(null, isPressed = false)
                                    break
                                }
                            }
                        } finally {
                            handTracker.setPointerOverride(null, isPressed = false)
                        }
                    }
                }
        ) {
            val frame = cameraSampler.currentFrame ?: return@Canvas
            val hand = handTracker.frameData
            val progress = animatedProgress.value.coerceIn(0f, 1f)
            val fw = frame.width.toFloat().coerceAtLeast(1f)
            val fh = frame.height.toFloat().coerceAtLeast(1f)

            if (isRuntimeShaderSupported) {
                val maskBitmap = maskRasterizer.rasterize(
                    hand = hand,
                    mode = fieldMode,
                    padding = maskPadding,
                    feather = maskFeather,
                    camWidth = fw,
                    camHeight = fh
                )

                // Pass 1: Aspect-fit / aspect-fill raw camera sampler
                rawCameraShader.setInputBitmap("camTex", frame)
                rawCameraShader.setFloatUniform("uResolution", size.width, size.height)
                rawCameraShader.setFloatUniform("uCamResolution", fw, fh)
                rawCameraShader.setFloatUniform("uFitMode", if (fitToStage) 1f else 0f)

                // Pass 2: Selected optical Lens over camera stream, driven by HandKinematics
                val lensShader = lensController.platformShader
                lensShader.setInputShader("content", rawCameraShader)
                val ptr = if (hand.isHandDetected) {
                    lensController.smoothPointer
                } else {
                    Offset(size.width * 0.5f, size.height * 0.5f)
                }
                val strength = if (hand.isHandDetected) {
                    lensController.pointerStrength.coerceAtLeast(0.45f)
                } else {
                    0f
                }
                lensController.uniformBuffer.apply {
                    vec2("uResolution", size.width, size.height)
                    vec2("resolution", size.width, size.height)
                    float("uTime", lensController.timeSeconds)
                    float("time", lensController.timeSeconds)
                    vec2("uTouch", ptr)
                    vec2("pointer", ptr)
                    vec2("uVelocity", lensController.pointerVelocity)
                    vec2("velocity", lensController.pointerVelocity)
                    float("uStrength", strength)
                    float("pointerStrength", strength)
                    vec2("uTilt", hand.tiltVec.x, hand.tiltVec.y)
                    float("uSpecularBoost", if (specularBoost) 2.5f else 1.0f)
                    bindCameraLensUniforms(selectedLens, lensP1, lensP2, lensP3)
                }

                // Pass 3: Optional Dual-Input AGSL Transition between Raw Camera (A) and Lens Camera (B)
                val activeTransitionShader = transitionShader
                val effectMix: Float
                if (activeTransitionShader != null) {
                    activeTransitionShader.setInputShader("imageA", rawCameraShader)
                    activeTransitionShader.setInputShader("imageB", lensShader)
                    activeTransitionShader.setFloatUniform("resolution", size.width, size.height)
                    activeTransitionShader.setFloatUniform("uResolution", size.width, size.height)
                    activeTransitionShader.setFloatUniform("progress", progress)
                    activeTransitionShader.setFloatUniform("uProgress", progress)
                    activeTransitionShader.setFloatUniform("time", lensController.timeSeconds)
                    activeTransitionShader.setFloatUniform("uTime", lensController.timeSeconds)

                    compositeShader.setInputShader("effectedCamera", activeTransitionShader)
                    effectMix = 1.0f
                } else {
                    compositeShader.setInputShader("effectedCamera", lensShader)
                    effectMix = progress
                }

                // Pass 4: Hand-Mask Composite (mix(rawCamera, effectedCamera, handMask))
                compositeShader.setInputShader("rawCamera", rawCameraShader)
                compositeShader.setInputBitmap("handMask", maskBitmap)
                compositeShader.setFloatUniform("uResolution", size.width, size.height)
                compositeShader.setFloatUniform("uCamResolution", fw, fh)
                compositeShader.setFloatUniform("uMaskResolution", maskBitmap.width.toFloat(), maskBitmap.height.toFloat())
                compositeShader.setFloatUniform("uInvertMask", 0f)
                compositeShader.setFloatUniform("uEffectMix", effectMix)
                compositeShader.setFloatUniform("uRimGlow", rimGlow)
                compositeShader.setFloatUniform("uRimColor", rimColor.red, rimColor.green, rimColor.blue, rimColor.alpha)
                compositeShader.setFloatUniform("uFitMode", if (fitToStage) 1f else 0f)

                val compositeBrush = compositeShader.toBrush()
                if (compositeBrush is ShaderBrush) {
                    drawRect(brush = compositeBrush)
                } else {
                    drawCameraCanvasFallback(
                        frame = frame,
                        hand = hand,
                        fieldMode = fieldMode,
                        maskPadding = maskPadding,
                        progress = progress,
                        rimGlow = rimGlow,
                        rimColor = rimColor,
                        fw = fw,
                        fh = fh,
                        fitMode = fitToStage
                    )
                }
            } else {
                drawCameraCanvasFallback(
                    frame = frame,
                    hand = hand,
                    fieldMode = fieldMode,
                    maskPadding = maskPadding,
                    progress = progress,
                    rimGlow = rimGlow,
                    rimColor = rimColor,
                    fw = fw,
                    fh = fh,
                    fitMode = fitToStage
                )
            }

            // 2. Optional 21-point Hand Skeleton Debug Overlay
            if (showSkeletonDebug && hand.isHandDetected && hand.landmarks.size >= 21) {
                val allHands = listOf(hand.landmarks) + hand.secondaryHands
                for (landmarks in allHands) {
                    if (landmarks.size < 21) continue
                    for ((a, b) in HAND_SKELETON_CONNECTIONS) {
                        val pA = mapCameraNormalizedToStage(
                            Offset(landmarks[a].x, landmarks[a].y),
                            fw, fh, size.width, size.height, fitMode = fitToStage
                        )
                        val pB = mapCameraNormalizedToStage(
                            Offset(landmarks[b].x, landmarks[b].y),
                            fw, fh, size.width, size.height, fitMode = fitToStage
                        )
                        drawLine(
                            color = Color(0xCC22D3EE),
                            start = pA,
                            end = pB,
                            strokeWidth = 2.5.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }
                    // Pinch bridge between thumb tip (#4) and index tip (#8)
                    val thumbPt = mapCameraNormalizedToStage(
                        Offset(landmarks[4].x, landmarks[4].y),
                        fw, fh, size.width, size.height, fitMode = fitToStage
                    )
                    val indexPt = mapCameraNormalizedToStage(
                        Offset(landmarks[8].x, landmarks[8].y),
                        fw, fh, size.width, size.height, fitMode = fitToStage
                    )
                    drawLine(
                        color = if (hand.pinchRatio > 0.65f) Color(0xFF10B981) else Color(0xFFF59E0B),
                        start = thumbPt,
                        end = indexPt,
                        strokeWidth = 2.dp.toPx()
                    )
                    for (idx in landmarks.indices) {
                        val pt = mapCameraNormalizedToStage(
                            Offset(landmarks[idx].x, landmarks[idx].y),
                            fw, fh, size.width, size.height, fitMode = fitToStage
                        )
                        val dotColor = when (idx) {
                            0 -> Color(0xFFF59E0B)
                            4, 8, 12, 16, 20 -> Color(0xFF34D399)
                            else -> Color(0xFFF43F5E)
                        }
                        drawCircle(dotColor, radius = 4.5.dp.toPx(), center = pt)
                    }
                }
                val palmStage = mapCameraNormalizedToStage(hand.palmCenter, fw, fh, size.width, size.height, fitMode = fitToStage)
                drawCircle(Color.White, radius = 6.dp.toPx(), center = palmStage, style = Stroke(width = 2.dp.toPx()))
            }
        }

        // 3. Top Floating Quick-Action Strip (Camera Facing, Skeleton Debug, Panel Toggle)
        Row(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            StageActionPill(
                label = if (cameraFacing == CameraFacing.FRONT) "FRONT CAM" else "BACK CAM",
                active = true,
                accent = Color(0xFF38BDF8),
                onClick = {
                    cameraFacing = if (cameraFacing == CameraFacing.FRONT) {
                        CameraFacing.BACK
                    } else {
                        CameraFacing.FRONT
                    }
                }
            )
            StageActionPill(
                label = if (fitToStage) "FIT" else "FILL",
                active = fitToStage,
                accent = Color(0xFF14B8A6),
                onClick = { fitToStage = !fitToStage }
            )
            StageActionPill(
                label = "SKELETON",
                active = showSkeletonDebug,
                accent = Color(0xFF10B981),
                onClick = { showSkeletonDebug = !showSkeletonDebug }
            )
            StageActionPill(
                label = if (showControlsPanel) "HIDE UI" else "CONTROLS",
                active = showControlsPanel,
                accent = Color(0xFFA855F7),
                onClick = { showControlsPanel = !showControlsPanel }
            )
        }

        // Top-Left Tracker Status Pill
        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(horizontal = 12.dp, vertical = 10.dp)
                .background(Color(0xB807090E), RoundedCornerShape(10.dp))
                .border(
                    1.dp,
                    if (handFrame.isHandDetected) Color(0xFF10B981) else Color(0xFFF59E0B),
                    RoundedCornerShape(10.dp)
                )
                .padding(horizontal = 10.dp, vertical = 5.dp)
        ) {
            val statusLabel = if (handFrame.isHandDetected) {
                "HAND LOCKED • ${(animatedProgress.value * 100).toInt()}%"
            } else {
                "SHOW HAND • ${handTracker.statusText}"
            }
            Text(
                text = statusLabel,
                color = if (handFrame.isHandDetected) Color(0xFF34D399) else Color(0xFFFBBF24),
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp
            )
        }

        // 4. Collapsible Camera Mask & Shader Controls Panel
        AnimatedVisibility(
            visible = showControlsPanel,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(12.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xEB0F172A), RoundedCornerShape(20.dp))
                    .border(1.dp, Color(0xFF334155), RoundedCornerShape(20.dp))
                    .padding(horizontal = 14.dp, vertical = 10.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Target Field Selector
                Text(
                    "TARGET FIELD MASK",
                    color = Color(0xFF38BDF8),
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SelectedFieldMode.entries.forEach { mode ->
                        FilterChip(
                            selected = fieldMode == mode,
                            onClick = { fieldMode = mode },
                            label = { Text(mode.label, fontFamily = FontFamily.Monospace, fontSize = 10.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Color(0xFF0284C7),
                                selectedLabelColor = Color.White,
                                containerColor = Color(0xFF1E293B),
                                labelColor = Color(0xFF94A3B8)
                            )
                        )
                    }
                }

                // Trigger Mode Selector
                Text(
                    "ACTIVATION TRIGGER",
                    color = Color(0xFF34D399),
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    TransitionTriggerMode.entries.forEach { mode ->
                        FilterChip(
                            selected = triggerMode == mode,
                            onClick = { triggerMode = mode },
                            label = { Text(mode.label, fontFamily = FontFamily.Monospace, fontSize = 10.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Color(0xFF059669),
                                selectedLabelColor = Color.White,
                                containerColor = Color(0xFF1E293B),
                                labelColor = Color(0xFF94A3B8)
                            )
                        )
                    }
                }

                // Lens Preset Selector
                Text(
                    "OPTICAL LENS PRESET",
                    color = Color(0xFFC084FC),
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    lensPresets.forEach { preset ->
                        FilterChip(
                            selected = selectedLens == preset,
                            onClick = {
                                selectedLens = preset
                                val defaults = defaultLensParams(preset)
                                lensP1 = defaults.first
                                lensP2 = defaults.second
                                lensP3 = defaults.third
                            },
                            label = {
                                Text(
                                    preset.title.removeSuffix(" [LENS]"),
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 10.sp
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Color(0xFF4F46E5),
                                selectedLabelColor = Color.White,
                                containerColor = Color(0xFF1E293B),
                                labelColor = Color(0xFF94A3B8)
                            )
                        )
                    }
                }

                // Transition Overlay Selector
                Text(
                    "TRANSITION OVERLAY",
                    color = Color(0xFFF59E0B),
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = selectedTransition == null,
                        onClick = { selectedTransition = null },
                        label = { Text("Direct Lens", fontFamily = FontFamily.Monospace, fontSize = 10.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Color(0xFFD97706),
                            selectedLabelColor = Color.White,
                            containerColor = Color(0xFF1E293B),
                            labelColor = Color(0xFF94A3B8)
                        )
                    )
                    featuredTransitions.forEach { preset ->
                        FilterChip(
                            selected = selectedTransition == preset,
                            onClick = { selectedTransition = preset },
                            label = { Text(preset.title, fontFamily = FontFamily.Monospace, fontSize = 10.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Color(0xFF7E22CE),
                                selectedLabelColor = Color.White,
                                containerColor = Color(0xFF1E293B),
                                labelColor = Color(0xFF94A3B8)
                            )
                        )
                    }
                }

                // Mask & Trigger Sliders
                if (triggerMode == TransitionTriggerMode.MANUAL_SCRUB) {
                    CameraSliderRow("Manual Morph", manualProgress, 0f..1f) { manualProgress = it }
                }
                CameraSliderRow("Mask Padding / Radius", maskPadding, -0.25f..0.75f) { maskPadding = it }
                CameraSliderRow("Mask Feathering", maskFeather, 0f..1f) { maskFeather = it }
                CameraSliderRow("Rim Silhouette Glow", rimGlow, 0f..1.2f) { rimGlow = it }

                // Optional Lens Uniform Tuning Toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (showLensTuning) "▾ Hide Lens Uniforms" else "▸ Tune ${selectedLens.title.removeSuffix(" [LENS]")} Uniforms",
                        color = Color(0xFF38BDF8),
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        modifier = Modifier
                            .clickable { showLensTuning = !showLensTuning }
                            .padding(vertical = 2.dp)
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("Boost", color = Color(0xFF94A3B8), fontFamily = FontFamily.Monospace, fontSize = 10.sp)
                        Switch(
                            checked = specularBoost,
                            onCheckedChange = { specularBoost = it },
                            colors = SwitchDefaults.colors(checkedThumbColor = Color(0xFF38BDF8))
                        )
                    }
                }

                AnimatedVisibility(visible = showLensTuning) {
                    val p1Max = when (selectedLens) {
                        StudioPreset.KALEIDOSCOPE_MIRROR -> 12f
                        StudioPreset.HALFTONE_PRINT -> 18f
                        StudioPreset.RETRO_BAYER_LCD -> 10f
                        StudioPreset.SOBEL_BLUEPRINT -> 4f
                        StudioPreset.NIGHT_VISION -> 3f
                        else -> 2.5f
                    }
                    val p2Max = when (selectedLens) {
                        StudioPreset.KALEIDOSCOPE_MIRROR -> 2f
                        else -> 1.5f
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        CameraSliderRow("Lens Param 1", lensP1, 0f..p1Max) { lensP1 = it }
                        CameraSliderRow("Lens Param 2", lensP2, 0f..p2Max) { lensP2 = it }
                        CameraSliderRow("Lens Param 3", lensP3, 0f..1.0f) { lensP3 = it }
                    }
                }
            }
        }
    }
}

@Composable
private fun StageActionPill(
    label: String,
    active: Boolean,
    accent: Color,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (active) accent.copy(alpha = 0.22f) else Color(0xB807090E))
            .border(1.dp, if (active) accent else Color(0xFF334155), RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 9.dp, vertical = 5.dp)
    ) {
        Text(
            text = label,
            color = if (active) Color.White else Color(0xFF94A3B8),
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 10.sp
        )
    }
}

@Composable
private fun CameraSliderRow(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, color = Color(0xFFE2E8F0), fontSize = 11.sp, fontFamily = FontFamily.Monospace)
            Text(
                text = ((value * 100).toInt() / 100f).toString(),
                color = Color(0xFF38BDF8),
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = Color(0xFF38BDF8),
                activeTrackColor = Color(0xFF0284C7)
            ),
            modifier = Modifier.height(24.dp)
        )
    }
}

private fun UniformBuffer.bindCameraLensUniforms(
    preset: StudioPreset,
    p1: Float,
    p2: Float,
    p3: Float
) {
    when (preset) {
        StudioPreset.FERROFLUID -> {
            float("dispersion", p1)
            float("warpIntensity", p2)
            float("surfaceTension", p3)
        }
        StudioPreset.PRISM_GLASS -> {
            float("refraction", p1)
            float("dispersion", p2)
            float("roughness", p3)
        }
        StudioPreset.SHOCKWAVE -> {
            float("amplitude", p1)
            float("frequency", p2)
            float("dispersion", p3)
        }
        StudioPreset.FROSTED_ACRYLIC -> {
            float("blurRadius", p1)
            float("noiseDither", p2)
            float("tintOpacity", p3)
        }
        StudioPreset.CYBERPUNK_HOLOGRAM -> {
            float("barrelWarp", p1)
            float("scanlineDark", p2)
            float("glitchRate", p3)
        }
        else -> {
            float("p1", p1)
            float("p2", p2)
            float("p3", p3)
        }
    }
}

private fun defaultLensParams(preset: StudioPreset): Triple<Float, Float, Float> = when (preset) {
    StudioPreset.FERROFLUID -> Triple(0.55f, 0.15f, 0.10f)
    StudioPreset.PRISM_GLASS -> Triple(0.45f, 0.50f, 0.20f)
    StudioPreset.SHOCKWAVE -> Triple(0.60f, 0.40f, 0.50f)
    StudioPreset.FROSTED_ACRYLIC -> Triple(0.50f, 0.35f, 0.60f)
    StudioPreset.CYBERPUNK_HOLOGRAM -> Triple(0.45f, 0.65f, 0.40f)
    StudioPreset.MAGNIFYING_DOME -> Triple(1.75f, 0.28f, 0.03f)
    StudioPreset.THERMAL_FLIR -> Triple(1.20f, 0.25f, 0.08f)
    StudioPreset.RAINY_WINDOW -> Triple(1.00f, 0.08f, 0.40f)
    StudioPreset.NIGHT_VISION -> Triple(1.80f, 0.15f, 0.60f)
    StudioPreset.LIQUID_GLASS_BEVEL -> Triple(1.15f, 0.30f, 0.55f)
    StudioPreset.SOBEL_BLUEPRINT -> Triple(1.60f, 0.0f, 0.70f)
    StudioPreset.ANAMORPHIC_CINEMA -> Triple(0.75f, 0.55f, 0.35f)
    StudioPreset.KALEIDOSCOPE_MIRROR -> Triple(6.0f, 0.5f, 0.12f)
    StudioPreset.HALFTONE_PRINT -> Triple(8.0f, 0.35f, 1.0f)
    StudioPreset.RETRO_BAYER_LCD -> Triple(4.0f, 0.0f, 0.28f)
    StudioPreset.UNDERWATER_SNELL -> Triple(0.85f, 0.65f, 0.35f)
    else -> Triple(0.55f, 0.15f, 0.10f)
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawCameraCanvasFallback(
    frame: androidx.compose.ui.graphics.ImageBitmap,
    hand: HandFrameData,
    fieldMode: SelectedFieldMode,
    maskPadding: Float,
    progress: Float,
    rimGlow: Float,
    rimColor: Color,
    fw: Float,
    fh: Float,
    fitMode: Boolean
) {
    val scale = if (fitMode) min(size.width / fw, size.height / fh) else max(size.width / fw, size.height / fh)
    val dstW = (fw * scale).roundToInt()
    val dstH = (fh * scale).roundToInt()
    val offX = ((size.width - dstW) * 0.5f).roundToInt()
    val offY = ((size.height - dstH) * 0.5f).roundToInt()

    drawImage(
        image = frame,
        dstOffset = IntOffset(offX, offY),
        dstSize = IntSize(dstW, dstH)
    )

    if (progress > 0.01f) {
        val clip = buildFallbackMaskPath(
            hand = hand,
            mode = fieldMode,
            padding = maskPadding,
            camW = fw,
            camH = fh,
            stageW = size.width,
            stageH = size.height,
            fitMode = fitMode
        )
        if (clip != null) {
            clipPath(clip) {
                drawRect(rimColor.copy(alpha = 0.28f * progress))
            }
            if (rimGlow > 0.05f) {
                drawPath(
                    path = clip,
                    color = rimColor.copy(alpha = (0.65f * rimGlow * progress).coerceIn(0f, 1f)),
                    style = Stroke(width = 3.dp.toPx())
                )
            }
        }
    }
}

private fun buildHandPolygonPath(
    landmarks: List<HandLandmarkPoint>,
    camW: Float,
    camH: Float,
    stageW: Float,
    stageH: Float,
    fitMode: Boolean
): Path {
    val hull = intArrayOf(0, 1, 2, 3, 4, 8, 12, 16, 20, 17)
    return Path().apply {
        for (i in hull.indices) {
            val pt = mapCameraNormalizedToStage(
                Offset(landmarks[hull[i]].x, landmarks[hull[i]].y),
                camW, camH, stageW, stageH, fitMode = fitMode
            )
            if (i == 0) moveTo(pt.x, pt.y) else lineTo(pt.x, pt.y)
        }
        close()
    }
}

private fun buildFallbackMaskPath(
    hand: HandFrameData,
    mode: SelectedFieldMode,
    padding: Float,
    camW: Float,
    camH: Float,
    stageW: Float,
    stageH: Float,
    fitMode: Boolean
): Path? {
    return when (mode) {
        SelectedFieldMode.FULL_FRAME -> Path().apply {
            addRect(Rect(0f, 0f, stageW, stageH))
        }
        SelectedFieldMode.PINCH_SPOTLIGHT -> {
            if (!hand.isHandDetected || hand.landmarks.size < 9) return null
            val thumb = hand.landmarks[4]
            val index = hand.landmarks[8]
            val center = mapCameraNormalizedToStage(
                Offset((thumb.x + index.x) * 0.5f, (thumb.y + index.y) * 0.5f),
                camW, camH, stageW, stageH, fitMode = fitMode
            )
            val cw = camW.coerceAtLeast(1f)
            val ch = camH.coerceAtLeast(1f)
            val minCam = min(cw, ch)
            val pinchDist = hypot((thumb.x - index.x) * (cw / minCam), (thumb.y - index.y) * (ch / minCam))
            val r = (0.11f + pinchDist * 0.90f + padding * 0.22f).coerceIn(0.06f, 0.85f) * min(stageW, stageH)
            Path().apply { addOval(Rect(center, r)) }
        }
        SelectedFieldMode.HAND_ONLY -> {
            if (!hand.isHandDetected || hand.landmarks.size < 21) return null
            val primary = buildHandPolygonPath(hand.landmarks, camW, camH, stageW, stageH, fitMode)
            if (hand.secondaryHands.isEmpty()) {
                primary
            } else {
                var combined = primary
                for (extraHand in hand.secondaryHands) {
                    if (extraHand.size >= 21) {
                        combined = Path.combine(
                            PathOperation.Union,
                            combined,
                            buildHandPolygonPath(extraHand, camW, camH, stageW, stageH, fitMode)
                        )
                    }
                }
                combined
            }
        }
        SelectedFieldMode.BACKGROUND_ONLY -> {
            val fullRect = Path().apply {
                addRect(Rect(0f, 0f, stageW, stageH))
            }
            if (!hand.isHandDetected || hand.landmarks.size < 21) {
                fullRect
            } else {
                val handPath = buildHandPolygonPath(hand.landmarks, camW, camH, stageW, stageH, fitMode)
                var result = Path.combine(PathOperation.Difference, fullRect, handPath)
                for (extraHand in hand.secondaryHands) {
                    if (extraHand.size >= 21) {
                        result = Path.combine(
                            PathOperation.Difference,
                            result,
                            buildHandPolygonPath(extraHand, camW, camH, stageW, stageH, fitMode)
                        )
                    }
                }
                result
            }
        }
    }
}
