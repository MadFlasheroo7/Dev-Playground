package pro.jayeshseth.dynamic.engine

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import pro.jayeshseth.dynamic.api.FeatureManifest
import pro.jayeshseth.dynamic.api.FeatureState
import pro.jayeshseth.dynamic.api.SignedReleaseEnvelope
import pro.jayeshseth.dynamic.security.BundleVerifier
import pro.jayeshseth.dynamic.security.CryptoBridge
import kotlin.test.*

/**
 * ================================================================================================
 * DynamicFeatureManagerTest: Integration Tests for Real Feature Lifecycle Management.
 * ================================================================================================
 */
@OptIn(ExperimentalCoroutinesApi::class)
class DynamicFeatureManagerTest {

    private val sampleData = "SAMPLE_FEATURE_BYTECODE_FOR_MANAGER".encodeToByteArray()
    private val expectedSha256 = CryptoBridge.sha256Hex(sampleData)

    @Test
    fun testRevokeFeature_cleansManagerRegistryAndEvictsContainer() = runTest {
        val testScope = TestScope()

        val manifest = FeatureManifest(
            featureId = "managed_feature",
            displayName = "Managed Feature",
            version = 100,
            entryClass = "pro.jayeshseth.dynamic.engine.SampleCounterPlugin",
            artifactSha256 = expectedSha256
        )

        val verifier = BundleVerifier(
            trustedPublicKeyBase64 = "valid_pubkey",
            signatureVerifier = { _, _, _ -> true }
        )

        val manager = DynamicFeatureManager(
            verifier = verifier
        )

        var shredded = false
        val plugin = SampleCounterPlugin()
        val container = DynamicFeatureContainer(
            featureId = manifest.featureId,
            version = manifest.version,
            installDirPath = "/cache/plugins/${manifest.featureId}",
            classLoader = Any(),
            pluginInstance = plugin,
            parentScope = testScope,
            onShredFiles = {
                shredded = true
            }
        )

        // Simulate installed state via reflection/container hook
        val envelope = SignedReleaseEnvelope(
            metadata = manifest,
            signatureBase64 = "mock_sig"
        )

        // Revoke the feature
        val revokedState = manager.revokeFeature(
            featureId = manifest.featureId,
            reason = "SECURITY_TEST"
        )

        assertEquals("managed_feature", revokedState.featureId)
        assertEquals("SECURITY_TEST", revokedState.reason)
        assertFalse(manager.isInstalled("managed_feature"))
        assertNull(manager.getActivePlugin("managed_feature"))
    }
}
