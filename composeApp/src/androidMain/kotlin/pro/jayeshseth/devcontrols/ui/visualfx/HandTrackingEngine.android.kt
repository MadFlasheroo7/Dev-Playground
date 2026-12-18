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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalContext
import com.google.mediapipe.framework.image.BitmapImageBuilder
import com.google.mediapipe.tasks.core.BaseOptions
import com.google.mediapipe.tasks.vision.core.RunningMode
import com.google.mediapipe.tasks.vision.handlandmarker.HandLandmarker
import com.google.mediapipe.tasks.vision.handlandmarker.HandLandmarkerResult
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger

@Stable
actual class PlatformHandTracker actual constructor() : HandTrackerController {
    @Volatile
    private var landmarker: HandLandmarker? = null

    private var _frameData by mutableStateOf(HandFrameData())
    actual override val frameData: HandFrameData get() = _frameData

    private var _isModelLoaded by mutableStateOf(false)
    actual override val isModelLoaded: Boolean get() = _isModelLoaded

    private var _statusText by mutableStateOf("INITIALIZING")
    actual override val statusText: String get() = _statusText

    internal var isEnabled: Boolean = true
    private val isDisposed = AtomicBoolean(false)
    private val isInitializing = AtomicBoolean(false)
    private val pendingFrames = AtomicInteger(0)
    private val inferenceExecutor = Executors.newSingleThreadExecutor()
    private val stateLock = Any()

    internal fun initialize(context: Context) {
        if (isDisposed.get() || landmarker != null) return
        if (!isInitializing.compareAndSet(false, true)) return
        val appContext = context.applicationContext
        runCatching {
            inferenceExecutor.execute {
                try {
                    if (isDisposed.get()) return@execute
                    var errorMsg: String? = null
                    val created = runCatching {
                        HandLandmarker.createFromOptions(
                            appContext,
                            HandLandmarker.HandLandmarkerOptions.builder()
                                .setBaseOptions(
                                    BaseOptions.builder()
                                        .setModelAssetPath("hand_landmarker.task")
                                        .build()
                                )
                                .setRunningMode(RunningMode.LIVE_STREAM)
                                .setNumHands(2)
                                .setMinHandDetectionConfidence(0.5f)
                                .setMinHandPresenceConfidence(0.5f)
                                .setMinTrackingConfidence(0.5f)
                                .setResultListener { result, _ ->
                                    onResult(result)
                                }
                                .setErrorListener { err ->
                                    onError(err.message ?: "MEDIAPIPE ERROR")
                                }
                                .build()
                        )
                    }.onFailure {
                        errorMsg = it.message ?: "MODEL LOAD ERROR"
                    }.getOrNull()

                    if (isDisposed.get()) {
                        runCatching { created?.close() }
                        return@execute
                    }

                    landmarker = created
                    _isModelLoaded = created != null
                    _statusText = if (created != null) "MEDIAPIPE LIVE" else (errorMsg ?: "MODEL UNAVAILABLE")
                } finally {
                    isInitializing.set(false)
                }
            }
        }.onFailure {
            isInitializing.set(false)
            if (!isDisposed.get()) {
                _statusText = it.message ?: "MODEL INIT ERROR"
            }
        }
    }

    @Volatile
    private var lastTimestampMs: Long = 0L

    @Volatile
    private var lastFrameWidth: Float = 640f

    @Volatile
    private var lastFrameHeight: Float = 480f

    @Volatile
    private var lastDetectedNanos: Long = 0L

    @Volatile
    private var pointerOverridePos: Offset? = null

    @Volatile
    private var pointerOverridePressed: Boolean = false

    @Volatile
    private var isPointerSyntheticFrame: Boolean = false

    internal fun onResult(result: HandLandmarkerResult) {
        if (isDisposed.get() || !isEnabled) return
        val nowNanos = SystemClock.elapsedRealtimeNanos()
        val rawHands = result.landmarks()
        synchronized(stateLock) {
            if (isDisposed.get() || !isEnabled) return
            if (rawHands.isEmpty()) {
                // Brief 140ms grace window avoids flicker on 1-frame motion blur
                val elapsedMs = (nowNanos - lastDetectedNanos) / 1_000_000L
                if (pointerOverridePos != null) {
                    emitPointerSyntheticHandLocked(nowNanos)
                } else if (isPointerSyntheticFrame) {
                    isPointerSyntheticFrame = false
                    _frameData = HandFrameData(
                        isHandDetected = false,
                        timestampNanos = nowNanos
                    )
                } else if (elapsedMs > 140L && _frameData.isHandDetected) {
                    _frameData = HandFrameData(
                        isHandDetected = false,
                        timestampNanos = nowNanos
                    )
                }
                return
            }

            lastDetectedNanos = nowNanos
            val convertedHands = rawHands.map { hand ->
                hand.map { lm -> HandLandmarkPoint(lm.x(), lm.y(), lm.z()) }
            }
            val primary = convertedHands.first()
            val secondary = if (convertedHands.size > 1) convertedHands.drop(1) else emptyList()

            val prevForKinematics = if (isPointerSyntheticFrame) null else _frameData
            isPointerSyntheticFrame = false
            _frameData = HandKinematics.compute(
                landmarks = primary,
                previous = prevForKinematics,
                timestampNanos = nowNanos,
                viewportWidth = lastFrameWidth,
                viewportHeight = lastFrameHeight,
                secondaryHands = secondary
            )
        }
    }

    internal fun onError(message: String) {
        if (!isDisposed.get()) {
            _statusText = message
        }
    }

    actual override fun processFrame(bitmap: ImageBitmap) {
        val activeLandmarker = landmarker ?: return
        if (!isEnabled || isDisposed.get()) return
        if (pendingFrames.get() >= 1) return

        pendingFrames.incrementAndGet()
        lastFrameWidth = bitmap.width.toFloat().coerceAtLeast(1f)
        lastFrameHeight = bitmap.height.toFloat().coerceAtLeast(1f)

        runCatching {
            inferenceExecutor.execute {
                var tempCopy: Bitmap? = null
                try {
                    if (isDisposed.get() || !isEnabled) return@execute
                    val androidBmp = bitmap.asAndroidBitmap()
                    if (androidBmp.isRecycled) return@execute

                    val inferenceBmp = if (androidBmp.config == Bitmap.Config.ARGB_8888) {
                        androidBmp
                    } else {
                        androidBmp.copy(Bitmap.Config.ARGB_8888, false).also { tempCopy = it }
                    }

                    val nowMs = SystemClock.uptimeMillis()
                    val monoMs = if (nowMs <= lastTimestampMs) lastTimestampMs + 1L else nowMs
                    lastTimestampMs = monoMs

                    val mpImage = BitmapImageBuilder(inferenceBmp).build()
                    activeLandmarker.detectAsync(mpImage, monoMs)
                } catch (_: Throwable) {
                    // swallow per-frame native/lifecycle errors
                } finally {
                    tempCopy?.recycle()
                    pendingFrames.decrementAndGet()
                }
            }
        }.onFailure {
            pendingFrames.decrementAndGet()
        }
    }

    actual override fun setPointerOverride(normalizedPos: Offset?, isPressed: Boolean) {
        synchronized(stateLock) {
            pointerOverridePos = normalizedPos
            pointerOverridePressed = isPressed
            val nowNanos = SystemClock.elapsedRealtimeNanos()
            if (normalizedPos != null) {
                if (!_frameData.isHandDetected || isPointerSyntheticFrame || landmarker == null) {
                    emitPointerSyntheticHandLocked(nowNanos)
                }
            } else {
                if (isPointerSyntheticFrame || landmarker == null) {
                    isPointerSyntheticFrame = false
                    _frameData = HandFrameData(
                        isHandDetected = false,
                        timestampNanos = nowNanos
                    )
                }
            }
        }
    }

    private fun emitPointerSyntheticHandLocked(nowNanos: Long) {
        val pos = pointerOverridePos ?: return
        val landmarks = SyntheticHandGenerator.generateLandmarks(
            timeSeconds = nowNanos / 1_000_000_000f,
            pointerNormalized = pos,
            isPointerPressed = pointerOverridePressed
        )
        val prevForKinematics = if (isPointerSyntheticFrame) _frameData else null
        isPointerSyntheticFrame = true
        _frameData = HandKinematics.compute(
            landmarks = landmarks,
            previous = prevForKinematics,
            timestampNanos = nowNanos,
            viewportWidth = lastFrameWidth,
            viewportHeight = lastFrameHeight
        )
    }

    internal fun clearState() {
        synchronized(stateLock) {
            pointerOverridePos = null
            pointerOverridePressed = false
            isPointerSyntheticFrame = false
            _frameData = HandFrameData()
        }
    }

    internal fun dispose() {
        if (isDisposed.compareAndSet(false, true)) {
            val scheduled = runCatching {
                inferenceExecutor.execute {
                    runCatching { landmarker?.close() }
                    landmarker = null
                }
            }.isSuccess
            if (!scheduled) {
                runCatching { landmarker?.close() }
                landmarker = null
            }
            runCatching { inferenceExecutor.shutdown() }
        }
    }
}

@Composable
actual fun rememberPlatformHandTracker(enabled: Boolean): HandTrackerController {
    val context = LocalContext.current
    val tracker = remember {
        PlatformHandTracker().apply { initialize(context) }
    }

    LaunchedEffect(tracker, enabled) {
        tracker.isEnabled = enabled
        if (!enabled) {
            tracker.clearState()
        }
    }

    DisposableEffect(tracker) {
        onDispose {
            tracker.dispose()
        }
    }

    return tracker
}
