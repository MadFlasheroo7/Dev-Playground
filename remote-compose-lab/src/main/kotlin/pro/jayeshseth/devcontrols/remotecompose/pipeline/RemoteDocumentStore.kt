package pro.jayeshseth.devcontrols.remotecompose.pipeline

import java.io.ByteArrayInputStream
import java.io.File
import java.io.InputStream
import java.util.concurrent.ConcurrentHashMap

/**
 * High-performance store for Remote Compose `.rc` binary payloads.
 * Supports thread-safe in-memory caching and optional persistence to the app's cache directory.
 */
class RemoteDocumentStore(
    private val storageDir: File? = null
) {
    private val memoryCache = ConcurrentHashMap<String, ByteArray>()

    /**
     * Stores a document payload under [key] in memory and optionally on disk.
     */
    fun store(key: String, payload: ByteArray) {
        memoryCache[key] = payload
        storageDir?.let { dir ->
            try {
                if (!dir.exists()) dir.mkdirs()
                val file = File(dir, "$key.rc")
                file.writeBytes(payload)
            } catch (e: Exception) {
                // Disk cache failure should not disrupt memory cache
            }
        }
    }

    /**
     * Retrieves document bytes for [key], querying memory first then disk.
     */
    fun get(key: String): ByteArray? {
        memoryCache[key]?.let { return it }

        storageDir?.let { dir ->
            val file = File(dir, "$key.rc")
            if (file.exists()) {
                val bytes = try {
                    file.readBytes()
                } catch (e: Exception) {
                    null
                }
                if (bytes != null) {
                    memoryCache[key] = bytes
                    return bytes
                }
            }
        }
        return null
    }

    /**
     * Returns an [InputStream] wrapping the document bytes for streaming decoders.
     */
    fun getInputStream(key: String): InputStream? {
        val bytes = get(key) ?: return null
        return ByteArrayInputStream(bytes)
    }

    /**
     * Returns whether [key] exists in memory or disk cache.
     */
    fun contains(key: String): Boolean {
        if (memoryCache.containsKey(key)) return true
        if (storageDir != null) {
            return File(storageDir, "$key.rc").exists()
        }
        return false
    }

    /**
     * Clears all cached documents from both memory and disk.
     */
    fun clear() {
        memoryCache.clear()
        storageDir?.listFiles { file -> file.extension == "rc" }?.forEach {
            try {
                it.delete()
            } catch (ignored: Exception) {}
        }
    }

    /**
     * Returns list of currently cached document keys.
     */
    fun listKeys(): List<String> {
        val set = mutableSetOf<String>()
        set.addAll(memoryCache.keys)
        storageDir?.listFiles { file -> file.extension == "rc" }?.forEach {
            set.add(it.nameWithoutExtension)
        }
        return set.toList()
    }
}
