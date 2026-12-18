package pro.jayeshseth.devcontrols.ui.visualfx

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import io.github.shaderengine.core.PlatformRuntimeShader

@Stable
interface TalkVideoRecorderController {
    val isRecording: Boolean
    val elapsedSeconds: Long
    val statusMessage: String?
    val isSupported: Boolean
    fun toggleRecording(stageWidth: Int, stageHeight: Int)
    fun stopRecording()
    fun drawFrameIfRecording(stageWidth: Float, stageHeight: Float, shader: PlatformRuntimeShader)
}

@Composable
expect fun rememberTalkVideoRecorder(): TalkVideoRecorderController
