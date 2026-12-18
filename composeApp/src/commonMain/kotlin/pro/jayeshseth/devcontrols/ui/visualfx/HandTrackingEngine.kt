package pro.jayeshseth.devcontrols.ui.visualfx

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.PaintingStyle
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * Spatial target region where the shader effect / transition is applied.
 */
enum class SelectedFieldMode(val label: String, val shortLabel: String) {
    HAND_ONLY("Hand Only", "HAND ONLY"),
    BACKGROUND_ONLY("Background Only", "BG ONLY"),
    PINCH_SPOTLIGHT("Pinch Spotlight", "SPOTLIGHT"),
    FULL_FRAME("Full Frame", "FULL FRAME")
}

/**
 * Controls how hand kinematics or user input drive transition progress and effect mix.
 */
enum class TransitionTriggerMode(val label: String) {
    AUTO_ON_HAND("Auto Detect"),
    PINCH_TO_MORPH("Pinch Morph"),
    OPEN_PALM_BURST("Open Palm"),
    MANUAL_SCRUB("Manual")
}

/**
 * Normalized 3D hand landmark point in [0..1] camera image coordinates.
 */
data class HandLandmarkPoint(
    val x: Float,
    val y: Float,
    val z: Float = 0f
)

/**
 * Snapshot of tracked hand landmarks and derived kinematic uniforms.
 */
data class HandFrameData(
    val landmarks: List<HandLandmarkPoint> = emptyList(),
    val palmCenter: Offset = Offset(0.5f, 0.5f),
    val velocityPxPerSec: Offset = Offset.Zero,
    val tiltVec: Offset = Offset.Zero,
    val pinchRatio: Float = 0f,
    val openSpread: Float = 0f,
    val isPeaceSign: Boolean = false,
    val isHandDetected: Boolean = false,
    val timestampNanos: Long = 0L,
    val secondaryHands: List<List<HandLandmarkPoint>> = emptyList()
)

/**
 * Standard 21-point MediaPipe hand skeleton connections.
 */
val HAND_SKELETON_CONNECTIONS: List<Pair<Int, Int>> = listOf(
    0 to 1, 1 to 2, 2 to 3, 3 to 4,         // thumb
    0 to 5, 5 to 6, 6 to 7, 7 to 8,         // index
    5 to 9, 9 to 10, 10 to 11, 11 to 12,    // middle
    9 to 13, 13 to 14, 14 to 15, 15 to 16,  // ring
    13 to 17, 17 to 18, 18 to 19, 19 to 20, // pinky
    0 to 17                                 // palm base
)

/**
 * Pure Kotlin kinematic analyzer deriving shader uniforms (`uTouch`, `uVelocity`, `uTilt`,
 * pinch proximity, and open-palm spread) from 21-point hand landmarks.
 */
object HandKinematics {
    private val PALM_INDICES = intArrayOf(0, 5, 9, 13, 17)
    private val FINGERTIP_INDICES = intArrayOf(4, 8, 12, 16, 20)

