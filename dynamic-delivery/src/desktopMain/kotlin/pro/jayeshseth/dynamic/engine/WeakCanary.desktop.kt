package pro.jayeshseth.dynamic.engine

import java.lang.ref.WeakReference

/**
 * Desktop JVM implementation of [WeakCanary] using [java.lang.ref.WeakReference].
 */
actual class WeakCanary<T : Any> actual constructor(referent: T?) {
    private val weakRef = WeakReference(referent)

    actual fun get(): T? = weakRef.get()
}
