package pro.jayeshseth.devcontrols.remotecompose.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import pro.jayeshseth.devcontrols.remotecompose.generator.DashboardAnalyticsDocumentGenerator
import pro.jayeshseth.devcontrols.remotecompose.generator.GlanceWidgetDocumentGenerator
import pro.jayeshseth.devcontrols.remotecompose.generator.InteractivePhysicsDocumentGenerator
import pro.jayeshseth.devcontrols.remotecompose.generator.PromoCardDocumentGenerator
import pro.jayeshseth.devcontrols.remotecompose.model.RemoteTelemetry
import pro.jayeshseth.devcontrols.remotecompose.model.TemplateType
import pro.jayeshseth.devcontrols.remotecompose.pipeline.MockNetworkStreamer
import pro.jayeshseth.devcontrols.remotecompose.pipeline.RemoteDocumentStore
import pro.jayeshseth.devcontrols.remotecompose.telemetry.RemoteTelemetryEngine
import pro.jayeshseth.devcontrols.remotecompose.ui.components.TelemetryHudCard
import pro.jayeshseth.devcontrols.remotecompose.ui.tabs.GlanceWidgetTab
import pro.jayeshseth.devcontrols.remotecompose.ui.tabs.InteractiveStateTab
import pro.jayeshseth.devcontrols.remotecompose.ui.tabs.SduiGalleryTab
import pro.jayeshseth.devcontrols.remotecompose.ui.tabs.TelemetryInspectorTab
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class HostEventLogItem(
    val timestamp: String,
    val actionId: String,
    val payloadSummary: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RemoteComposeLabScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    var selectedTabIndex by remember { mutableIntStateOf(0) }
    var currentTemplate by remember { mutableStateOf(TemplateType.PROMO_CARD) }

    val documentStore = remember { RemoteDocumentStore() }
    val networkStreamer = remember {
        MockNetworkStreamer(documentStore) { template ->
            when (template) {
                TemplateType.PROMO_CARD -> PromoCardDocumentGenerator.generate()
                TemplateType.DASHBOARD_ANALYTICS -> DashboardAnalyticsDocumentGenerator.generate()
                TemplateType.GLANCE_WIDGET -> GlanceWidgetDocumentGenerator.generate()
                TemplateType.CANVAS_PHYSICS -> InteractivePhysicsDocumentGenerator.generate()
            }
        }
    }

    // Active document bytes and telemetry
    var activeBytes by remember {
        val (captureTimeUs, bytes) = RemoteTelemetryEngine.measureCapture {
            PromoCardDocumentGenerator.generate()
        }
        mutableStateOf(bytes)
    }

    var telemetry by remember {
        mutableStateOf(
            RemoteTelemetryEngine.evaluate(
                template = TemplateType.PROMO_CARD,
                bytes = activeBytes
            )
        )
    }

    // Host Action Event Log
    val eventLogs = remember { mutableStateListOf<HostEventLogItem>() }
    val timeFormat = remember { SimpleDateFormat("HH:mm:ss.SSS", Locale.US) }

    fun dispatchHostAction(actionId: String, payload: Any?) {
        val time = timeFormat.format(Date())
        val item = HostEventLogItem(
            timestamp = time,
            actionId = actionId,
            payloadSummary = payload?.toString() ?: "unit"
        )
        eventLogs.add(0, item)
        if (eventLogs.size > 20) {
            eventLogs.removeAt(eventLogs.size - 1)
        }
    }

    fun regenerateForTemplate(template: TemplateType) {
        val (captureTimeUs, bytes) = RemoteTelemetryEngine.measureCapture {
            when (template) {
                TemplateType.PROMO_CARD -> PromoCardDocumentGenerator.generate()
                TemplateType.DASHBOARD_ANALYTICS -> DashboardAnalyticsDocumentGenerator.generate()
                TemplateType.GLANCE_WIDGET -> GlanceWidgetDocumentGenerator.generate()
                TemplateType.CANVAS_PHYSICS -> InteractivePhysicsDocumentGenerator.generate()
            }
        }
        activeBytes = bytes
        telemetry = RemoteTelemetryEngine.evaluate(
            template = template,
            bytes = bytes,
            captureTimeUs = captureTimeUs
        )
        documentStore.store(template.name, bytes)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Remote Compose Lab", fontWeight = FontWeight.Bold)
                        Text(
                            "Binary SDUI & Client-Side State",
                            style = MaterialTheme.typography.bodySmall,
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { regenerateForTemplate(currentTemplate) }) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Refresh"
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Live Wire Telemetry HUD
            Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                TelemetryHudCard(telemetry = telemetry)
            }

            // Top Tab Row
            val tabs = listOf("SDUI Gallery", "Client State", "Glance 2x2/4x2", "Bytecode & Ops")
            TabRow(
                selectedTabIndex = selectedTabIndex,
                containerColor = MaterialTheme.colorScheme.surface
            ) {
                tabs.forEachIndexed { index, title ->
                    Tab(
                        selected = selectedTabIndex == index,
                        onClick = { selectedTabIndex = index },
                        text = {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (selectedTabIndex == index) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    )
                }
            }

            // Main Tab Content
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                when (selectedTabIndex) {
                    0 -> SduiGalleryTab(
                        currentTemplate = currentTemplate,
                        documentBytes = activeBytes,
                        onSelectTemplate = { template ->
                            currentTemplate = template
                            regenerateForTemplate(template)
                        },
                        networkStreamer = networkStreamer,
                        onDocumentLoaded = { bytes ->
                            activeBytes = bytes
                            telemetry = RemoteTelemetryEngine.evaluate(
                                template = currentTemplate,
                                bytes = bytes
                            )
                        },
                        onHostAction = ::dispatchHostAction
                    )

                    1 -> InteractiveStateTab(
                        onHostAction = ::dispatchHostAction
                    )

                    2 -> GlanceWidgetTab(
                        onHostAction = ::dispatchHostAction
                    )

                    3 -> TelemetryInspectorTab(
                        template = currentTemplate,
                        documentBytes = activeBytes
                    )
                }
            }

            // Bottom Host Action Event Log
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 140.dp)
                    .padding(8.dp),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(
                    containerColor = Color(0xFF0F172A)
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "HOST ACTION EVENT STREAM",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF38BDF8),
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp
                        )
                        Text(
                            text = "${eventLogs.size} events",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF64748B),
                            fontSize = 10.sp
                        )
                    }

                    if (eventLogs.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Interact with buttons or counter to observe zero-latency host event dispatches.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFF64748B),
                                fontSize = 11.sp
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            items(eventLogs) { item ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(Color(0xFF1E293B))
                                        .padding(horizontal = 6.dp, vertical = 2.dp),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = item.timestamp,
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 9.sp,
                                        color = Color(0xFF64748B)
                                    )
                                    Text(
                                        text = item.actionId,
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFFA5B4FC)
                                    )
                                    Text(
                                        text = "payload=${item.payloadSummary}",
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 9.sp,
                                        color = Color(0xFF94A3B8)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
