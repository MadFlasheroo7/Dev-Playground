package pro.jayeshseth.devcontrols.camera

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.ImageBitmap
import io.github.shaderengine.camera.CameraStreamSampler

/**
 * Selects which device camera lens to bind for live stream sampling.
 */
enum class CameraFacing {
    FRONT,
    BACK
}

/**
 * Binds a live device camera feed to [sampler] when [enabled] is true.
 * On Android, starts CameraX and pumps upright (and front-mirrored) frames into
 * [CameraStreamSampler.updateFrame] as well as the optional [onBitmapFrame] hook.
 * On Desktop/Web/iOS, gracefully keeps the synthetic test pattern generator active.
 */
@Composable
expect fun BindLiveCameraToSampler(
    sampler: CameraStreamSampler,
    enabled: Boolean,
    facing: CameraFacing = CameraFacing.BACK,
    onBitmapFrame: ((ImageBitmap) -> Unit)? = null
)
