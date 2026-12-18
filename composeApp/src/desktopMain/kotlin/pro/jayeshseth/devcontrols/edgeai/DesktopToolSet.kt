package pro.jayeshseth.devcontrols.edgeai

import com.google.ai.edge.litertlm.Tool
import com.google.ai.edge.litertlm.ToolParam
import com.google.ai.edge.litertlm.ToolSet

/**
 * Desktop JVM [ToolSet] so the same FunctionGemma / LiteRT-LM prompt loop
 * can be exercised on Linux/macOS/Windows without an Android device.
 */
class DesktopToolSet(
    private val onToolExecuted: (AgentEvent.ToolExecuted) -> Unit,
) : ToolSet {

    @Tool(description = "Check for DevControls or dynamic plugin updates.")
    fun check_for_updates(
        @ToolParam(description = "Target: devcontrols, dynamic_plugins, or all") target: String,
    ): Map<String, Any> {
        val result = mapOf(
            "status" to "up_to_date",
            "target" to target,
            "platform" to System.getProperty("os.name", "Desktop"),
            "note" to "Desktop manifest check completed (no pending remote delta).",
        )
        onToolExecuted(
            AgentEvent.ToolExecuted(
                toolName = "check_for_updates",
                argsSummary = "target=$target",
                resultSummary = "up_to_date (${result["platform"]})",
                tier = ToolRiskTier.SAFE_AUTO,
            )
        )
        return result
    }

    @Tool(description = "Run a read-only desktop host diagnostic probe.")
    fun run_info_probe(
        @ToolParam(description = "Probe name: os, jvm, or memory") probe: String,
    ): Map<String, Any> {
        val rt = Runtime.getRuntime()
        val info = when (probe.lowercase()) {
            "memory" -> mapOf(
                "free_mb" to (rt.freeMemory() / (1024 * 1024)),
                "total_mb" to (rt.totalMemory() / (1024 * 1024)),
                "max_mb" to (rt.maxMemory() / (1024 * 1024)),
            )
            "jvm" -> mapOf(
                "java_version" to System.getProperty("java.version", "unknown"),
                "vm_name" to System.getProperty("java.vm.name", "unknown"),
            )
            else -> mapOf(
                "os" to System.getProperty("os.name", "unknown"),
                "arch" to System.getProperty("os.arch", "unknown"),
            )
        }
        onToolExecuted(
            AgentEvent.ToolExecuted(
                toolName = "run_info_probe",
                argsSummary = "probe=$probe",
                resultSummary = info.entries.joinToString { "${it.key}=${it.value}" },
                tier = ToolRiskTier.SAFE_AUTO,
            )
        )
        return info
    }
}
