package pro.jayeshseth.devcontrols.ui.visualfx

/**
 * Active visual state for the Talk Demo stage.
 */
enum class TalkEffectState(val label: String) {
    RAW("RAW"),
    RETRO_BAYER_LCD("RETRO BAYER"),
    FERROFLUID("FERROFLUID"),
    LIQUID_GLASS_BEVEL("LIQUID GLASS"),
    PARTICLE_TEXT("MAD PARTICLES"),
    GLITCH("GLITCH")
}

/**
 * Pure Kotlin luminance/contrast classifier for detecting dark/tinted sunglasses
 * by comparing eye-ROI brightness against cheek/forehead skin brightness.
 */
object SunglassesClassifier {
    fun classifySample(
        eyeLuma: Float,
        skinLuma: Float,
        eyeContrast: Float,
        currentlyWearing: Boolean
    ): Boolean {
        // Avoid false positives in pitch darkness / covered camera
        if (skinLuma < 0.08f) return currentlyWearing

        val safeSkin = skinLuma.coerceAtLeast(0.08f)
        val ratio = eyeLuma / safeSkin
        val lumaDrop = skinLuma - eyeLuma

        return if (!currentlyWearing) {
            eyeLuma < 0.28f && (ratio < 0.44f || (lumaDrop > 0.22f && ratio < 0.52f && eyeContrast < 0.11f))
        } else {
            // Hysteresis deadband to prevent flicker once sunglasses are locked
            ratio <= 0.56f && eyeLuma <= 0.34f
        }
    }
}

/**
 * Multi-frame hysteresis filter for sunglasses detection.
 */
class SunglassesHysteresis(
    private val enterFrames: Int = 3,
    private val exitFrames: Int = 4,
    private val lostFaceGraceFrames: Int = 10
) {
    var isWearingSunglasses: Boolean = false
        private set

    private var positiveStreak: Int = 0
    private var negativeStreak: Int = 0
    private var missingFaceStreak: Int = 0

    fun update(
        faceDetected: Boolean,
        eyeLuma: Float,
        skinLuma: Float,
        eyeContrast: Float
    ): Boolean {
        if (!faceDetected) {
            positiveStreak = 0
            negativeStreak = 0
            missingFaceStreak++
            if (missingFaceStreak >= lostFaceGraceFrames) {
                isWearingSunglasses = false
            }
            return isWearingSunglasses
        }

        missingFaceStreak = 0
        val rawPositive = SunglassesClassifier.classifySample(
            eyeLuma = eyeLuma,
            skinLuma = skinLuma,
            eyeContrast = eyeContrast,
            currentlyWearing = isWearingSunglasses
        )

        if (rawPositive) {
            positiveStreak++
            negativeStreak = 0
            if (!isWearingSunglasses && positiveStreak >= enterFrames) {
                isWearingSunglasses = true
            }
        } else {
            negativeStreak++
            positiveStreak = 0
            if (isWearingSunglasses && negativeStreak >= exitFrames) {
                isWearingSunglasses = false
            }
        }
        return isWearingSunglasses
    }

    fun reset() {
        isWearingSunglasses = false
        positiveStreak = 0
        negativeStreak = 0
        missingFaceStreak = 0
    }
}

/**
 * Deterministic state machine for the Talk Demo script:
 * - Face detection triggers [TalkEffectState.RETRO_BAYER_LCD] after [faceDelayMs] (1s).
 * - Hand detection takes priority over face/Bayer.
 * - Showing a hand activates [TalkEffectState.FERROFLUID].
 * - Closing the hand into a fist (`openSpread < 0.25f` for `>= 2` distinct hand frames,
 *   re-arming only when `openSpread > 0.55f` + cooldown) cycles:
 *   `FERROFLUID -> LIQUID_GLASS_BEVEL -> PARTICLE_TEXT ("MAD") -> FERROFLUID`.
 * - Holding a 2-finger peace sign (`isPeaceSign` for `>= 3` distinct hand frames) latches
 *   [TalkEffectState.GLITCH] on the whole screen until [reset] is called.
 */
