package pro.jayeshseth.devcontrols.ui.visualfx

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ShaderBrush
import io.github.shaderengine.core.PlatformRuntimeShader
import io.github.shaderengine.presets.ChromaticFerrofluidPreset
import io.github.shaderengine.presets.TransitionPreset
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class HandCameraMaskTest {

    private fun buildTestHandLandmarks(
        centerX: Float = 0.50f,
        centerY: Float = 0.55f,
        pinched: Boolean = false
    ): List<HandLandmarkPoint> {
        val thumbTip = if (pinched) {
            HandLandmarkPoint(centerX - 0.045f, centerY - 0.16f)
        } else {
            HandLandmarkPoint(centerX - 0.16f, centerY - 0.06f)
        }
        val indexTip = if (pinched) {
            HandLandmarkPoint(centerX - 0.042f, centerY - 0.162f)
        } else {
            HandLandmarkPoint(centerX - 0.06f, centerY - 0.24f)
        }
        return listOf(
            HandLandmarkPoint(centerX, centerY + 0.14f),             // 0: wrist
            HandLandmarkPoint(centerX - 0.055f, centerY + 0.09f),    // 1: thumb CMC
            HandLandmarkPoint(centerX - 0.095f, centerY + 0.04f),    // 2: thumb MCP
            HandLandmarkPoint(centerX - 0.125f, centerY - 0.01f),    // 3: thumb IP
            thumbTip,                                                 // 4: thumb tip
            HandLandmarkPoint(centerX - 0.05f, centerY - 0.01f),     // 5: index MCP
            HandLandmarkPoint(centerX - 0.055f, centerY - 0.09f),    // 6: index PIP
            HandLandmarkPoint(centerX - 0.058f, centerY - 0.17f),    // 7: index DIP
            indexTip,                                                 // 8: index tip
            HandLandmarkPoint(centerX, centerY - 0.02f),             // 9: middle MCP
            HandLandmarkPoint(centerX, centerY - 0.12f),             // 10: middle PIP
            HandLandmarkPoint(centerX, centerY - 0.20f),             // 11: middle DIP
            HandLandmarkPoint(centerX, centerY - 0.27f),             // 12: middle tip
            HandLandmarkPoint(centerX + 0.045f, centerY - 0.01f),    // 13: ring MCP
            HandLandmarkPoint(centerX + 0.058f, centerY - 0.10f),    // 14: ring PIP
            HandLandmarkPoint(centerX + 0.068f, centerY - 0.17f),    // 15: ring DIP
            HandLandmarkPoint(centerX + 0.075f, centerY - 0.23f),    // 16: ring tip
            HandLandmarkPoint(centerX + 0.085f, centerY + 0.02f),    // 17: pinky MCP
            HandLandmarkPoint(centerX + 0.110f, centerY - 0.06f),    // 18: pinky PIP
            HandLandmarkPoint(centerX + 0.125f, centerY - 0.12f),    // 19: pinky DIP
            HandLandmarkPoint(centerX + 0.138f, centerY - 0.17f)     // 20: pinky tip
        )
    }

    private fun readMaskRedAt(bitmap: ImageBitmap, x: Int, y: Int): Float {
        val pixels = IntArray(bitmap.width * bitmap.height)
        bitmap.readPixels(pixels)
        val cx = x.coerceIn(0, bitmap.width - 1)
        val cy = y.coerceIn(0, bitmap.height - 1)
        return Color(pixels[cy * bitmap.width + cx]).red
    }

    @Test
    fun testHandMaskCompositeShaderCompilesOnSkia() {
        val camTex = ImageBitmap(32, 24)
        val maskTex = ImageBitmap(16, 12)

        val rawShader = PlatformRuntimeShader(CAMERA_ASPECT_FILL_SHADER).apply {
            setInputBitmap("camTex", camTex)
            setFloatUniform("uResolution", 320f, 240f)
            setFloatUniform("uCamResolution", 32f, 24f)
        }
        assertTrue(rawShader.toBrush() is ShaderBrush, "CAMERA_ASPECT_FILL_SHADER should compile to ShaderBrush")

        val lensShader = PlatformRuntimeShader(ChromaticFerrofluidPreset.SHADER).apply {
            setInputShader("content", rawShader)
            setFloatUniform("resolution", 320f, 240f)
            setFloatUniform("time", 1.0f)
            setFloatUniform("pointer", 160f, 120f)
            setFloatUniform("velocity", 20f, -10f)
            setFloatUniform("pointerStrength", 1.0f)
            setFloatUniform("dispersion", 0.55f)
            setFloatUniform("warpIntensity", 0.15f)
            setFloatUniform("surfaceTension", 0.10f)
            setFloatUniform("uSpecularBoost", 2.5f)
        }
        assertTrue(lensShader.toBrush() is ShaderBrush, "Ferrofluid lens shader should chain rawShader on Skia")

        val transitionShader = PlatformRuntimeShader(TransitionPreset.LIQUID_MELT.shaderCode).apply {
            setInputShader("imageA", rawShader)
            setInputShader("imageB", lensShader)
            setFloatUniform("resolution", 320f, 240f)
            setFloatUniform("progress", 0.5f)
            setFloatUniform("time", 1.0f)
        }
        assertTrue(transitionShader.toBrush() is ShaderBrush, "Liquid Melt transition should chain camera & lens shaders")

        val compositeShader = PlatformRuntimeShader(HAND_MASK_COMPOSITE_SHADER).apply {
            setInputShader("rawCamera", rawShader)
            setInputShader("effectedCamera", transitionShader)
            setInputBitmap("handMask", maskTex)
            setFloatUniform("uResolution", 320f, 240f)
            setFloatUniform("uCamResolution", 32f, 24f)
            setFloatUniform("uMaskResolution", 16f, 12f)
            setFloatUniform("uInvertMask", 0f)
            setFloatUniform("uEffectMix", 1.0f)
            setFloatUniform("uRimGlow", 0.55f)
            setFloatUniform("uRimColor", 0.13f, 0.83f, 0.93f, 1.0f)
        }
        assertTrue(compositeShader.toBrush() is ShaderBrush, "HAND_MASK_COMPOSITE_SHADER must compile to ShaderBrush")
    }

    @Test
    fun testHandKinematicsComputesPalmTiltPinchSpreadAndVelocity() {
        val empty = HandKinematics.compute(emptyList(), timestampNanos = 1_000_000L)
        assertFalse(empty.isHandDetected)

        val openLandmarks = buildTestHandLandmarks(centerX = 0.50f, centerY = 0.55f, pinched = false)
        val openFrame = HandKinematics.compute(
            landmarks = openLandmarks,
            previous = null,
            timestampNanos = 100_000_000L,
            viewportWidth = 640f,
            viewportHeight = 480f
        )
        assertTrue(openFrame.isHandDetected)
        assertTrue(abs(openFrame.palmCenter.x - 0.516f) < 0.03f, "Unexpected palmCenter.x: ${openFrame.palmCenter.x}")
        assertTrue(abs(openFrame.palmCenter.y - 0.574f) < 0.03f, "Unexpected palmCenter.y: ${openFrame.palmCenter.y}")
        // Upright hand: wrist #0 to middle MCP #9 points straight up (0, -1)
        assertTrue(openFrame.tiltVec.y < -0.9f, "Expected upward tiltVec.y, got ${openFrame.tiltVec.y}")
        assertTrue(openFrame.pinchRatio < 0.35f, "Open hand pinchRatio should be low, got ${openFrame.pinchRatio}")
        assertTrue(openFrame.openSpread > 0.5f, "Open hand spread should be high, got ${openFrame.openSpread}")

        val pinchedLandmarks = buildTestHandLandmarks(centerX = 0.50f, centerY = 0.55f, pinched = true)
        val pinchedFrame = HandKinematics.compute(
            landmarks = pinchedLandmarks,
            previous = null,
            timestampNanos = 150_000_000L
        )
        assertTrue(pinchedFrame.pinchRatio > 0.85f, "Pinched hand pinchRatio should be near 1.0, got ${pinchedFrame.pinchRatio}")

        val movedLandmarks = buildTestHandLandmarks(centerX = 0.70f, centerY = 0.55f, pinched = false)
        val movedFrame = HandKinematics.compute(
            landmarks = movedLandmarks,
            previous = openFrame,
            timestampNanos = 200_000_000L,
            viewportWidth = 640f,
            viewportHeight = 480f
        )
        assertTrue(movedFrame.velocityPxPerSec.x > 100f, "Expected positive X velocity, got ${movedFrame.velocityPxPerSec.x}")
    }

    @Test
    fun testHandMaskRasterizerModesAndBoundaries() {
        val rasterizer = HandMaskRasterizer(width = 160, height = 120)
        val openLandmarks = buildTestHandLandmarks(centerX = 0.50f, centerY = 0.55f, pinched = false)
        val hand = HandKinematics.compute(openLandmarks, timestampNanos = 10_000_000L)

        // 1. HAND_ONLY: inside palm/finger is ~1.0, corner outside hand is 0.0
        val handMask = rasterizer.rasterize(hand, SelectedFieldMode.HAND_ONLY, padding = 0.15f, feather = 0.45f)
        val palmX = (hand.palmCenter.x * 160).toInt()
        val palmY = (hand.palmCenter.y * 120).toInt()
        val middleTipX = (openLandmarks[12].x * 160).toInt()
        val middleTipY = (openLandmarks[12].y * 120).toInt()
        assertTrue(readMaskRedAt(handMask, palmX, palmY) > 0.85f, "Palm interior must be masked white")
        assertTrue(readMaskRedAt(handMask, middleTipX, middleTipY) > 0.80f, "Finger tip must be masked white")
        assertTrue(readMaskRedAt(handMask, 2, 2) <= 0.02f, "Corner outside hand must be 0 in HAND_ONLY")

        // 2. BACKGROUND_ONLY: inside hand is ~0.0, corner outside hand is ~1.0
        val bgMask = rasterizer.rasterize(hand, SelectedFieldMode.BACKGROUND_ONLY, padding = 0.15f, feather = 0.45f)
        assertTrue(readMaskRedAt(bgMask, palmX, palmY) < 0.15f, "Palm interior must be 0 in BACKGROUND_ONLY")
        assertTrue(readMaskRedAt(bgMask, 2, 2) > 0.95f, "Background corner must be 1 in BACKGROUND_ONLY")

        // 3. PINCH_SPOTLIGHT: thumb-index midpoint is white, corner is 0.0
        val spotMask = rasterizer.rasterize(hand, SelectedFieldMode.PINCH_SPOTLIGHT, padding = 0.15f, feather = 0.45f)
        val pinchMidX = (((openLandmarks[4].x + openLandmarks[8].x) * 0.5f) * 160).toInt()
        val pinchMidY = (((openLandmarks[4].y + openLandmarks[8].y) * 0.5f) * 120).toInt()
        assertTrue(readMaskRedAt(spotMask, pinchMidX, pinchMidY) > 0.85f, "Pinch midpoint must be illuminated")
        assertTrue(readMaskRedAt(spotMask, 2, 2) <= 0.02f, "Far corner must be 0 in PINCH_SPOTLIGHT")

        // 4. FULL_FRAME: everywhere is 1.0
        val fullMask = rasterizer.rasterize(hand, SelectedFieldMode.FULL_FRAME)
        assertTrue(readMaskRedAt(fullMask, palmX, palmY) > 0.95f)
        assertTrue(readMaskRedAt(fullMask, 2, 2) > 0.95f)

        // 5. Undetected hand in HAND_ONLY clears mask to 0
        val noHandMask = rasterizer.rasterize(HandFrameData(isHandDetected = false), SelectedFieldMode.HAND_ONLY)
        assertTrue(readMaskRedAt(noHandMask, palmX, palmY) <= 0.01f)
    }

    @Test
    fun testAspectFillCoordinateMappingRoundTrip() {
        val norm = Offset(0.37f, 0.62f)
        val stagePos = mapCameraNormalizedToStage(
            normPos = norm,
            camWidth = 480f,
            camHeight = 640f,
            stageWidth = 1080f,
            stageHeight = 1920f
        )
        val backToNorm = mapStageToCameraNormalized(
            stagePos = stagePos,
            camWidth = 480f,
            camHeight = 640f,
            stageWidth = 1080f,
            stageHeight = 1920f
        )
        assertTrue(abs(backToNorm.x - norm.x) < 0.005f, "X round-trip mismatch: ${backToNorm.x} vs ${norm.x}")
        assertTrue(abs(backToNorm.y - norm.y) < 0.005f, "Y round-trip mismatch: ${backToNorm.y} vs ${norm.y}")
    }
}
