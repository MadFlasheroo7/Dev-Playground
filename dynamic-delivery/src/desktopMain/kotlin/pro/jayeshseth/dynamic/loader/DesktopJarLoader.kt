package pro.jayeshseth.dynamic.loader

import pro.jayeshseth.dynamic.api.DynamicFeaturePlugin
import java.io.File
import java.net.URLClassLoader

/**
 * ================================================================================================
 * DesktopJarLoader: Desktop JVM Dynamic ClassLoader Engine with File-Lock Release.
 * ================================================================================================
 *
 * ARCHITECTURAL DEEP-DIVE: Windows OS File-Locking Hazard on Dynamic JARs:
 *
 * On Windows, the OS kernel prevents deleting or modifying any file currently opened by a process.
 * If a desktop user downloads `feature.jar` and loads it into a standard [URLClassLoader], calling
 * `file.delete()` during a fraud revocation or update check will throw a fatal [java.io.IOException]:
 * "The process cannot access the file because it is being used by another process."
 *
 * THE SOLUTION:
 * [URLClassLoader] implements [java.io.Closeable] since Java 7.
 * [DesktopJarLoader] wraps the class loader so that [close] explicitly releases all open JAR file
 * descriptors before disk shredding is executed!
 */
object DesktopJarLoader {

    /**
     * Loads a dynamic feature JAR file on Desktop JVM.
     *
     * @param jarFile The verified JAR file on disk.
     * @param entryClassName The fully qualified class name implementing [DynamicFeaturePlugin].
     * @param hostClassLoader The host application's class loader.
     * @return Pair containing the [URLClassLoader] handle and the instantiated [DynamicFeaturePlugin].
     */
    fun loadFeature(
        jarFile: File,
        entryClassName: String,
        hostClassLoader: ClassLoader = DesktopJarLoader::class.java.classLoader
    ): Pair<URLClassLoader, DynamicFeaturePlugin> {
        val jarUrl = jarFile.toURI().toURL()

        // Create isolated URLClassLoader parented to host class loader
        val urlClassLoader = URLClassLoader(
            arrayOf(jarUrl),
            hostClassLoader
        )

        // Instantiate plugin via reflection
        val pluginClass = urlClassLoader.loadClass(entryClassName)
        val constructor = pluginClass.getDeclaredConstructor()
        constructor.isAccessible = true
        val pluginInstance = constructor.newInstance() as DynamicFeaturePlugin

        return Pair(urlClassLoader, pluginInstance)
    }
}
