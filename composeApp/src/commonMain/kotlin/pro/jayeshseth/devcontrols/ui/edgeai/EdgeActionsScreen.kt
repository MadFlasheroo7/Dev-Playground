package pro.jayeshseth.devcontrols.ui.edgeai

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import pro.jayeshseth.devcontrols.edgeai.AgentEvent
import pro.jayeshseth.devcontrols.edgeai.DownloadProgress
import pro.jayeshseth.devcontrols.edgeai.EdgeModelEntry
import pro.jayeshseth.devcontrols.edgeai.InferenceBackend
import pro.jayeshseth.devcontrols.edgeai.InferenceTelemetry
import pro.jayeshseth.devcontrols.edgeai.ModelRegistryStore
import pro.jayeshseth.devcontrols.edgeai.PendingToolApproval
import pro.jayeshseth.devcontrols.edgeai.PlatformModelStorage
import pro.jayeshseth.devcontrols.edgeai.ToolRiskTier
import pro.jayeshseth.devcontrols.edgeai.createPlatformEdgeEngine
import pro.jayeshseth.devcontrols.edgeai.rememberModelFilePicker
import pro.jayeshseth.devcontrols.edgeai.rememberVoicePromptLauncher
import kotlin.math.roundToInt

private sealed interface ChatEntry {
    data class UserPrompt(val text: String) : ChatEntry
    data class ModelReply(val text: String, val telemetry: InferenceTelemetry? = null) : ChatEntry
    data class ToolCallLog(
        val toolName: String,
        val argsSummary: String,
        val resultSummary: String,
        val tier: ToolRiskTier,
    ) : ChatEntry
    data class PendingConfirm(val approval: PendingToolApproval, val resolved: Boolean? = null) : ChatEntry
    data class ErrorNotice(val message: String) : ChatEntry
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EdgeActionsScreen(onBack: () -> Unit) {
    val engine = remember { createPlatformEdgeEngine() }
    val scope = rememberCoroutineScope()

    DisposableEffect(engine) {
        onDispose {
            scope.launch { engine.unload() }
        }
    }

    var showModelManager by remember { mutableStateOf(false) }
    var models by remember { mutableStateOf(ModelRegistryStore.loadAllModels()) }
    var selectedBackend by remember { mutableStateOf(InferenceBackend.CPU) }
    var activeModelName by remember { mutableStateOf<String?>(null) }
    var isModelLoading by remember { mutableStateOf(false) }
    var isGenerating by remember { mutableStateOf(false) }
    var promptText by remember { mutableStateOf("") }
    var lastTelemetry by remember { mutableStateOf<InferenceTelemetry?>(null) }

    var downloadJob by remember { mutableStateOf<Job?>(null) }
    var downloadingId by remember { mutableStateOf<String?>(null) }
    var downloadFraction by remember { mutableStateOf<Float?>(null) }
    var downloadStatusText by remember { mutableStateOf<String?>(null) }
    var hfToken by remember { mutableStateOf(ModelRegistryStore.getHfToken()) }
    var customUrl by remember { mutableStateOf("") }

    val entries = remember { mutableStateListOf<ChatEntry>() }

    fun loadLocalModel(path: String, displayName: String, backend: InferenceBackend) {
        scope.launch {
            isModelLoading = true
            runCatching { engine.loadModel(path, backend) }
                .onSuccess {
                    activeModelName = displayName
                    selectedBackend = engine.activeBackend
                    ModelRegistryStore.saveSelectedModelPath(path)
                    showModelManager = false
                }
                .onFailure { t ->
                    entries += ChatEntry.ErrorNotice("Model load failed: ${t.message ?: t::class.simpleName}")
                }
            isModelLoading = false
        }
    }

    fun submitPrompt(text: String) {
        val clean = text.trim()
        if (clean.isEmpty() || isGenerating) return
        promptText = ""
        entries += ChatEntry.UserPrompt(clean)
        isGenerating = true
        val replyIndex = entries.size
        entries += ChatEntry.ModelReply("")

        scope.launch {
            val sb = StringBuilder()
            engine.sendPrompt(clean).collect { event ->
                when (event) {
                    is AgentEvent.TokenDelta -> {
                        sb.append(event.text)
                        entries[replyIndex] = ChatEntry.ModelReply(sb.toString())
                    }
                    is AgentEvent.ToolConfirmationRequired -> {
                        entries += ChatEntry.PendingConfirm(event.approval)
                    }
                    is AgentEvent.ToolExecuted -> {
                        entries += ChatEntry.ToolCallLog(
                            toolName = event.toolName,
                            argsSummary = event.argsSummary,
                            resultSummary = event.resultSummary,
                            tier = event.tier,
                        )
                    }
                    is AgentEvent.Completed -> {
                        lastTelemetry = event.telemetry
                        entries[replyIndex] = ChatEntry.ModelReply(
                            text = event.fullText.ifBlank { "(Tool action completed)" },
                            telemetry = event.telemetry,
                        )
                    }
                    is AgentEvent.Error -> {
                        entries += ChatEntry.ErrorNotice(event.message)
                    }
                }
            }
            isGenerating = false
        }
    }

    val filePicker = rememberModelFilePicker { result ->
        result.onSuccess { path ->
            models = ModelRegistryStore.loadAllModels()
            val name = path.substringAfterLast('/').substringAfterLast('\\')
            loadLocalModel(path, name, selectedBackend)
        }.onFailure { err ->
            entries += ChatEntry.ErrorNotice("Import failed: ${err.message}")
        }
    }

    val voiceLauncher = rememberVoicePromptLauncher(
        onTranscribed = { spoken -> submitPrompt(spoken) },
        onError = { msg -> entries += ChatEntry.ErrorNotice(msg) },
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Edge AI Actions", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = when {
                                isModelLoading -> "Loading model..."
                                activeModelName != null -> "$activeModelName (${selectedBackend.label})"
                                else -> "No model loaded"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                navigationIcon = {
                    TextButton(onClick = onBack) { Text("Back") }
                },
                actions = {
                    TextButton(onClick = { showModelManager = !showModelManager }) {
                        Text(if (showModelManager) "Chat" else "Models")
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding()
                .padding(horizontal = 12.dp),
        ) {
            if (!engine.isSupportedOnPlatform) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                ) {
                    Text(
                        text = "LiteRT-LM native inference is enabled for Android and Desktop JVM targets.",
                        modifier = Modifier.padding(12.dp),
                        color = MaterialTheme.colorScheme.onErrorContainer,
                    )
                }
            }

            // Backend & Telemetry Strip
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                InferenceBackend.entries.forEach { backend ->
                    val enabled = when (backend) {
                        InferenceBackend.CPU -> true
                        InferenceBackend.GPU -> engine.supportsGpu
                        InferenceBackend.NPU -> engine.supportsNpu
                    }
                    FilterChip(
                        selected = selectedBackend == backend,
                        enabled = enabled && !isModelLoading && !isGenerating,
                        onClick = {
                            selectedBackend = backend
                            val currentPath = engine.activeModelPath
                            val currentName = activeModelName
                            if (currentPath != null && currentName != null) {
                                loadLocalModel(currentPath, currentName, backend)
                            }
                        },
                        label = { Text(backend.label) },
                    )
                }
                lastTelemetry?.let { t ->
                    Text(
                        text = "TTFT ${t.ttftMs}ms | ${((t.decodeTokensPerSec * 10).roundToInt() / 10f)} tok/s",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(start = 6.dp),
                    )
                }
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))

