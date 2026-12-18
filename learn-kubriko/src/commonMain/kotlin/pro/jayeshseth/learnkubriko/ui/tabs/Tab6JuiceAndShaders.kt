package pro.jayeshseth.learnkubriko.ui.tabs

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.random.Random

data class DebrisParticle(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var alpha: Float,
    val color: Color
)

data class FloatingText(
    var x: Float,
    var y: Float,
    var text: String,
    var alpha: Float,
    val color: Color
)

@Composable
fun Tab6JuiceAndShaders() {
    var shakeIntensity by remember { mutableFloatStateOf(0f) }
    var hitStopTimerMs by remember { mutableIntStateOf(0) }
    var isCrtScanlines by remember { mutableStateOf(true) }

    val debris = remember { mutableStateListOf<DebrisParticle>() }
    val floatingTexts = remember { mutableStateListOf<FloatingText>() }

    // Game Juice loop (60 FPS tick)
    LaunchedEffect(Unit) {
        while (true) {
            delay(16)
            if (hitStopTimerMs > 0) {
                hitStopTimerMs = (hitStopTimerMs - 16).coerceAtLeast(0)
                continue // Temporal freeze! Skip entity physics update
            }

            // Decay shake
            if (shakeIntensity > 0.05f) {
                shakeIntensity = (shakeIntensity * 0.88f).coerceAtLeast(0f)
            }

            // Update debris particles
            val debrisIterator = debris.iterator()
            while (debrisIterator.hasNext()) {
                val p = debrisIterator.next()
                p.x += p.vx
                p.y += p.vy
                p.vy += 0.22f // Gravity
                p.vx *= 0.95f // Drag
                p.alpha -= 0.025f
                if (p.alpha <= 0f) debrisIterator.remove()
            }

            // Update floating damage texts
            val textIterator = floatingTexts.iterator()
            while (textIterator.hasNext()) {
                val t = textIterator.next()
                t.y -= 1.8f
                t.alpha -= 0.02f
                if (t.alpha <= 0f) textIterator.remove()
            }
        }
    }

    // Shake offsets
    val shakeOffsetX = if (shakeIntensity > 0.1f) (Random.nextFloat() * 2f - 1f) * shakeIntensity else 0f
    val shakeOffsetY = if (shakeIntensity > 0.1f) (Random.nextFloat() * 2f - 1f) * shakeIntensity else 0f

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
                text = "6. ARCADE COMBAT JUICE: SCREEN SHAKE, HIT-STOP & FLOATING COMBAT TEXT",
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
                        CombatJuiceArena(
                            shakeOffsetX = shakeOffsetX,
                            shakeOffsetY = shakeOffsetY,
                            shakeIntensity = shakeIntensity,
                            hitStopTimerMs = hitStopTimerMs,
                            debris = debris,
                            floatingTexts = floatingTexts,
                            isCrtScanlines = isCrtScanlines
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
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CombatJuiceControls(
                            onLightAttack = {
                                shakeIntensity = 6f
                                floatingTexts.add(FloatingText(260f, 180f, "95", 1f, Color(0xFF00E5FF)))
                            },
                            onCritAttack = {
                                shakeIntensity = 18f
                                hitStopTimerMs = 60
                                floatingTexts.add(FloatingText(240f, 170f, "CRIT! 2,450", 1f, Color(0xFFFFD600)))
                                for (i in 0 until 24) {
                                    val ang = Random.nextFloat() * 6.28f
                                    val spd = Random.nextFloat() * 8f + 2f
                                    debris.add(DebrisParticle(270f, 210f, kotlin.math.cos(ang) * spd, kotlin.math.sin(ang) * spd - 3f, 1f, Color(0xFFFFD600)))
                                }
                            },
                            onFatalAttack = {
                                shakeIntensity = 32f
                                hitStopTimerMs = 110
                                floatingTexts.add(FloatingText(220f, 150f, "FATAL! 9,999", 1f, Color(0xFFFF1744)))
                                for (i in 0 until 50) {
                                    val ang = Random.nextFloat() * 6.28f
                                    val spd = Random.nextFloat() * 12f + 3f
                                    debris.add(DebrisParticle(270f, 210f, kotlin.math.cos(ang) * spd, kotlin.math.sin(ang) * spd - 5f, 1f, Color(0xFFFF5252)))
                                }
                            },
                            isCrtScanlines = isCrtScanlines,
                            onCrtChange = { isCrtScanlines = it }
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
                        CombatJuiceArena(
                            shakeOffsetX = shakeOffsetX,
                            shakeOffsetY = shakeOffsetY,
                            shakeIntensity = shakeIntensity,
                            hitStopTimerMs = hitStopTimerMs,
                            debris = debris,
                            floatingTexts = floatingTexts,
                            isCrtScanlines = isCrtScanlines
                        )
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF111823))
                            .border(1.dp, Color(0xFF1E2D3D), RoundedCornerShape(12.dp))
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CombatJuiceControls(
                            onLightAttack = {
                                shakeIntensity = 6f
                                floatingTexts.add(FloatingText(260f, 180f, "95", 1f, Color(0xFF00E5FF)))
                            },
                            onCritAttack = {
                                shakeIntensity = 18f
                                hitStopTimerMs = 60
                                floatingTexts.add(FloatingText(240f, 170f, "CRIT! 2,450", 1f, Color(0xFFFFD600)))
                                for (i in 0 until 24) {
                                    val ang = Random.nextFloat() * 6.28f
                                    val spd = Random.nextFloat() * 8f + 2f
                                    debris.add(DebrisParticle(270f, 210f, kotlin.math.cos(ang) * spd, kotlin.math.sin(ang) * spd - 3f, 1f, Color(0xFFFFD600)))
                                }
                            },
                            onFatalAttack = {
                                shakeIntensity = 32f
                                hitStopTimerMs = 110
                                floatingTexts.add(FloatingText(220f, 150f, "FATAL! 9,999", 1f, Color(0xFFFF1744)))
                                for (i in 0 until 50) {
                                    val ang = Random.nextFloat() * 6.28f
                                    val spd = Random.nextFloat() * 12f + 3f
                                    debris.add(DebrisParticle(270f, 210f, kotlin.math.cos(ang) * spd, kotlin.math.sin(ang) * spd - 5f, 1f, Color(0xFFFF5252)))
                                }
                            },
                            isCrtScanlines = isCrtScanlines,
                            onCrtChange = { isCrtScanlines = it }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CombatJuiceArena(
    shakeOffsetX: Float,
    shakeOffsetY: Float,
    shakeIntensity: Float,
    hitStopTimerMs: Int,
    debris: List<DebrisParticle>,
    floatingTexts: List<FloatingText>,
    isCrtScanlines: Boolean
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                translationX = shakeOffsetX
                translationY = shakeOffsetY
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width * 0.5f, size.height * 0.5f)

            // Target Dummy Boss in center
            drawCircle(
                color = if (hitStopTimerMs > 0) Color.White else Color(0xFFFF1744),
                radius = 42f,
                center = center
            )
            drawCircle(
                color = Color(0xFFFF5252),
                radius = 42f,
                center = center,
                style = Stroke(width = 3f)
            )

            // Render Debris Particles
            debris.forEach { p ->
                drawCircle(
                    color = p.color.copy(alpha = p.alpha.coerceIn(0f, 1f)),
                    radius = 4f,
                    center = Offset(p.x, p.y)
                )
            }

            // Optional CRT Scanlines
            if (isCrtScanlines) {
                var y = 0f
                while (y < size.height) {
                    drawLine(
                        color = Color(0x2200E5FF),
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 1f
                    )
                    y += 4f
                }
            }
        }

        // Render Floating Texts
        floatingTexts.forEach { t ->
            Text(
                text = t.text,
                color = t.color.copy(alpha = t.alpha.coerceIn(0f, 1f)),
                fontSize = 16.sp,
                fontWeight = FontWeight.Black,
                fontFamily = FontFamily.Monospace,
                modifier = Modifier
                    .graphicsLayer {
                        translationX = t.x
                        translationY = t.y
                    }
            )
        }

        if (hitStopTimerMs > 0) {
            Text(
                text = "HIT-STOP FREEZE: ${hitStopTimerMs}ms",
                color = Color(0xFFFFD600),
                fontSize = 13.sp,
                fontWeight = FontWeight.Black,
                fontFamily = FontFamily.Monospace,
                modifier = Modifier.align(Alignment.TopCenter).padding(top = 16.dp)
            )
        }

        Text(
            text = "TARGET DUMMY (Shake: ${(shakeIntensity * 10).toInt() / 10.0}px)",
            color = Color(0xFF546E7A),
            fontSize = 10.sp,
            fontFamily = FontFamily.Monospace,
            modifier = Modifier.padding(10.dp)
        )
    }
}

