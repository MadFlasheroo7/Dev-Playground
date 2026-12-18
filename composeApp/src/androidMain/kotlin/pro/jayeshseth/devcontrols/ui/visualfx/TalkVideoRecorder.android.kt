package pro.jayeshseth.devcontrols.ui.visualfx

import android.Manifest
import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.ParcelFileDescriptor
import android.os.SystemClock
import android.provider.MediaStore
import android.view.Surface
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.compose.ui.platform.LocalContext
import io.github.shaderengine.core.PlatformRuntimeShader
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

@Stable
private class AndroidTalkVideoRecorder(
    private val context: Context,
    private val onRequestAudioPermission: (Int, Int) -> Unit
) : TalkVideoRecorderController {
    override var isRecording: Boolean by mutableStateOf(false)
        private set

    override var elapsedSeconds: Long by mutableLongStateOf(0L)
        private set

    override var statusMessage: String? by mutableStateOf(null)
        private set

    override val isSupported: Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU

    private var mediaRecorder: MediaRecorder? = null
    private var recorderSurface: Surface? = null
    private var outputPfd: ParcelFileDescriptor? = null
    private var outputUri: Uri? = null
    private var recWidth: Int = 720
    private var recHeight: Int = 1280
    private var lastFrameMs: Long = 0L
    private val drawLock = Any()

    override fun toggleRecording(stageWidth: Int, stageHeight: Int) {
        if (isRecording) {
            stopRecording()
            return
        }
        if (!isSupported) {
            statusMessage = "Recording requires Android 13+"
            return
        }
        val hasAudio = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (!hasAudio) {
            onRequestAudioPermission(stageWidth, stageHeight)
            return
        }
        startRecordingInternal(stageWidth, stageHeight)
    }

    internal fun startRecordingWithPermission(stageWidth: Int, stageHeight: Int) {
        if (!isRecording) {
            startRecordingInternal(stageWidth, stageHeight)
        }
    }

    internal fun setPermissionDeniedMessage() {
        statusMessage = "Mic permission required for audio"
    }

    private fun startRecordingInternal(stageWidth: Int, stageHeight: Int) {
        val (w, h) = computeEncoderDimensions(stageWidth, stageHeight)
        recWidth = w
        recHeight = h

        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val fileName = "TalkDemo_$timestamp.mp4"
        val cv = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
            put(MediaStore.MediaColumns.MIME_TYPE, "video/mp4")
            put(MediaStore.MediaColumns.RELATIVE_PATH, "${Environment.DIRECTORY_MOVIES}/DevControls")
            put(MediaStore.Video.Media.IS_PENDING, 1)
        }

        val resolver = context.contentResolver
        val uri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, cv)
        if (uri == null) {
            statusMessage = "Failed to create MediaStore entry"
            return
        }

        val pfd = runCatching { resolver.openFileDescriptor(uri, "w") }.getOrNull()
        if (pfd == null) {
            runCatching { resolver.delete(uri, null, null) }
            statusMessage = "Failed to open output file"
            return
        }

        val recorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            MediaRecorder(context)
        } else {
            @Suppress("DEPRECATION")
            MediaRecorder()
        }

        try {
            recorder.setAudioSource(MediaRecorder.AudioSource.MIC)
            recorder.setVideoSource(MediaRecorder.VideoSource.SURFACE)
            recorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            recorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            recorder.setAudioEncodingBitRate(128_000)
            recorder.setAudioSamplingRate(44_100)
            recorder.setVideoEncoder(MediaRecorder.VideoEncoder.H264)
            recorder.setVideoEncodingBitRate(6_000_000)
            recorder.setVideoFrameRate(30)
            recorder.setVideoSize(recWidth, recHeight)
            recorder.setOutputFile(pfd.fileDescriptor)
            recorder.prepare()

            val surface = recorder.surface
            recorder.start()

            synchronized(drawLock) {
                mediaRecorder = recorder
                recorderSurface = surface
                outputPfd = pfd
                outputUri = uri
                lastFrameMs = 0L
                elapsedSeconds = 0L
                isRecording = true
                statusMessage = null
            }
        } catch (t: Throwable) {
            runCatching { recorder.reset() }
            runCatching { recorder.release() }
            runCatching { pfd.close() }
            runCatching { resolver.delete(uri, null, null) }
            statusMessage = "Recorder error: ${t.message ?: "unknown"}"
        }
    }

    override fun stopRecording() {
        val recorder: MediaRecorder?
        val surface: Surface?
        val pfd: ParcelFileDescriptor?
        val uri: Uri?

        synchronized(drawLock) {
            if (!isRecording) return
            isRecording = false
            recorder = mediaRecorder
            surface = recorderSurface
            pfd = outputPfd
            uri = outputUri
            mediaRecorder = null
            recorderSurface = null
            outputPfd = null
            outputUri = null
        }

        val stopResult = runCatching { recorder?.stop() }
        runCatching { recorder?.reset() }
        runCatching { recorder?.release() }
        runCatching { surface?.release() }
        runCatching { pfd?.close() }

        if (uri != null) {
            if (stopResult.isSuccess) {
                val doneCv = ContentValues().apply {
                    put(MediaStore.Video.Media.IS_PENDING, 0)
                }
                runCatching { context.contentResolver.update(uri, doneCv, null, null) }
                statusMessage = "Saved to Movies/DevControls"
            } else {
                runCatching { context.contentResolver.delete(uri, null, null) }
                statusMessage = "Recording too short"
            }
        }
    }

    override fun drawFrameIfRecording(
        stageWidth: Float,
        stageHeight: Float,
        shader: PlatformRuntimeShader
    ) {
        if (!isRecording) return
        val nowMs = SystemClock.uptimeMillis()
        if (nowMs - lastFrameMs < 32L) return

        synchronized(drawLock) {
            if (!isRecording) return
            val surface = recorderSurface ?: return
            if (!surface.isValid) return
            lastFrameMs = nowMs
            var hwCanvas: android.graphics.Canvas? = null
            try {
                hwCanvas = surface.lockHardwareCanvas()
                hwCanvas.save()
                val sx = recWidth.toFloat() / stageWidth.coerceAtLeast(1f)
                val sy = recHeight.toFloat() / stageHeight.coerceAtLeast(1f)
                hwCanvas.scale(sx, sy)
                shader.drawToAndroidCanvas(hwCanvas, stageWidth, stageHeight)
                hwCanvas.restore()
            } catch (_: Throwable) {
                // Ignore transient surface errors during stop/teardown
            } finally {
                if (hwCanvas != null) {
                    runCatching { surface.unlockCanvasAndPost(hwCanvas) }
                }
            }
        }
    }

    internal fun tickSecond() {
        if (isRecording) {
            elapsedSeconds += 1L
        }
    }

    private fun computeEncoderDimensions(stageWidth: Int, stageHeight: Int): Pair<Int, Int> {
        val sw = stageWidth.coerceAtLeast(16).toFloat()
        val sh = stageHeight.coerceAtLeast(16).toFloat()
        val maxDim = 1280f
        val scale = minOf(maxDim / max(sw, sh), 1f)
        val rawW = (sw * scale).roundToInt().coerceAtLeast(16)
        val rawH = (sh * scale).roundToInt().coerceAtLeast(16)
        // Align to 16px for H.264 MediaCodec compatibility
        val alignedW = ((rawW + 8) / 16) * 16
        val alignedH = ((rawH + 8) / 16) * 16
        return alignedW.coerceAtLeast(64) to alignedH.coerceAtLeast(64)
    }
}

@Composable
actual fun rememberTalkVideoRecorder(): TalkVideoRecorderController {
    val context = LocalContext.current
    var pendingStageSize by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var recorderRef by remember { mutableStateOf<AndroidTalkVideoRecorder?>(null) }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        val pending = pendingStageSize
        pendingStageSize = null
        val rec = recorderRef ?: return@rememberLauncherForActivityResult
        if (granted && pending != null) {
            rec.startRecordingWithPermission(pending.first, pending.second)
        } else if (!granted) {
            rec.setPermissionDeniedMessage()
        }
    }

    val recorder = remember(context) {
        AndroidTalkVideoRecorder(
            context = context,
            onRequestAudioPermission = { w, h ->
                pendingStageSize = w to h
                audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        ).also { recorderRef = it }
    }

    LaunchedEffect(recorder.isRecording) {
        while (recorder.isRecording) {
            delay(1000L)
            recorder.tickSecond()
        }
    }

    DisposableEffect(recorder) {
        onDispose {
            recorder.stopRecording()
        }
    }

    return recorder
}
