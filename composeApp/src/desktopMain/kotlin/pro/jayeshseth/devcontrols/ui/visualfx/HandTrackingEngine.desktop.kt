package pro.jayeshseth.devcontrols.ui.visualfx

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ImageBitmap

@Stable
actual class PlatformHandTracker actual constructor() : HandTrackerController {
    private var _frameData by mutableStateOf(HandFrameData())
    actual override val frameData: HandFrameData get() = _frameData

    actual override val isModelLoaded: Boolean = true

    actual override val statusText: String = "SYNTHETIC HAND (DESKTOP)"

    private var pointerPos: Offset? = null
    private var pointerPressed: Boolean = false

    actual override fun processFrame(bitmap: ImageBitmap) {
        // Desktop drives synthetic 21-point landmarks via frame clock.
    }

    actual override fun setPointerOverride(normalizedPos: Offset?, isPressed: Boolean) {
        pointerPos = normalizedPos
        pointerPressed = isPressed
    }

    internal fun tick(timeSeconds: Float, frameNanos: Long) {
        val landmarks = SyntheticHandGenerator.generateLandmarks(
            timeSeconds = timeSeconds,
            pointerNormalized = pointerPos,
            isPointerPressed = pointerPressed
        )
        _frameData = HandKinematics.compute(
            landmarks = landmarks,
            previous = _frameData,
            timestampNanos = frameNanos,
            viewportWidth = 640f,
            viewportHeight = 480f
        )
    }

    internal fun clear() {
        _frameData = HandFrameData()
    }
}

@Composable
actual fun rememberPlatformHandTracker(enabled: Boolean): HandTrackerController {
    val tracker = remember { PlatformHandTracker() }
    LaunchedEffect(tracker, enabled) {
        if (!enabled) {
            tracker.clear()
            return@LaunchedEffect
        }
        var startNanos = -1L
        while (true) {
            withFrameNanos { frameNanos ->
                if (startNanos < 0L) startNanos = frameNanos
                val t = (frameNanos - startNanos) / 1_000_000_000f
                tracker.tick(t, frameNanos)
            }
        }
    }
    return tracker
}
