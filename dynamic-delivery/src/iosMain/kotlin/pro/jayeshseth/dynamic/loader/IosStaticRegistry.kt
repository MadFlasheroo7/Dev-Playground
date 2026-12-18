package pro.jayeshseth.dynamic.loader

import pro.jayeshseth.dynamic.api.DynamicFeaturePlugin

/**
 * ================================================================================================
 * IosStaticRegistry: AOT Static Fallback Registry for Apple App Store & W^X Compliance.
 * ================================================================================================
 *
 * ARCHITECTURAL DEEP-DIVE: Why iOS Cannot Dynamically Load Bytecode:
 *
 * 1. Hardware/OS Security (W^X): The iOS Darwin kernel enforces Write XOR Execute memory protection.
 *    Non-jailbroken iOS devices forbid allocating memory pages that are simultaneously writable and
 *    executable. Downloading Mach-O native shared libraries (.dylib) from the internet and executing
 *    them is blocked at the kernel level.
 *
 * 2. Apple App Store Guideline 2.5.2:
 *    "Apps must be self-contained in their packages, and may not read or write data to other apps
 *     or download, install, or execute code which introduces new features or functionality."
 *
 * THE SOLUTION:
 * In Kotlin Multiplatform, dynamic features on iOS are compiled *statically* (AOT) into the final
 * iOS umbrella framework at build time. [IosStaticRegistry] registers factory providers for these
 * features.
 *
 * The host application code, user flows, and state machines remain 100% IDENTICAL across Android,
 * Desktop, and iOS!
 */
object IosStaticRegistry {

    private val registry = mutableMapOf<String, () -> DynamicFeaturePlugin>()

    /**
     * Registers a statically compiled feature factory on iOS.
     */
    fun registerFeature(featureId: String, factory: () -> DynamicFeaturePlugin) {
        registry[featureId] = factory
    }

    /**
     * Instantiates the statically registered feature plugin.
     *
     * @param featureId The ID of the target feature.
     * @return The instantiated [DynamicFeaturePlugin].
     * @throws IllegalStateException If the feature is not registered in the static registry.
     */
    fun loadFeature(featureId: String): DynamicFeaturePlugin {
        val factory = registry[featureId]
            ?: error("Static iOS feature '$featureId' is not registered in IosStaticRegistry.")
        return factory()
    }
}
