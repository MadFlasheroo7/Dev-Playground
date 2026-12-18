package pro.jayeshseth.devcontrols.remotecompose.ui.tabs

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import pro.jayeshseth.devcontrols.remotecompose.generator.GlanceWidgetDocumentGenerator
import pro.jayeshseth.devcontrols.remotecompose.ui.components.RemoteDocumentPlayerBox

@Composable
fun GlanceWidgetTab(
    onHostAction: (String, Any?) -> Unit,
    modifier: Modifier = Modifier
) {
    var isExpanded4x2 by remember { mutableStateOf(false) }

    val widgetBytes = remember(isExpanded4x2) {
        GlanceWidgetDocumentGenerator.generate(
            isExpanded4x2 = isExpanded4x2,
            cityName = "San Francisco",
            tempCelsius = 22,
            weatherCondition = if (isExpanded4x2) "Partly Cloudy with light breeze" else "Partly Cloudy"
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "GLANCE & SYSTEM SURFACES PREVIEW",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.1.sp
        )

        // Surface Toggle
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Surface Grid: ${if (isExpanded4x2) "4x2 Expanded" else "2x2 Compact"}",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = !isExpanded4x2,
                    onClick = { isExpanded4x2 = false },
                    label = { Text("2x2") }
                )
                FilterChip(
                    selected = isExpanded4x2,
                    onClick = { isExpanded4x2 = true },
                    label = { Text("4x2") }
                )
            }
        }

        // Launcher Wallpaper Simulation Boundary
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color(0xFF1E293B), Color(0xFF0F172A))
                    )
                )
                .border(2.dp, Color(0xFF334155), RoundedCornerShape(20.dp))
                .padding(20.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Android Launcher Boundary Preview",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFF94A3B8),
                    fontSize = 10.sp
                )

                Box(
                    modifier = Modifier.width(if (isExpanded4x2) 340.dp else 200.dp)
                ) {
                    RemoteDocumentPlayerBox(
                        documentBytes = widgetBytes,
                        onHostAction = onHostAction
                    )
                }
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
            )
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "RemoteFitBox Responsiveness",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Using RemoteFitBox, a single pre-compiled `.rc` asset scales smoothly across diverse home screen widget cells, foldables, and lock screens without hosting process restarts.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