    fun compute(
        landmarks: List<HandLandmarkPoint>,
        previous: HandFrameData? = null,
        timestampNanos: Long = 0L,
        viewportWidth: Float = 640f,
        viewportHeight: Float = 480f,
        secondaryHands: List<List<HandLandmarkPoint>> = emptyList()
    ): HandFrameData {
        if (landmarks.size < 21) {
            return HandFrameData(
                isHandDetected = false,
                timestampNanos = timestampNanos
            )
        }

        // 1. Scale-normalized palm center (average of wrist #0 and MCP joints #5, #9, #13, #17)
        var px = 0f
        var py = 0f
        for (idx in PALM_INDICES) {
            px += landmarks[idx].x
            py += landmarks[idx].y
        }
        val rawPalm = Offset(px / PALM_INDICES.size, py / PALM_INDICES.size)
        val palmCenter = if (previous != null && previous.isHandDetected) {
            Offset(
                x = previous.palmCenter.x + (rawPalm.x - previous.palmCenter.x) * 0.6f,
                y = previous.palmCenter.y + (rawPalm.y - previous.palmCenter.y) * 0.6f
            )
        } else {
            rawPalm
        }

        // 2. Hand reference scale (wrist #0 to middle MCP #9)
        val wrist = landmarks[0]
        val midMcp = landmarks[9]
        val palmDx = midMcp.x - wrist.x
        val palmDy = midMcp.y - wrist.y
        val handScale = hypot(palmDx, palmDy).coerceAtLeast(0.04f)

        // 3. Palm orientation vector for uTilt
        val tiltVec = Offset(
            x = (palmDx / handScale).coerceIn(-1f, 1f),
            y = (palmDy / handScale).coerceIn(-1f, 1f)
        )

        // 4. Pinch proximity: 1.0 when thumb tip #4 touches index tip #8, 0.0 when wide open
        val thumbTip = landmarks[4]
        val indexTip = landmarks[8]
        val pinchDist = hypot(thumbTip.x - indexTip.x, thumbTip.y - indexTip.y)
        val normalizedPinch = pinchDist / handScale
        val pinchRatio = (1f - ((normalizedPinch - 0.22f) / 0.90f)).coerceIn(0f, 1f)

        // 5. Open-palm spread: average normalized distance of all 5 fingertips from palm center
        var tipDistSum = 0f
        for (idx in FINGERTIP_INDICES) {
            val tip = landmarks[idx]
            tipDistSum += hypot(tip.x - rawPalm.x, tip.y - rawPalm.y)
        }
        val avgTipDistNorm = (tipDistSum / FINGERTIP_INDICES.size) / handScale
        val openSpread = ((avgTipDistNorm - 0.65f) / 0.90f).coerceIn(0f, 1f)

        // 5b. 2-finger peace sign: index (#8) & middle (#12) extended, ring (#16) & pinky (#20) curled
        fun distFromWrist(idx: Int): Float = hypot(landmarks[idx].x - wrist.x, landmarks[idx].y - wrist.y)
        val indexExtended = distFromWrist(8) > distFromWrist(6) * 1.12f && distFromWrist(8) > handScale * 1.30f
        val middleExtended = distFromWrist(12) > distFromWrist(10) * 1.12f && distFromWrist(12) > handScale * 1.30f
        val ringCurled = distFromWrist(16) < distFromWrist(14) * 1.05f || distFromWrist(16) < handScale * 1.20f
        val pinkyCurled = distFromWrist(20) < distFromWrist(18) * 1.05f || distFromWrist(20) < handScale * 1.15f
        val isPeaceSign = indexExtended && middleExtended && ringCurled && pinkyCurled

        // 6. Smoothed velocity vector in viewport px/s
        val velocityPxPerSec = if (
            previous != null &&
            previous.isHandDetected &&
            timestampNanos > previous.timestampNanos
        ) {
            val dt = ((timestampNanos - previous.timestampNanos) / 1_000_000_000f).coerceIn(0.001f, 0.25f)
            val rawVx = (palmCenter.x - previous.palmCenter.x) * viewportWidth / dt
            val rawVy = (palmCenter.y - previous.palmCenter.y) * viewportHeight / dt
            Offset(
                x = previous.velocityPxPerSec.x + (rawVx - previous.velocityPxPerSec.x) * 0.45f,
                y = previous.velocityPxPerSec.y + (rawVy - previous.velocityPxPerSec.y) * 0.45f
            )
        } else {
            Offset.Zero
        }

        return HandFrameData(
            landmarks = landmarks,
            palmCenter = palmCenter,
            velocityPxPerSec = velocityPxPerSec,
            tiltVec = tiltVec,
            pinchRatio = pinchRatio,
            openSpread = openSpread,
            isPeaceSign = isPeaceSign,
            isHandDetected = true,
            timestampNanos = timestampNanos,
            secondaryHands = secondaryHands
        )
    }
}

/**
 * Zero-allocation reusable offscreen mask rasterizer generating smooth feathered hand silhouettes
 * (tapered bone capsules + filled palm hull), inverted background masks, pinch spotlights,
 * or full-frame masks across Android & Skia KMP targets.
 */
