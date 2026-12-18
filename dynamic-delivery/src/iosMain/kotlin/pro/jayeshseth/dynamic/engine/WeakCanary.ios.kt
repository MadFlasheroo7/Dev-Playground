package pro.jayeshseth.dynamic.engine

import kotlin.native.ref.WeakReference

/**
 * iOS implementation of [WeakCanary] using Kotlin/Native [kotlin.native.ref.WeakReference].
 */
@OptIn(kotlin.experimental.ExperimentalNativeApi::class)
actual class WeakCanary<T : Any> actual constructor(referent: T?) {
    private val weakRef = referent?.let { WeakReference(it) }

    actual fun get(): T? = weakRef?.get()
}