            if (showModelManager) {
                ModelManagerPanel(
                    models = models,
                    activeModelPath = engine.activeModelPath,
                    hfToken = hfToken,
                    onHfTokenChange = {
                        hfToken = it
                        ModelRegistryStore.saveHfToken(it)
                    },
                    customUrl = customUrl,
                    onCustomUrlChange = { customUrl = it },
                    downloadingId = downloadingId,
                    downloadFraction = downloadFraction,
                    downloadStatusText = downloadStatusText,
                    onImportLocal = filePicker,
                    onLoad = { entry, path -> loadLocalModel(path, entry.displayName, selectedBackend) },
                    onDownload = { entry, url ->
                        downloadJob?.cancel()
                        downloadingId = entry.id
                        downloadFraction = null
                        downloadStatusText = "Starting..."
                        downloadJob = scope.launch {
                            PlatformModelStorage.downloadModel(url, entry.fileName, hfToken.ifBlank { null })
                                .collect { progress ->
                                    when (progress) {
                                        is DownloadProgress.Running -> {
                                            val mb = progress.bytesRead / (1024f * 1024f)
                                            val totalMb = progress.totalBytes?.let { it / (1024f * 1024f) }
                                            downloadFraction = progress.totalBytes?.let {
                                                if (it > 0) progress.bytesRead.toFloat() / it else null
                                            }
                                            downloadStatusText = if (totalMb != null) {
                                                "${mb.roundToInt()} / ${totalMb.roundToInt()} MB"
                                            } else {
                                                "${mb.roundToInt()} MB"
                                            }
                                        }
                                        is DownloadProgress.Completed -> {
                                            downloadingId = null
                                            downloadFraction = null
                                            downloadStatusText = "Downloaded"
                                            loadLocalModel(progress.localPath, entry.displayName, selectedBackend)
                                        }
                                        is DownloadProgress.Failed -> {
                                            downloadingId = null
                                            downloadFraction = null
                                            downloadStatusText = "Error: ${progress.message}"
                                        }
                                    }
                                }
                        }
                    },
                    onDelete = { entry, path ->
                        scope.launch {
                            if (engine.activeModelPath == path) {
                                engine.unload()
                                activeModelName = null
                            }
                            PlatformModelStorage.deleteFile(path)
                            if (entry.isCustomImported) {
                                ModelRegistryStore.removeCustomModel(entry.fileName)
                            }
                            models = ModelRegistryStore.loadAllModels()
                        }
                    },
                )
            } else {
                // Suggestion chips
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(
                        "Launch YouTube",
                        "Check for new updates",
                        "Trigger heavy haptic",
                        "Enable wireless debugging",
                        "Run adb_detection probe",
                    ).forEach { sample ->
                        SuggestionChip(
                            onClick = { submitPrompt(sample) },
                            label = { Text(sample, style = MaterialTheme.typography.labelSmall) },
                        )
                    }
                }

