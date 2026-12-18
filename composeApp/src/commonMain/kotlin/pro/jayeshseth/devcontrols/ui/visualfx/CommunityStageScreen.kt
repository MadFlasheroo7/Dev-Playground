package pro.jayeshseth.devcontrols.ui.visualfx

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.PointMode
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import pro.jayeshseth.devcontrols.ui.visualfx.qr.PureQrEncoder
import pro.jayeshseth.devcontrols.ui.visualfx.qr.QrEcLevel
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt


@Composable
fun CommunityStageScreen(
    blrKotlinUrl: String = "https://linktr.ee/jayeshseth",
    blrDroidUrl: String = "https://blrdroidcommunity.github.io/",
    onBack: () -> Unit = {}
) {
    // Brand Color Palettes
    val kotlinPalette = remember {
        listOf(
            Color(0xFF7F52FF), // Kotlin Purple
            Color(0xFF9D44F7),
            Color(0xFFC711E1), // Magenta
            Color(0xFFE4485D), // Coral
            Color(0xFFFF8E42)  // Orange
        )
    }

    val droidPalette = remember {
        listOf(
            Color(0xFF3DDC84), // Android Green
            Color(0xFF00FF7F), // Neon Spring Green
            Color(0xFF1DE9B6), // Mint Teal
            Color(0xFF00E5FF)  // Cyan
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF06060E))
    ) {
        // Dual Section Layout (50% Left, 50% Right)
        Row(modifier = Modifier.fillMaxSize()) {
            // Left Section: BLRKOTLIN
            CommunityStageColumn(
                title = "BLRKOTLIN",
                url = blrKotlinUrl,
                palette = kotlinPalette,
                isAttractMode = true,
                friction = 0.15f,
                returnSpeed = 0.07f,
                pixelScanStep = 6,
                particleRadius = 2.8f,
                interactionRadius = 200f,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )

            // Sleek Glowing Vertical Divider
            Box(
                modifier = Modifier
                    .width(2.dp)
                    .fillMaxHeight()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color.Transparent,
                                Color(0xFF7F52FF).copy(alpha = 0.5f),
                                Color(0xFF3DDC84).copy(alpha = 0.5f),
                                Color.Transparent
                            )
                        )
                    )
            )

            // Right Section: BLRDROID
            CommunityStageColumn(
                title = "BLRDROID",
                url = blrDroidUrl,
                palette = droidPalette,
                isAttractMode = false,
                friction = 0.06f,
                returnSpeed = 0.02f,
                pixelScanStep = 5,
                particleRadius = 2.3f,
                interactionRadius = 200f,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
        }

        // Minimal Discreet Exit Button (Floating Top-Left)
        Surface(
            onClick = onBack,
            shape = CircleShape,
            color = Color(0xFF12121E).copy(alpha = 0.6f),
            modifier = Modifier
                .padding(16.dp)
                .size(36.dp)
                .align(Alignment.TopStart)
        ) {
            Box(contentAlignment = Alignment.Center) {
                androidx.compose.material3.Text(
                    text = "✕",
                    color = Color.White.copy(alpha = 0.7f),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

private fun sampleStagePaletteColor(
    colors: List<Color>,
    fraction: Float
): Color {
    if (colors.isEmpty()) return Color.White
    if (colors.size == 1) return colors[0]
    val clamped = fraction.coerceIn(0f, 1f)
    val scaled = clamped * (colors.size - 1)
    val index = scaled.toInt().coerceIn(0, colors.size - 2)
    val localFraction = scaled - index
    return androidx.compose.ui.graphics.lerp(colors[index], colors[index + 1], localFraction)
}

/**
 * High-performance Struct-of-Arrays (SoA) particle simulation engine with
 * precomputed harmonic waves and color-bucketed batch points rendering.
 */
private class OptimizedStageSimulation(val capacity: Int = 25_000, val bucketCount: Int = 32) {
    var count: Int = 0

    // Struct-of-Arrays primitive data
    val x = FloatArray(capacity)
    val y = FloatArray(capacity)
    val vx = FloatArray(capacity)
    val vy = FloatArray(capacity)
    val tx = FloatArray(capacity)
    val ty = FloatArray(capacity)

    // Precomputed harmonic wave constants (Harmonic Addition Theorem)
    val cosTxWave = FloatArray(capacity)
    val sinTxWave = FloatArray(capacity)
    val cosTyWave = FloatArray(capacity)
    val sinTyWave = FloatArray(capacity)

    // Color bucketing
    val particleBucket = IntArray(capacity)
    val bucketPointIndex = IntArray(capacity)
    val bucketSizes = IntArray(bucketCount)
    var bucketPoints = Array(bucketCount) { FloatArray(0) }
    var bucketColors = Array(bucketCount) { Color.White }

    // Primitive pointer tracking (bypasses Compose Snapshot tracking)
    var hasPointer: Boolean = false
    var pointerX: Float = 0f
    var pointerY: Float = 0f

    fun reset() {
        count = 0
        bucketSizes.fill(0)
    }

    fun addParticle(
        posX: Float,
        posY: Float,
        targetX: Float,
        targetY: Float,
        colorFrac: Float
    ) {
        if (count >= capacity) return
        val idx = count
        x[idx] = posX
        y[idx] = posY
        vx[idx] = 0f
        vy[idx] = 0f
        tx[idx] = targetX
        ty[idx] = targetY

        // Precompute wave factors: drift = 1.4 * sin(time + tx * 0.04)
        cosTxWave[idx] = cos(targetX * 0.04f) * 1.4f
        sinTxWave[idx] = sin(targetX * 0.04f) * 1.4f
        cosTyWave[idx] = cos(targetY * 0.04f) * 1.4f
        sinTyWave[idx] = sin(targetY * 0.04f) * 1.4f

        val b = if (bucketCount > 1) {
            (colorFrac * (bucketCount - 1)).toInt().coerceIn(0, bucketCount - 1)
        } else 0

        particleBucket[idx] = b
        bucketPointIndex[idx] = bucketSizes[b] * 2
        bucketSizes[b]++
        count++
    }

    fun buildRenderBuffers(palette: List<Color>) {
        bucketColors = Array(bucketCount) { i ->
            val frac = if (bucketCount > 1) i.toFloat() / (bucketCount - 1) else 0f
            sampleStagePaletteColor(palette, frac)
        }
        for (b in 0 until bucketCount) {
            val size = bucketSizes[b] * 2
            if (bucketPoints[b].size != size) {
                bucketPoints[b] = FloatArray(size)
            }
        }
        for (i in 0 until count) {
            val b = particleBucket[i]
            val ptIdx = bucketPointIndex[i]
            bucketPoints[b][ptIdx] = x[i]
            bucketPoints[b][ptIdx + 1] = y[i]
        }
    }

    fun step(
        time: Float,
        isAttractMode: Boolean,
        friction: Float,
        returnSpeed: Float,
        interactionRadius: Float
    ) {
        if (count == 0) return

        // Compute transcendentals once per frame
        val sTime = sin(time)
        val cTime = cos(time)

        val px = pointerX
        val py = pointerY
        val activePointer = hasPointer
        val radius = interactionRadius
        val radiusSq = radius * radius
        val forceSign = if (isAttractMode) -1f else 1f
        val damping = 1f - friction

        for (i in 0 until count) {
            // 1. Ambient breathing wave via 4 FMAs
            val targetX = tx[i] + (sTime * cosTxWave[i] + cTime * sinTxWave[i])
            val targetY = ty[i] + (cTime * cosTyWave[i] - sTime * sinTyWave[i])

            // 2. Spring Target Attraction
            vx[i] += (targetX - x[i]) * returnSpeed
            vy[i] += (targetY - y[i]) * returnSpeed

            // 3. Pointer Hover Force with AABB pre-filter
            if (activePointer) {
                val pdx = x[i] - px
                if (pdx in -radius..radius) {
                    val pdy = y[i] - py
                    if (pdy in -radius..radius) {
                        val distSq = pdx * pdx + pdy * pdy
                        if (distSq in 0.1f..radiusSq) {
                            val dist = sqrt(distSq)
                            val factor = (radius - dist) / radius
                            val force = factor * 18f * forceSign
                            val invDist = 1f / dist
                            vx[i] += pdx * invDist * force
                            vy[i] += pdy * invDist * force
                        }
                    }
                }
            }

            // 4. Integration & Damping
            vx[i] *= damping
            vy[i] *= damping
            val newX = x[i] + vx[i]
            val newY = y[i] + vy[i]
            x[i] = newX
            y[i] = newY

            // 5. Update render buffer
            val b = particleBucket[i]
            val ptIdx = bucketPointIndex[i]
            val arr = bucketPoints[b]
            arr[ptIdx] = newX
            arr[ptIdx + 1] = newY
        }
    }

    fun render(canvas: Canvas, paint: Paint, particleRadius: Float) {
        paint.strokeWidth = particleRadius * 2f
        paint.strokeCap = StrokeCap.Round
        paint.isAntiAlias = true
        for (b in 0 until bucketCount) {
            val pts = bucketPoints[b]
            if (pts.isNotEmpty()) {
                paint.color = bucketColors[b]
                canvas.drawRawPoints(PointMode.Points, pts, paint)
            }
        }
    }
}

@Composable
private fun CommunityStageColumn(
    title: String,
    url: String,
    palette: List<Color>,
    isAttractMode: Boolean,
    friction: Float,
    returnSpeed: Float,
    pixelScanStep: Int,
    particleRadius: Float,
    interactionRadius: Float,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val textMeasurer = rememberTextMeasurer()

    var size by remember { mutableStateOf(IntSize.Zero) }
    val simulation = remember { OptimizedStageSimulation(capacity = 25_000, bucketCount = 32) }
    var redrawTrigger by remember { mutableIntStateOf(0) }
    val paint = remember { Paint().apply { strokeCap = StrokeCap.Round; isAntiAlias = true } }

    // Fast Particle Generation: Tight Text Bounding Box + Direct QR Matrix Sampling
    LaunchedEffect(size, title, url, palette, pixelScanStep, density) {
        if (size == IntSize.Zero) return@LaunchedEffect

        val w = size.width.toFloat()
        val h = size.height.toFloat()
        simulation.reset()

        // 1. Text Rasterization (Tight Bounding Box)
        val textBmpW = w.toInt().coerceAtLeast(1)
        val textBmpH = (h * 0.24f).toInt().coerceAtLeast(1)
        val densityVal = density.density
        val targetFontSizePx = ((textBmpW * 0.82f) / (title.length * 0.58f))
            .coerceIn(16f * densityVal, textBmpH * 0.68f)
        val fontSizeSp = targetFontSizePx / densityVal

        val textStyle = TextStyle(
            color = Color.White,
            fontSize = fontSizeSp.sp,
            fontWeight = FontWeight.ExtraBold,
            textAlign = TextAlign.Center
        )

        val textLayout = textMeasurer.measure(
            text = AnnotatedString(title),
            style = textStyle,
            softWrap = false
        )

        val textBoundsW = textLayout.size.width.coerceAtLeast(1)
        val textBoundsH = textLayout.size.height.coerceAtLeast(1)
        val textImage = ImageBitmap(textBoundsW, textBoundsH)
        val textCanvas = Canvas(textImage)
        val textScope = CanvasDrawScope()
        textScope.draw(
            density = density,
            layoutDirection = LayoutDirection.Ltr,
            canvas = textCanvas,
            size = Size(textBoundsW.toFloat(), textBoundsH.toFloat())
        ) {
            drawText(textLayout, topLeft = Offset.Zero)
        }

        val textPixels = textImage.toPixelMap()
        val textTopOffset = h * 0.04f
        val textGlobalOffsetX = (textBmpW - textBoundsW) / 2f
        val textGlobalOffsetY = (textBmpH - textBoundsH) / 2f

        var ly = 0
        while (ly < textBoundsH) {
            var lx = 0
            while (lx < textBoundsW) {
                if (textPixels[lx, ly].alpha > 0.4f) {
                    val px = textGlobalOffsetX + lx.toFloat()
                    val py = textTopOffset + textGlobalOffsetY + ly.toFloat()
                    val frac = if (textBmpW > 1) (px / (textBmpW - 1)).coerceIn(0f, 1f) else 0f
                    simulation.addParticle(px, py, px, py, frac)
                }
                lx += pixelScanStep
            }
            ly += pixelScanStep
        }

        // 2. Direct QR Matrix Sampling (Zero Bitmaps, Zero PixelMaps)
        val qrMatrix = try {
            PureQrEncoder.encode(url, QrEcLevel.M)
        } catch (e: Exception) {
            PureQrEncoder.encode("https://linktr.ee", QrEcLevel.M)
        }

        val qrModulesCount = qrMatrix.size
        val availableQrDim = minOf(w * 0.66f, h * 0.52f)
        val qrLeft = (w - availableQrDim) / 2f
        val qrTop = h * 0.35f
        val qrTotalPx = availableQrDim.toInt().coerceAtLeast(1)
        val modPx = availableQrDim / qrModulesCount

        var qy = 0
        while (qy < qrTotalPx) {
            val r = (qy / modPx).toInt().coerceIn(0, qrModulesCount - 1)
            val py = qrTop + qy.toFloat()
            var qx = 0
            while (qx < qrTotalPx) {
                val c = (qx / modPx).toInt().coerceIn(0, qrModulesCount - 1)
                if (qrMatrix.isDark(r, c)) {
                    val px = qrLeft + qx.toFloat()
                    val frac = if (qrTotalPx > 1) (qx.toFloat() / (qrTotalPx - 1)).coerceIn(0f, 1f) else 0f
                    simulation.addParticle(px, py, px, py, frac)
                }
                qx += pixelScanStep
            }
            qy += pixelScanStep
        }

        simulation.buildRenderBuffers(palette)
        redrawTrigger++
    }

    // High-Performance Physics Frame Loop
    LaunchedEffect(isAttractMode, friction, returnSpeed, interactionRadius) {
        var frame = 0
        while (true) {
            withFrameNanos {
                val time = frame * 0.032f
                simulation.step(time, isAttractMode, friction, returnSpeed, interactionRadius)
                frame++
                redrawTrigger++
            }
        }
    }

    Box(
        modifier = modifier
            .onSizeChanged { size = it }
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Main)
                        when (event.type) {
                            PointerEventType.Move, PointerEventType.Enter -> {
                                val pos = event.changes.firstOrNull()?.position
                                if (pos != null) {
                                    simulation.pointerX = pos.x
                                    simulation.pointerY = pos.y
                                    simulation.hasPointer = true
                                }
                            }
                            PointerEventType.Exit -> {
                                simulation.hasPointer = false
                            }
                        }
                    }
                }
            }
            .drawBehind {
                redrawTrigger // Draw-phase invalidation only (0 recompositions)
                simulation.render(drawContext.canvas, paint, particleRadius)
            }
    )
}
