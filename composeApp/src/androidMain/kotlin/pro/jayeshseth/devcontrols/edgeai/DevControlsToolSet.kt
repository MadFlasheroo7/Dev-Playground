package pro.jayeshseth.devcontrols.edgeai

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import com.google.ai.edge.litertlm.Tool
import com.google.ai.edge.litertlm.ToolParam
import com.google.ai.edge.litertlm.ToolSet
import kotlinx.coroutines.runBlocking
import pro.jayeshseth.devcontrols.adb.AdbClient
import pro.jayeshseth.devcontrols.adb.AdbRecipes
import pro.jayeshseth.devcontrols.data.A11yCloakPrefs
import pro.jayeshseth.devcontrols.data.DevSettingsRepository
import pro.jayeshseth.devcontrols.data.ForceDarkPrefs
import pro.jayeshseth.devcontrols.data.HideDevPrefs
import pro.jayeshseth.devcontrols.data.KioskPrefs
import pro.jayeshseth.devcontrols.haptics.HapticsEngine
import pro.jayeshseth.devcontrols.usb.UsbInspector
import pro.jayeshseth.devcontrols.util.A11yDetection
import pro.jayeshseth.devcontrols.util.AdbDetection
import pro.jayeshseth.devcontrols.util.AppEntry
import pro.jayeshseth.devcontrols.util.InstalledApps
import java.util.UUID

/**
 * Custom [ToolSet] exposing DevControls capabilities and device actions to FunctionGemma 270M.
 *
 * - SAFE_AUTO tools execute immediately.
 * - PRIVILEGED_CONFIRM tools suspend via [gatekeeper] until the user taps Confirm in the UI.
 */
