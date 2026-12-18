package pro.jayeshseth.dynamic.ui

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.SaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.unit.dp
import kotlinx.serialization.json.JsonObject
import pro.jayeshseth.dynamic.api.FeatureState
import pro.jayeshseth.dynamic.api.HostEnvironment
import pro.jayeshseth.dynamic.engine.DynamicFeatureContainer

/**
 * ================================================================================================
 * DynamicFeatureHost: The Composable Boundary & State-Cleaning Host for Dynamic Features.
 * ================================================================================================
 *
 * ARCHITECTURAL DEEP-DIVE: Memory Leak Avoidance during Financial Fraud Kill-Switch:
 *
 * In Jetpack Compose, the following subsystems can inadvertently retain a dynamic feature's ClassLoader
 * even after its `.dex` file has been deleted from disk:
 *
 * 1. SlotTable & Reuse Buffers:
 *    Compose layouts (like LazyColumn or reusable boundaries) retain deactivated Composable lambdas
 *    in internal reuse pools.
 *    -> Solution: Wrapping the feature in `key(container.featureId, container.version)` forces Compose
 *       to completely discard the SlotTable branch when unmounted.
 *
 * 2. SaveableStateRegistry:
 *    `rememberSaveable` retains state lambdas and custom `Saver` instances until the host Activity dies.
 *    -> Solution: Wrapping the feature inside a dedicated [SaveableStateHolder] and calling
 *       `saveableStateHolder.removeState(featureId)` immediately upon revocation.
 *
 * 3. Android InputMethodManager (IME) Focus:
 *    An active [TextField] keeps an open IPC connection to the software keyboard via focus callbacks.
 *    -> Solution: Calling `LocalFocusManager.current.clearFocus(force = true)` before unmounting.
 */
@Composable
fun DynamicFeatureHost(
    container: DynamicFeatureContainer?,
    state: FeatureState,
    saveableStateHolder: SaveableStateHolder,
    hostEnvironment: HostEnvironment,
    modifier: Modifier = Modifier,
    args: JsonObject = JsonObject(emptyMap()),
    onDownloadClick: () -> Unit = {},
    onRetryClick: () -> Unit = {}
) {
    val focusManager = LocalFocusManager.current

    // Step 1: If feature enters Revoked state, forcefully clear IME focus and wipe Saveable state
    LaunchedEffect(state) {
        if (state is FeatureState.Revoked) {
            focusManager.clearFocus(force = true)
            saveableStateHolder.removeState(state.featureId)
        }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        AnimatedContent(
            targetState = state,
            label = "DynamicFeatureStateTransition"
        ) { targetState ->
            when (targetState) {
                is FeatureState.NotInstalled -> {
                    NotInstalledView(
                        manifest = targetState.manifest,
                        onDownloadClick = onDownloadClick
                    )
                }

                is FeatureState.Downloading -> {
                    DownloadingView(
                        downloading = targetState
                    )
                }

                is FeatureState.Verifying -> {
                    VerifyingView(
                        featureName = targetState.manifest.displayName
                    )
                }

                is FeatureState.Installed -> {
                    if (container != null && container.pluginRef != null) {
                        // Keying by featureId + version guarantees that on unmount or upgrade,
                        // Compose permanently drops the entire SlotTable subtree from memory!
                        key(container.featureId, container.version) {
                            saveableStateHolder.SaveableStateProvider(container.featureId) {
                                container.pluginRef?.Content(
                                    args = args,
                                    hostEnvironment = hostEnvironment,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    }
                }

                is FeatureState.Revoked -> {
                    RevokedView(
                        reason = targetState.reason,
                        timestampEpochMs = targetState.timestampEpochMs
                    )
                }

                is FeatureState.Error -> {
                    ErrorView(
                        message = targetState.message,
                        canRetry = targetState.canRetry,
                        onRetryClick = onRetryClick
                    )
                }
            }
        }
    }
}

// ------------------------------------------------------------------------------------------------
// Sub-views for individual lifecycle states
// ------------------------------------------------------------------------------------------------

@Composable
private fun NotInstalledView(
    manifest: pro.jayeshseth.dynamic.api.FeatureManifest,
    onDownloadClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(24.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = manifest.displayName,
                style = MaterialTheme.typography.titleLarge
            )
            Spacer(modifier = Modifier.height(8.dp))

            val sizeMb = if (manifest.downloadSizeBytes > 0) {
                val mb = manifest.downloadSizeBytes / (1024f * 1024f)
                val rounded = (mb * 10).toInt() / 10f
                " ($rounded MB)"
            } else ""

            Text(
                text = "This on-demand feature is ready to install$sizeMb.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = onDownloadClick,
                shape = RoundedCornerShape(8.dp)
            ) {
                Text("Download & Launch")
            }
        }
    }
}

@Composable
private fun DownloadingView(
    downloading: FeatureState.Downloading
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(24.dp),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Downloading ${downloading.manifest.displayName}...",
                style = MaterialTheme.typography.titleMedium
            )
            Spacer(modifier = Modifier.height(16.dp))

            LinearProgressIndicator(
                progress = { downloading.progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
            )
            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "${downloading.percentage}%",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun VerifyingView(featureName: String) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.padding(24.dp)
    ) {
        CircularProgressIndicator()
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "Verifying cryptographic signature for $featureName...",
            style = MaterialTheme.typography.bodyMedium
        )
    }
}

@Composable
private fun RevokedView(
    reason: String,
    timestampEpochMs: Long
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(24.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.errorContainer
        )
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Access Restricted",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onErrorContainer
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "This feature was revoked for your security ($reason). All local cached bytecode has been shredded from disk.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onErrorContainer
            )
        }
    }
}

@Composable
private fun ErrorView(
    message: String,
    canRetry: Boolean,
    onRetryClick: () -> Unit
) {
    Column(
        modifier = Modifier.padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Failed to load feature",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.error
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium
        )
        if (canRetry) {
            Spacer(modifier = Modifier.height(16.dp))
            Button(onClick = onRetryClick) {
                Text("Retry")
            }
        }
    }
}
