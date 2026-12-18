package pro.jayeshseth.devcontrols.edgeai

/** Hardware acceleration backend exposed in the Edge AI settings bar. */
enum class InferenceBackend(val label: String) {
    CPU("CPU"),
    GPU("GPU"),
    NPU("NPU"),
}

/** Safety classification for tool calls dispatched by the on-device model. */
enum class ToolRiskTier {
    /** Read-only probes, haptics, app launch, and update checks — auto-executed. */
    SAFE_AUTO,

    /** Secure settings, Kiosk/Cloak modes, and ADB shell recipes — requires 1-tap Confirm. */
    PRIVILEGED_CONFIRM,
}

/** Per-turn inference latency and throughput metrics shown in the Gallery-style pill. */
data class InferenceTelemetry(
    val ttftMs: Long,
    val decodeTokensPerSec: Float,
    val approxTokens: Int,
    val backend: InferenceBackend,
)

/** Pending privileged tool call awaiting user approval in the UI. */
data class PendingToolApproval(
    val callId: String,
    val toolName: String,
    val argsSummary: String,
    val riskReason: String,
)

/** Streaming events emitted by [EdgeAgentEngine.sendPrompt]. */
sealed interface AgentEvent {
    data class TokenDelta(val text: String) : AgentEvent
    data class ToolConfirmationRequired(val approval: PendingToolApproval) : AgentEvent
    data class ToolExecuted(
        val toolName: String,
        val argsSummary: String,
        val resultSummary: String,
        val tier: ToolRiskTier,
    ) : AgentEvent
    data class Completed(val fullText: String, val telemetry: InferenceTelemetry) : AgentEvent
    data class Error(val message: String) : AgentEvent
}
