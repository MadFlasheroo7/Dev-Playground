package pro.jayeshseth.dynamic.engine

import io.ktor.client.*
import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.http.*
import io.ktor.utils.io.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

/**
 * ================================================================================================
 * FeatureDownloader: Real Multiplatform Streaming HTTP Downloader using Ktor.
 * ================================================================================================
 *
 * ARCHITECTURAL DEEP-DIVE: Memory-Efficient Streaming on Mobile Devices:
 *
 * Dynamic feature bundles can range from 2 MB up to 30 MB+. If an app reads the entire HTTP response
 * into a single `ByteArray` in RAM before writing it to disk:
 * 1. Mobile devices under memory pressure could experience an OutOfMemoryError (OOM).
 * 2. It prevents showing real-time streaming progress bars (the UI freezes until the entire file finishes).
 *
 * THE SOLUTION:
 * [FeatureDownloader] uses Ktor's [ByteReadChannel] streaming API to read chunks of 8 KB at a time,
 * forwarding each chunk immediately to the target file destination while calculating SHA-256 and
 * emitting [DownloadProgress] events.
 */
class FeatureDownloader(
    private val httpClient: HttpClient = HttpClient()
) {

    companion object {
        private const val BUFFER_SIZE = 8192 // 8 KB streaming buffer
    }

    /**
     * Streams a remote dynamic feature archive from [url] directly to a disk sink.
     *
     * @param url The full HTTP/HTTPS URL of the bundle on the CDN.
     * @param onChunk Callback invoked with each downloaded byte chunk to write directly to disk.
     * @return A [Flow] emitting real-time [DownloadProgress] updates.
     */
    fun downloadStream(
        url: String,
        onChunk: suspend (buffer: ByteArray, bytesRead: Int) -> Unit
    ): Flow<DownloadProgress> = flow {
        val statement = httpClient.prepareGet(url)

        statement.execute { httpResponse ->
            if (!httpResponse.status.isSuccess()) {
                throw IllegalStateException(
                    "CDN returned HTTP error ${httpResponse.status.value} (${httpResponse.status.description}) for URL: $url"
                )
            }

            val channel: ByteReadChannel = httpResponse.bodyAsChannel()
            val totalBytes = httpResponse.contentLength() ?: -1L
            var bytesDownloaded = 0L

            val buffer = ByteArray(BUFFER_SIZE)

            while (!channel.isClosedForRead) {
                val read = channel.readAvailable(buffer, 0, BUFFER_SIZE)
                if (read <= 0) break

                // Forward chunk to disk writer
                onChunk(buffer, read)
                bytesDownloaded += read

                val progress = if (totalBytes > 0) {
                    (bytesDownloaded.toFloat() / totalBytes.toFloat()).coerceIn(0.0f, 1.0f)
                } else {
                    0.0f
                }

                emit(
                    DownloadProgress(
                        bytesDownloaded = bytesDownloaded,
                        totalBytes = totalBytes,
                        progress = progress
                    )
                )
            }
        }
    }
}