class TalkDemoStateMachine(
    private val faceDelayMs: Long = 1000L,
    private val faceLostGraceMs: Long = 450L,
    private val fistConsecutiveFramesRequired: Int = 2,
    private val fistCloseThreshold: Float = 0.25f,
    private val fistRearmOpenThreshold: Float = 0.55f,
    private val fistCooldownMs: Long = 800L,
    private val peaceConsecutiveFramesRequired: Int = 3
) {
    var activeEffect: TalkEffectState = TalkEffectState.RAW
        private set

    var handEffect: TalkEffectState = TalkEffectState.FERROFLUID
        private set

    var isFistArmed: Boolean = false
        private set

    var isGlitchLatched: Boolean = false
        private set

    var isParticleLatched: Boolean = false
        private set

    private var faceFirstSeenMs: Long? = null
    private var lastFaceSeenMs: Long = Long.MIN_VALUE / 2
    private var isFaceEffectActive: Boolean = false

    private var wasHandDetected: Boolean = false
    private var consecutiveFistFrames: Int = 0
    private var consecutivePeaceFrames: Int = 0
    private var lastToggleMs: Long = Long.MIN_VALUE / 2
    private var lastHandTimestampNanos: Long? = null

    fun update(
        isFaceDetected: Boolean = false,
        isHandDetected: Boolean,
        openSpread: Float,
        isPeaceSign: Boolean = false,
        nowMs: Long,
        handTimestampNanos: Long? = null
    ): TalkEffectState {
        if (isGlitchLatched) {
            activeEffect = TalkEffectState.GLITCH
            return activeEffect
        }

        if (isFaceDetected) {
            lastFaceSeenMs = nowMs
            if (faceFirstSeenMs == null) {
                faceFirstSeenMs = nowMs
            }
            if ((nowMs - (faceFirstSeenMs ?: nowMs)) >= faceDelayMs) {
                isFaceEffectActive = true
            }
        } else if (faceFirstSeenMs != null && (nowMs - lastFaceSeenMs) > faceLostGraceMs) {
            faceFirstSeenMs = null
            isFaceEffectActive = false
        }

        if (isHandDetected) {
            val isDuplicateFrame = handTimestampNanos != null && handTimestampNanos == lastHandTimestampNanos
            if (!wasHandDetected) {
                handEffect = if (isParticleLatched) TalkEffectState.PARTICLE_TEXT else TalkEffectState.FERROFLUID
                consecutiveFistFrames = 0
                consecutivePeaceFrames = 0
                isFistArmed = openSpread > fistRearmOpenThreshold
                lastHandTimestampNanos = handTimestampNanos
            } else if (!isDuplicateFrame) {
                lastHandTimestampNanos = handTimestampNanos

                if (isPeaceSign) {
                    consecutivePeaceFrames++
                    if (consecutivePeaceFrames >= peaceConsecutiveFramesRequired) {
                        isGlitchLatched = true
                        wasHandDetected = true
                        activeEffect = TalkEffectState.GLITCH
                        return activeEffect
                    }
                } else {
                    consecutivePeaceFrames = 0
                }

                if (!isParticleLatched) {
                    val cooldownElapsed = (nowMs - lastToggleMs) >= fistCooldownMs
                    if (!isFistArmed && openSpread > fistRearmOpenThreshold && cooldownElapsed) {
                        isFistArmed = true
                    }

                    if (!isPeaceSign && openSpread < fistCloseThreshold) {
                        consecutiveFistFrames++
                        if (consecutiveFistFrames >= fistConsecutiveFramesRequired && isFistArmed && cooldownElapsed) {
                            handEffect = when (handEffect) {
                                TalkEffectState.FERROFLUID -> TalkEffectState.LIQUID_GLASS_BEVEL
                                TalkEffectState.LIQUID_GLASS_BEVEL -> {
                                    isParticleLatched = true
                                    TalkEffectState.PARTICLE_TEXT
                                }
                                else -> TalkEffectState.PARTICLE_TEXT
                            }
                            isFistArmed = false
                            consecutiveFistFrames = 0
                            lastToggleMs = nowMs
                        }
                    } else {
                        consecutiveFistFrames = 0
                    }
                } else {
                    handEffect = TalkEffectState.PARTICLE_TEXT
                }
            }
            wasHandDetected = true
            activeEffect = handEffect
        } else {
            wasHandDetected = false
            consecutiveFistFrames = 0
            consecutivePeaceFrames = 0
            isFistArmed = false
            lastHandTimestampNanos = null
            handEffect = if (isParticleLatched) TalkEffectState.PARTICLE_TEXT else TalkEffectState.FERROFLUID
            activeEffect = when {
                isParticleLatched -> TalkEffectState.PARTICLE_TEXT
                isFaceEffectActive -> TalkEffectState.RETRO_BAYER_LCD
                else -> TalkEffectState.RAW
            }
        }
        return activeEffect
    }

    fun reset() {
        activeEffect = TalkEffectState.RAW
        handEffect = TalkEffectState.FERROFLUID
        isFistArmed = false
        isGlitchLatched = false
        isParticleLatched = false
        faceFirstSeenMs = null
        lastFaceSeenMs = Long.MIN_VALUE / 2
        isFaceEffectActive = false
        wasHandDetected = false
        consecutiveFistFrames = 0
        consecutivePeaceFrames = 0
        lastToggleMs = Long.MIN_VALUE / 2
        lastHandTimestampNanos = null
    }
}
