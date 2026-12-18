package pro.jayeshseth.devcontrols.ui.visualfx

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.ui.graphics.ImageBitmap

data class FaceGlassesState(
    val isFaceDetected: Boolean = false,
    val isWearingSunglasses: Boolean = false,
    val eyeLuma: Float = 0f,
    val skinLuma: Float = 0f,
    val eyeContrast: Float = 0f
)

@Stable
interface FaceGlassesController {
    val state: FaceGlassesState
    val isModelLoaded: Boolean
    val statusText: String
    fun processFrame(bitmap: ImageBitmap)
    fun setSimulatedSunglasses(enabled: Boolean?)
}

expect class PlatformFaceGlassesTracker() : FaceGlassesController {
    override val state: FaceGlassesState
    override val isModelLoaded: Boolean
    override val statusText: String
    override fun processFrame(bitmap: ImageBitmap)
    override fun setSimulatedSunglasses(enabled: Boolean?)
}

@Composable
expect fun rememberPlatformFaceGlassesTracker(enabled: Boolean): FaceGlassesController
