package pro.jayeshseth.bugrush.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import pro.jayeshseth.bugrush.game.actors.BugHazardActor
import pro.jayeshseth.bugrush.game.actors.BugType
import pro.jayeshseth.bugrush.game.actors.PlayerArchetype
import pro.jayeshseth.bugrush.game.actors.PlayerVoxelActor
import pro.jayeshseth.bugrush.game.renderer.VoxelCuboid
import pro.jayeshseth.bugrush.leaderboard.LeaderboardEntry
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

// ── Vibrant Cyberpunk Neon Palette ───────────────────────────────────────────
private val NeonCyan = Color(0xFF00E5FF)
private val NeonGreen = Color(0xFF00E676)
private val NeonAmber = Color(0xFFFFAB00)
private val NeonRed = Color(0xFFFF1744)
private val DarkSurface = Color(0xDD0E1424)
private val CardBorder = Color(0xFF1E2D4A)
private val CrtBackground = Color(0xFF070B14)
private val ArcadeWhite = Color(0xFFF0F4FF)
private val TextMuted = Color(0xFF8B9BB4)
private val ArcadeGold = Color(0xFFFFD700)
private val ArcadeSilver = Color(0xFFC0C0C0)
private val ArcadeBronze = Color(0xFFCD7F32)

private data class CyberParticle(
    val xRatio: Float,
    val speed: Float,
    val size: Float,
    val colorIndex: Int
)

/**
 * Cyberpunk High-Tech "Gamery" Home Screen overlay.
 *
 * Features:
 * - Cyber HUD Header with 1UP, 2UP, [ HI-SCORE: 000000 ], and CREDITS
 * - Dynamic chromatic cyber title with animated pulse & "// ARCADE CYBER EDITION v2.5" badge
 * - 3-Card Interactive Tech Menu:
 *   1. "⚡ DEPLOY OPERATOR" (Launches name entry / gameplay)
 *   2. "📖 FIELD CODEX" (Interactive 3D field manual)
 *   3. "🏆 HALL OF FAME" (Arcade leaderboard)
 * - Live Combat Holo-Diorama with rotating radar sweep lines, laser tracers/sparks, and cyber HUD chips
 * - Upward drifting cyber matrix particles with CRT scanline and vignette overlay
 */