@Composable
private fun CombatJuiceControls(
    onLightAttack: () -> Unit,
    onCritAttack: () -> Unit,
    onFatalAttack: () -> Unit,
    isCrtScanlines: Boolean,
    onCrtChange: (Boolean) -> Unit
) {
    Text(
        text = "COMBAT JUICE TRIGGERS",
        color = Color(0xFFFFD600),
        fontSize = 13.sp,
        fontWeight = FontWeight.Bold,
        fontFamily = FontFamily.Monospace
    )

    // Trigger Buttons
    Button(
        onClick = onLightAttack,
        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00E5FF)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text("LIGHT ATTACK (6px Shake)", color = Color(0xFF0A0E14), fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
    }

    Button(
        onClick = onCritAttack,
        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFD600)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text("HEAVY CRIT + HIT-STOP (18px + 60ms)", color = Color(0xFF0A0E14), fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
    }

    Button(
        onClick = onFatalAttack,
        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF1744)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text("CRISIS IMPACT (32px + 110ms Freeze)", color = Color.White, fontWeight = FontWeight.Black, fontFamily = FontFamily.Monospace)
    }

    Row(verticalAlignment = Alignment.CenterVertically) {
        Checkbox(
            checked = isCrtScanlines,
            onCheckedChange = onCrtChange,
            colors = CheckboxDefaults.colors(checkedColor = Color(0xFF00E5FF))
        )
        Text("CRT Cyber Scanlines Overlay", color = Color.White, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
    }

    Spacer(modifier = Modifier.height(8.dp))

    // Theory Box
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xFF0A0E14))
            .border(1.dp, Color(0xFF263238), RoundedCornerShape(8.dp))
            .padding(8.dp)
    ) {
        Text(
            text = "GAME FEEL & KINETIC IMPACT:\n" +
                    "1. Hit-Stop freezes the simulation tick for 45-90ms, giving the player visual feedback of heavy resistance.\n" +
                    "2. Screen Shake is applied to camera translation with quadratic decay: intensity *= 0.88f.\n" +
                    "3. Damage numbers bounce upward and fade using alpha interpolation.",
            color = Color(0xFF00E5FF),
            fontSize = 9.sp,
            fontFamily = FontFamily.Monospace,
            lineHeight = 13.sp
        )
    }
}
