package pro.jayeshseth.devcontrols.remotecompose.ui.tabs

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import pro.jayeshseth.devcontrols.remotecompose.generator.PromoCardDocumentGenerator
import pro.jayeshseth.devcontrols.remotecompose.ui.components.RemoteDocumentPlayerBox

@Composable
fun InteractiveStateTab(
    onHostAction: (String, Any?) -> Unit,
    modifier: Modifier = Modifier
) {
    var promoCount by remember { mutableIntStateOf(0) }
    val activeBytes = remember(promoCount) {
        PromoCardDocumentGenerator.generate(
            title = "Super Flash Sale 50% Off",
            discountTag = "VIP-CLIENT-STATE",
            initialCounter = promoCount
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
            text = "CLIENT-SIDE STATE & ZERO-ROUNDTRIP MOTION",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.1.sp
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
            )
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Key Architectural Advantage",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Traditional Server-Driven UI (SDUI) requires network roundtrips or host recomposition on every click. In Remote Compose, state mutations and animations (`animateRemoteFloat`, `rememberMutableRemoteInt`) execute directly inside the player sandbox without contacting the host app thread.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Live Document Player showcasing client state
        RemoteDocumentPlayerBox(
            documentBytes = activeBytes,
            onHostAction = { action, payload ->
                onHostAction(action, payload)
            }
        )

        // Inspection Card for State Expressions
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(
                containerColor = Color(0xFF0F172A)
            )
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Declared DSL Specification:",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFF38BDF8),
                    fontFamily = FontFamily.Monospace
                )

                Text(
                    text = """
                        val count = rememberMutableRemoteInt(0)
                        val animProg = animateRemoteFloat(count)
                        val cardBg = RemoteColor.tween(0xFF6366F1, 0xFFEC4899, animProg)

                        RemoteButton(
                            onClick = combinedAction(
                                valueChange(count, count + 1.ri),
                                hostAction("promo.counter.increment".rs, count + 1.ri)
                            )
                        )
                    """.trimIndent(),
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    color = Color(0xFFE2E8F0)
                )
            }
        }
    }
}
