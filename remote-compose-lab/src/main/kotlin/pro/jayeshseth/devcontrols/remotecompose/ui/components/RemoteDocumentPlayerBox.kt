package pro.jayeshseth.devcontrols.remotecompose.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import pro.jayeshseth.devcontrols.remotecompose.pipeline.RemoteDocumentCodec

/**
 * Interactive Remote Compose player view.
 * Interprets the binary `.rc` bytecode document, executes client-side state logic,
 * and emits host events through [onHostAction].
 */
@Composable
fun RemoteDocumentPlayerBox(
    documentBytes: ByteArray,
    onHostAction: (String, Any?) -> Unit,
    modifier: Modifier = Modifier,
    overrideScale: Float = 1.0f
) {
    if (documentBytes.isEmpty()) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(200.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(modifier = Modifier.size(32.dp))
        }
        return
    }

    val disassembled = remember(documentBytes) {
        try {
            RemoteDocumentCodec.disassemble(documentBytes)
        } catch (e: Exception) {
            null
        }
    }

    if (disassembled == null) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .padding(16.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.errorContainer)
                .padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Failed to parse Remote Compose document bytecode.",
                color = MaterialTheme.colorScheme.onErrorContainer,
                style = MaterialTheme.typography.bodyMedium
            )
        }
        return
    }

    // Client-side state managed entirely within the player boundary
    var clientCounter by remember(documentBytes) {
        val initialInt = disassembled.operations.find { it.opcode == RemoteDocumentCodec.OP_MUTABLE_INT }?.let {
            // Find initial
            val match = Regex("Init=(\\d+)").find(it.details)
            match?.groupValues?.get(1)?.toIntOrNull() ?: 0
        } ?: 0
        mutableStateOf(initialInt)
    }

    // Color animation driven by client counter
    val animatedBgColor by animateColorAsState(
        targetValue = if (clientCounter % 2 == 1) Color(0xFFEC4899) else Color(0xFF6366F1),
        animationSpec = tween(durationMillis = 350),
        label = "RemoteColorTween"
    )

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp)),
        colors = CardDefaults.cardColors(
            containerColor = Color(0xFF13131A)
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Player Runtime Banner
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "REMOTE VIEWPORT (${disassembled.header.width}x${disassembled.header.height})",
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 10.sp,
                    color = Color(0xFF94A3B8)
                )

                Text(
                    text = "Client State: count=$clientCounter",
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 10.sp,
                    color = Color(0xFF38BDF8),
                    fontWeight = FontWeight.Bold
                )
            }

            // Render interpreted operations
            for (op in disassembled.operations) {
                when (op.opcode) {
                    RemoteDocumentCodec.OP_TEXT -> {
                        val text = op.details.substringBefore("\", Size=").removePrefix("\"")
                        val isBold = op.details.contains("Bold=true")
                        val fontSize = if (isBold) 17.sp else 13.sp
                        Text(
                            text = text,
                            fontSize = fontSize,
                            fontWeight = if (isBold) FontWeight.Bold else FontWeight.Normal,
                            color = if (isBold) Color.White else Color(0xFFCBD5E1)
                        )
                    }

                    RemoteDocumentCodec.OP_IMAGE -> {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFF334155)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "⚡",
                                fontSize = 16.sp
                            )
                        }
                    }

                    RemoteDocumentCodec.OP_BUTTON -> {
                        val label = op.details.substringBefore("\", Action=").removePrefix("Label=\"")
                        val action = op.details.substringAfter("Action=\"").substringBefore("\", BG=")

                        Button(
                            onClick = {
                                clientCounter += 1
                                onHostAction(action, clientCounter)
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = animatedBgColor
                            ),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = "$label ($clientCounter)",
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    RemoteDocumentCodec.OP_RPN_EXPRESSION -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFF1E293B))
                                .padding(8.dp)
                        ) {
                            Text(
                                text = "RPN Stack Execution: ${op.details}",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFF38BDF8),
                                fontSize = 11.sp
                            )
                        }
                    }
                }
            }
        }
    }
}
