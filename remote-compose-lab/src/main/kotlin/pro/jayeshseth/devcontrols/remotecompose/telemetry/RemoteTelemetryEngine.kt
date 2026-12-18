package pro.jayeshseth.devcontrols.remotecompose.telemetry

import pro.jayeshseth.devcontrols.remotecompose.model.RemoteTelemetry
import pro.jayeshseth.devcontrols.remotecompose.model.TemplateType
import pro.jayeshseth.devcontrols.remotecompose.pipeline.RemoteDocumentCodec
import java.io.ByteArrayInputStream
import kotlin.system.measureNanoTime

/**
 * High-precision telemetry engine measuring microsecond-level lifecycle latency for Remote Compose
 * documents: AST Capture, CoreDocument Inflation, and Surface Draw latency.
 */
object RemoteTelemetryEngine {

    /**
     * Measures AST capture / document creation time for a generator block.
     */
    inline fun measureCapture(crossinline block: () -> ByteArray): Pair<Long, ByteArray> {
        var bytes = ByteArray(0)
        val elapsedNs = measureNanoTime {
            bytes = block()
        }
        val elapsedUs = maxOf(1L, elapsedNs / 1000L)
        return elapsedUs to bytes
    }

    /**
     * Measures inflation time: parsing the `.rc` binary stream into memory.
     * Uses Remote Compose CoreDocument / RemoteComposeBuffer reflection / native initialization
     * when available, falling back safely to RemoteDocumentCodec disassembler.
     */
    fun measureInflate(bytes: ByteArray): Long {
        if (bytes.isEmpty()) return 0L

        val elapsedNs = measureNanoTime {
            var inflated = false
            // 1. Attempt official CoreDocument.initFromBuffer(RemoteComposeBuffer.fromInputStream(...))
            try {
                val coreDocClass = Class.forName("androidx.compose.remote.core.CoreDocument")
                val bufferClass = Class.forName("androidx.compose.remote.core.RemoteComposeBuffer")
                val fromStreamMethod = bufferClass.getMethod("fromInputStream", java.io.InputStream::class.java)
                val buffer = fromStreamMethod.invoke(null, ByteArrayInputStream(bytes))

                val initMethod = coreDocClass.getMethod("initFromBuffer", bufferClass)
                initMethod.invoke(null, buffer)
                inflated = true
            } catch (e: Throwable) {
                // Snapshot library or test environment fallback
            }

            if (!inflated) {
                // 2. Measure bytecode parse pass via RemoteDocumentCodec
                try {
                    RemoteDocumentCodec.disassemble(bytes)
                } catch (ignored: Exception) {}
            }
        }
        return maxOf(1L, elapsedNs / 1000L)
    }

    /**
     * Measures draw / evaluation time for rendering a remote document.
     */
    inline fun measureDraw(crossinline renderAction: () -> Unit): Long {
        val elapsedNs = measureNanoTime {
            renderAction()
        }
        return maxOf(1L, elapsedNs / 1000L)
    }

    /**
     * Evaluates full lifecycle telemetry for a given document and template.
     */
    fun evaluate(
        template: TemplateType,
        bytes: ByteArray,
        captureTimeUs: Long = 0L,
        drawLatencyUs: Long = 0L
    ): RemoteTelemetry {
        val inflateTimeUs = measureInflate(bytes)
        val disassembled = try {
            RemoteDocumentCodec.disassemble(bytes)
        } catch (e: Exception) {
            null
        }

        val opCount = disassembled?.operations?.size ?: (bytes.size / 16)
        val apiLevel = disassembled?.header?.apiLevel ?: RemoteDocumentCodec.CURRENT_API_LEVEL

        val comparison = PayloadComparator.compare(template, bytes.size)

        return RemoteTelemetry(
            payloadBytes = bytes.size,
            captureTimeUs = captureTimeUs,
            inflateTimeUs = inflateTimeUs,
            drawLatencyUs = drawLatencyUs,
            apiLevel = apiLevel,
            opCountEstimate = opCount,
            equivalentJsonBytes = comparison.jsonBytes,
            compressionRatio = comparison.compressionVsJson
        )
    }
}