@Composable
fun StartupOverlay(
    leaderboardEntries: List<LeaderboardEntry>,
    onStartGame: () -> Unit,
    onOpenCodex: () -> Unit = {},
    isLeaderboardOpen: Boolean = false,
    onToggleLeaderboard: ((Boolean) -> Unit)? = null,
    selectedMenuItem: Int = 0,
    onSelectMenuItem: ((Int) -> Unit)? = null
) {
    var localShowLeaderboard by remember { mutableStateOf(false) }
    val showLeaderboard = if (onToggleLeaderboard != null) isLeaderboardOpen else localShowLeaderboard
    val setShowLeaderboard: (Boolean) -> Unit = { open ->
        localShowLeaderboard = open
        onToggleLeaderboard?.invoke(open)
    }

    var localSelectedMenuItem by remember { mutableStateOf(0) }
    val currentMenuItem = if (onSelectMenuItem != null) selectedMenuItem else localSelectedMenuItem
    val selectMenu: (Int) -> Unit = { idx ->
        localSelectedMenuItem = idx
        onSelectMenuItem?.invoke(idx)
    }

    val infiniteTransition = rememberInfiniteTransition(label = "cyber_arcade")

    // Blinking cursor / status flash (500ms cycle)
    val blinkAlpha by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(tween(500, easing = LinearEasing), RepeatMode.Reverse),
        label = "cyber_blink"
    )

    // Breathing glow / title pulse
    val titlePulse by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1200, easing = LinearEasing), RepeatMode.Reverse),
        label = "cyber_pulse"
    )

    val highScore = leaderboardEntries.maxOfOrNull { it.score } ?: 0

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CrtBackground)
    ) {
        // ── Cyber Matrix Dust & CRT Grid Background ─────────────────────────
        CyberMatrixBackground()

        // ── Main UI Layout ──────────────────────────────────────────────────
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = if (showLeaderboard) Arrangement.Center else Arrangement.Start
        ) {
            // ════════════════════════════════════════════════════════════════
            // LEFT COLUMN: Header, Cyber Title, 3 Tech Cards, Bottom Status
            // ════════════════════════════════════════════════════════════════
            Column(
                modifier = if (showLeaderboard) {
                    Modifier
                        .fillMaxWidth(0.85f)
                        .fillMaxHeight()
                        .padding(horizontal = 24.dp, vertical = 18.dp)
                } else {
                    Modifier
                        .weight(1.05f)
                        .fillMaxHeight()
                        .padding(horizontal = 28.dp, vertical = 20.dp)
                },
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // ── Top: Cyber HUD Header ───────────────────────────────────
                Row(
                    modifier = Modifier
                        .fillMaxWidth(if (showLeaderboard) 0.95f else 1f)
                        .clip(RoundedCornerShape(6.dp))
                        .background(DarkSurface.copy(alpha = 0.7f))
                        .border(1.dp, CardBorder, RoundedCornerShape(6.dp))
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // 1UP
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "1UP: ",
                            color = NeonCyan,
                            fontSize = 13.sp,
                            fontFamily = ArcadeTheme.pixelHeader,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "00",
                            color = ArcadeWhite,
                            fontSize = 13.sp,
                            fontFamily = ArcadeTheme.pixelHeader
                        )
                    }

                    // TOP OPERATOR HI-SCORE in tech bracket format
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color(0xFF141E34))
                            .border(1.dp, NeonAmber.copy(alpha = 0.7f + titlePulse * 0.3f), RoundedCornerShape(4.dp))
                            .padding(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "[ HI-SCORE: %06d ]".format(highScore),
                            color = NeonAmber,
                            fontSize = 13.sp,
                            fontFamily = ArcadeTheme.pixelHeader,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                    }

                    // 2UP & CREDITS
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "2UP: ",
                                color = TextMuted,
                                fontSize = 13.sp,
                                fontFamily = ArcadeTheme.pixelHeader
                            )
                            Text(
                                text = "00",
                                color = TextMuted,
                                fontSize = 13.sp,
                                fontFamily = ArcadeTheme.pixelHeader
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color(0xFF101828))
                                .border(1.dp, NeonGreen.copy(alpha = 0.5f), RoundedCornerShape(4.dp))
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = "CREDITS: 01",
                                color = NeonGreen,
                                fontSize = 11.sp,
                                fontFamily = ArcadeTheme.pixelHeader
                            )
                        }
                    }
                }

                // ── Center: Title + 3-Card Tech Menu ────────────────────────
                Column(
                    horizontalAlignment = Alignment.Start,
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.fillMaxWidth(if (showLeaderboard) 0.95f else 1f)
                ) {
                    if (!showLeaderboard) {
                        // Title with chromatic neon gradient & cyber sub-headline
                        Column(
                            modifier = Modifier.padding(start = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "KOTLIN",
                                style = TextStyle(
                                    brush = Brush.horizontalGradient(
                                        colors = listOf(
                                            NeonCyan,
                                            lerp(NeonCyan, NeonGreen, titlePulse),
                                            NeonGreen
                                        )
                                    ),
                                    fontSize = 34.sp,
                                    fontFamily = ArcadeTheme.pixelHeader,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 3.sp
                                )
                            )
                            Text(
                                text = "BUG RUSH",
                                style = TextStyle(
                                    brush = Brush.horizontalGradient(
                                        colors = listOf(
                                            NeonAmber,
                                            lerp(NeonAmber, NeonRed, titlePulse),
                                            NeonRed
                                        )
                                    ),
                                    fontSize = 34.sp,
                                    fontFamily = ArcadeTheme.pixelHeader,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 3.sp
                                )
                            )

                            Spacer(modifier = Modifier.height(4.dp))

                            // Cyber Sub-headline Badge
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(DarkSurface)
                                    .border(1.dp, NeonCyan.copy(alpha = 0.6f), RoundedCornerShape(4.dp))
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = "// ARCADE CYBER EDITION v2.5",
                                    color = NeonCyan,
                                    fontSize = 11.sp,
                                    fontFamily = ArcadeTheme.pixelHeader,
                                    letterSpacing = 1.sp
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        // 3-Card Interactive Tech Menu
                        Column(
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxWidth(0.95f)
                        ) {
                            CyberMenuCard(
                                title = "DEPLOY OPERATOR",
                                subCaption = "START MISSION • PURGE SYSTEM BUGS",
                                iconBadge = "⚡",
                                keycapBadge = "ENTER / A",
                                accentColor = NeonGreen,
                                isSelected = currentMenuItem == 0,
                                pulseFraction = titlePulse,
                                onClick = {
                                    selectMenu(0)
                                    onStartGame()
                                }
                            )

                            CyberMenuCard(
                                title = "FIELD CODEX",
                                subCaption = "VISUAL TACTICAL MANUAL • 3D ASSETS",
                                iconBadge = "📖",
                                keycapBadge = "C / X",
                                accentColor = NeonCyan,
                                isSelected = currentMenuItem == 1,
                                pulseFraction = titlePulse,
                                onClick = {
                                    selectMenu(1)
                                    onOpenCodex()
                                }
                            )

                            CyberMenuCard(
                                title = "HALL OF FAME",
                                subCaption = "HIGH SCORE ARCHIVE • TOP OPERATORS",
                                iconBadge = "🏆",
                                keycapBadge = "L / Y",
                                accentColor = NeonAmber,
                                isSelected = currentMenuItem == 2,
                                pulseFraction = titlePulse,
                                onClick = {
                                    selectMenu(2)
                                    setShowLeaderboard(true)
                                }
                            )
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        // Engagement prompt
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(start = 8.dp)
                        ) {
                            Text(
                                text = "▶ PRESS START / ENTER TO ENGAGE",
                                color = NeonAmber.copy(alpha = 0.5f + blinkAlpha * 0.5f),
                                fontSize = 12.sp,
                                fontFamily = ArcadeTheme.pixelHeader,
                                letterSpacing = 1.sp
                            )
                        }
                    } else {
                        // Leaderboard View
                        ArcadeLeaderboard(
                            entries = leaderboardEntries,
                            onBack = { setShowLeaderboard(false) }
                        )
                    }
                }

                // ── Bottom: Hotkeys & Status Bar ────────────────────────────
                Row(
                    modifier = Modifier
                        .fillMaxWidth(if (showLeaderboard) 0.95f else 1f)
                        .clip(RoundedCornerShape(6.dp))
                        .background(DarkSurface.copy(alpha = 0.6f))
                        .border(1.dp, CardBorder, RoundedCornerShape(6.dp))
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (showLeaderboard) "[ESC / B] BACK" else "[▲/▼ / D-PAD] NAVIGATE   [ENTER / A] SELECT   [C] CODEX   [L] RANKS   [M] AUDIO",
                        color = TextMuted,
                        fontSize = 11.sp,
                        fontFamily = ArcadeTheme.pixelHeader,
                        fontWeight = FontWeight.Normal,
                        textAlign = TextAlign.Center
                    )
                }
            }

            // ════════════════════════════════════════════════════════════════
            // RIGHT SIDE: Live Combat Holo-Diorama
            // ════════════════════════════════════════════════════════════════
            if (!showLeaderboard) {
                HoloDioramaSection(
                    blinkAlpha = blinkAlpha,
                    modifier = Modifier
                        .weight(0.95f)
                        .fillMaxHeight()
                        .padding(end = 16.dp, top = 16.dp, bottom = 16.dp)
                )
            }
        }

        // ── CRT Scanline & Edge Vignette Overlay ────────────────────────────
        CrtScanlineOverlay()
    }
}

