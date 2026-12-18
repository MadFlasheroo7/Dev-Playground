package pro.jayeshseth.dynamic.loader

/**
 * ================================================================================================
 * FilteringBridgeClassLoader: The Sandwich ClassLoader Enforcing Dependency Isolation.
 * ================================================================================================
 *
 * ARCHITECTURAL DEEP-DIVE: Why Standard Parent-First Delegation Breaks Dynamic Plugins:
 *
 * In standard Java/Android classloading, a child [dalvik.system.DexClassLoader] delegates ALL lookups
 * to its parent ([android.app.Application] PathClassLoader) before searching its own `.dex`.
 *
 * This introduces a dangerous "Silent Dependency Hijacking" vulnerability:
 * If the Host Application bundles an older library (e.g., `com.squareup.okhttp3:4.9.0`), and a dynamic
 * feature bundles a newer version (e.g., `com.squareup.okhttp3:4.12.0`), parent-first delegation silently
 * forces the feature to execute the host's older classes, causing runtime [NoSuchMethodError] or [LinkageError]!
 *
 * THE SANDWICH SOLUTION:
 * [FilteringBridgeClassLoader] sits directly between the Host App's ClassLoader and the Feature's DexClassLoader:
 *
 *   [BootClassLoader] (System: java.*, android.*, dalvik.*)
 *          ▲
 *          │
 *   [FilteringBridgeClassLoader]  <-- The Gatekeeper
 *          ▲                          Delegates ONLY explicitly shared packages
 *          │                          Rejects everything else to force child isolation!
 *   [DexClassLoader] (Feature code + private bundled dependencies)
 */
class FilteringBridgeClassLoader(
    private val hostClassLoader: ClassLoader,
    bootClassLoader: ClassLoader? = hostClassLoader.parent
) : ClassLoader(bootClassLoader) {

    companion object {
        /**
         * The explicit allowlist of frameworks and contract APIs that MUST be singletons
         * shared with the host application.
         */
        val SHARED_HOST_PREFIXES = arrayOf(
            // Kotlin language runtime & standard library
            "kotlin.",
            "kotlinx.coroutines.",
            "kotlinx.serialization.",

            // Jetpack Compose & AndroidX lifecycle
            "androidx.compose.",
            "androidx.lifecycle.",
            "androidx.savedstate.",

            // Compose Multiplatform & Skiko (Desktop / Android Skia graphics)
            "org.jetbrains.compose.",
            "org.jetbrains.skia.",
            "org.jetbrains.skiko.",

            // Shared Host-Feature Plugin Contract
            "pro.jayeshseth.dynamic.api."
        )
    }

    @Throws(ClassNotFoundException::class)
    override fun loadClass(name: String, resolve: Boolean): Class<*> {
        // Step 1: Always delegate system/boot classes (java.*, android.*, dalvik.*) first
        try {
            return super.loadClass(name, resolve)
        } catch (_: ClassNotFoundException) {
            // Not a boot class; proceed to allowlist evaluation
        }

        // Step 2: Delegate shared Compose, Coroutines, and Contract classes to the Host ClassLoader
        if (SHARED_HOST_PREFIXES.any { prefix -> name.startsWith(prefix) }) {
            return hostClassLoader.loadClass(name)
        }

        // Step 3: Block delegation for all private packages.
        // Throwing ClassNotFoundException forces the child DexClassLoader to load its own
        // private classes and bundled third-party dependencies from its own classes.dex!
        throw ClassNotFoundException("Package '$name' is isolated from Host ClassLoader.")
    }
}