class HandMaskRasterizer(
    val width: Int = 160,
    val height: Int = 120
) {
    val maskBitmap: ImageBitmap = ImageBitmap(width, height)
    private val drawCanvas = Canvas(maskBitmap)
    private val fillPaint = Paint().apply {
        isAntiAlias = true
        style = PaintingStyle.Fill
    }
    private val strokePaint = Paint().apply {
        isAntiAlias = true
        style = PaintingStyle.Stroke
        strokeCap = StrokeCap.Round
        strokeJoin = StrokeJoin.Round
    }
    private val palmPath = Path()

    // Tapered finger bone segments: (startIdx, endIdx, widthMultiplier)
    private val boneSegments = arrayOf(
        // Thumb
        BoneDef(0, 1, 1.35f), BoneDef(1, 2, 1.15f), BoneDef(2, 3, 0.95f), BoneDef(3, 4, 0.80f),
        // Index
        BoneDef(0, 5, 1.15f), BoneDef(5, 6, 1.05f), BoneDef(6, 7, 0.88f), BoneDef(7, 8, 0.72f),
        // Middle
        BoneDef(0, 9, 1.15f), BoneDef(9, 10, 1.08f), BoneDef(10, 11, 0.90f), BoneDef(11, 12, 0.72f),
        // Ring
        BoneDef(0, 13, 1.10f), BoneDef(13, 14, 1.00f), BoneDef(14, 15, 0.84f), BoneDef(15, 16, 0.68f),
        // Pinky
        BoneDef(0, 17, 1.05f), BoneDef(17, 18, 0.92f), BoneDef(18, 19, 0.76f), BoneDef(19, 20, 0.62f)
    )

    private val palmHullIndices = intArrayOf(0, 1, 2, 5, 9, 13, 17)
    private val featherAlphas = floatArrayOf(0.16f, 0.36f, 0.62f, 0.86f, 1.0f)
    private val featherFractions = floatArrayOf(1.0f, 0.72f, 0.45f, 0.20f, 0.0f)

    private data class BoneDef(val a: Int, val b: Int, val taper: Float)

    fun rasterize(
        hand: HandFrameData,
        mode: SelectedFieldMode,
        padding: Float = 0.15f,
        feather: Float = 0.45f,
        camWidth: Float = width.toFloat(),
        camHeight: Float = height.toFloat()
    ): ImageBitmap {
        val w = width.toFloat()
        val h = height.toFloat()

        when (mode) {
            SelectedFieldMode.FULL_FRAME -> {
                fillPaint.color = Color.White
                drawCanvas.drawRect(0f, 0f, w, h, fillPaint)
                return maskBitmap
            }

            SelectedFieldMode.PINCH_SPOTLIGHT -> {
                fillPaint.color = Color.Black
                drawCanvas.drawRect(0f, 0f, w, h, fillPaint)
                if (!hand.isHandDetected || hand.landmarks.size < 9) {
                    return maskBitmap
                }
                val thumb = hand.landmarks[4]
                val index = hand.landmarks[8]
                val cx = ((thumb.x + index.x) * 0.5f).coerceIn(0f, 1f) * w
                val cy = ((thumb.y + index.y) * 0.5f).coerceIn(0f, 1f) * h
                val cw = camWidth.coerceAtLeast(1f)
                val ch = camHeight.coerceAtLeast(1f)
                val minCam = min(cw, ch)
                val pinchDist = hypot((thumb.x - index.x) * (cw / minCam), (thumb.y - index.y) * (ch / minCam))
                val radiusNorm = (0.11f + pinchDist * 0.90f + padding * 0.22f).coerceIn(0.06f, 0.85f)
                val outerRadiusX = radiusNorm * minCam * (w / cw)
                val outerRadiusY = radiusNorm * minCam * (h / ch)
                val clampedFeather = feather.coerceIn(0f, 1f)
                val coreRadiusX = outerRadiusX * (1f - clampedFeather * 0.65f)
                val coreRadiusY = outerRadiusY * (1f - clampedFeather * 0.65f)

                val steps = if (clampedFeather <= 0.01f) 1 else 10
                for (i in 0 until steps) {
                    val t = if (steps == 1) 1f else (i + 1).toFloat() / steps.toFloat()
                    val rx = max(outerRadiusX - (outerRadiusX - coreRadiusX) * t, 1f)
                    val ry = max(outerRadiusY - (outerRadiusY - coreRadiusY) * t, 1f)
                    val intensity = t * t * (3f - 2f * t)
                    fillPaint.color = Color(intensity, intensity, intensity, 1f)
                    drawCanvas.drawOval(
                        left = cx - rx,
                        top = cy - ry,
                        right = cx + rx,
                        bottom = cy + ry,
                        paint = fillPaint
                    )
                }
                return maskBitmap
            }

            SelectedFieldMode.HAND_ONLY,
            SelectedFieldMode.BACKGROUND_ONLY -> {
                val invert = mode == SelectedFieldMode.BACKGROUND_ONLY
                fillPaint.color = if (invert) Color.White else Color.Black
                drawCanvas.drawRect(0f, 0f, w, h, fillPaint)

                if (!hand.isHandDetected || hand.landmarks.size < 21) {
                    return maskBitmap
                }

                val clampedFeather = feather.coerceIn(0f, 1f)
                val passCount = if (clampedFeather <= 0.01f) 1 else featherAlphas.size
                val featherPx = clampedFeather * (min(w, h) * 0.09f)
                val padMultiplier = (1.0f + padding.coerceIn(-0.35f, 1.0f)).coerceAtLeast(0.45f)

                // Draw outer feather halo passes first, solid core pass last so adjacent fingers fuse cleanly
                for (pass in 0 until passCount) {
                    val intensity = if (passCount == 1) 1f else featherAlphas[pass]
                    val outVal = if (invert) 1f - intensity else intensity
                    val passColor = Color(outVal, outVal, outVal, 1f)
                    fillPaint.color = passColor
                    strokePaint.color = passColor
                    val extraHalo = if (passCount == 1) 0f else featherFractions[pass] * featherPx

                    drawHandSilhouette(hand.landmarks, w, h, padMultiplier, extraHalo)
                    for (extraHand in hand.secondaryHands) {
                        if (extraHand.size >= 21) {
                            drawHandSilhouette(extraHand, w, h, padMultiplier, extraHalo)
                        }
                    }
                }
                return maskBitmap
            }
        }
    }

    private fun drawHandSilhouette(
        landmarks: List<HandLandmarkPoint>,
        w: Float,
        h: Float,
        padMultiplier: Float,
        extraHaloPx: Float
    ) {
        val wrist = landmarks[0]
        val midMcp = landmarks[9]
        val handScalePx = hypot((midMcp.x - wrist.x) * w, (midMcp.y - wrist.y) * h)
            .coerceAtLeast(min(w, h) * 0.06f)
        val baseRadiusPx = (handScalePx * 0.16f * padMultiplier).coerceIn(2.5f, min(w, h) * 0.14f)

        // 1. Filled palm hull polygon + rounded border stroke
        palmPath.reset()
        for (i in palmHullIndices.indices) {
            val lm = landmarks[palmHullIndices[i]]
            val px = lm.x * w
            val py = lm.y * h
            if (i == 0) palmPath.moveTo(px, py) else palmPath.lineTo(px, py)
        }
        palmPath.close()
        drawCanvas.drawPath(palmPath, fillPaint)
        strokePaint.strokeWidth = (baseRadiusPx * 1.45f + extraHaloPx) * 2f
        drawCanvas.drawPath(palmPath, strokePaint)

        // 2. Tapered finger bone capsules
        for (bone in boneSegments) {
            val pA = landmarks[bone.a]
            val pB = landmarks[bone.b]
            val radius = baseRadiusPx * bone.taper + extraHaloPx
            strokePaint.strokeWidth = radius * 2f
            drawCanvas.drawLine(
                p1 = Offset(pA.x * w, pA.y * h),
                p2 = Offset(pB.x * w, pB.y * h),
                paint = strokePaint
            )
        }
    }
}

