package pro.jayeshseth.devcontrols.remotecompose.ui.tabs

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import pro.jayeshseth.devcontrols.remotecompose.model.TemplateType
import pro.jayeshseth.devcontrols.remotecompose.pipeline.MockNetworkStreamer
import pro.jayeshseth.devcontrols.remotecompose.ui.components.RemoteDocumentPlayerBox

@Composable
fun SduiGalleryTab(
    currentTemplate: TemplateType,
    documentBytes: ByteArray,
    onSelectTemplate: (TemplateType) -> Unit,
    networkStreamer: MockNetworkStreamer,
    onDocumentLoaded: (ByteArray) -> Unit,
    onHostAction: (String, Any?) -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    var simulatedDelayMs by remember { mutableFloatStateOf(100f) }
    var isFetching by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Section: Template Selector
        Text(
            text = "SDUI TEMPLATE CATALOG",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.1.sp
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TemplateType.values().forEach { template ->
                val isSelected = template == currentTemplate
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (isSelected) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.surfaceVariant
                        )
                        .clickable {
                            onSelectTemplate(template)
                        }
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Column {
                        Text(
                            text = template.title,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = template.category,
                            style = MaterialTheme.typography.bodySmall,
                            fontSize = 10.sp,
                            color = if (isSelected) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f) else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                        )
                    }
                }
            }
        }

        // Section: Network Simulation Controls
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
            )
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Simulated Latency: ${simulatedDelayMs.toInt()} ms",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold
                    )

                    Button(
                        onClick = {
                            scope.launch {
                                isFetching = true
                                val bytes = networkStreamer.fetchDocument(
                                    template = currentTemplate,
                                    latencyMs = simulatedDelayMs.toLong()
                                )
                                onDocumentLoaded(bytes)
                                isFetching = false
                            }
                        },
                        enabled = !isFetching,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        if (isFetching) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(6.dp))
                        }
                        Text(if (isFetching) "Streaming..." else "Fetch from Endpoint")
                    }
                }

                Slider(
                    value = simulatedDelayMs,
                    onValueChange = { simulatedDelayMs = it },
                    valueRange = 0f..500f,
                    steps = 9
                )
            }
        }

        // Section: Live Rendered Remote Document
        Text(
            text = "LIVE RENDERED DOCUMENT",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.1.sp
        )

        RemoteDocumentPlayerBox(
            documentBytes = documentBytes,
            onHostAction = onHostAction
        )

        Text(
            text = currentTemplate.description,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
