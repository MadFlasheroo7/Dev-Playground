package pro.jayeshseth.devcontrols.edgeai

import kotlinx.coroutines.flow.Flow

/**
 * Cross-platform contract for running `.litertlm` models (FunctionGemma 270M / Gemma)
 * with custom tool calling and tiered confirmation gating.
 */
interface EdgeAgentEngine {
    val isSupportedOnPlatform: Boolean
    val isLoaded: Boolean
    val activeModelPath: String?
    val activeBackend: InferenceBackend
    val supportsGpu: Boolean
    val supportsNpu: Boolean
    val supportsVoiceInput: Boolean
    val supportsLocalImport: Boolean

    suspend fun loadModel(modelPath: String, backend: InferenceBackend)
    suspend fun unload()
    fun sendPrompt(prompt: String): Flow<AgentEvent>
    fun resolvePendingConfirmation(callId: String, approved: Boolean)
}

expect fun createPlatformEdgeEngine(): EdgeAgentEngine
