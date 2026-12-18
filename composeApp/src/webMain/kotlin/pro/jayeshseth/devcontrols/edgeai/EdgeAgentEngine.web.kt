package pro.jayeshseth.devcontrols.edgeai

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

private class UnsupportedEdgeAgentEngine : EdgeAgentEngine {
    override val isSupportedOnPlatform: Boolean = false
    override val isLoaded: Boolean = false
    override val activeModelPath: String? = null
    override val activeBackend: InferenceBackend = InferenceBackend.CPU
    override val supportsGpu: Boolean = false
    override val supportsNpu: Boolean = false
    override val supportsVoiceInput: Boolean = false
    override val supportsLocalImport: Boolean = false

    override suspend fun loadModel(modelPath: String, backend: InferenceBackend) {
        error("LiteRT-LM on-device inference is not supported in Web builds.")
    }

    override suspend fun unload() {}

    override fun sendPrompt(prompt: String): Flow<AgentEvent> =
        flowOf(AgentEvent.Error("LiteRT-LM on-device inference is only supported on Android and Desktop."))

    override fun resolvePendingConfirmation(callId: String, approved: Boolean) {}
}

actual fun createPlatformEdgeEngine(): EdgeAgentEngine = UnsupportedEdgeAgentEngine()
