package pro.jayeshseth.dynamic.engine

import io.ktor.client.*
import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.http.*
import kotlinx.serialization.json.Json
import pro.jayeshseth.dynamic.api.SignedReleaseEnvelope

/**
 * ================================================================================================
 * FeatureCatalogClient: Fetches and Deserializes Feature Release Manifests from the CDN.
 * ================================================================================================
 *
 * This client queries the CDN repository for:
 * 1. The root catalog (`features_index.json`) containing all available dynamic modules and versions.
 * 2. Individual feature release envelopes (`feature-<id>-v<version>.sig.json`).
 */
class FeatureCatalogClient(
    private val httpClient: HttpClient = HttpClient(),
    private val json: Json = Json { ignoreUnknownKeys = true; isLenient = true }
) {

    /**
     * Fetches the full feature catalog index from the remote CDN repository.
     *
     * @param cdnBaseUrl The root URL of the CDN (e.g. `https://cdn.yourdomain.com/features`).
     * @return [Result] containing the list of available [SignedReleaseEnvelope]s, or the failure.
     */
    suspend fun fetchCatalog(cdnBaseUrl: String): Result<List<SignedReleaseEnvelope>> = runCatching {
        val normalizedUrl = "${cdnBaseUrl.trimEnd('/')}/features_index.json"
        val response = httpClient.get(normalizedUrl)

        if (!response.status.isSuccess()) {
            throw IllegalStateException(
                "Failed to fetch catalog from $normalizedUrl: HTTP ${response.status.value}"
            )
        }

        val jsonString = response.bodyAsText()
        json.decodeFromString<List<SignedReleaseEnvelope>>(jsonString)
    }

    /**
     * Fetches a specific signed release envelope for a given feature and version.
     *
     * @param cdnBaseUrl The root URL of the CDN.
     * @param featureId The ID of the feature (e.g. "audio_studio").
     * @param version The version number of the target release.
     * @param platform Target platform descriptor ("android" or "desktop").
     */
    suspend fun fetchEnvelope(
        cdnBaseUrl: String,
        featureId: String,
        version: Int,
        platform: String
    ): Result<SignedReleaseEnvelope> = runCatching {
        val envelopeUrl = "${cdnBaseUrl.trimEnd('/')}/$platform/feature-$featureId-$platform-v$version.sig.json"
        val response = httpClient.get(envelopeUrl)

        if (!response.status.isSuccess()) {
            throw IllegalStateException(
                "Failed to fetch envelope from $envelopeUrl: HTTP ${response.status.value}"
            )
        }

        val jsonString = response.bodyAsText()
        json.decodeFromString<SignedReleaseEnvelope>(jsonString)
    }
}
