package pro.jayeshseth.devcontrols.edgeai

import com.google.ai.edge.litertlm.Backend
import com.google.ai.edge.litertlm.Contents
import com.google.ai.edge.litertlm.ConversationConfig
import com.google.ai.edge.litertlm.Engine
import com.google.ai.edge.litertlm.EngineConfig
import com.google.ai.edge.litertlm.SamplerConfig
import com.google.ai.edge.litertlm.tool
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

private class DesktopEdgeAgentEngine : EdgeAgentEngine {
    override val isSupportedOnPlatform: Boolean = true
    override val supportsGpu: Boolean = true
    override val supportsNpu: Boolean = false
    override val supportsVoiceInput: Boolean = false
    override val supportsLocalImport: Boolean = true

    private val engineMutex = Mutex()
    private var engine: Engine? = null

    override var isLoaded: Boolean = false
        private set
    override var activeModelPath: String? = null
        private set
    override var activeBackend: InferenceBackend = InferenceBackend.CPU
        private set

    override suspend fun loadModel(modelPath: String, backend: InferenceBackend) {
        withContext(Dispatchers.IO) {
            engineMutex.withLock {
                engine?.close()
                engine = null
                isLoaded = false

                val litertBackend = when (backend) {
                    InferenceBackend.GPU -> Backend.GPU()
                    InferenceBackend.CPU, InferenceBackend.NPU -> Backend.CPU()
                }
                val newEngine = Engine(
                    EngineConfig(
                        modelPath = modelPath,
                        backend = litertBackend,
                    )
                )
                newEngine.initialize()
                engine = newEngine
                activeModelPath = modelPath
                activeBackend = if (backend == InferenceBackend.NPU) InferenceBackend.CPU else backend
                isLoaded = true
            }
        }
    }

    override suspend fun unload() {
        withContext(Dispatchers.IO) {
            engineMutex.withLock {
                engine?.close()
                engine = null
                isLoaded = false
                activeModelPath = null
            }
        }
    }

    override fun sendPrompt(prompt: String): Flow<AgentEvent> = channelFlow {
        val loadedEngine = engine
        if (loadedEngine == null || !isLoaded) {
            send(AgentEvent.Error("No .litertlm model loaded. Import or download a model first."))
            return@channelFlow
        }

        val toolSet = DesktopToolSet { event -> trySend(event) }
        val config = ConversationConfig(
            systemInstruction = Contents.of(
                "You are DevControls Edge AI running on Desktop JVM. Use available tools and answer concisely."
            ),
            samplerConfig = SamplerConfig(topK = 64, topP = 0.95, temperature = 0.7),
            tools = listOf(tool(toolSet)),
            automaticToolCalling = true,
        )

        val startNs = System.nanoTime()
        var firstTokenNs: Long? = null
        var chunks = 0
        val fullText = StringBuilder()

        val conversation = loadedEngine.createConversation(config)
        try {
            conversation.sendMessageAsync(Contents.of(prompt)).collect { msg ->
                val chunk = msg.toString()
                if (chunk.isNotEmpty()) {
                    if (firstTokenNs == null) firstTokenNs = System.nanoTime()
                    chunks++
                    fullText.append(chunk)
                    send(AgentEvent.TokenDelta(chunk))
                }
            }
            val endNs = System.nanoTime()
            val ttftMs = ((firstTokenNs ?: endNs) - startNs) / 1_000_000L
            val decodeSec = ((endNs - (firstTokenNs ?: endNs)).coerceAtLeast(1_000_000L)) / 1e9f
            val approxTokens = (fullText.length / 4).coerceAtLeast(chunks)
            val tokPerSec = if (approxTokens > 0) approxTokens / decodeSec else 0f

            send(
                AgentEvent.Completed(
                    fullText = fullText.toString().trim(),
                    telemetry = InferenceTelemetry(
                        ttftMs = ttftMs,
                        decodeTokensPerSec = tokPerSec,
                        approxTokens = approxTokens,
                        backend = activeBackend,
                    ),
                )
            )
        } catch (t: Throwable) {
            send(AgentEvent.Error(t.message ?: t::class.simpleName ?: "Inference failed"))
        } finally {
            runCatching { conversation.close() }
        }
    }.flowOn(Dispatchers.IO)

    override fun resolvePendingConfirmation(callId: String, approved: Boolean) {
        // Desktop toolset currently exposes only SAFE_AUTO tools.
    }
}

actual fun createPlatformEdgeEngine(): EdgeAgentEngine = DesktopEdgeAgentEngine()