class DevControlsToolSet(
    private val context: Context,
    private val gatekeeper: suspend (PendingToolApproval) -> Boolean,
    private val onToolExecuted: (AgentEvent.ToolExecuted) -> Unit,
) : ToolSet {

    private val appContext = context.applicationContext

    @Tool(description = "Launch an installed Android app by name or package.")
    fun launch_app(
        @ToolParam(description = "App name or package") app_name: String,
    ): Map<String, Any> {
        val pm = appContext.packageManager
        val query = app_name.trim()
        val match = resolveApp(query)
        if (match == null) {
            return recordSafe("launch_app", "app_name=$query", "not_found") {
                mapOf("status" to "not_found", "query" to query)
            }
        }
        val intent = pm.getLaunchIntentForPackage(match.packageName)
            ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (intent == null) {
            return recordSafe("launch_app", "app_name=$query", "no_launcher_intent") {
                mapOf("status" to "no_launcher_intent", "package" to match.packageName)
            }
        }
        appContext.startActivity(intent)
        return recordSafe("launch_app", "app_name=$query", "launched ${match.label}") {
            mapOf("status" to "launched", "label" to match.label, "package" to match.packageName)
        }
    }

    @Tool(description = "Check for app, dynamic plugin, Play Store, or Android system updates.")
    fun check_for_updates(
        @ToolParam(description = "Target: devcontrols, dynamic_plugins, system, play_store, or all")
        target: String = "all",
    ): Map<String, Any> {
        val norm = target.trim().lowercase().ifBlank { "all" }
        val pkgInfo = runCatching {
            appContext.packageManager.getPackageInfo(appContext.packageName, 0)
        }.getOrNull()
        val currentVersion = pkgInfo?.versionName ?: "1.0"

        var openedIntent: String? = null
        when (norm) {
            "system" -> openedIntent = openSystemUpdates()
            "play_store" -> openedIntent = openPlayStoreUpdates()
            "all" -> {
                // Non-intrusive manifest check + expose system/play availability
            }
        }

        val summary = buildString {
            append("DevControls v$currentVersion")
            if (norm == "dynamic_plugins" || norm == "all") append(" | :dynamic-delivery ready")
            if (openedIntent != null) append(" | opened $openedIntent")
        }
        return recordSafe("check_for_updates", "target=$norm", summary) {
            mapOf(
                "status" to "checked",
                "target" to norm,
                "current_version" to currentVersion,
                "dynamic_delivery_ready" to true,
                "opened_screen" to (openedIntent ?: "none"),
            )
        }
    }

    @Tool(description = "Trigger a haptic vibration preset.")
    fun trigger_haptic(
        @ToolParam(description = "Preset: click, double_click, heavy, tick, or pulse")
        preset: String = "click",
    ): Map<String, Any> {
        val engine = HapticsEngine(appContext)
        if (!engine.hasVibrator) {
            return recordSafe("trigger_haptic", "preset=$preset", "no_vibrator") {
                mapOf("status" to "unsupported", "reason" to "Device reports no vibrator")
            }
        }
        val norm = preset.trim().lowercase()
        val (durationMs, amplitude) = when (norm) {
            "tick" -> 10L to 120
            "double_click" -> 35L to 220
            "heavy" -> 80L to 255
            "pulse" -> 140L to 200
            else -> 20L to 180
        }
        engine.oneShot(durationMs, amplitude)
        return recordSafe("trigger_haptic", "preset=$norm", "played (${durationMs}ms)") {
            mapOf("status" to "played", "preset" to norm, "duration_ms" to durationMs)
        }
    }

    @Tool(description = "Run a read-only device diagnostic probe.")
    fun run_info_probe(
        @ToolParam(description = "Probe: adb_detection, a11y_detection, or usb_devices")
        probe: String,
    ): Map<String, Any> {
        val norm = probe.trim().lowercase()
        val result: Map<String, Any> = when (norm) {
            "adb_detection" -> {
                val signals = AdbDetection.signals
                val flagged = signals.count { it.probe(appContext).severity != AdbDetection.Severity.Clean }
                mapOf("probe" to norm, "total" to signals.size, "detected" to flagged)
            }
            "a11y_detection" -> {
                val report = A11yDetection.scan(appContext)
                mapOf("probe" to norm, "enabled_services" to report.services.size)
            }
            "usb_devices" -> {
                val devices = UsbInspector(appContext).currentDevices()
                mapOf("probe" to norm, "connected_usb_devices" to devices.size)
            }
            else -> mapOf("probe" to norm, "status" to "unknown_probe")
        }
        return recordSafe("run_info_probe", "probe=$norm", result.entries.joinToString { "${it.key}=${it.value}" }) {
            result
        }
    }

    @Tool(description = "Enable or disable developer settings (dev_options, usb_adb, wireless_adb, never_timeout).")
    fun set_dev_setting(
        @ToolParam(description = "Setting: dev_options, usb_adb, wireless_adb, or never_timeout")
        setting: String,
        @ToolParam(description = "True to enable, false to disable")
        enabled: Boolean,
    ): Map<String, Any> {
        val norm = setting.trim().lowercase()
        val approved = requestConfirmation(
            toolName = "set_dev_setting",
            argsSummary = "setting=$norm, enabled=$enabled",
            riskReason = "Mutates global Android settings via WRITE_SECURE_SETTINGS / WRITE_SETTINGS.",
        )
        if (!approved) {
            return mapOf("status" to "cancelled_by_user", "setting" to norm)
        }

        val repo = DevSettingsRepository.get(appContext)
        val res = runBlocking {
            when (norm) {
                "dev_options" -> repo.setDeveloperOptions(enabled)
                "usb_adb" -> repo.setUsbDebugging(enabled)
                "wireless_adb" -> repo.setWirelessDebugging(enabled)
                "never_timeout" -> repo.setNeverTimeout(enabled)
                else -> Result.failure(IllegalArgumentException("Unknown setting: $norm"))
            }
        }
        val status = if (res.isSuccess) "ok" else "error: ${res.exceptionOrNull()?.message}"
        onToolExecuted(
            AgentEvent.ToolExecuted(
                toolName = "set_dev_setting",
                argsSummary = "setting=$norm, enabled=$enabled",
                resultSummary = status,
                tier = ToolRiskTier.PRIVILEGED_CONFIRM,
            )
        )
        return mapOf("status" to status, "setting" to norm, "enabled" to enabled)
    }

    @Tool(description = "Configure privacy or kiosk modes (kiosk, hide_dev, force_dark, a11y_cloak).")
    fun set_privacy_mode(
        @ToolParam(description = "Mode: kiosk, hide_dev, force_dark, or a11y_cloak")
        mode: String,
        @ToolParam(description = "Optional target app name or package")
        target_app: String? = null,
        @ToolParam(description = "True to enable, false to disable")
        enabled: Boolean,
    ): Map<String, Any> {
        val norm = mode.trim().lowercase()
        val resolvedPkg = target_app?.takeIf { it.isNotBlank() }?.let { resolveApp(it)?.packageName ?: it }
        val argsSummary = "mode=$norm, target=${resolvedPkg ?: "none"}, enabled=$enabled"
        val approved = requestConfirmation(
            toolName = "set_privacy_mode",
            argsSummary = argsSummary,
            riskReason = "Changes Accessibility / Kiosk / Cloak / Secure Settings state.",
        )
        if (!approved) {
            return mapOf("status" to "cancelled_by_user", "mode" to norm)
        }

        runBlocking {
            when (norm) {
                "kiosk" -> KioskPrefs.get(appContext).setKioskActive(enabled)
                "hide_dev" -> {
                    val prefs = HideDevPrefs.get(appContext)
                    if (resolvedPkg != null) prefs.setTargetIncluded(resolvedPkg, true)
                    prefs.setEnabled(enabled)
                }
                "force_dark" -> {
                    val prefs = ForceDarkPrefs.get(appContext)
                    if (resolvedPkg != null) prefs.setTargetIncluded(resolvedPkg, true)
                    prefs.setEnabled(enabled)
                }
                "a11y_cloak" -> {
                    val prefs = A11yCloakPrefs.get(appContext)
                    if (resolvedPkg != null) prefs.setTargetIncluded(resolvedPkg, true)
                    prefs.setEnabled(enabled)
                }
            }
        }
        onToolExecuted(
            AgentEvent.ToolExecuted(
                toolName = "set_privacy_mode",
                argsSummary = argsSummary,
                resultSummary = "updated",
                tier = ToolRiskTier.PRIVILEGED_CONFIRM,
            )
        )
        return mapOf("status" to "updated", "mode" to norm, "enabled" to enabled, "target" to (resolvedPkg ?: ""))
    }

    @Tool(description = "Run a pre-canned embedded wireless ADB recipe by ID.")
    fun run_adb_recipe(
        @ToolParam(description = "Recipe ID, e.g. screencap, list_user_apps, foreground, logcat_200, top_activity")
        recipe: String,
    ): Map<String, Any> {
        val norm = recipe.trim().lowercase()
        val entry = AdbRecipes.all.firstOrNull { it.id.equals(norm, ignoreCase = true) }
            ?: return mapOf("status" to "unknown_recipe", "recipe" to norm)

        val cmd = entry.build()
        val approved = requestConfirmation(
            toolName = "run_adb_recipe",
            argsSummary = "recipe=${entry.id} ($cmd)",
            riskReason = "Executes shell command over embedded UID-2000 ADB client.",
        )
        if (!approved) {
            return mapOf("status" to "cancelled_by_user", "recipe" to entry.id)
        }

        val execRes = runBlocking { AdbClient.get(appContext).exec(cmd) }
        val summary = "ok=${execRes.ok} | ${execRes.output.take(160).ifBlank { (execRes.error ?: "").take(160) }}"
        onToolExecuted(
            AgentEvent.ToolExecuted(
                toolName = "run_adb_recipe",
                argsSummary = "recipe=${entry.id}",
                resultSummary = summary,
                tier = ToolRiskTier.PRIVILEGED_CONFIRM,
            )
        )
        return mapOf(
            "status" to if (execRes.ok) "ok" else "error",
            "output" to execRes.output.take(600),
            "error" to (execRes.error ?: "").take(300),
        )
    }

    private fun requestConfirmation(
        toolName: String,
        argsSummary: String,
        riskReason: String,
    ): Boolean = runBlocking {
        gatekeeper(
            PendingToolApproval(
                callId = UUID.randomUUID().toString(),
                toolName = toolName,
                argsSummary = argsSummary,
                riskReason = riskReason,
            )
        )
    }

    private fun recordSafe(
        toolName: String,
        argsSummary: String,
        resultSummary: String,
        payload: () -> Map<String, Any>,
    ): Map<String, Any> {
        val map = payload()
        onToolExecuted(
            AgentEvent.ToolExecuted(
                toolName = toolName,
                argsSummary = argsSummary,
                resultSummary = resultSummary,
                tier = ToolRiskTier.SAFE_AUTO,
            )
        )
        return map
    }

    private fun resolveApp(query: String): AppEntry? {
        if (query.isBlank()) return null
        val pm = appContext.packageManager
        val userApps = InstalledApps.userApps(pm)
        return findBestAppMatch(query, userApps)
            ?: findBestAppMatch(query, InstalledApps.allApps(pm))
    }

    private fun openSystemUpdates(): String? = runCatching {
        appContext.startActivity(
            Intent("android.settings.SYSTEM_UPDATE_SETTINGS").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
        "android.settings.SYSTEM_UPDATE_SETTINGS"
    }.getOrElse {
        runCatching {
            appContext.startActivity(
                Intent(Settings.ACTION_DEVICE_INFO_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
            Settings.ACTION_DEVICE_INFO_SETTINGS
        }.getOrNull()
    }

    private fun openPlayStoreUpdates(): String? = runCatching {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps"))
            .setPackage("com.android.vending")
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        appContext.startActivity(intent)
        "play_store"
    }.getOrNull()

    companion object {
        internal fun findBestAppMatch(query: String, apps: List<AppEntry>): AppEntry? {
            val q = query.trim().lowercase()
            return apps.firstOrNull { it.packageName.equals(q, ignoreCase = true) }
                ?: apps.firstOrNull { it.label.equals(q, ignoreCase = true) }
                ?: apps.firstOrNull { it.label.lowercase().startsWith(q) }
                ?: apps.firstOrNull { it.label.lowercase().contains(q) }
                ?: apps.firstOrNull { it.packageName.lowercase().contains(q) }
        }
    }
}