                Spacer(Modifier.height(6.dp))

                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (entries.isEmpty()) {
                        item {
                            Card(modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Text(
                                        "On-Device FunctionGemma 270M",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        "1. Tap Models above to import or download a .litertlm file.\n" +
                                            "2. Safe tools (launch_app, check_for_updates, haptics, probes) run immediately.\n" +
                                            "3. Privileged tools (DevSettings, Kiosk/Cloak, ADB) pause for 1-tap Confirm.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }

                    items(entries) { entry ->
                        when (entry) {
                            is ChatEntry.UserPrompt -> {
                                Card(
                                    colors = CardDefaults.cardColors(
                                        containerColor = MaterialTheme.colorScheme.primaryContainer
                                    ),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(
                                        text = "You: ${entry.text}",
                                        modifier = Modifier.padding(10.dp),
                                        style = MaterialTheme.typography.bodyMedium,
                                    )
                                }
                            }
                            is ChatEntry.ModelReply -> {
                                Card(modifier = Modifier.fillMaxWidth()) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Text(
                                            text = entry.text.ifBlank { "..." },
                                            style = MaterialTheme.typography.bodyMedium,
                                        )
                                        entry.telemetry?.let { t ->
                                            Spacer(Modifier.height(4.dp))
                                            Text(
                                                text = "${t.backend.label} | TTFT ${t.ttftMs}ms | ~${t.approxTokens} tok",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontFamily = FontFamily.Monospace,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                }
                            }
                            is ChatEntry.ToolCallLog -> {
                                Card(
                                    colors = CardDefaults.cardColors(
                                        containerColor = MaterialTheme.colorScheme.secondaryContainer
                                    ),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Text(
                                            text = "[${entry.tier.name}] ${entry.toolName}(${entry.argsSummary})",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontFamily = FontFamily.Monospace,
                                        )
                                        Text(
                                            text = "-> ${entry.resultSummary}",
                                            style = MaterialTheme.typography.bodySmall,
                                        )
                                    }
                                }
                            }
                            is ChatEntry.PendingConfirm -> {
                                val idx = entries.indexOf(entry)
                                Card(
                                    colors = CardDefaults.cardColors(
                                        containerColor = MaterialTheme.colorScheme.tertiaryContainer
                                    ),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Text(
                                            text = "Confirm Privileged Action: ${entry.approval.toolName}",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                        )
                                        Text(
                                            text = entry.approval.argsSummary,
                                            style = MaterialTheme.typography.bodySmall,
                                            fontFamily = FontFamily.Monospace,
                                        )
                                        Text(
                                            text = entry.approval.riskReason,
                                            style = MaterialTheme.typography.labelSmall,
                                        )
                                        Spacer(Modifier.height(8.dp))
                                        if (entry.resolved == null) {
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                Button(onClick = {
                                                    if (idx >= 0) entries[idx] = entry.copy(resolved = true)
                                                    engine.resolvePendingConfirmation(entry.approval.callId, true)
                                                }) { Text("Confirm") }
                                                OutlinedButton(onClick = {
                                                    if (idx >= 0) entries[idx] = entry.copy(resolved = false)
                                                    engine.resolvePendingConfirmation(entry.approval.callId, false)
                                                }) { Text("Cancel") }
                                            }
                                        } else {
                                            Text(
                                                text = if (entry.resolved) "Approved" else "Cancelled",
                                                style = MaterialTheme.typography.labelMedium,
                                            )
                                        }
                                    }
                                }
                            }
                            is ChatEntry.ErrorNotice -> {
                                Card(
                                    colors = CardDefaults.cardColors(
                                        containerColor = MaterialTheme.colorScheme.errorContainer
                                    ),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(
                                        text = entry.message,
                                        modifier = Modifier.padding(10.dp),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(6.dp))

                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    OutlinedTextField(
                        value = promptText,
                        onValueChange = { promptText = it },
                        modifier = Modifier.weight(1f),
                        placeholder = { Text("Ask e.g. \"launch YouTube\"...") },
                        singleLine = true,
                    )
                    if (voiceLauncher != null) {
                        OutlinedButton(
                            onClick = voiceLauncher,
                            enabled = !isGenerating,
                        ) { Text("Mic") }
                    }
                    Button(
                        onClick = { submitPrompt(promptText) },
                        enabled = !isGenerating && promptText.isNotBlank(),
                    ) { Text("Run") }
                }
            }
        }
    }
}

@Composable
private fun ModelManagerPanel(
    models: List<EdgeModelEntry>,
    activeModelPath: String?,
    hfToken: String,
    onHfTokenChange: (String) -> Unit,
    customUrl: String,
    onCustomUrlChange: (String) -> Unit,
    downloadingId: String?,
    downloadFraction: Float?,
    downloadStatusText: String?,
    onImportLocal: (() -> Unit)?,
    onLoad: (EdgeModelEntry, String) -> Unit,
    onDownload: (EdgeModelEntry, String) -> Unit,
    onDelete: (EdgeModelEntry, String) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Model Storage & Import", style = MaterialTheme.typography.titleSmall)
                    if (onImportLocal != null) {
                        Button(onClick = onImportLocal, modifier = Modifier.fillMaxWidth()) {
                            Text("Import local .litertlm file")
                        }
                    }
                    OutlinedTextField(
                        value = hfToken,
                        onValueChange = onHfTokenChange,
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Hugging Face Token (optional, for gated downloads)") },
                        singleLine = true,
                    )
                    OutlinedTextField(
                        value = customUrl,
                        onValueChange = onCustomUrlChange,
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Custom .litertlm URL override (optional)") },
                        singleLine = true,
                    )
                    downloadStatusText?.let {
                        Text(it, style = MaterialTheme.typography.labelSmall)
                    }
                    if (downloadingId != null) {
                        if (downloadFraction != null) {
                            LinearProgressIndicator(progress = { downloadFraction }, modifier = Modifier.fillMaxWidth())
                        } else {
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        }
                    }
                }
            }
        }

        items(models) { entry ->
            val installedPath = PlatformModelStorage.resolveInstalledPath(entry.fileName)
            val isActive = installedPath != null && installedPath == activeModelPath
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            entry.displayName,
                            style = MaterialTheme.typography.titleSmall,
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "~${entry.approxSizeMb} MB | ekv${entry.contextWindow}",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = FontFamily.Monospace,
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        entry.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (installedPath != null) {
                            Button(
                                onClick = { onLoad(entry, installedPath) },
                                enabled = !isActive,
                            ) { Text(if (isActive) "Loaded" else "Load") }
                            OutlinedButton(onClick = { onDelete(entry, installedPath) }) {
                                Text("Delete")
                            }
                        } else {
                            val targetUrl = customUrl.trim().ifBlank { entry.defaultDownloadUrl.orEmpty() }
                            Button(
                                onClick = { onDownload(entry, targetUrl) },
                                enabled = targetUrl.isNotBlank() && downloadingId == null,
                            ) {
                                Text(if (targetUrl.isBlank()) "Import or paste URL" else "Download")
                            }
                        }
                    }
                }
            }
        }
    }
}
