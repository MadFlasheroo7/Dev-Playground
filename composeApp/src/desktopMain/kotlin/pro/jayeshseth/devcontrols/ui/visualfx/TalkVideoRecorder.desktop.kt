package pro.jayeshseth.devcontrols.ui.visualfx

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import io.github.shaderengine.core.PlatformRuntimeShader

private class StubTalkVideoRecorder(
    override val statusMessage: String? = "Recording supported on Android 13+"
) : TalkVideoRecorderController {
    override val isRecording: Boolean = false
    override val elapsedSeconds: Long = 0L
    override val isSupported: Boolean = false
    override fun toggleRecording(stageWidth: Int, stageHeight: Int) {}
    override fun stopRecording() {}
    override fun drawFrameIfRecording(stageWidth: Float, stageHeight: Float, shader: PlatformRuntimeShader) {}
}

@Composable
actual fun rememberTalkVideoRecorder(): TalkVideoRecorderController {
    return remember { StubTalkVideoRecorder() }
}