/**
 * Generates an animated 21-point synthetic hand (plus pointer override) for platforms
 * without on-device MediaPipe CameraX inference (Desktop, Web, iOS).
 */
internal object SyntheticHandGenerator {
    fun generateLandmarks(
        timeSeconds: Float,
        pointerNormalized: Offset? = null,
        isPointerPressed: Boolean = false
    ): List<HandLandmarkPoint> {
        val centerX = pointerNormalized?.x?.coerceIn(0.15f, 0.85f)
            ?: (0.50f + 0.16f * sin(timeSeconds * 1.05f))
        val centerY = pointerNormalized?.y?.coerceIn(0.20f, 0.85f)
            ?: (0.55f + 0.10f * cos(timeSeconds * 1.45f))

        val tiltAngle = 0.24f * sin(timeSeconds * 0.85f)
        val pinchAmount = if (isPointerPressed) {
            0.94f
        } else {
            (0.5f + 0.5f * sin(timeSeconds * 1.35f)).coerceIn(0f, 1f)
        }
        val spreadScale = 1.0f - pinchAmount * 0.38f

        val cosA = cos(tiltAngle)
        val sinA = sin(tiltAngle)
        fun pt(dx: Float, dy: Float, dz: Float = 0f): HandLandmarkPoint {
            val rx = dx * cosA - dy * sinA
            val ry = dx * sinA + dy * cosA
            return HandLandmarkPoint(
                x = (centerX + rx).coerceIn(0.02f, 0.98f),
                y = (centerY + ry).coerceIn(0.02f, 0.98f),
                z = dz
            )
        }

        // Pinch target between thumb tip and index tip
        val pinchTargetX = -0.045f
        val pinchTargetY = -0.175f

        val thumbTipX = (-0.135f * spreadScale) * (1f - pinchAmount) + pinchTargetX * pinchAmount
        val thumbTipY = (-0.065f) * (1f - pinchAmount) + pinchTargetY * pinchAmount
        val indexTipX = (-0.060f * spreadScale) * (1f - pinchAmount) + (pinchTargetX + 0.008f) * pinchAmount
        val indexTipY = (-0.235f + 0.04f * pinchAmount) * (1f - pinchAmount) + (pinchTargetY - 0.005f) * pinchAmount

        val list = ArrayList<HandLandmarkPoint>(21)
        // 0: wrist
        list.add(pt(0f, 0.14f, 0f))
        // 1..4: thumb
        list.add(pt(-0.055f, 0.095f, -0.01f))
        list.add(pt(-0.090f, 0.040f, -0.02f))
        list.add(pt((-0.115f + thumbTipX) * 0.5f, (-0.015f + thumbTipY) * 0.5f, -0.03f))
        list.add(pt(thumbTipX, thumbTipY, -0.04f))
        // 5..8: index
        list.add(pt(-0.052f, -0.010f, -0.01f))
        list.add(pt(-0.056f * spreadScale, -0.095f, -0.02f))
        list.add(pt((-0.058f * spreadScale + indexTipX) * 0.5f, (-0.165f + indexTipY) * 0.5f, -0.03f))
        list.add(pt(indexTipX, indexTipY, -0.04f))
        // 9..12: middle
        list.add(pt(-0.005f, -0.022f, 0f))
        list.add(pt(-0.004f * spreadScale, -0.120f + 0.035f * pinchAmount, -0.01f))
        list.add(pt(-0.002f * spreadScale, -0.195f + 0.065f * pinchAmount, -0.02f))
        list.add(pt(0.000f * spreadScale, -0.258f + 0.095f * pinchAmount, -0.03f))
        // 13..16: ring
        list.add(pt(0.042f, -0.008f, 0.01f))
        list.add(pt(0.054f * spreadScale, -0.102f + 0.040f * pinchAmount, 0f))
        list.add(pt(0.062f * spreadScale, -0.172f + 0.075f * pinchAmount, -0.01f))
        list.add(pt(0.068f * spreadScale, -0.228f + 0.110f * pinchAmount, -0.02f))
        // 17..20: pinky
        list.add(pt(0.084f, 0.020f, 0.02f))
        list.add(pt(0.106f * spreadScale, -0.058f + 0.038f * pinchAmount, 0.01f))
        list.add(pt(0.118f * spreadScale, -0.112f + 0.068f * pinchAmount, 0f))
        list.add(pt(0.128f * spreadScale, -0.158f + 0.095f * pinchAmount, -0.01f))

        return list
    }
}

/**
 * Common controller contract for on-device or synthetic hand tracking engines.
 */
@Stable
interface HandTrackerController {
    val frameData: HandFrameData
    val isModelLoaded: Boolean
    val statusText: String
    fun processFrame(bitmap: ImageBitmap)
    fun setPointerOverride(normalizedPos: Offset?, isPressed: Boolean)
}

expect class PlatformHandTracker() : HandTrackerController {
    override val frameData: HandFrameData
    override val isModelLoaded: Boolean
    override val statusText: String
    override fun processFrame(bitmap: ImageBitmap)
    override fun setPointerOverride(normalizedPos: Offset?, isPressed: Boolean)
}

@Composable
expect fun rememberPlatformHandTracker(enabled: Boolean): HandTrackerController
