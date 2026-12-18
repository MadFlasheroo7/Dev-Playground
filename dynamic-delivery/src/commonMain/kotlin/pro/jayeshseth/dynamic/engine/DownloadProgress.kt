package pro.jayeshseth.dynamic.engine

import kotlinx.serialization.Serializable

/**
 * ================================================================================================
 * DownloadProgress: Real-Time Network Streaming Progress Event.
 * ================================================================================================
 */
@Serializable
data class DownloadProgress(
    /** Total bytes read from the network so far */
    val bytesDownloaded: Long,

    /** Total expected size from Content-Length header (-1L if chunked/unknown) */
    val totalBytes: Long,

    /** Normalized progress from 0.0f to 1.0f */
    val progress: Float
) {
    /** Formatted integer percentage (0 to 100) */
    val percentage: Int get() = (progress * 100).toInt().coerceIn(0, 100)

    /** Human-readable string representation (e.g. "4.2 MB / 12.0 MB (35%)") */
    fun formattedProgress(): String {
        val downloadedMb = bytesDownloaded / (1024f * 1024f)
        val mbStr = ((downloadedMb * 10).toInt() / 10f).toString()

        return if (totalBytes > 0) {
            val totalMb = totalBytes / (1024f * 1024f)
            val totalMbStr = ((totalMb * 10).toInt() / 10f).toString()
            "$mbStr MB / $totalMbStr MB ($percentage%)"
        } else {
            "$mbStr MB ($percentage%)"
        }
    }
}