/**
 * Isolated matrix grid and floating cyber particles background.
 */
@Composable
private fun CyberMatrixBackground() {
    val infiniteTransition = rememberInfiniteTransition(label = "cyber_matrix")
    val particleProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(8000, easing = LinearEasing), RepeatMode.Restart),
        label = "cyber_particles"
    )

    val particles = remember {
        val random = kotlin.random.Random(42)
        List(24) {
            CyberParticle(
                xRatio = random.nextFloat(),
                speed = 0.05f + random.nextFloat() * 0.15f,
                size = 1.5f + random.nextFloat() * 2.5f,
                colorIndex = it % 3
            )
        }
    }

    Canvas(modifier = Modifier.fillMaxSize()) {
        val gridStep = 44f
        val gridColor = Color(0x1800E5FF)
        var gx = 0f
        while (gx < size.width) {
            drawLine(
                color = gridColor,
                start = Offset(gx, 0f),
                end = Offset(gx, size.height),
                strokeWidth = 1f
            )
            gx += gridStep
        }
        var gy = 0f
        while (gy < size.height) {
            drawLine(
                color = gridColor,
                start = Offset(0f, gy),
                end = Offset(size.width, gy),
                strokeWidth = 1f
            )
            gy += gridStep
        }

        // Drifting digital particles moving upwards
        particles.forEach { p ->
            val px = p.xRatio * size.width
            val py = ((1f - ((particleProgress * p.speed * 8f) % 1f)) * size.height)
            val pColor = when (p.colorIndex) {
                0 -> NeonCyan.copy(alpha = 0.35f)
                1 -> NeonGreen.copy(alpha = 0.28f)
                else -> NeonAmber.copy(alpha = 0.22f)
            }
            drawCircle(
                color = pColor,
                radius = p.size,
                center = Offset(px, py)
            )
        }
    }
}

