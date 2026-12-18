package pro.jayeshseth.learnkubriko.ui.tabs

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.sin

enum class BatchMode(val label: String, val description: String) {
    UNBATCHED("Individual Calls (N Draw Calls)", "Each face issues a separate drawPath call. High JNI/Skia binding overhead."),
    BATCHED("Batched Pipeline (1 Draw Call)", "All faces combined into a single continuous native mesh before GPU submission.")
}

@Composable
fun Tab4VoxelBatching() {
    var voxelCount by remember { mutableIntStateOf(400) }
    var batchMode by remember { mutableStateOf(BatchMode.BATCHED) }
    var renderTimeNanos by remember { mutableLongStateOf(0L) }
    var frameCounter by remember { mutableIntStateOf(0) }
    var lastFpsCalcTime by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var displayFps by remember { mutableIntStateOf(60) }

    val infiniteTransition = rememberInfiniteTransition(label = "wave_trans")
    val wavePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 6.283185f,
        animationSpec = infiniteRepeatable(tween(2500, easing = LinearEasing), RepeatMode.Restart),
        label = "wave_phase"
    )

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
            Text(
                text = "4. VOXEL RASTERIZATION: UNBATCHED VS BATCHED TRIANGLE FLUSH",
                color = Color(0xFF00E5FF),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace
            )

            if (isWide) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1.3f)
                            .fillMaxSize()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF0A0E14))
                            .border(1.dp, Color(0xFF1E2D3D), RoundedCornerShape(12.dp))
                    ) {
                        VoxelWaveCanvas(
                            batchMode = batchMode,
                            voxelCount = voxelCount,
                            wavePhase = wavePhase,
                            onMetricsUpdated = { fps, renderTime ->
                                displayFps = fps
                                renderTimeNanos = renderTime
                            }
                        )
                    }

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
                        BatchingMetricsContent(
                            displayFps = displayFps,
                            renderTimeNanos = renderTimeNanos,
                            batchMode = batchMode,
                            onBatchModeChange = { batchMode = it },
                            voxelCount = voxelCount,
                            onVoxelCountChange = { voxelCount = it }
                        )
                    }
                }
            } else {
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
                            .height(260.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF0A0E14))
                            .border(1.dp, Color(0xFF1E2D3D), RoundedCornerShape(12.dp))
                    ) {
                        VoxelWaveCanvas(
                            batchMode = batchMode,
                            voxelCount = voxelCount,
                            wavePhase = wavePhase,
                            onMetricsUpdated = { fps, renderTime ->
                                displayFps = fps
                                renderTimeNanos = renderTime
                            }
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
                        BatchingMetricsContent(
                            displayFps = displayFps,
                            renderTimeNanos = renderTimeNanos,
                            batchMode = batchMode,
                            onBatchModeChange = { batchMode = it },
                            voxelCount = voxelCount,
                            onVoxelCountChange = { voxelCount = it }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VoxelWaveCanvas(
    batchMode: BatchMode,
    voxelCount: Int,
    wavePhase: Float,
    onMetricsUpdated: (fps: Int, renderTimeNanos: Long) -> Unit
) {
    var frameCounter by remember { mutableIntStateOf(0) }
    var lastFpsCalcTime by remember { mutableLongStateOf(System.currentTimeMillis()) }

    Canvas(modifier = Modifier.fillMaxSize()) {
        val startNanos = System.nanoTime()

        val center = Offset(size.width * 0.5f, size.height * 0.45f)
        val gridSize = kotlin.math.sqrt(voxelCount.toFloat()).toInt().coerceAtLeast(4)
        val stepW = 18f
        val stepH = 10f

        frameCounter++
        val now = System.currentTimeMillis()
        if (now - lastFpsCalcTime >= 500) {
            val calcFps = ((frameCounter * 1000f) / (now - lastFpsCalcTime)).toInt().coerceIn(1, 240)
            frameCounter = 0
            lastFpsCalcTime = now
            onMetricsUpdated(calcFps, System.nanoTime() - startNanos)
        }

        if (batchMode == BatchMode.UNBATCHED) {
            for (gx in -gridSize / 2 until gridSize / 2) {
                for (gy in -gridSize / 2 until gridSize / 2) {
                    val dist = kotlin.math.sqrt((gx * gx + gy * gy).toFloat())
                    val height = sin(dist * 0.6f - wavePhase) * 16f
                    val px = center.x + (gx - gy) * stepW
                    val py = center.y + (gx + gy) * stepH - height

                    val topPath = Path().apply {
                        moveTo(px, py - stepH)
                        lineTo(px + stepW, py)
                        lineTo(px, py + stepH)
                        lineTo(px - stepW, py)
                        close()
                    }
                    val brightness = ((sin(height * 0.1f) + 1f) * 0.5f).coerceIn(0.2f, 1f)
                    drawPath(topPath, Color(0xFF00E5FF).copy(alpha = brightness))
                }
            }
        } else {
            val batchedPath = Path()
            for (gx in -gridSize / 2 until gridSize / 2) {
                for (gy in -gridSize / 2 until gridSize / 2) {
                    val dist = kotlin.math.sqrt((gx * gx + gy * gy).toFloat())
                    val height = sin(dist * 0.6f - wavePhase) * 16f
                    val px = center.x + (gx - gy) * stepW
                    val py = center.y + (gx + gy) * stepH - height

                    batchedPath.moveTo(px, py - stepH)
                    batchedPath.lineTo(px + stepW, py)
                    batchedPath.lineTo(px, py + stepH)
                    batchedPath.lineTo(px - stepW, py)
                    batchedPath.close()
                }
            }
            drawPath(batchedPath, Color(0xFF00E5FF).copy(alpha = 0.85f))
        }

        onMetricsUpdated(0, System.nanoTime() - startNanos)
    }

    Text(
        text = "ACTIVE VOXELS: $voxelCount | DRAW MODE: ${batchMode.name}",
        color = Color(0xFF546E7A),
        fontSize = 10.sp,
        fontFamily = FontFamily.Monospace,
        modifier = Modifier.padding(10.dp)
    )
}

@Composable
private fun BatchingMetricsContent(
    displayFps: Int,
    renderTimeNanos: Long,
    batchMode: BatchMode,
    onBatchModeChange: (BatchMode) -> Unit,
    voxelCount: Int,
    onVoxelCountChange: (Int) -> Unit
) {
    Text(
        text = "RASTERIZATION PERFORMANCE METRICS",
        color = Color(0xFFFFD600),
        fontSize = 13.sp,
        fontWeight = FontWeight.Bold,
        fontFamily = FontFamily.Monospace
    )

    // Metric Cards
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Column {
            Text("DISPLAY FPS", color = Color(0xFF78909C), fontSize = 10.sp, fontFamily = FontFamily.Monospace)
            Text("$displayFps", color = if (displayFps >= 50) Color(0xFF76FF03) else Color(0xFFFF1744), fontSize = 20.sp, fontWeight = FontWeight.Black, fontFamily = FontFamily.Monospace)
        }
        Column {
            Text("CPU RENDER TIME", color = Color(0xFF78909C), fontSize = 10.sp, fontFamily = FontFamily.Monospace)
            val ms = renderTimeNanos / 1_000_000.0
            Text("${(ms * 100).toInt() / 100.0} ms", color = Color(0xFF00E5FF), fontSize = 20.sp, fontWeight = FontWeight.Black, fontFamily = FontFamily.Monospace)
        }
        Column {
            Text("DRAW CALLS", color = Color(0xFF78909C), fontSize = 10.sp, fontFamily = FontFamily.Monospace)
            val calls = if (batchMode == BatchMode.BATCHED) 1 else voxelCount
            Text("$calls", color = Color(0xFFFFD600), fontSize = 20.sp, fontWeight = FontWeight.Black, fontFamily = FontFamily.Monospace)
        }
    }

    // Batch Mode Chips
    Text("PIPELINE MODE:", color = Color(0xFF90A4AE), fontSize = 11.sp, fontFamily = FontFamily.Monospace)
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        BatchMode.entries.forEach { mode ->
            FilterChip(
                selected = (batchMode == mode),
                onClick = { onBatchModeChange(mode) },
                label = { Text(mode.label, fontSize = 11.sp, fontFamily = FontFamily.Monospace) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = Color(0xFF00E5FF).copy(alpha = 0.25f),
                    selectedLabelColor = Color(0xFF00E5FF)
                )
            )
        }
    }
    Text(
        text = batchMode.description,
        color = Color(0xFF90A4AE),
        fontSize = 11.sp
    )

    // Voxel Count Slider
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("VOXEL STRESS COUNT", color = Color(0xFF90A4AE), fontSize = 10.sp, fontFamily = FontFamily.Monospace)
            Text("$voxelCount cuboids", color = Color(0xFF76FF03), fontSize = 10.sp, fontFamily = FontFamily.Monospace)
        }
        Slider(
            value = voxelCount.toFloat(),
            onValueChange = { onVoxelCountChange(it.toInt()) },
            valueRange = 100f..1600f,
            steps = 14,
            colors = SliderDefaults.colors(thumbColor = Color(0xFF76FF03), activeTrackColor = Color(0xFF76FF03))
        )
    }

    // Architectural Note
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xFF0A0E14))
            .border(1.dp, Color(0xFF263238), RoundedCornerShape(8.dp))
            .padding(8.dp)
    ) {
        Text(
            text = "WHY BATCHING MATTERS IN KMP:\n" +
                    "Across Android Skia and Desktop JVM, invoking DrawScope per entity causes repetitive native JNI boundary crossings.\n" +
                    "In Kubriko, TriangleBatch buffers all vertices, indices, and colors into direct native memory, flushing the entire world in 1 GPU draw call.",
            color = Color(0xFF00E5FF),
            fontSize = 10.sp,
            fontFamily = FontFamily.Monospace,
            lineHeight = 14.sp
        )
    }
}
