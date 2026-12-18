package pro.jayeshseth.learnkubriko.ui.tabs

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pandulapeter.kubriko.Kubriko
import com.pandulapeter.kubriko.KubrikoViewport
import com.pandulapeter.kubriko.actor.Actor
import com.pandulapeter.kubriko.actor.body.BoxBody
import com.pandulapeter.kubriko.actor.traits.Dynamic
import com.pandulapeter.kubriko.actor.traits.Visible
import com.pandulapeter.kubriko.helpers.TickSource
import com.pandulapeter.kubriko.helpers.extensions.sceneUnit
import com.pandulapeter.kubriko.manager.ActorManager
import com.pandulapeter.kubriko.manager.StateManager
import com.pandulapeter.kubriko.manager.ViewportManager
import com.pandulapeter.kubriko.types.SceneOffset
import com.pandulapeter.kubriko.types.SceneSize

enum class TickerMode(val label: String, val description: String) {
    VIEWPORT_FRAMES("ViewportFrames (V-Sync)", "Ticked by Compose display frames (withFrameNanos) when viewport is active. Best for interactive render loops."),
    FIXED_RATE_60("FixedRate (60Hz)", "Coroutine loop ticking at fixed 16ms intervals. Decouples physics from display frame rate."),
    FIXED_RATE_30("FixedRate (30Hz)", "Fixed 33ms interval loop. Lower CPU consumption for background simulations."),
    MANUAL("Manual (Deterministic)", "Only ticks when step() is called. Used for replays, test harnesses, and turn-based mechanics.")
}

/** Educational actor that bounces around a bounded arena */
class BouncingOrbActor(
    private val onTickMetrics: (deltaMs: Int) -> Unit
) : Actor, Visible, Dynamic {
    var posX = 150f
    var posY = 100f

    override val body = BoxBody(
        initialPosition = SceneOffset(posX.sceneUnit, posY.sceneUnit),
        initialSize = SceneSize(36f.sceneUnit, 36f.sceneUnit),
        initialPivot = SceneOffset(18f.sceneUnit, 18f.sceneUnit)
    )
    override val layerIndex = 1
    override var drawingOrder = 0f

    private var vx = 0.28f
    private var vy = 0.22f
    private val arenaWidth = 600f
    private val arenaHeight = 360f

    override fun onAdded(kubriko: Kubriko) {}

    override fun update(deltaTimeInMilliseconds: Int) {
        onTickMetrics(deltaTimeInMilliseconds)
        posX += vx * deltaTimeInMilliseconds
        posY += vy * deltaTimeInMilliseconds

        if (posX <= 18f || posX >= arenaWidth - 18f) vx = -vx
        if (posY <= 18f || posY >= arenaHeight - 18f) vy = -vy

        posX = posX.coerceIn(18f, arenaWidth - 18f)
        posY = posY.coerceIn(18f, arenaHeight - 18f)

        body.position = SceneOffset(posX.sceneUnit, posY.sceneUnit)
    }

    override fun DrawScope.draw() {
        val s = body.size.raw
        drawCircle(
            color = Color(0xFF00E5FF),
            radius = s.width * 0.5f,
            center = Offset(s.width * 0.5f, s.height * 0.5f)
        )
        drawCircle(
            color = Color.White,
            radius = s.width * 0.2f,
            center = Offset(s.width * 0.35f, s.height * 0.35f)
        )
    }
}

