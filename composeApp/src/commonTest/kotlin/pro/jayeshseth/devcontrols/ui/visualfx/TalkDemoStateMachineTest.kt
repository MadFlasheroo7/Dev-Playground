package pro.jayeshseth.devcontrols.ui.visualfx

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ShaderBrush
import io.github.shaderengine.core.PlatformRuntimeShader
import io.github.shaderengine.presets.ChromaticFerrofluidPreset
import io.github.shaderengine.presets.CyberpunkHologramPreset
import io.github.shaderengine.presets.LiquidGlassBevelPreset
import io.github.shaderengine.presets.RetroBayerLcdPreset
import io.github.shaderengine.presets.TransitionPreset
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class TalkDemoStateMachineTest {

    @Test
    fun testSunglassesHysteresisEnterExitAndDeadband() {
        val hysteresis = SunglassesHysteresis(enterFrames = 3, exitFrames = 4, lostFaceGraceFrames = 10)
        assertFalse(hysteresis.isWearingSunglasses)

        // Bare eyes under indoor shadow (ratio ~0.57) must not false-trigger
        repeat(5) {
            assertFalse(hysteresis.update(faceDetected = true, eyeLuma = 0.34f, skinLuma = 0.60f, eyeContrast = 0.15f))
        }

        // Single dark frame should not trigger
        assertFalse(hysteresis.update(faceDetected = true, eyeLuma = 0.15f, skinLuma = 0.65f, eyeContrast = 0.04f))
        // Interrupted by bare frame -> streak resets
        assertFalse(hysteresis.update(faceDetected = true, eyeLuma = 0.34f, skinLuma = 0.60f, eyeContrast = 0.15f))

        // 3 consecutive dark eye-ROI frames -> enters sunglasses state
        assertFalse(hysteresis.update(faceDetected = true, eyeLuma = 0.18f, skinLuma = 0.65f, eyeContrast = 0.05f))
        assertFalse(hysteresis.update(faceDetected = true, eyeLuma = 0.18f, skinLuma = 0.65f, eyeContrast = 0.05f))
        assertTrue(hysteresis.update(faceDetected = true, eyeLuma = 0.18f, skinLuma = 0.65f, eyeContrast = 0.05f))

        // Borderline ratio 0.53 stays locked via hysteresis deadband
        repeat(5) {
            assertTrue(hysteresis.update(faceDetected = true, eyeLuma = 0.32f, skinLuma = 0.60f, eyeContrast = 0.08f))
        }

        // 4 consecutive bare-eye frames -> exits sunglasses state cleanly
        assertTrue(hysteresis.update(faceDetected = true, eyeLuma = 0.38f, skinLuma = 0.60f, eyeContrast = 0.16f))
        assertTrue(hysteresis.update(faceDetected = true, eyeLuma = 0.38f, skinLuma = 0.60f, eyeContrast = 0.16f))
        assertTrue(hysteresis.update(faceDetected = true, eyeLuma = 0.38f, skinLuma = 0.60f, eyeContrast = 0.16f))
        assertFalse(hysteresis.update(faceDetected = true, eyeLuma = 0.38f, skinLuma = 0.60f, eyeContrast = 0.16f))
    }

    @Test
    fun testSunglassesDarkRoomAndLostFaceGrace() {
        val hysteresis = SunglassesHysteresis(enterFrames = 3, exitFrames = 4, lostFaceGraceFrames = 5)
        // Pitch dark room should not false-trigger
        repeat(5) {
            assertFalse(hysteresis.update(faceDetected = true, eyeLuma = 0.02f, skinLuma = 0.04f, eyeContrast = 0.01f))
        }

        // Enter sunglasses
        repeat(3) {
            hysteresis.update(faceDetected = true, eyeLuma = 0.12f, skinLuma = 0.60f, eyeContrast = 0.04f)
        }
        assertTrue(hysteresis.isWearingSunglasses)

        // Hold across brief face loss (< 5 frames)
        repeat(4) {
            assertTrue(hysteresis.update(faceDetected = false, eyeLuma = 0f, skinLuma = 0f, eyeContrast = 0f))
        }
        // Reset on 5th missing frame
        assertFalse(hysteresis.update(faceDetected = false, eyeLuma = 0f, skinLuma = 0f, eyeContrast = 0f))
    }

    @Test
    fun testTalkScriptFlowFaceDelayHandCycleAndPeaceGlitchLatch() {
        val sm = TalkDemoStateMachine(faceDelayMs = 1000L, peaceConsecutiveFramesRequired = 3)
        assertEquals(TalkEffectState.RAW, sm.activeEffect)

        // 1. Face detected at t=100ms -> still RAW until 1000ms has elapsed
        assertEquals(
            TalkEffectState.RAW,
            sm.update(isFaceDetected = true, isHandDetected = false, openSpread = 0f, nowMs = 100L)
        )
        assertEquals(
            TalkEffectState.RAW,
            sm.update(isFaceDetected = true, isHandDetected = false, openSpread = 0f, nowMs = 950L)
        )
        // At t=1100ms (1000ms elapsed) -> Retro Bayer LCD
        assertEquals(
            TalkEffectState.RETRO_BAYER_LCD,
            sm.update(isFaceDetected = true, isHandDetected = false, openSpread = 0f, nowMs = 1100L)
        )

        // 2. Show open hand -> Hand takes priority (Ferrofluid)
        assertEquals(
            TalkEffectState.FERROFLUID,
            sm.update(isFaceDetected = true, isHandDetected = true, openSpread = 0.75f, nowMs = 1200L, handTimestampNanos = 10L)
        )

        // 3. 1st closed fist -> Liquid Glass
        sm.update(isFaceDetected = true, isHandDetected = true, openSpread = 0.18f, nowMs = 1233L, handTimestampNanos = 20L)
        assertEquals(
            TalkEffectState.LIQUID_GLASS_BEVEL,
            sm.update(isFaceDetected = true, isHandDetected = true, openSpread = 0.18f, nowMs = 1266L, handTimestampNanos = 30L)
        )

        // Re-arm after cooldown
        sm.update(isFaceDetected = true, isHandDetected = true, openSpread = 0.72f, nowMs = 2200L, handTimestampNanos = 40L)
        assertTrue(sm.isFistArmed)

        // 4. 2nd closed fist -> MAD Particle Text (latched until reset or peace sign)
        sm.update(isFaceDetected = true, isHandDetected = true, openSpread = 0.18f, nowMs = 2233L, handTimestampNanos = 50L)
        assertEquals(
            TalkEffectState.PARTICLE_TEXT,
            sm.update(isFaceDetected = true, isHandDetected = true, openSpread = 0.18f, nowMs = 2266L, handTimestampNanos = 60L)
        )
        assertTrue(sm.isParticleLatched)

        // Lowering hand does NOT revert to Bayer, and another fist does NOT switch back to Ferrofluid
        assertEquals(
            TalkEffectState.PARTICLE_TEXT,
            sm.update(isFaceDetected = true, isHandDetected = false, openSpread = 0f, nowMs = 2300L)
        )
        sm.update(isFaceDetected = true, isHandDetected = true, openSpread = 0.72f, nowMs = 3200L, handTimestampNanos = 62L)
        sm.update(isFaceDetected = true, isHandDetected = true, openSpread = 0.18f, nowMs = 3233L, handTimestampNanos = 64L)
        assertEquals(
            TalkEffectState.PARTICLE_TEXT,
            sm.update(isFaceDetected = true, isHandDetected = true, openSpread = 0.18f, nowMs = 3266L, handTimestampNanos = 66L)
        )

        // 5. Peace sign for 3 distinct frames -> Latched Glitch
        assertEquals(
            TalkEffectState.PARTICLE_TEXT,
            sm.update(isFaceDetected = true, isHandDetected = true, openSpread = 0.45f, isPeaceSign = true, nowMs = 2400L, handTimestampNanos = 70L)
        )
        assertEquals(
            TalkEffectState.PARTICLE_TEXT,
            sm.update(isFaceDetected = true, isHandDetected = true, openSpread = 0.45f, isPeaceSign = true, nowMs = 2433L, handTimestampNanos = 80L)
        )
        assertEquals(
            TalkEffectState.GLITCH,
            sm.update(isFaceDetected = true, isHandDetected = true, openSpread = 0.45f, isPeaceSign = true, nowMs = 2466L, handTimestampNanos = 90L)
        )
        assertTrue(sm.isGlitchLatched)

        // 6. Lowering hand & hiding face keeps Glitch latched until reset()
        assertEquals(
            TalkEffectState.GLITCH,
            sm.update(isFaceDetected = false, isHandDetected = false, openSpread = 0f, isPeaceSign = false, nowMs = 4000L)
        )
        sm.reset()
        assertFalse(sm.isGlitchLatched)
        assertEquals(
            TalkEffectState.RAW,
            sm.update(isFaceDetected = false, isHandDetected = false, openSpread = 0f, nowMs = 4100L)
        )
    }

    @Test
    fun testClosedFistToggleWithRearmAndCooldown() {
        val sm = TalkDemoStateMachine(
            fistConsecutiveFramesRequired = 2,
            fistCloseThreshold = 0.25f,
            fistRearmOpenThreshold = 0.55f,
            fistCooldownMs = 800L
        )

        // Show open hand -> Ferrofluid & armed
        assertEquals(TalkEffectState.FERROFLUID, sm.update(isHandDetected = true, openSpread = 0.72f, nowMs = 1000L, handTimestampNanos = 1L))
        assertTrue(sm.isFistArmed)

        // 1st closed-fist frame -> still Ferrofluid
        assertEquals(TalkEffectState.FERROFLUID, sm.update(isHandDetected = true, openSpread = 0.18f, nowMs = 1033L, handTimestampNanos = 2L))
        // 2nd consecutive closed-fist frame -> toggles to Liquid Glass Bevel
        assertEquals(TalkEffectState.LIQUID_GLASS_BEVEL, sm.update(isHandDetected = true, openSpread = 0.18f, nowMs = 1066L, handTimestampNanos = 3L))
        assertFalse(sm.isFistArmed)

        // Holding fist closed does not re-toggle
        repeat(5) { idx ->
            assertEquals(
                TalkEffectState.LIQUID_GLASS_BEVEL,
                sm.update(isHandDetected = true, openSpread = 0.15f, nowMs = 1100L + idx * 33L, handTimestampNanos = 4L + idx)
            )
        }

        // Opening hand before 800ms cooldown does not arm yet
        assertEquals(TalkEffectState.LIQUID_GLASS_BEVEL, sm.update(isHandDetected = true, openSpread = 0.70f, nowMs = 1500L, handTimestampNanos = 20L))
        assertFalse(sm.isFistArmed)

        // Opening hand after 800ms cooldown re-arms
        assertEquals(TalkEffectState.LIQUID_GLASS_BEVEL, sm.update(isHandDetected = true, openSpread = 0.70f, nowMs = 1900L, handTimestampNanos = 21L))
        assertTrue(sm.isFistArmed)

        // Closing fist for 2 frames cycles to Particle Text
        assertEquals(TalkEffectState.LIQUID_GLASS_BEVEL, sm.update(isHandDetected = true, openSpread = 0.20f, nowMs = 1933L, handTimestampNanos = 22L))
        assertEquals(TalkEffectState.PARTICLE_TEXT, sm.update(isHandDetected = true, openSpread = 0.19f, nowMs = 1966L, handTimestampNanos = 23L))
    }

    @Test
    fun testDuplicateHandTimestampNanosDoesNotDoubleCountFistFrames() {
        val sm = TalkDemoStateMachine(
            fistConsecutiveFramesRequired = 2,
            fistCloseThreshold = 0.25f,
            fistRearmOpenThreshold = 0.55f,
            fistCooldownMs = 800L
        )

        // Open hand frame 1 (ts = 1000) -> Ferrofluid & armed
        assertEquals(
            TalkEffectState.FERROFLUID,
            sm.update(isHandDetected = true, openSpread = 0.72f, nowMs = 1000L, handTimestampNanos = 1_000_000L)
        )
        assertTrue(sm.isFistArmed)

        // Single closed-fist camera frame (ts = 2000) polled 4 times at display refresh rate -> must NOT toggle
        repeat(4) { idx ->
            assertEquals(
                TalkEffectState.FERROFLUID,
                sm.update(
                    isHandDetected = true,
                    openSpread = 0.15f,
                    nowMs = 1033L + idx * 8L,
                    handTimestampNanos = 2_000_000L
                )
            )
        }

        // Second distinct closed-fist camera frame (ts = 3000) -> toggles to Liquid Glass Bevel
        assertEquals(
            TalkEffectState.LIQUID_GLASS_BEVEL,
            sm.update(isHandDetected = true, openSpread = 0.15f, nowMs = 1066L, handTimestampNanos = 3_000_000L)
        )
        assertFalse(sm.isFistArmed)
    }

    @Test
    fun testHandKinematicsDetectsPeaceSign() {
        val landmarks = MutableList(21) { HandLandmarkPoint(0.5f, 0.5f) }
        landmarks[0] = HandLandmarkPoint(0.50f, 0.80f) // wrist (handScale = 0.22)
        landmarks[5] = HandLandmarkPoint(0.45f, 0.60f)
        landmarks[6] = HandLandmarkPoint(0.44f, 0.48f)
        landmarks[8] = HandLandmarkPoint(0.40f, 0.34f) // index extended
        landmarks[9] = HandLandmarkPoint(0.50f, 0.58f)
        landmarks[10] = HandLandmarkPoint(0.51f, 0.46f)
        landmarks[12] = HandLandmarkPoint(0.55f, 0.33f) // middle extended
        landmarks[13] = HandLandmarkPoint(0.55f, 0.60f)
        landmarks[14] = HandLandmarkPoint(0.56f, 0.55f)
        landmarks[16] = HandLandmarkPoint(0.56f, 0.68f) // ring curled
        landmarks[17] = HandLandmarkPoint(0.60f, 0.63f)
        landmarks[18] = HandLandmarkPoint(0.61f, 0.58f)
        landmarks[20] = HandLandmarkPoint(0.60f, 0.70f) // pinky curled

        val frame = HandKinematics.compute(landmarks, timestampNanos = 1_000_000L)
        assertTrue(frame.isPeaceSign, "Expected peace sign to be detected")
    }

    @Test
    fun testTalkDemoShadersAndWaxLavaLampDualLayerCompileOnSkia() {
        val camTex = ImageBitmap(32, 24)
        val rawShader = PlatformRuntimeShader(CAMERA_ASPECT_FILL_SHADER).apply {
            setInputBitmap("camTex", camTex)
            setFloatUniform("uResolution", 320f, 568f)
            setFloatUniform("uCamResolution", 32f, 24f)
            setFloatUniform("uFitMode", 0f)
        }
        assertTrue(rawShader.toBrush() is ShaderBrush)

        val bayerShader = PlatformRuntimeShader(RetroBayerLcdPreset.SHADER).apply {
            setInputShader("content", rawShader)
            setFloatUniform("resolution", 320f, 568f)
            setFloatUniform("time", 1.2f)
            setFloatUniform("pointer", 160f, 284f)
            setFloatUniform("p1", 4.0f)
            setFloatUniform("p2", 0.0f)
            setFloatUniform("p3", 0.28f)
        }
        assertTrue(bayerShader.toBrush() is ShaderBrush)

        val ferroShader = PlatformRuntimeShader(ChromaticFerrofluidPreset.SHADER).apply {
            setInputShader("content", rawShader)
            setFloatUniform("resolution", 320f, 568f)
            setFloatUniform("time", 1.2f)
            setFloatUniform("pointer", 160f, 284f)
            setFloatUniform("velocity", 12f, -8f)
            setFloatUniform("pointerStrength", 0.9f)
            setFloatUniform("dispersion", 0.55f)
            setFloatUniform("warpIntensity", 0.15f)
            setFloatUniform("surfaceTension", 0.10f)
            setFloatUniform("uSpecularBoost", 2.5f)
        }
        assertTrue(ferroShader.toBrush() is ShaderBrush)

        val liquidGlassShader = PlatformRuntimeShader(LiquidGlassBevelPreset.SHADER).apply {
            setInputShader("content", rawShader)
            setFloatUniform("resolution", 320f, 568f)
            setFloatUniform("time", 1.2f)
            setFloatUniform("pointer", 160f, 284f)
            setFloatUniform("uTilt", 0.1f, -0.2f)
            setFloatUniform("uSpecularBoost", 2.5f)
            setFloatUniform("p1", 1.15f)
            setFloatUniform("p2", 0.30f)
            setFloatUniform("p3", 0.55f)
        }
        assertTrue(liquidGlassShader.toBrush() is ShaderBrush)

        val particleTex = ImageBitmap(16, 16)
        val particleShader = PlatformRuntimeShader(PARTICLE_TEXT_OVERLAY_SHADER).apply {
            setInputShader("content", rawShader)
            setInputBitmap("particleTex", particleTex)
            setFloatUniform("resolution", 320f, 568f)
            setFloatUniform("particleRes", 16f, 16f)
        }
        assertTrue(particleShader.toBrush() is ShaderBrush)

        val glitchShader = PlatformRuntimeShader(CyberpunkHologramPreset.SHADER).apply {
            setInputShader("content", rawShader)
            setFloatUniform("resolution", 320f, 568f)
            setFloatUniform("time", 1.2f)
            setFloatUniform("pointer", 160f, 284f)
            setFloatUniform("pointerStrength", 0.9f)
            setFloatUniform("barrelWarp", 0.25f)
            setFloatUniform("scanlineDark", 0.55f)
            setFloatUniform("glitchRate", 0.90f)
            setFloatUniform("uSpecularBoost", 2.0f)
        }
        assertTrue(glitchShader.toBrush() is ShaderBrush)

        val waxTransition = PlatformRuntimeShader(TransitionPreset.WAX_LAVA_LAMP.shaderCode).apply {
            setInputShader("imageA", ferroShader)
            setInputShader("imageB", glitchShader)
            setFloatUniform("resolution", 320f, 568f)
            setFloatUniform("progress", 0.45f)
            setFloatUniform("time", 1.2f)
        }
        assertTrue(waxTransition.toBrush() is ShaderBrush)
    }
}
