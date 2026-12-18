package pro.jayeshseth.devcontrols.camera

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Matrix
import android.util.Size
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.resolutionselector.AspectRatioStrategy
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.core.content.ContextCompat
import io.github.shaderengine.camera.CameraStreamSampler
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

@Suppress("DEPRECATION")
@Composable
actual fun BindLiveCameraToSampler(
    sampler: CameraStreamSampler,
    enabled: Boolean,
    facing: CameraFacing,
    onBitmapFrame: ((ImageBitmap) -> Unit)?
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentOnBitmapFrame by rememberUpdatedState(onBitmapFrame)

    var hasPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }

    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasPermission = granted
    }

    LaunchedEffect(enabled) {
        if (enabled) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.CAMERA
            ) == PackageManager.PERMISSION_GRANTED
            hasPermission = granted
            if (!granted) {
                launcher.launch(Manifest.permission.CAMERA)
            }
        }
    }

    if (!enabled || !hasPermission) return

    DisposableEffect(lifecycleOwner, sampler, enabled, hasPermission, facing) {
        val isDisposed = AtomicBoolean(false)
        val cameraExecutor = Executors.newSingleThreadExecutor()
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        var cameraProvider: ProcessCameraProvider? = null

        cameraProviderFuture.addListener({
            if (isDisposed.get()) return@addListener
            try {
                val provider = cameraProviderFuture.get()
                cameraProvider = provider

                val preferredSelector = when (facing) {
                    CameraFacing.FRONT -> CameraSelector.DEFAULT_FRONT_CAMERA
                    CameraFacing.BACK -> CameraSelector.DEFAULT_BACK_CAMERA
                }
                val resolvedSelector = when {
                    runCatching { provider.hasCamera(preferredSelector) }.getOrDefault(false) -> preferredSelector
                    runCatching { provider.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA) }.getOrDefault(false) ->
                        CameraSelector.DEFAULT_BACK_CAMERA
                    runCatching { provider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA) }.getOrDefault(false) ->
                        CameraSelector.DEFAULT_FRONT_CAMERA
                    else -> preferredSelector
                }
                val isFrontActive = resolvedSelector == CameraSelector.DEFAULT_FRONT_CAMERA

                val resolutionSelector = ResolutionSelector.Builder()
                    .setAspectRatioStrategy(AspectRatioStrategy.RATIO_16_9_FALLBACK_AUTO_STRATEGY)
                    .setResolutionStrategy(
                        ResolutionStrategy(
                            Size(1280, 720),
                            ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER
                        )
                    )
                    .build()

                val imageAnalysis = ImageAnalysis.Builder()
                    .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888)
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .setResolutionSelector(resolutionSelector)
                    .build()

                imageAnalysis.setAnalyzer(cameraExecutor) { imageProxy ->
                    try {
                        if (isDisposed.get()) return@setAnalyzer
                        val rotationDegrees = imageProxy.imageInfo.rotationDegrees
                        val rawBitmap = imageProxy.toBitmap()
                        val needsTransform = rotationDegrees != 0 || isFrontActive
                        val finalBitmap = if (needsTransform) {
                            val matrix = Matrix().apply {
                                if (rotationDegrees != 0) {
                                    postRotate(rotationDegrees.toFloat())
                                }
                                if (isFrontActive) {
                                    postScale(-1f, 1f)
                                }
                            }
                            val transformed = Bitmap.createBitmap(
                                rawBitmap, 0, 0, rawBitmap.width, rawBitmap.height, matrix, true
                            )
                            rawBitmap.recycle()
                            transformed
                        } else {
                            rawBitmap
                        }

                        if (!isDisposed.get()) {
                            val composeBitmap = finalBitmap.asImageBitmap()
                            sampler.updateFrame(composeBitmap)
                            currentOnBitmapFrame?.invoke(composeBitmap)
                        } else {
                            finalBitmap.recycle()
                        }
                    } catch (_: Exception) {
                        // ignore dropped frames
                    } finally {
                        imageProxy.close()
                    }
                }

                if (!isDisposed.get()) {
                    provider.unbindAll()
                    provider.bindToLifecycle(
                        lifecycleOwner,
                        resolvedSelector,
                        imageAnalysis
                    )
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }, ContextCompat.getMainExecutor(context))

        onDispose {
            isDisposed.set(true)
            runCatching { cameraProvider?.unbindAll() }
            sampler.clearExternalFeed()
            runCatching { cameraExecutor.shutdown() }
        }
    }
}
