package pro.jayeshseth.devcontrols.camera

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.ImageBitmap
import io.github.shaderengine.camera.CameraStreamSampler

@Composable
actual fun BindLiveCameraToSampler(
    sampler: CameraStreamSampler,
    enabled: Boolean,
    facing: CameraFacing,
    onBitmapFrame: ((ImageBitmap) -> Unit)?
) {
    // Desktop fallback: CameraStreamSampler generates synthetic SMPTE pattern when enabled
}
