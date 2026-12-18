package pro.jayeshseth.dynamic.engine

import androidx.compose.foundation.layout.*
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.serialization.json.JsonObject
import pro.jayeshseth.dynamic.api.*

/**
 * ================================================================================================
 * SampleCounterPlugin: Self-Contained Sample Feature for Testing & Verification.
 * ================================================================================================
 *
 * This test plugin is used to verify the full dynamic delivery pipeline:
 * 1. Download progress animation
 * 2. Signature verification
 * 3. Compose UI mounting
 * 4. Kill-Switch unmount & disk shredding
 */
class SampleCounterPlugin : DynamicFeaturePlugin {
    override val manifest = FeatureManifest(
        featureId = "sample_counter",
        displayName = "Dynamic Counter Feature",
        version = 101,
        entryClass = "pro.jayeshseth.dynamic.engine.SampleCounterPlugin",
        artifactSha256 = "mock_sha256_hash",
        downloadSizeBytes = 2_400_000L // 2.4 MB
    )

    @Composable
    override fun Content(
        args: JsonObject,
        hostEnvironment: HostEnvironment,
        modifier: Modifier
    ) {
        var count by remember { mutableStateOf(0) }

        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "⚡ Dynamically Loaded Feature",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "This screen was loaded dynamically without Google Play Core!",
                style = MaterialTheme.typography.bodyMedium
            )
            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = "Count: $count",
                style = MaterialTheme.typography.headlineMedium
            )
            Spacer(modifier = Modifier.height(16.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(onClick = { count++ }) {
                    Text("+ Increment")
                }
                Button(onClick = { if (count > 0) count-- }) {
                    Text("- Decrement")
                }
            }
        }
    }
}

/**
 * ================================================================================================
 * MockCdnProvider: Local Embedded CDN Simulator for Zero-Cloud Testing & Development.
 * ================================================================================================
 *
 * Allows developers and CI test suites to test the full download, verification, tampering,
 * and kill-switch lifecycle without needing a live AWS S3 or Cloudflare R2 bucket.
 */
class MockCdnProvider {

    val sampleManifest = FeatureManifest(
        featureId = "sample_counter",
        displayName = "Dynamic Counter Feature",
        version = 101,
        entryClass = "pro.jayeshseth.dynamic.engine.SampleCounterPlugin",
        artifactSha256 = "a1b2c3d4e5f67890123456789abcdef0123456789abcdef0123456789abcdef0",
        downloadSizeBytes = 2_400_000L
    )

    /**
     * Simulates streaming download of feature bytes from a remote CDN.
     * Emits progress values from 0.0f to 1.0f with simulated network delay.
     */
    fun simulateDownload(
        throttleMs: Long = 100L
    ): Flow<Pair<Float, Long>> = flow {
        val totalBytes = sampleManifest.downloadSizeBytes
        val steps = 10
        for (i in 1..steps) {
            delay(throttleMs)
            val progress = i / steps.toFloat()
            val bytes = (totalBytes * progress).toLong()
            emit(Pair(progress, bytes))
        }
    }
}