/**
 * Isolated 3D Holographic Combat Diorama with rotating radar and voxel combatants.
 * Recomposition is localized strictly to this component during 360-degree rotation.
 */
@Composable
private fun HoloDioramaSection(
    blinkAlpha: Float,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "cyber_diorama")
    val dioramaRotationAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 2f * PI.toFloat(),
        animationSpec = infiniteRepeatable(tween(11000, easing = LinearEasing), RepeatMode.Restart),
        label = "diorama_rotation"
    )

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xFF080D1A).copy(alpha = 0.85f))
            .border(1.dp, CardBorder, RoundedCornerShape(8.dp))
    ) {
        // 1. Radar Sweep Lines & Concentric Scan Rings Canvas
        Canvas(modifier = Modifier.fillMaxSize()) {
            val centerX = size.width / 2f
            val centerY = size.height / 2f
            val maxRadius = minOf(centerX, centerY) * 0.82f

            // Concentric circular scan rings
            drawCircle(
                color = NeonCyan.copy(alpha = 0.12f),
                radius = maxRadius * 0.35f,
                center = Offset(centerX, centerY),
                style = Stroke(width = 1f)
            )
            drawCircle(
                color = NeonCyan.copy(alpha = 0.16f),
                radius = maxRadius * 0.65f,
                center = Offset(centerX, centerY),
                style = Stroke(width = 1.2f)
            )
            drawCircle(
                color = NeonCyan.copy(alpha = 0.28f),
                radius = maxRadius,
                center = Offset(centerX, centerY),
                style = Stroke(width = 1.5f)
            )

            // Crosshair tick marks
            drawLine(
                color = NeonCyan.copy(alpha = 0.22f),
                start = Offset(centerX - maxRadius, centerY),
                end = Offset(centerX + maxRadius, centerY),
                strokeWidth = 1f
            )
            drawLine(
                color = NeonCyan.copy(alpha = 0.22f),
                start = Offset(centerX, centerY - maxRadius),
                end = Offset(centerX, centerY + maxRadius),
                strokeWidth = 1f
            )

            // Rotating radar sweep line
            val sweepEndX = centerX + cos(dioramaRotationAngle) * maxRadius
            val sweepEndY = centerY + sin(dioramaRotationAngle) * maxRadius
            drawLine(
                brush = Brush.radialGradient(
                    colors = listOf(NeonCyan.copy(alpha = 0.7f), Color.Transparent),
                    center = Offset(centerX, centerY),
                    radius = maxRadius
                ),
                start = Offset(centerX, centerY),
                end = Offset(sweepEndX, sweepEndY),
                strokeWidth = 2.5f
            )
        }

        // Live Diorama Actors
        val playerModel = remember { PlayerVoxelActor(0f, 0f, PlayerArchetype.CYBER_CODER) }
        val swarmerModel = remember { BugHazardActor(0f, 0f, headingAngle = 0f, bugType = BugType.SWARMER) }
        val deadlockModel = remember { BugHazardActor(0f, 0f, headingAngle = 0f, bugType = BugType.DEADLOCK) }

        // Advance crawling / walking leg animations deterministically without state mutation in composable
        swarmerModel.legAnim = dioramaRotationAngle * 8f
        deadlockModel.legAnim = dioramaRotationAngle * 6f

        // Dynamic orbit trajectory for enemies
        val swarmerAngle = dioramaRotationAngle * 1.5f
        val swarmerRadius = 65f + sin(dioramaRotationAngle * 3f) * 10f
        swarmerModel.posX = cos(swarmerAngle) * swarmerRadius
        swarmerModel.posY = sin(swarmerAngle) * swarmerRadius
        swarmerModel.headingAngle = atan2(-swarmerModel.posY, -swarmerModel.posX)

        val deadlockAngle = dioramaRotationAngle * 0.8f + 2.8f
        val deadlockRadius = 90f + cos(dioramaRotationAngle * 2.5f) * 12f
        deadlockModel.posX = cos(deadlockAngle) * deadlockRadius
        deadlockModel.posY = sin(deadlockAngle) * deadlockRadius
        deadlockModel.headingAngle = atan2(-deadlockModel.posY, -deadlockModel.posX)

        // Player character aims at swarmer
        val aimVectorX = swarmerModel.posX - playerModel.posX
        val aimVectorY = swarmerModel.posY - playerModel.posY
        val aimDist = kotlin.math.hypot(aimVectorX, aimVectorY).coerceAtLeast(0.001f)
        playerModel.headingX = aimVectorX / aimDist
        playerModel.headingY = aimVectorY / aimDist

        // Pedestal cuboids: multi-tier holographic base
        val pedestalCuboids = remember {
            listOf(
                VoxelCuboid(
                    x = 0f, y = 0f, z = -12f,
                    sizeX = 240f, sizeY = 240f, sizeZ = 8f,
                    baseColor = Color(0xFF0E1626),
                    isFloor = true
                ),
                VoxelCuboid(
                    x = 0f, y = 0f, z = -4f,
                    sizeX = 200f, sizeY = 200f, sizeZ = 6f,
                    baseColor = Color(0xFF142038),
                    isFloor = true
                ),
                VoxelCuboid(
                    x = 0f, y = 0f, z = 2f,
                    sizeX = 160f, sizeY = 160f, sizeZ = 4f,
                    baseColor = Color(0xFF1E2E4E),
                    isFloor = true
                )
            )
        }

        // Construct diorama cuboids efficiently without multi-list allocation churn
        val combinedCuboids = remember(dioramaRotationAngle) {
            val list = ArrayList<VoxelCuboid>(80)
            list.addAll(pedestalCuboids)
            list.addAll(playerModel.emitVoxelCuboids())
            list.addAll(swarmerModel.emitVoxelCuboids())
            list.addAll(deadlockModel.emitVoxelCuboids())

            val segments = 4
            for (i in 1..segments) {
                val fraction = i / (segments + 1f)
                val tx = playerModel.posX + aimVectorX * fraction
                val ty = playerModel.posY + aimVectorY * fraction
                list.add(
                    VoxelCuboid(
                        x = tx, y = ty, z = 10f,
                        sizeX = 4f, sizeY = 4f, sizeZ = 4f,
                        baseColor = if (i % 2 == 0) NeonCyan else NeonGreen
                    )
                )
            }
            val sparkOffset = sin(dioramaRotationAngle * 12f) * 4f
            list.add(
                VoxelCuboid(
                    x = swarmerModel.posX + sparkOffset,
                    y = swarmerModel.posY - sparkOffset,
                    z = 12f,
                    sizeX = 6f, sizeY = 6f, sizeZ = 6f,
                    baseColor = NeonAmber
                )
            )
            list
        }

        // 3D Voxel Viewport
        VoxelActorCanvas(
            cuboids = combinedCuboids,
            modifier = Modifier.fillMaxSize(),
            zoom = 1.35f,
            cameraAngleRad = dioramaRotationAngle,
            backgroundColor = Color.Transparent
        )

        // Cyber HUD Telemetry Callout Chips Over Diorama
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                CyberChip(text = "[ TARGET: ANOMALIES ]", color = NeonCyan)
                CyberChip(
                    text = "[ RADAR: 2 THREATS LOCKED ]",
                    color = if (blinkAlpha > 0.5f) NeonRed else NeonAmber
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                CyberChip(text = "[ THREAT: CRITICAL SWARM ]", color = NeonAmber)
                CyberChip(text = "[ OPERATOR: COMBAT READY ]", color = NeonGreen)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                CyberChip(text = "[ VOXEL ENGINE 3D ]", color = TextMuted)
                CyberChip(
                    text = "[ TELEMETRY: ONLINE ]",
                    color = if (blinkAlpha > 0.5f) NeonCyan else NeonGreen
                )
            }
        }
    }
}

