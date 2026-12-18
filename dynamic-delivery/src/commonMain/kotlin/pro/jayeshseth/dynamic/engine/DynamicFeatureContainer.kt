package pro.jayeshseth.dynamic.engine

import kotlinx.coroutines.*
import pro.jayeshseth.dynamic.api.DynamicFeaturePlugin

/**
 * ================================================================================================
 * DynamicFeatureContainer: The Lifecycle Prison & Execution Sandbox for Dynamic Features.
 * ================================================================================================
 *
 * ARCHITECTURAL DEEP-DIVE: The "File-Deletion Illusion" in Linux / Android & POSIX Systems:
 *
 * When an Android app deletes a `.dex` file from disk using `file.delete()` (`unlink(2)`), the OS
 * simply removes the directory entry name. However:
 * 1. The underlying Linux inode and active `mmap` virtual memory pages remain allocated in RAM as long
 *    as Android's ART (Android Runtime) holds an open file descriptor.
 * 2. If any static variable, singleton, hung coroutine, or Compose SlotTable entry holds a reachable
 *    reference to any Class or object defined by that ClassLoader, the bytecode remains alive and executable!
 *
 * TO OVERCOME THIS:
 * [DynamicFeatureContainer] acts as a strict "lifecycle prison" around the loaded feature:
 *
 * 1. Isolated Coroutine Scope: All async jobs launched inside the feature are parented to [featureJob].
 *    On revocation, canceling [featureJob] instantly terminates hung network calls and dispatchers.
 * 2. Explicit Teardown: Calls [DynamicFeaturePlugin.onRevoke()] with isolated `runCatching` blocks.
 * 3. Reference Zeroing: Explicitly nullifies references to [pluginRef] and [classLoaderRef].
 * 4. Resource & File Lock Release: Cleans up Android [ResourcesLoader] or closes Desktop [URLClassLoader]
 *    (preventing Windows OS file locks).
 * 5. Disk Shredding: Recursively deletes the `.dex` / `.jar` and native cache from disk.
 * 6. Memory Watchdog Canary: Returns a [WeakCanary] so the host can verify that ART/JVM actually
 *    garbage-collected the ClassLoader from RAM.
 */
class DynamicFeatureContainer(
    val featureId: String,
    val version: Int,
    val installDirPath: String,
    classLoader: Any?,
    pluginInstance: DynamicFeaturePlugin,
    parentScope: CoroutineScope,
    private val onCleanupResources: () -> Unit = {},
    private val onShredFiles: (dirPath: String) -> Unit = {}
) {
    /** Strong reference to the plugin instance (nulled on revocation) */
    var pluginRef: DynamicFeaturePlugin? = pluginInstance
        private set

    /** Strong reference to the underlying ClassLoader (nulled on revocation) */
    var classLoaderRef: Any? = classLoader
        private set

    /**
     * Isolated supervisor job for this feature.
     * Canceling this job immediately terminates all coroutines launched by this feature
     * without canceling the parent host application's scope.
     */
    val featureJob: CompletableJob = SupervisorJob(parentScope.coroutineContext[Job])

    /**
     * The scoped coroutine context passed to the feature.
     */
    val featureScope: CoroutineScope = CoroutineScope(
        parentScope.coroutineContext + featureJob + CoroutineName("dfd-feature-$featureId")
    )

    /**
     * Weak canary reference to the ClassLoader for post-revocation GC verification.
     */
    val classLoaderCanary: WeakCanary<Any> = WeakCanary(classLoader)

    /**
     * Executes the Financial Fraud Kill-Switch / Emergency Purge.
     *
     * @param reason Security audit message explaining the revocation.
     * @return The [WeakCanary] to allow the watchdog to monitor memory reclamation.
     */
    fun revokeAndPurge(reason: String = "EMERGENCY_KILL_SWITCH"): WeakCanary<Any> {
        // Step 1: Cancel all in-flight coroutines immediately (frees ContinuationImpl objects from Dispatchers)
        featureJob.cancel(CancellationException("Feature $featureId revoked: $reason"))

        // Step 2: Invoke plugin synchronous teardown hook with exception isolation
        runCatching {
            pluginRef?.onRevoke()
        }

        // Step 3: Sever strong references to plugin and ClassLoader so they are eligible for GC
        pluginRef = null
        val loaderToClose = classLoaderRef
        classLoaderRef = null

        // Step 4: Close loader if it implements AutoCloseable (e.g. Desktop URLClassLoader on Java 7+)
        if (loaderToClose is AutoCloseable) {
            runCatching { loaderToClose.close() }
        }

        // Step 5: Unmount Android ResourcesLoader and close file descriptors
        runCatching {
            onCleanupResources()
        }

        // Step 6: Shred the files and caches on disk
        runCatching {
            onShredFiles(installDirPath)
        }

        // Step 7: Return the canary for watchdog monitoring
        return classLoaderCanary
    }
}
