package pro.jayeshseth.learnkubriko.ui.tabs

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

data class ArenaObstacle(val x: Float, val y: Float, val radius: Float)

@Composable
fun Tab5InputPhysics() {
    var playerX by remember { mutableFloatStateOf(240f) }
    var playerY by remember { mutableFloatStateOf(160f) }
    var joyOffsetX by remember { mutableFloatStateOf(0f) }
    var joyOffsetY by remember { mutableFloatStateOf(0f) }
    var obstacleCount by remember { mutableIntStateOf(24) }
    var isSpatialGridEnabled by remember { mutableStateOf(true) }
    var collisionChecksPerFrame by remember { mutableIntStateOf(0) }
    var activeCollisions by remember { mutableIntStateOf(0) }

    val obstacles = remember(obstacleCount) {
        val list = mutableListOf<ArenaObstacle>()
        for (i in 0 until obstacleCount) {
            val ox = Random.nextFloat() * 420f + 40f
            val oy = Random.nextFloat() * 260f + 40f
            val rad = Random.nextFloat() * 14f + 12f
            list.add(ArenaObstacle(ox, oy, rad))
        }
        list
    }

    // Physics Update Loop (60Hz tick)
    LaunchedEffect(Unit) {
        while (true) {
            delay(16)
            val speed = 3.5f
            val len = sqrt(joyOffsetX * joyOffsetX + joyOffsetY * joyOffsetY)
            if (len > 0.05f) {
                val dx = (joyOffsetX / len.coerceAtLeast(1f)) * speed
                val dy = (joyOffsetY / len.coerceAtLeast(1f)) * speed

                var nextX = (playerX + dx).coerceIn(20f, 480f)
                var nextY = (playerY + dy).coerceIn(20f, 320f)

                // Collision detection & resolution
                val playerRad = 16f
                var checks = 0
                var collisions = 0

                if (isSpatialGridEnabled) {
                    // Broadphase: Only check obstacles within radius 60f
                    obstacles.forEach { obs ->
                        if (kotlin.math.abs(obs.x - nextX) < 50f && kotlin.math.abs(obs.y - nextY) < 50f) {
                            checks++
                            val dist = sqrt((nextX - obs.x) * (nextX - obs.x) + (nextY - obs.y) * (nextY - obs.y))
                            val minDist = playerRad + obs.radius
                            if (dist < minDist) {
                                collisions++
                                val pushAngle = kotlin.math.atan2(nextY - obs.y, nextX - obs.x)
                                nextX = obs.x + cos(pushAngle) * minDist
                                nextY = obs.y + sin(pushAngle) * minDist
                            }
                        }
                    }
                } else {
                    // Brute force: check every obstacle
                    obstacles.forEach { obs ->
                        checks++
                        val dist = sqrt((nextX - obs.x) * (nextX - obs.x) + (nextY - obs.y) * (nextY - obs.y))
                        val minDist = playerRad + obs.radius
                        if (dist < minDist) {
                            collisions++
                            val pushAngle = kotlin.math.atan2(nextY - obs.y, nextX - obs.x)
                            nextX = obs.x + cos(pushAngle) * minDist
                            nextY = obs.y + sin(pushAngle) * minDist
                        }
                    }
                }

                playerX = nextX
                playerY = nextY
                collisionChecksPerFrame = checks
                activeCollisions = collisions
            }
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
            Text(
                text = "5. MULTI-INPUT & SPATIAL GRID COLLISION DETECTION",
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
                        InputPhysicsArena(
                            isSpatialGridEnabled = isSpatialGridEnabled,
                            obstacles = obstacles,
                            playerX = playerX,
                            playerY = playerY,
                            activeCollisions = activeCollisions,
                            joyOffsetX = joyOffsetX,
                            joyOffsetY = joyOffsetY,
                            onJoyDrag = { dx, dy ->
                                joyOffsetX = (joyOffsetX + dx).coerceIn(-40f, 40f)
                                joyOffsetY = (joyOffsetY + dy).coerceIn(-40f, 40f)
                            },
                            onJoyEnd = {
                                joyOffsetX = 0f
                                joyOffsetY = 0f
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
                        InputPhysicsControls(
                            collisionChecksPerFrame = collisionChecksPerFrame,
                            obstacleCount = obstacleCount,
                            activeCollisions = activeCollisions,
                            isSpatialGridEnabled = isSpatialGridEnabled,
                            onSpatialGridChange = { isSpatialGridEnabled = it },
                            onObstacleCountChange = { obstacleCount = it },
                            onMove = { dx, dy ->
                                playerX = (playerX + dx).coerceIn(25f, 475f)
                                playerY = (playerY + dy).coerceIn(25f, 300f)
                            }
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
                            .height(270.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF0A0E14))
                            .border(1.dp, Color(0xFF1E2D3D), RoundedCornerShape(12.dp))
                    ) {
                        InputPhysicsArena(
                            isSpatialGridEnabled = isSpatialGridEnabled,
                            obstacles = obstacles,
                            playerX = playerX,
                            playerY = playerY,
                            activeCollisions = activeCollisions,
                            joyOffsetX = joyOffsetX,
                            joyOffsetY = joyOffsetY,
                            onJoyDrag = { dx, dy ->
                                joyOffsetX = (joyOffsetX + dx).coerceIn(-40f, 40f)
                                joyOffsetY = (joyOffsetY + dy).coerceIn(-40f, 40f)
                            },
                            onJoyEnd = {
                                joyOffsetX = 0f
                                joyOffsetY = 0f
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
                        InputPhysicsControls(
                            collisionChecksPerFrame = collisionChecksPerFrame,
                            obstacleCount = obstacleCount,
                            activeCollisions = activeCollisions,
                            isSpatialGridEnabled = isSpatialGridEnabled,
                            onSpatialGridChange = { isSpatialGridEnabled = it },
                            onObstacleCountChange = { obstacleCount = it },
                            onMove = { dx, dy ->
                                playerX = (playerX + dx).coerceIn(25f, 475f)
                                playerY = (playerY + dy).coerceIn(25f, 300f)
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun InputPhysicsArena(
    isSpatialGridEnabled: Boolean,
    obstacles: List<ArenaObstacle>,
    playerX: Float,
    playerY: Float,
    activeCollisions: Int,
    joyOffsetX: Float,
    joyOffsetY: Float,
    onJoyDrag: (Float, Float) -> Unit,
    onJoyEnd: () -> Unit
) {
    Box(modifier = Modifier.fillMaxSize()) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Draw Spatial Grid Cells (64x64)
            if (isSpatialGridEnabled) {
                var gx = 0f
                while (gx < size.width) {
                    drawLine(Color(0xFF122030), Offset(gx, 0f), Offset(gx, size.height), 1f)
                    gx += 64f
                }
                var gy = 0f
                while (gy < size.height) {
                    drawLine(Color(0xFF122030), Offset(0f, gy), Offset(size.width, gy), 1f)
                    gy += 64f
                }
            }

            // Draw Obstacles
            obstacles.forEach { obs ->
                drawCircle(
                    color = Color(0xFF263238),
                    radius = obs.radius,
                    center = Offset(obs.x, obs.y)
                )
                drawCircle(
                    color = Color(0xFFFF5252),
                    radius = obs.radius,
                    center = Offset(obs.x, obs.y),
                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.5f)
                )
            }

            // Draw Player Entity
            drawCircle(
                color = if (activeCollisions > 0) Color(0xFFFF1744) else Color(0xFF00E5FF),
                radius = 16f,
                center = Offset(playerX, playerY)
            )
            drawCircle(
                color = Color.White,
                radius = 5f,
                center = Offset(playerX, playerY)
            )
        }

        // Virtual Touch Thumbstick in the bottom-right corner
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(12.dp)
                .size(90.dp)
                .clip(CircleShape)
                .background(Color(0x881E2D3D))
                .border(2.dp, Color(0xFF00E5FF).copy(alpha = 0.5f), CircleShape)
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDragEnd = onJoyEnd,
                        onDrag = { change, dragAmount ->
                            change.consume()
                            onJoyDrag(dragAmount.x, dragAmount.y)
                        }
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .align(Alignment.Center)
                    .padding(
                        start = ((joyOffsetX / 40f) * 20f).coerceIn(-20f, 20f).dp,
                        top = ((joyOffsetY / 40f) * 20f).coerceIn(-20f, 20f).dp
                    )
                    .clip(CircleShape)
                    .background(Color(0xFF00E5FF))
            )
        }

        Text(
            text = "DRAG THUMBSTICK TO MOVE",
            color = Color(0xFF546E7A),
            fontSize = 10.sp,
            fontFamily = FontFamily.Monospace,
            modifier = Modifier.padding(10.dp)
        )
    }
}

@Composable
private fun InputPhysicsControls(
    collisionChecksPerFrame: Int,
    obstacleCount: Int,
    activeCollisions: Int,
    isSpatialGridEnabled: Boolean,
    onSpatialGridChange: (Boolean) -> Unit,
    onObstacleCountChange: (Int) -> Unit,
    onMove: (Float, Float) -> Unit
) {
    Text(
        text = "COLLISION & INPUT TELEMETRY",
        color = Color(0xFFFFD600),
        fontSize = 13.sp,
        fontWeight = FontWeight.Bold,
        fontFamily = FontFamily.Monospace
    )

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Column {
            Text("CHECKS / FRAME", color = Color(0xFF78909C), fontSize = 10.sp, fontFamily = FontFamily.Monospace)
            Text("$collisionChecksPerFrame", color = if (collisionChecksPerFrame < 10) Color(0xFF76FF03) else Color(0xFFFF9100), fontSize = 20.sp, fontWeight = FontWeight.Black, fontFamily = FontFamily.Monospace)
        }
        Column {
            Text("TOTAL OBSTACLES", color = Color(0xFF78909C), fontSize = 10.sp, fontFamily = FontFamily.Monospace)
            Text("$obstacleCount", color = Color(0xFF00E5FF), fontSize = 20.sp, fontWeight = FontWeight.Black, fontFamily = FontFamily.Monospace)
        }
        Column {
            Text("PENETRATION", color = Color(0xFF78909C), fontSize = 10.sp, fontFamily = FontFamily.Monospace)
            Text(if (activeCollisions > 0) "HIT!" else "CLEAR", color = if (activeCollisions > 0) Color(0xFFFF1744) else Color(0xFF76FF03), fontSize = 18.sp, fontWeight = FontWeight.Black, fontFamily = FontFamily.Monospace)
        }
    }

    // Spatial Partitioning Toggle
    Row(verticalAlignment = Alignment.CenterVertically) {
        Checkbox(
            checked = isSpatialGridEnabled,
            onCheckedChange = onSpatialGridChange,
            colors = CheckboxDefaults.colors(checkedColor = Color(0xFF00E5FF))
        )
        Column {
            Text("Spatial Grid Broadphase Hashing", color = Color.White, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
            Text("Reduces checks from O(N) to local cell candidates", color = Color(0xFF90A4AE), fontSize = 10.sp)
        }
    }

    // Obstacle Density Slider
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("OBSTACLE DENSITY", color = Color(0xFF90A4AE), fontSize = 10.sp, fontFamily = FontFamily.Monospace)
            Text("$obstacleCount entities", color = Color(0xFF76FF03), fontSize = 10.sp, fontFamily = FontFamily.Monospace)
        }
        Slider(
            value = obstacleCount.toFloat(),
            onValueChange = { onObstacleCountChange(it.toInt()) },
            valueRange = 8f..50f,
            steps = 7,
            colors = SliderDefaults.colors(thumbColor = Color(0xFF76FF03), activeTrackColor = Color(0xFF76FF03))
        )
    }

    // Directional Buttons for keyboard/click testing
    Text("QUICK MOVE BUTTONS:", color = Color(0xFF90A4AE), fontSize = 10.sp, fontFamily = FontFamily.Monospace)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(onClick = { onMove(-25f, 0f) }, modifier = Modifier.weight(1f)) {
            Text("LEFT", fontSize = 10.sp, fontFamily = FontFamily.Monospace)
        }
        Button(onClick = { onMove(25f, 0f) }, modifier = Modifier.weight(1f)) {
            Text("RIGHT", fontSize = 10.sp, fontFamily = FontFamily.Monospace)
        }
        Button(onClick = { onMove(0f, -25f) }, modifier = Modifier.weight(1f)) {
            Text("UP", fontSize = 10.sp, fontFamily = FontFamily.Monospace)
        }
        Button(onClick = { onMove(0f, 25f) }, modifier = Modifier.weight(1f)) {
            Text("DOWN", fontSize = 10.sp, fontFamily = FontFamily.Monospace)
        }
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
            text = "KUBRIKO MULTI-INPUT PRINCIPLE:\n" +
                    "In KMP games, always unify PointerInputManager, KeyboardInputManager, and GamepadInputManager into a normalized Vector2 (joyX, joyY) velocity vector.\n" +
                    "This ensures cross-platform parity between touch screens, physical controllers, and keyboards.",
            color = Color(0xFF00E5FF),
            fontSize = 9.sp,
            fontFamily = FontFamily.Monospace,
            lineHeight = 13.sp
        )
    }
}
