package pro.jayeshseth.dynamic.resources

import android.content.Context
import android.content.res.loader.ResourcesLoader
import android.content.res.loader.ResourcesProvider
import android.os.Build
import android.os.ParcelFileDescriptor
import androidx.annotation.RequiresApi
import java.io.Closeable
import java.io.File

/**
 * ================================================================================================
 * AndroidAssetMount: Native Resource & Font Injection using Android API 30+ ResourcesLoader.
 * ================================================================================================
 *
 * ARCHITECTURAL DEEP-DIVE: Why Traditional Android Dynamic Resources Cause Integer ID Collisions:
 *
 * In legacy Android View systems, `aapt2` assigns 32-bit integer IDs (e.g. `0x7f080001`) to XML drawables.
 * If two dynamically loaded libraries were compiled independently, their resource IDs collide, crashing
 * the app or displaying the wrong image.
 *
 * HOW COMPOSE MULTIPLATFORM (CMP Res) & ANDROID 11+ (API 30+) SOLVES THIS:
 * 1. CMP Resources uses relative file paths inside `assets/composeResources/<package_name>/...`
 *    rather than integer IDs.
 * 2. On Android 11+ (minSdk 30 in this project), Android provides the public [ResourcesLoader] API.
 * 3. By mounting the downloaded `.zip` / `.apk` directly into the host's [Context.resources] via
 *    [ResourcesProvider.loadFromApk], all fonts (e.g., `Font()`), images, and strings become
 *    natively discoverable across the entire Android app.
 * 4. On Financial Fraud Revocation, calling [close] removes the loader and closes native `mmap`
 *    file descriptors immediately!
 */
@RequiresApi(Build.VERSION_CODES.R)
class AndroidAssetMount(
    private val context: Context,
    featureArchiveFile: File
) : Closeable {

    private val pfd: ParcelFileDescriptor =
        ParcelFileDescriptor.open(featureArchiveFile, ParcelFileDescriptor.MODE_READ_ONLY)

    private val provider: ResourcesProvider = ResourcesProvider.loadFromApk(pfd)

    private val loader: ResourcesLoader = ResourcesLoader().apply {
        addProvider(provider)
    }

    init {
        // Mount the dynamic feature assets into the active Android Context
        context.resources.addLoaders(loader)
    }

    /**
     * Unmounts the dynamic resources and releases OS file descriptors.
     * Called during normal teardown or the Financial Fraud Kill-Switch.
     */
    override fun close() {
        runCatching { context.resources.removeLoaders(loader) }
        runCatching { provider.close() }
        runCatching { pfd.close() }
    }
}
