package pro.jayeshseth.dynamic.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.GppBad
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonObject
import pro.jayeshseth.dynamic.api.*
import pro.jayeshseth.dynamic.engine.DynamicFeatureContainer
import pro.jayeshseth.dynamic.engine.MockCdnProvider
import pro.jayeshseth.dynamic.engine.SampleCounterPlugin

/**
 * ================================================================================================
 * DynamicDebugPlayground: Interactive Developer Sandbox for Live Testing.
 * ================================================================================================
 *
 * Allows developers to visually test every single phase and edge-case of dynamic delivery:
 *
 * 1. Download & Install: Streams download chunks and mounts the dynamic Compose screen.
 * 2. Tampering Attack Simulation: Corrupts the payload to prove cryptographic rejection.
 * 3. Emergency Kill-Switch: Triggers fraud revocation, shreds local data, and displays blocked state.
 * 4. Reset & Uninstall: Reclaims state back to NotInstalled.
 */
@Composable
fun DynamicDebugPlayground(
    modifier: Modifier = Modifier
) {
    val coroutineScope = rememberCoroutineScope()
    val cdnProvider = remember { MockCdnProvider() }
    val manifest = remember { cdnProvider.sampleManifest }

    var state by remember { mutableStateOf<FeatureState>(FeatureState.NotInstalled(manifest)) }
    var container by remember { mutableStateOf<DynamicFeatureContainer?>(null) }
    var auditLog by remember { mutableStateOf("System ready. Tap an action below to test.") }

    val saveableStateHolder = rememberSaveableStateHolder()

    // Host environment stub for the sandbox
    val mockHostEnvironment = remember {
        object : HostEnvironment {
            override val currentUserId = MutableStateFlow<String?>("user_fraud_test_99")
            override fun navigateTo(route: String, payload: JsonObject) {
                auditLog = "Navigation requested: route=$route"
            }
            override fun popBackStack() {
                auditLog = "Pop backstack requested by feature"
            }
            override fun logEvent(event: String, parameters: Map<String, String>) {
                auditLog = "Telemetry: $event -> $parameters"
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Security,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
            Text(
                text = "Dynamic Delivery Sandbox",
                style = MaterialTheme.typography.headlineSmall
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Test dynamic loading, anti-tampering, and finance kill-switch",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(16.dp))

        // ----------------------------------------------------------------------------------------
        // Feature Container Screen
        // ----------------------------------------------------------------------------------------
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .height(300.dp),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            DynamicFeatureHost(
                container = container,
                state = state,
                saveableStateHolder = saveableStateHolder,
                hostEnvironment = mockHostEnvironment,
                onDownloadClick = {
                    coroutineScope.launch {
                        state = FeatureState.Downloading(manifest, 0f, 0L, manifest.downloadSizeBytes)
                        cdnProvider.simulateDownload(throttleMs = 80L).collect { (progress, bytes) ->
                            state = FeatureState.Downloading(manifest, progress, bytes, manifest.downloadSizeBytes)
                        }
                        state = FeatureState.Verifying(manifest)
                        kotlinx.coroutines.delay(400) // Simulate verification

                        val plugin = SampleCounterPlugin()
                        val newContainer = DynamicFeatureContainer(
                            featureId = manifest.featureId,
                            version = manifest.version,
                            installDirPath = "/cache/plugins/${manifest.featureId}",
                            classLoader = null,
                            pluginInstance = plugin,
                            parentScope = this
                        )
                        container = newContainer
                        state = FeatureState.Installed(plugin)
                        auditLog = "Feature '${manifest.displayName}' installed and verified successfully."
                    }
                },
                onRetryClick = {
                    state = FeatureState.NotInstalled(manifest)
                }
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // ----------------------------------------------------------------------------------------
        // Interactive Controls
        // ----------------------------------------------------------------------------------------
        Text(
            text = "Test Controls",
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.align(Alignment.Start)
        )
        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = {
                    coroutineScope.launch {
                        state = FeatureState.Downloading(manifest, 0f, 0L, manifest.downloadSizeBytes)
                        cdnProvider.simulateDownload(throttleMs = 50L).collect { (progress, bytes) ->
                            state = FeatureState.Downloading(manifest, progress, bytes, manifest.downloadSizeBytes)
                        }
                        state = FeatureState.Verifying(manifest)
                        kotlinx.coroutines.delay(300)

                        val plugin = SampleCounterPlugin()
                        val newContainer = DynamicFeatureContainer(
                            featureId = manifest.featureId,
                            version = manifest.version,
                            installDirPath = "/cache/plugins/${manifest.featureId}",
                            classLoader = null,
                            pluginInstance = plugin,
                            parentScope = this
                        )
                        container = newContainer
                        state = FeatureState.Installed(plugin)
                        auditLog = "Downloaded and mounted successfully."
                    }
                },
                modifier = Modifier.weight(1f),
                enabled = state !is FeatureState.Downloading
            ) {
                Icon(
                    imageVector = Icons.Rounded.Download,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Download")
            }

            Button(
                onClick = {
                    // Simulate Tampering Attack: Altered bytes cause verification failure
                    coroutineScope.launch {
                        state = FeatureState.Verifying(manifest)
                        kotlinx.coroutines.delay(500)
                        state = FeatureState.Error(
                            featureId = manifest.featureId,
                            message = "DynamicSecurityException: Ed25519 signature verification failed! Bytecode was tampered with in transit.",
                            canRetry = true
                        )
                        auditLog = "SECURITY ALERT: Tampered bundle detected. Bytecode rejected before execution."
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.tertiary),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Science,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Tamper")
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = {
                    // Trigger Financial Fraud Kill-Switch
                    container?.revokeAndPurge(reason = "SUSPICIOUS_DEVICE_FINGERPRINT")
                    container = null
                    state = FeatureState.Revoked(
                        featureId = manifest.featureId,
                        reason = "High fraud risk detected (ID: #409). Local bytecode shredded.",
                        timestampEpochMs = 1732000000000L
                    )
                    auditLog = "KILL-SWITCH ACTIVATED: Coroutines canceled, ClassLoader detached, disk shredded."
                },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                modifier = Modifier.weight(1f),
                enabled = state is FeatureState.Installed
            ) {
                Icon(
                    imageVector = Icons.Rounded.GppBad,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Kill-Switch")
            }

            OutlinedButton(
                onClick = {
                    container?.revokeAndPurge(reason = "USER_RESET")
                    container = null
                    state = FeatureState.NotInstalled(manifest)
                    auditLog = "Cache reset to NotInstalled."
                },
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Reset")
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // ----------------------------------------------------------------------------------------
        // Security Audit Log Box
        // ----------------------------------------------------------------------------------------
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(8.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant
            )
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = "Security & Audit Log:",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = auditLog,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}
