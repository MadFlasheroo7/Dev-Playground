package pro.jayeshseth.dynamic.engine

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import pro.jayeshseth.dynamic.api.DynamicFeaturePlugin
import pro.jayeshseth.dynamic.api.FeatureManifest
import pro.jayeshseth.dynamic.api.FeatureState
import pro.jayeshseth.dynamic.api.SignedReleaseEnvelope
import pro.jayeshseth.dynamic.security.BundleVerifier

/**
 * ================================================================================================
 * DynamicFeatureManager: Central Coordinator for Dynamic Feature Delivery.
 * ================================================================================================
 *
 * This class coordinates the complete lifecycle of on-demand features:
 * 1. CDN Catalog Resolution: Queries the CDN for available modules and version manifests.
 * 2. Streaming Download: Streams bundles chunk-by-chunk using [FeatureDownloader].
 * 3. Cryptographic Verification: Validates Ed25519 signatures, SHA-256 digests, and anti-rollback rules via [BundleVerifier].
 * 4. Runtime Execution: Bridges to platform ClassLoaders ([AndroidDexLoader] / [DesktopJarLoader]).
 * 5. Financial Fraud Kill-Switch: Programmatically revokes, unmounts, and shreds features upon demand.
 */
class DynamicFeatureManager(
    private val catalogClient: FeatureCatalogClient = FeatureCatalogClient(),
    private val downloader: FeatureDownloader = FeatureDownloader(),
    private val verifier: BundleVerifier
) {
    /** In-memory registry of active loaded feature containers */
    private val activeContainers = mutableMapOf<String, DynamicFeatureContainer>()

    /** Registry of installed feature manifests cached locally */
    private val installedManifests = mutableMapOf<String, FeatureManifest>()

    /**
     * Checks if a dynamic feature is currently installed and verified in local storage.
     */
    fun isInstalled(featureId: String): Boolean = installedManifests.containsKey(featureId)

    /**
     * Retrieves the active [DynamicFeaturePlugin] instance if currently loaded in memory.
     */
    fun getActivePlugin(featureId: String): DynamicFeaturePlugin? =
        activeContainers[featureId]?.pluginRef

    /**
     * Queries the remote CDN repository for the catalog of available dynamic features.
     *
     * @param cdnBaseUrl The root URL of your CDN (e.g. `https://cdn.example.com/features`).
     */
    suspend fun fetchCatalog(cdnBaseUrl: String): Result<List<SignedReleaseEnvelope>> =
        catalogClient.fetchCatalog(cdnBaseUrl)

    /**
     * Downloads, cryptographically verifies, and mounts a dynamic feature.
     *
     * @param envelope The signed release envelope containing the manifest and signature.
     * @param downloadUrl The full URL to download the artifact (.dfm.zip or .jar).
     * @param onWriteChunk Platform file writer to stream bytes directly to disk.
     * @param onCompleteBytes Function providing the full downloaded bytes for SHA-256 verification.
     * @param onMountPlatform Function creating the platform-specific [DynamicFeatureContainer].
     * @return A cold [Flow] emitting progressive [FeatureState] updates.
     */
    fun installFeature(
        envelope: SignedReleaseEnvelope,
        downloadUrl: String,
        onWriteChunk: suspend (ByteArray, Int) -> Unit,
        onCompleteBytes: () -> ByteArray,
        onMountPlatform: (FeatureManifest) -> DynamicFeatureContainer
    ): Flow<FeatureState> = flow {
        val manifest = envelope.metadata
        val featureId = manifest.featureId

        emit(
            FeatureState.Downloading(
                manifest = manifest,
                progress = 0.0f,
                bytesDownloaded = 0L,
                totalBytes = manifest.downloadSizeBytes
            )
        )

        try {
            // Step 1: Real HTTP streaming download
            downloader.downloadStream(downloadUrl) { buffer, bytesRead ->
                onWriteChunk(buffer, bytesRead)
            }.collect { progress ->
                emit(
                    FeatureState.Downloading(
                        manifest = manifest,
                        progress = progress.progress,
                        bytesDownloaded = progress.bytesDownloaded,
                        totalBytes = progress.totalBytes
                    )
                )
            }

            // Step 2: Cryptographic signature & anti-rollback verification
            emit(FeatureState.Verifying(manifest))
            val artifactBytes = onCompleteBytes()
            val verifiedManifest = verifier.verifyBundle(envelope, artifactBytes)

            // Step 3: Platform mounting (DexClassLoader on Android, URLClassLoader on Desktop)
            val container = onMountPlatform(verifiedManifest)
            activeContainers[featureId] = container
            installedManifests[featureId] = verifiedManifest

            // Step 4: Emit installed state
            val plugin = container.pluginRef
                ?: error("Plugin instance missing from mounted container for '$featureId'")
            emit(FeatureState.Installed(plugin))

        } catch (t: Throwable) {
            emit(
                FeatureState.Error(
                    featureId = featureId,
                    message = t.message ?: "Failed to install dynamic feature '$featureId'",
                    throwable = t,
                    canRetry = true
                )
            )
        }
    }

    /**
     * Executes the Financial Fraud Kill-Switch / Remote Revocation.
     *
     * 1. Unmounts the Composable UI immediately.
     * 2. Cancels all in-flight coroutines.
     * 3. Drops ClassLoader references to allow GC.
     * 4. Permanently shreds local cached files from disk.
     *
     * @param featureId The ID of the feature to revoke.
     * @param reason The audit reason explaining why the feature was revoked.
     * @return The updated [FeatureState.Revoked] state.
     */
    fun revokeFeature(
        featureId: String,
        reason: String = "REMOTE_FRAUD_REVOCATION"
    ): FeatureState.Revoked {
        val container = activeContainers.remove(featureId)
        container?.revokeAndPurge(reason)

        installedManifests.remove(featureId)

        return FeatureState.Revoked(
            featureId = featureId,
            reason = reason,
            timestampEpochMs = 1732000000000L
        )
    }
}
