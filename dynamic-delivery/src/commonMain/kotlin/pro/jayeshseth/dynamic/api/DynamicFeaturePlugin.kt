package pro.jayeshseth.dynamic.api

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import kotlinx.coroutines.flow.StateFlow
import kotlinx.serialization.json.JsonObject

/**
 * ================================================================================================
 * HostEnvironment: Services exposed by the Host Application to the dynamically loaded feature.
 * ================================================================================================
 *
 * Why this interface exists:
 * The dynamic feature module cannot have a direct compile-time dependency on the host application's
 * internal classes (to prevent circular ClassLoader dependencies and maintain strict decoupling).
 * Instead, the host supplies this controlled environment instance to the plugin.
 */
interface HostEnvironment {
    /**
     * Observable state flow representing the currently authenticated user ID (or null for guests).
     * Used by features to initialize user-specific settings or identify risk context.
     */
    val currentUserId: StateFlow<String?>

    /**
     * Host navigation router hook. Allows the dynamic feature to ask the host app
     * to navigate to a destination route (e.g. "home", "settings", "profile").
     *
     * @param route The destination route identifier.
     * @param payload Optional JSON data passed to the destination screen.
     */
    fun navigateTo(route: String, payload: JsonObject = JsonObject(emptyMap()))

    /**
     * Request the host app navigation system to pop the current screen / backstack.
     */
    fun popBackStack()

    /**
     * Centralized analytics, telemetry, and error logging hook.
     */
    fun logEvent(event: String, parameters: Map<String, String> = emptyMap())
}

/**
 * ================================================================================================
 * DynamicFeaturePlugin: Master Contract for All Dynamic Features in Compose Multiplatform.
 * ================================================================================================
 *
 * ARCHITECTURAL DEEP-DIVE: Why this interface pattern is used instead of Java Reflection:
 *
 * In Kotlin Compose, every function marked with `@Composable` undergoes IR (Intermediate Representation)
 * bytecode rewriting by the Compose Compiler plugin. The compiler modifies the method signature to inject
 * hidden synthetic parameters:
 *
 *   Source code:
 *     @Composable fun Screen(modifier: Modifier)
 *
 *   Compiled JVM bytecode:
 *     fun Screen(modifier: Modifier, $composer: Composer?, $changed: Int)
 *
 * If you attempt to invoke a Composable function using raw Java reflection (`Method.invoke()`), it will
 * crash because:
 * 1. You cannot manually instantiate or pass the active Compose [Composer] or SlotTable.
 * 2. The `$changed` integer bitmask varies based on parameter counts and default arguments, breaking
 *    across Compose Compiler releases.
 *
 * THE SOLUTION:
 * By declaring `@Composable fun Content(...)` inside this shared interface compiled with the Compose Compiler,
 * the interface method carries the exact synthetic `$composer` and `$changed` parameters in its bytecode.
 * When the host app calls `plugin.Content(...)`, the host's active Compose tree, SlotTable, and
 * CompositionLocalMap are automatically and seamlessly passed into the loaded plugin's code without
 * any reflection!
 */
interface DynamicFeaturePlugin {
    /**
     * Manifest describing this plugin's metadata, ID, version, and ABI contract.
     */
    val manifest: FeatureManifest

    /**
     * Lifecycle initialization: Called once immediately after the ClassLoader instantiates the plugin,
     * before any UI is mounted to the screen.
     *
     * @param hostEnvironment Services provided by the host application.
     */
    fun onInitialize(hostEnvironment: HostEnvironment) {}

    /**
     * Primary Composable UI entry point.
     * Renders the root screen of the dynamic feature.
     *
     * @param args Arguments passed into this feature screen (e.g. cart ID, document ID).
     * @param hostEnvironment Host app services for navigation and user context.
     * @param modifier Compose layout modifier provided by the host container.
     */
    @Composable
    fun Content(
        args: JsonObject,
        hostEnvironment: HostEnvironment,
        modifier: Modifier
    )

    /**
     * Financial Fraud & Security Kill-Switch Hook:
     * Called synchronously when a fraud revocation or emergency kill-switch is activated.
     *
     * Responsibilities:
     * 1. Cancel any active sockets or HTTP polling jobs.
     * 2. Zero-out sensitive data (tokens, private keys, payment card memory) from memory.
     * 3. Prepare for immediate ClassLoader unmapping and disk file shredding.
     */
    fun onRevoke() {}

    /**
     * Normal Teardown Hook:
     * Called when the user navigates away or when the feature is uninstalled by the user.
     */
    fun onDispose() {}
}
