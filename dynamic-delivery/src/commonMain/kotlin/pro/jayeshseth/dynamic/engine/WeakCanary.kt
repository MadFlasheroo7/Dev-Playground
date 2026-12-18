package pro.jayeshseth.dynamic.engine

/**
 * ================================================================================================
 * WeakCanary: Multiplatform Weak Reference for ClassLoader Memory Reclamation Monitoring.
 * ================================================================================================
 *
 * Why this is needed for Finance / Fraud Kill-Switch:
 * In Android ART and the JVM, unlinking a `.dex` or `.jar` from disk does not immediately unmap
 * bytecode from memory if any reachable reference (e.g. static variable, singleton, hung coroutine)
 * pins the ClassLoader.
 *
 * [WeakCanary] holds a weak reference to the active ClassLoader without preventing garbage collection.
 * The watchdog checks `canary.get() == null` after triggering GC. If null, ART/JVM has completely
 * unmapped the bytecode from RAM.
 */
expect class WeakCanary<T : Any>(referent: T?) {
    /**
     * Returns the referenced object, or null if it was garbage-collected.
     */
    fun get(): T?
}