/**
 * Optimized CRT Scanline and Vignette overlay (spacing = 8f).
 */
@Composable
private fun CrtScanlineOverlay() {
    val infiniteTransition = rememberInfiniteTransition(label = "scanline_loop")
    val scanlineOffset by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 8f,
        animationSpec = infiniteRepeatable(tween(2500, easing = LinearEasing), RepeatMode.Restart),
        label = "scanline_scroll"
    )

    Canvas(modifier = Modifier.fillMaxSize()) {
        val lineSpacing = 8f
        val offset = scanlineOffset % lineSpacing
        var y = offset
        while (y < size.height) {
            drawLine(
                color = Color.Black.copy(alpha = 0.18f),
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = 1f
            )
            y += lineSpacing
        }

        // Subtle vignette darkening at edges
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color.Transparent,
                    Color.Black.copy(alpha = 0.35f)
                ),
                center = Offset(size.width * 0.5f, size.height * 0.5f),
                radius = size.width * 0.7f
            ),
            size = size
        )
    }
}

/**
 * High-tech chamfered / rounded Cyberpunk menu card.
 *
 * Displays icon badge, title, sub-caption, keycap badge, and animated selection glow.
 */
@Composable
private fun CyberMenuCard(
    title: String,
    subCaption: String,
    iconBadge: String,
    keycapBadge: String,
    accentColor: Color,
    isSelected: Boolean,
    pulseFraction: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val borderColor = if (isSelected) {
        accentColor.copy(alpha = 0.7f + 0.3f * pulseFraction)
    } else {
        CardBorder
    }
    val backgroundBrush = if (isSelected) {
        Brush.horizontalGradient(
            listOf(
                accentColor.copy(alpha = 0.22f),
                DarkSurface.copy(alpha = 0.95f),
                DarkSurface.copy(alpha = 0.95f)
            )
        )
    } else {
        Brush.horizontalGradient(
            listOf(
                DarkSurface.copy(alpha = 0.85f),
                DarkSurface.copy(alpha = 0.85f)
            )
        )
    }

    val cardScale = if (isSelected) 1.02f else 1.0f

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = cardScale
                scaleY = cardScale
            }
            .clip(RoundedCornerShape(8.dp))
            .background(backgroundBrush)
            .border(
                width = if (isSelected) 2.dp else 1.dp,
                color = borderColor,
                shape = RoundedCornerShape(8.dp)
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { onClick() }
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Left: Icon + Selection Indicator + Titles
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                // Active chevron / indicator
                Text(
                    text = if (isSelected) "❯" else " ",
                    color = accentColor,
                    fontSize = 18.sp,
                    fontFamily = ArcadeTheme.pixelHeader,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.width(20.dp)
                )

                // Icon Badge
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (isSelected) accentColor.copy(alpha = 0.2f) else Color(0xFF141E32))
                        .border(
                            1.dp,
                            if (isSelected) accentColor else CardBorder,
                            RoundedCornerShape(6.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = iconBadge,
                        fontSize = 16.sp
                    )
                }

                Spacer(modifier = Modifier.width(14.dp))

                // Text Stack
                Column(verticalArrangement = Arrangement.Center) {
                    Text(
                        text = title,
                        color = if (isSelected) ArcadeWhite else ArcadeWhite.copy(alpha = 0.85f),
                        fontSize = 14.sp,
                        fontFamily = ArcadeTheme.pixelHeader,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = subCaption,
                        color = if (isSelected) accentColor else TextMuted,
                        fontSize = 13.sp,
                        fontFamily = ArcadeTheme.terminalBody,
                        letterSpacing = 1.sp
                    )
                }
            }

            // Right: Keycap Badge
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color(0xFF141A28))
                    .border(
                        1.dp,
                        if (isSelected) accentColor.copy(alpha = 0.8f) else CardBorder,
                        RoundedCornerShape(4.dp)
                    )
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                Text(
                    text = keycapBadge,
                    color = if (isSelected) accentColor else TextMuted,
                    fontSize = 10.sp,
                    fontFamily = ArcadeTheme.pixelHeader
                )
            }
        }
    }
}

