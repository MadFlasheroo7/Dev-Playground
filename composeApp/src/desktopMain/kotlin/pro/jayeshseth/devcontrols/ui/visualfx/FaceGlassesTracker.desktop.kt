package pro.jayeshseth.devcontrols.ui.visualfx

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap

@Stable
actual class PlatformFaceGlassesTracker actual constructor() : FaceGlassesController {
    private var _state by mutableStateOf(FaceGlassesState())
    actual override val state: FaceGlassesState get() = _state

    actual override val isModelLoaded: Boolean = false
    actual override val statusText: String = "FACE STUB (DESKTOP)"

    actual override fun processFrame(bitmap: ImageBitmap) {}

    actual override fun setSimulatedSunglasses(enabled: Boolean?) {
        _state = if (enabled != null) {
            FaceGlassesState(isFaceDetected = true, isWearingSunglasses = enabled)
        } else {
            FaceGlassesState()
        }
    }
}

@Composable
actual fun rememberPlatformFaceGlassesTracker(enabled: Boolean): FaceGlassesController {
    return remember { PlatformFaceGlassesTracker() }
}
