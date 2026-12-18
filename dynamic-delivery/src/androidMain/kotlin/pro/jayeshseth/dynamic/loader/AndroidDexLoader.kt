package pro.jayeshseth.dynamic.loader

import android.content.Context
import dalvik.system.DexClassLoader
import pro.jayeshseth.dynamic.api.DynamicFeaturePlugin
import java.io.File

/**
 * ================================================================================================
 * AndroidDexLoader: Loads Verified Android Dalvik Executable (.dex) Archives at Runtime.
 * ================================================================================================
 *
 * ARCHITECTURAL DEEP-DIVE: Android 14+ (API 34 - 37) Writable DEX Security Enforcement:
 *
 * Starting in Android 14 (compileSdk 37 in this project), Android's ART (Android Runtime) strictly
 * blocks loading any `.dex` or `.apk` file that has write permissions enabled on disk:
 *
 *   java.lang.SecurityException: Writable dex file '.../classes.dex' is not allowed.
 *
 * This security feature prevents local processes or exploit chains from overwriting a verified
 * DEX file between the time of verification and the time of execution (Time-Of-Check to Time-Of-Use).
 *
 * Therefore, [verifiedDexArchive.setReadOnly()] MUST be invoked immediately before instantiating
 * [DexClassLoader].
 */
object AndroidDexLoader {

    /**
     * Instantiates a sandboxed [DexClassLoader] and resolves the [DynamicFeaturePlugin] entry point.
     *
     * @param context Host application Android context.
     * @param verifiedDexArchive The verified archive file on disk (residing in `context.codeCacheDir`).
     * @param entryClassName The fully qualified class name specified in the manifest.
     * @return Pair containing the active [DexClassLoader] handle and the instantiated [DynamicFeaturePlugin].
     */
    fun loadFeature(
        context: Context,
        verifiedDexArchive: File,
        entryClassName: String
    ): Pair<DexClassLoader, DynamicFeaturePlugin> {
        // Step 1: Mandatory Android 14+ security check - lock file permissions to read-only
        check(verifiedDexArchive.setReadOnly()) {
            "Security violation: Failed to mark DEX archive read-only: ${verifiedDexArchive.absolutePath}"
        }

        // Step 2: Construct the sandwich bridge to isolate private dependencies
        val bridgeLoader = FilteringBridgeClassLoader(
            hostClassLoader = context.classLoader
        )

        // Step 3: Instantiate DexClassLoader.
        // Note: optimizedDirectory (param 2) is deprecated and ignored on Android 8.0+ (API 26+)
        // because ART automatically manages the .odex/.vdex compilation in its private directory.
        val dexClassLoader = DexClassLoader(
            verifiedDexArchive.absolutePath,
            null,
            null,
            bridgeLoader
        )

        // Step 4: Load and instantiate the plugin class
        val pluginClass = dexClassLoader.loadClass(entryClassName)
        val constructor = pluginClass.getDeclaredConstructor()
        constructor.isAccessible = true
        val pluginInstance = constructor.newInstance() as DynamicFeaturePlugin

        return Pair(dexClassLoader, pluginInstance)
    }
}
