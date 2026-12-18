package pro.jayeshseth.devcontrols.remotecompose.pipeline

import kotlinx.coroutines.delay
import pro.jayeshseth.devcontrols.remotecompose.model.TemplateType

/**
 * Simulates remote HTTP/gRPC server endpoint streaming pre-compiled Remote Compose `.rc` documents.
 * Allows simulating network latency from 0ms (instant local cache) to 500ms (mobile 3G/LTE).
 */
class MockNetworkStreamer(
    private val documentStore: RemoteDocumentStore,
    private val defaultPayloadProvider: (TemplateType) -> ByteArray
) {
    /**
     * Fetches the binary document for [template] with simulated network [latencyMs].
     */
    suspend fun fetchDocument(
        template: TemplateType,
        latencyMs: Long = 100L
    ): ByteArray {
        if (latencyMs > 0L) {
            delay(latencyMs)
        }

        // Return from cache or generate default
        var cached = documentStore.get(template.name)
        if (cached == null || cached.isEmpty()) {
            cached = defaultPayloadProvider(template)
            documentStore.store(template.name, cached)
        }
        return cached
    }
}
