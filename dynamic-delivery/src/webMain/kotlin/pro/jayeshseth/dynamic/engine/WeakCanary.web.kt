package pro.jayeshseth.dynamic.engine

/**
 * Web (JS/Wasm) implementation of [WeakCanary].
 */
actual class WeakCanary<T : Any> actual constructor(private val referent: T?) {
    actual fun get(): T? = referent
}