@Composable
fun Tab1GameLoop() {
    var selectedMode by remember { mutableStateOf(TickerMode.VIEWPORT_FRAMES) }
    var currentDeltaMs by remember { mutableIntStateOf(16) }
    var totalFrames by remember { mutableIntStateOf(0) }
    val deltaHistory = remember { mutableStateListOf<Float>() }
    var manualTickTrigger by remember { mutableStateOf<(() -> Unit)?>(null) }
    var artificialLagMs by remember { mutableIntStateOf(0) }

    // Recreate Kubriko when TickerMode changes
    val kubrikoInstance = remember(selectedMode) {
        deltaHistory.clear()
        val actorMgr = ActorManager.newInstance(
            shouldUpdateActorsWhileNotRunning = true,
            shouldPutFarAwayActorsToSleep = false
        )
        val viewportMgr = ViewportManager.newInstance()
        val stateMgr = StateManager.newInstance()

        val ts = when (selectedMode) {
            TickerMode.VIEWPORT_FRAMES -> TickSource.viewportFrames()
            TickerMode.FIXED_RATE_60 -> TickSource.fixedRate(16L)
            TickerMode.FIXED_RATE_30 -> TickSource.fixedRate(33L)
            TickerMode.MANUAL -> {
                val manual = TickSource.manual()
                manualTickTrigger = { manual.tick(16) }
                manual
            }
        }
        Kubriko.newInstance(actorMgr, viewportMgr, stateMgr, tickSource = ts)
    }

    DisposableEffect(kubrikoInstance) {
        val actor = BouncingOrbActor { delta ->
            currentDeltaMs = delta
            totalFrames++
            if (deltaHistory.size > 80) deltaHistory.removeAt(0)
            deltaHistory.add(delta.toFloat())
            if (artificialLagMs > 0) {
                try { Thread.sleep(artificialLagMs.toLong()) } catch (_: Throwable) {}
                artificialLagMs = 0
            }
        }
        val actorManager = kubrikoInstance.get(ActorManager::class)
        actorManager.add(actor)

        onDispose {
            kubrikoInstance.dispose()
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        val isWide = maxWidth >= 720.dp

        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Ticker Mode Selector Chips (Horizontally scrollable for small screens)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "1. SELECT ENGINE TICK SOURCE:",
                    color = Color(0xFF00E5FF),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TickerMode.entries.forEach { mode ->
                        FilterChip(
                            selected = (mode == selectedMode),
                            onClick = { selectedMode = mode },
                            label = { Text(mode.label, fontSize = 11.sp, fontFamily = FontFamily.Monospace) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Color(0xFF00E5FF).copy(alpha = 0.25f),
                                selectedLabelColor = Color(0xFF00E5FF)
                            )
                        )
                    }
                }
                Text(
                    text = selectedMode.description,
                    color = Color(0xFF90A4AE),
                    fontSize = 12.sp
                )
            }

            // Viewport and Controls Split: Responsive
            if (isWide) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Left: Kubriko Viewport Canvas
                    Box(
                        modifier = Modifier
                            .weight(1.3f)
                            .fillMaxSize()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF0A0E14))
                            .border(1.dp, Color(0xFF1E2D3D), RoundedCornerShape(12.dp))
                    ) {
                        KubrikoViewport(
                            modifier = Modifier.fillMaxSize(),
                            kubriko = kubrikoInstance
                        )
                        Text(
                            text = "BOUNDED ARENA (600 x 360 SceneUnits)",
                            color = Color(0xFF546E7A).copy(alpha = 0.6f),
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace,
                            modifier = Modifier.padding(10.dp)
                        )
                    }

                    // Right: Real-time Telemetry & Controls
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF111823))
                            .border(1.dp, Color(0xFF1E2D3D), RoundedCornerShape(12.dp))
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        TelemetryContent(
                            currentDeltaMs = currentDeltaMs,
                            totalFrames = totalFrames,
                            deltaHistory = deltaHistory,
                            selectedMode = selectedMode,
                            onManualTick = { manualTickTrigger?.invoke() },
                            onInjectLag = { artificialLagMs = 60 }
                        )
                    }
                }
            } else {
                // Mobile stacked layout with vertical scrolling
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(240.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF0A0E14))
                            .border(1.dp, Color(0xFF1E2D3D), RoundedCornerShape(12.dp))
                    ) {
                        KubrikoViewport(
                            modifier = Modifier.fillMaxSize(),
                            kubriko = kubrikoInstance
                        )
                        Text(
                            text = "BOUNDED ARENA (600 x 360)",
                            color = Color(0xFF546E7A).copy(alpha = 0.6f),
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace,
                            modifier = Modifier.padding(10.dp)
                        )
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF111823))
                            .border(1.dp, Color(0xFF1E2D3D), RoundedCornerShape(12.dp))
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        TelemetryContent(
                            currentDeltaMs = currentDeltaMs,
                            totalFrames = totalFrames,
                            deltaHistory = deltaHistory,
                            selectedMode = selectedMode,
                            onManualTick = { manualTickTrigger?.invoke() },
                            onInjectLag = { artificialLagMs = 60 }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TelemetryContent(
    currentDeltaMs: Int,
    totalFrames: Int,
    deltaHistory: List<Float>,
    selectedMode: TickerMode,
    onManualTick: () -> Unit,
    onInjectLag: () -> Unit
) {
    Text(
        text = "REAL-TIME TICK TELEMETRY",
        color = Color(0xFFFFD600),
        fontSize = 13.sp,
        fontWeight = FontWeight.Bold,
        fontFamily = FontFamily.Monospace
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Text("LAST DELTA", color = Color(0xFF78909C), fontSize = 10.sp, fontFamily = FontFamily.Monospace)
            Text("${currentDeltaMs} ms", color = Color(0xFF76FF03), fontSize = 18.sp, fontWeight = FontWeight.Black, fontFamily = FontFamily.Monospace)
        }
        Column {
            Text("APPROX FPS", color = Color(0xFF78909C), fontSize = 10.sp, fontFamily = FontFamily.Monospace)
            val fps = if (currentDeltaMs > 0) (1000 / currentDeltaMs).coerceIn(0, 240) else 0
            Text("$fps", color = Color(0xFF00E5FF), fontSize = 18.sp, fontWeight = FontWeight.Black, fontFamily = FontFamily.Monospace)
        }
        Column {
            Text("TOTAL TICKS", color = Color(0xFF78909C), fontSize = 10.sp, fontFamily = FontFamily.Monospace)
            Text("$totalFrames", color = Color(0xFFFFD600), fontSize = 18.sp, fontWeight = FontWeight.Black, fontFamily = FontFamily.Monospace)
        }
    }

    // Delta Variance Sparkline Graph
    Text(
        text = "FRAME DELTA HISTORY (MS):",
        color = Color(0xFF90A4AE),
        fontSize = 10.sp,
        fontFamily = FontFamily.Monospace
    )
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(80.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xFF0A0E14))
            .border(1.dp, Color(0xFF263238), RoundedCornerShape(8.dp))
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(6.dp)) {
            if (deltaHistory.size >= 2) {
                val maxVal = (deltaHistory.maxOrNull() ?: 33f).coerceAtLeast(40f)
                val stepX = size.width / (deltaHistory.size - 1)
                val path = Path()

                deltaHistory.forEachIndexed { i, d ->
                    val x = i * stepX
                    val y = size.height - (d / maxVal) * size.height
                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                drawPath(
                    path = path,
                    color = Color(0xFF00E5FF),
                    style = Stroke(width = 2f)
                )
            }
        }
    }

    Spacer(modifier = Modifier.height(8.dp))

    // Interactive Stutter & Step Controls
    if (selectedMode == TickerMode.MANUAL) {
        Button(
            onClick = onManualTick,
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00E5FF)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("STEP 1 FRAME (16ms)", color = Color(0xFF0A0E14), fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
        }
    } else {
        Button(
            onClick = onInjectLag,
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD50000)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("INJECT 60ms CPU STUTTER", color = Color.White, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
        }
    }
}
