package pro.jayeshseth.devcontrols.ui.visualfx

import android.content.Context
import android.graphics.Bitmap
import android.os.SystemClock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalContext
import com.google.mediapipe.framework.image.BitmapImageBuilder
import com.google.mediapipe.tasks.core.BaseOptions
import com.google.mediapipe.tasks.vision.core.RunningMode
import com.google.mediapipe.tasks.vision.facelandmarker.FaceLandmarker
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.sqrt

@Stable
actual class PlatformFaceGlassesTracker actual constructor() : FaceGlassesController {
    @Volatile
    private var landmarker: FaceLandmarker? = null

    private var _state by mutableStateOf(FaceGlassesState())
    actual override val state: FaceGlassesState get() = _state

    private var _isModelLoaded by mutableStateOf(false)
    actual override val isModelLoaded: Boolean get() = _isModelLoaded

    private var _statusText by mutableStateOf("INITIALIZING")
    actual override val statusText: String get() = _statusText

    internal var isEnabled: Boolean = true
    private val isDisposed = AtomicBoolean(false)
    private val isInitializing = AtomicBoolean(false)
    private val pendingFrames = AtomicInteger(0)
    private val faceExecutor = Executors.newSingleThreadExecutor()
    private val hysteresis = SunglassesHysteresis()

    @Volatile
    private var lastProcessMs: Long = 0L

    @Volatile
    private var simulatedOverride: Boolean? = null

    internal fun initialize(context: Context) {
        if (isDisposed.get() || landmarker != null) return
        if (!isInitializing.compareAndSet(false, true)) return
        val appContext = context.applicationContext
        runCatching {
            faceExecutor.execute {
                try {
                    if (isDisposed.get()) return@execute
                    var errorMsg: String? = null
                    val created = runCatching {
                        FaceLandmarker.createFromOptions(
                            appContext,
                            FaceLandmarker.FaceLandmarkerOptions.builder()
                                .setBaseOptions(
                                    BaseOptions.builder()
                                        .setModelAssetPath("face_landmarker.task")
                                        .build()
                                )
                                .setRunningMode(RunningMode.IMAGE)
                                .setNumFaces(1)
                                .setMinFaceDetectionConfidence(0.5f)
                                .setMinFacePresenceConfidence(0.5f)
                                .setMinTrackingConfidence(0.5f)
                                .build()
                        )
                    }.onFailure {
                        errorMsg = it.message ?: "FACE MODEL ERROR"
                    }.getOrNull()

                    if (isDisposed.get()) {
                        runCatching { created?.close() }
                        return@execute
                    }

                    landmarker = created
                    _isModelLoaded = created != null
                    _statusText = if (created != null) "FACE READY" else (errorMsg ?: "FACE UNAVAILABLE")
                } finally {
                    isInitializing.set(false)
                }
            }
        }.onFailure {
            isInitializing.set(false)
            if (!isDisposed.get()) {
                _statusText = it.message ?: "FACE INIT ERROR"
            }
        }
    }

    actual override fun processFrame(bitmap: ImageBitmap) {
        if (simulatedOverride != null) return
        val activeLandmarker = landmarker ?: return
        if (!isEnabled || isDisposed.get()) return
        val nowMs = SystemClock.uptimeMillis()
        if (nowMs - lastProcessMs < 90L) return
        if (pendingFrames.get() >= 1) return

        val androidBmp = runCatching { bitmap.asAndroidBitmap() }.getOrNull() ?: return
        if (androidBmp.isRecycled) return

        // Downscale on caller thread to a compact 320x240 ARGB_8888 bitmap so the background
        // thread owns an isolated copy and never races with camera frame recycling.
        val scaledCopy = runCatching {
            val targetW = 320
            val targetH = ((androidBmp.height.toFloat() / androidBmp.width.coerceAtLeast(1)) * targetW)
                .toInt().coerceIn(120, 360)
            val scaled = Bitmap.createScaledBitmap(androidBmp, targetW, targetH, true)
            if (scaled.config == Bitmap.Config.ARGB_8888) {
                if (scaled === androidBmp) androidBmp.copy(Bitmap.Config.ARGB_8888, false) else scaled
            } else {
                scaled.copy(Bitmap.Config.ARGB_8888, false).also {
                    if (scaled !== androidBmp) scaled.recycle()
                }
            }
        }.getOrNull() ?: return

        lastProcessMs = nowMs
        pendingFrames.incrementAndGet()

        runCatching {
            faceExecutor.execute {
                try {
                    if (isDisposed.get() || !isEnabled) return@execute
                    val mpImage = BitmapImageBuilder(scaledCopy).build()
                    val result = activeLandmarker.detect(mpImage)
                    val faces = result.faceLandmarks()
                    if (faces.isEmpty() || faces[0].size < 390) {
                        val wearing = hysteresis.update(
                            faceDetected = false,
                            eyeLuma = 0f,
                            skinLuma = 0f,
                            eyeContrast = 0f
                        )
                        _state = FaceGlassesState(
                            isFaceDetected = false,
                            isWearingSunglasses = wearing
                        )
                        return@execute
                    }

                    val lm = faces[0]
                    fun normPoint(idx: Int): Pair<Float, Float> = lm[idx].x() to lm[idx].y()

                    val leftEye = sampleRoiLuma(scaledCopy, listOf(normPoint(33), normPoint(133), normPoint(159), normPoint(145)))
                    val rightEye = sampleRoiLuma(scaledCopy, listOf(normPoint(362), normPoint(263), normPoint(386), normPoint(374)))
                    val leftCheek = sampleRoiLuma(scaledCopy, listOf(normPoint(117), normPoint(118), normPoint(100), normPoint(50)))
                    val rightCheek = sampleRoiLuma(scaledCopy, listOf(normPoint(346), normPoint(347), normPoint(329), normPoint(280)))
                    val noseBridge = sampleRoiLuma(scaledCopy, listOf(normPoint(6), normPoint(197), normPoint(195), normPoint(168)))

                    val eyeLuma = (leftEye.first + rightEye.first) * 0.5f
                    val eyeContrast = (leftEye.second + rightEye.second) * 0.5f
                    val skinLuma = (leftCheek.first + rightCheek.first + noseBridge.first) / 3f

                    val wearing = hysteresis.update(
                        faceDetected = true,
                        eyeLuma = eyeLuma,
                        skinLuma = skinLuma,
                        eyeContrast = eyeContrast
                    )
                    _state = FaceGlassesState(
                        isFaceDetected = true,
                        isWearingSunglasses = wearing,
                        eyeLuma = eyeLuma,
                        skinLuma = skinLuma,
                        eyeContrast = eyeContrast
                    )
                } catch (_: Throwable) {
                    // Ignore transient per-frame errors
                } finally {
                    scaledCopy.recycle()
                    pendingFrames.decrementAndGet()
                }
            }
        }.onFailure {
            scaledCopy.recycle()
            pendingFrames.decrementAndGet()
        }
    }

    actual override fun setSimulatedSunglasses(enabled: Boolean?) {
        simulatedOverride = enabled
        if (enabled != null) {
            _state = FaceGlassesState(
                isFaceDetected = true,
                isWearingSunglasses = enabled
            )
        } else {
            hysteresis.reset()
            _state = FaceGlassesState()
        }
    }

    private fun sampleRoiLuma(
        bmp: Bitmap,
        points: List<Pair<Float, Float>>
    ): Pair<Float, Float> {
        val w = bmp.width
        val h = bmp.height
        if (w <= 1 || h <= 1 || points.isEmpty()) return 0f to 0f

        var minX = 1f
        var maxX = 0f
        var minY = 1f
        var maxY = 0f
        for ((x, y) in points) {
            if (x < minX) minX = x
            if (x > maxX) maxX = x
            if (y < minY) minY = y
            if (y > maxY) maxY = y
        }

        val x0 = (minX * w).toInt().coerceIn(0, w - 1)
        val x1 = (maxX * w).toInt().coerceIn(x0, w - 1)
        val y0 = (minY * h).toInt().coerceIn(0, h - 1)
        val y1 = (maxY * h).toInt().coerceIn(y0, h - 1)

        val steps = 5
        var sum = 0f
        var sumSq = 0f
        var count = 0
        for (iy in 0 until steps) {
            val py = if (y1 == y0) y0 else y0 + ((y1 - y0) * iy) / (steps - 1)
            for (ix in 0 until steps) {
                val px = if (x1 == x0) x0 else x0 + ((x1 - x0) * ix) / (steps - 1)
                val pixel = bmp.getPixel(px, py)
                val r = ((pixel shr 16) and 0xFF) / 255f
                val g = ((pixel shr 8) and 0xFF) / 255f
                val b = (pixel and 0xFF) / 255f
                val luma = 0.299f * r + 0.587f * g + 0.114f * b
                sum += luma
                sumSq += luma * luma
                count++
            }
        }
        if (count == 0) return 0f to 0f
        val mean = sum / count
        val variance = (sumSq / count - mean * mean).coerceAtLeast(0f)
        return mean to sqrt(variance)
    }

    internal fun dispose() {
        if (!isDisposed.compareAndSet(false, true)) return
        isEnabled = false
        hysteresis.reset()
        runCatching { faceExecutor.execute { runCatching { landmarker?.close() }; landmarker = null } }
        runCatching { faceExecutor.shutdown() }
    }
}

@Composable
actual fun rememberPlatformFaceGlassesTracker(enabled: Boolean): FaceGlassesController {
    val context = LocalContext.current
    val tracker = remember { PlatformFaceGlassesTracker() }

    LaunchedEffect(tracker, enabled) {
        tracker.isEnabled = enabled
        if (enabled) {
            tracker.initialize(context)
        }
    }

    DisposableEffect(tracker) {
        onDispose {
            tracker.dispose()
        }
    }

    return tracker
}
