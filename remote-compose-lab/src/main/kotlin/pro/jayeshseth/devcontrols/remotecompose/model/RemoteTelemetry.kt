package pro.jayeshseth.devcontrols.remotecompose.model

/**
 * Real-time performance telemetry collected during Remote Compose lifecycle phases:
 * generation/capture, network transport, document inflation, and drawing.
 *
 * @property payloadBytes Byte size of the wire-format `.rc` document.
 * @property captureTimeUs Microseconds spent capturing Compose AST into binary operations.
 * @property inflateTimeUs Microseconds spent parsing `.rc` bytecode into in-memory CoreDocument.
 * @property drawLatencyUs Microseconds spent rendering/drawing the remote document.
 * @property apiLevel Wire protocol version tag embedded in the document header.
 * @property opCountEstimate Total number of visual and state bytecode operations in the payload.
 * @property equivalentJsonBytes Estimated byte size of the equivalent JSON SDUI representation.
 * @property compressionRatio Ratio of JSON byte size to Remote Compose byte size (e.g., 5.4x).
 */
data class RemoteTelemetry(
    val payloadBytes: Int = 0,
    val captureTimeUs: Long = 0L,
    val inflateTimeUs: Long = 0L,
    val drawLatencyUs: Long = 0L,
    val apiLevel: Int = 1,
    val opCountEstimate: Int = 0,
    val equivalentJsonBytes: Int = 0,
    val compressionRatio: Float = 1.0f
)