/**
 * Cyber HUD Telemetry Chip.
 */
@Composable
private fun CyberChip(
    text: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(4.dp))
            .background(DarkSurface.copy(alpha = 0.85f))
            .border(1.dp, color.copy(alpha = 0.6f), RoundedCornerShape(4.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Text(
            text = text,
            color = color,
            fontSize = 8.sp,
            fontFamily = ArcadeTheme.pixelHeader,
            fontWeight = FontWeight.Normal,
            letterSpacing = 1.sp
        )
    }
}

/**
 * Cyberpunk styled leaderboard table.
 */
@Composable
private fun ArcadeLeaderboard(
    entries: List<LeaderboardEntry>,
    onBack: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(DarkSurface.copy(alpha = 0.9f))
            .border(1.dp, CardBorder, RoundedCornerShape(8.dp))
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Header
        Text(
            text = "★ HALL OF FAME // TOP OPERATORS ★",
            color = NeonAmber,
            fontSize = 17.sp,
            fontFamily = ArcadeTheme.pixelHeader,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            letterSpacing = 2.sp
        )

        Spacer(modifier = Modifier.height(4.dp))

        // Column header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "RANK",
                color = NeonCyan,
                fontSize = 14.sp,
                fontFamily = ArcadeTheme.pixelHeader,
                modifier = Modifier.width(72.dp)
            )
            Text(
                text = "OPERATOR NAME",
                color = NeonCyan,
                fontSize = 14.sp,
                fontFamily = ArcadeTheme.pixelHeader,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "Q&A",
                color = NeonCyan,
                fontSize = 14.sp,
                fontFamily = ArcadeTheme.pixelHeader,
                modifier = Modifier.width(80.dp),
                textAlign = TextAlign.End
            )
            Text(
                text = "SCORE",
                color = NeonCyan,
                fontSize = 14.sp,
                fontFamily = ArcadeTheme.pixelHeader,
                modifier = Modifier.width(130.dp),
                textAlign = TextAlign.End
            )
        }

        // Divider line
        Text(
            text = "═".repeat(45),
            color = NeonCyan.copy(alpha = 0.45f),
            fontSize = 14.sp,
            fontFamily = ArcadeTheme.pixelHeader,
            modifier = Modifier.fillMaxWidth()
        )

        if (entries.isEmpty()) {
            Spacer(modifier = Modifier.height(24.dp))
            Text(
                text = "NO RUNS RECORDED YET",
                color = TextMuted,
                fontSize = 15.sp,
                fontFamily = ArcadeTheme.pixelHeader,
                textAlign = TextAlign.Center
            )
            Text(
                text = "BE THE FIRST LEGEND!",
                color = NeonAmber,
                fontSize = 15.sp,
                fontFamily = ArcadeTheme.pixelHeader,
                textAlign = TextAlign.Center
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 240.dp, max = 380.dp)
            ) {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    itemsIndexed(entries) { index, entry ->
                        val rankColor = when (index) {
                            0 -> ArcadeGold
                            1 -> ArcadeSilver
                            2 -> ArcadeBronze
                            else -> ArcadeWhite
                        }
                        val rankText = "#${index + 1}"

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = rankText,
                                color = rankColor,
                                fontSize = 15.sp,
                                fontFamily = ArcadeTheme.pixelHeader,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.width(72.dp)
                            )
                            Text(
                                text = entry.playerName,
                                color = ArcadeWhite,
                                fontSize = 17.sp,
                                fontFamily = ArcadeTheme.terminalBody,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "${entry.triviaCorrect}/${entry.triviaAttempted}",
                                color = NeonCyan,
                                fontSize = 17.sp,
                                fontFamily = ArcadeTheme.terminalBody,
                                modifier = Modifier.width(80.dp),
                                textAlign = TextAlign.End
                            )
                            Text(
                                text = "${entry.score}",
                                color = NeonGreen,
                                fontSize = 15.sp,
                                fontFamily = ArcadeTheme.pixelHeader,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.width(130.dp),
                                textAlign = TextAlign.End
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "[▲/▼] SCROLL TO VIEW ALL RUNS (${entries.size} RECORDED)",
                color = TextMuted,
                fontSize = 10.sp,
                fontFamily = ArcadeTheme.pixelHeader,
                textAlign = TextAlign.Center
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Return button
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .background(Color(0xFF141E34))
                .border(1.dp, NeonAmber.copy(alpha = 0.8f), RoundedCornerShape(6.dp))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { onBack() }
                .padding(horizontal = 20.dp, vertical = 8.dp)
        ) {
            Text(
                text = "❮ RETURN TO MAIN MENU",
                color = NeonAmber,
                fontSize = 14.sp,
                fontFamily = ArcadeTheme.pixelHeader,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

/** Simple float lerp for color channel interpolation. */
private fun lerp(a: Color, b: Color, fraction: Float): Color {
    return Color(
        red = a.red + (b.red - a.red) * fraction,
        green = a.green + (b.green - a.green) * fraction,
        blue = a.blue + (b.blue - a.blue) * fraction,
        alpha = a.alpha + (b.alpha - a.alpha) * fraction
    )
}
