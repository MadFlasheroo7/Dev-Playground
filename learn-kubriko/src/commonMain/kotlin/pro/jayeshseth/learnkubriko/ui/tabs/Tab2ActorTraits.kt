package pro.jayeshseth.learnkubriko.ui.tabs

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pandulapeter.kubriko.Kubriko
import com.pandulapeter.kubriko.KubrikoViewport
import com.pandulapeter.kubriko.actor.Actor
import com.pandulapeter.kubriko.actor.body.BoxBody
import com.pandulapeter.kubriko.actor.traits.Disposable
import com.pandulapeter.kubriko.actor.traits.Dynamic
import com.pandulapeter.kubriko.actor.traits.Overlay
import com.pandulapeter.kubriko.actor.traits.Unique
import com.pandulapeter.kubriko.actor.traits.Visible
import com.pandulapeter.kubriko.helpers.extensions.sceneUnit
import com.pandulapeter.kubriko.manager.ActorManager
import com.pandulapeter.kubriko.manager.StateManager
import com.pandulapeter.kubriko.manager.ViewportManager
import com.pandulapeter.kubriko.types.SceneOffset
import com.pandulapeter.kubriko.types.SceneSize
import kotlin.random.Random

// 1. Basic Visible Actor
open class StandardActor(
    val entityId: Int,
    var posX: Float,
    var posY: Float,
    val color: Color,
    val onEvent: (String) -> Unit
) : Actor, Visible, Disposable {
    override val body = BoxBody(
        initialPosition = SceneOffset(posX.sceneUnit, posY.sceneUnit),
        initialSize = SceneSize(32f.sceneUnit, 32f.sceneUnit),
        initialPivot = SceneOffset(16f.sceneUnit, 16f.sceneUnit)
    )
    override val layerIndex = 1
    override var drawingOrder = 0f

    override fun onAdded(kubriko: Kubriko) {
        onEvent("[#$entityId] onAdded() registered to ActorManager")
    }

    override fun DrawScope.draw() {
        drawRect(color, size = body.size.raw)
    }

    override fun onRemoved() {
        onEvent("[#$entityId] onRemoved() detached from ActorManager")
    }

    override fun dispose() {
        onEvent("[#$entityId] dispose() caches cleaned up")
    }
}

// 2. Visible + Dynamic Actor
class DynamicMoverActor(
    entityId: Int,
    posX: Float,
    posY: Float,
    color: Color,
    onEvent: (String) -> Unit
) : StandardActor(entityId, posX, posY, color, onEvent), Dynamic {
    private var angle = Random.nextFloat() * 6.28f

    override fun update(deltaTimeInMilliseconds: Int) {
        angle += 0.003f * deltaTimeInMilliseconds
        posX = (posX + kotlin.math.cos(angle) * 1.5f).coerceIn(20f, 480f)
        posY = (posY + kotlin.math.sin(angle) * 1.5f).coerceIn(20f, 320f)
        body.position = SceneOffset(posX.sceneUnit, posY.sceneUnit)
    }
}

// 3. Unique Singleton Actor
class SingletonBossActor(
    entityId: Int,
    posX: Float,
    posY: Float,
    onEvent: (String) -> Unit
) : StandardActor(entityId, posX, posY, Color(0xFFFF1744), onEvent), Unique {
    override fun onAdded(kubriko: Kubriko) {
        onEvent("[UNIQUE BOSS #$entityId] onAdded() - Replacing any prior Unique instance!")
    }

    override fun DrawScope.draw() {
        drawCircle(Color(0xFFFF1744), radius = 24f, center = Offset(16f, 16f))
        drawCircle(Color.White, radius = 8f, center = Offset(16f, 16f))
    }
}

// 4. Screen Overlay Actor (Draws in Viewport space)
class ScreenHudOverlayActor(
    val entityId: Int,
    val onEvent: (String) -> Unit
) : Actor, Overlay, Disposable {
    override val layerIndex = 10
    override var overlayDrawingOrder = 0f

    override fun onAdded(kubriko: Kubriko) {
        onEvent("[HUD OVERLAY] onAdded() - Renders in viewport space")
    }

    override fun DrawScope.drawToViewport() {
        drawCircle(Color(0xFFFFD600), radius = 8f, center = Offset(30f, 30f))
        drawCircle(Color(0xFF00E5FF), radius = 8f, center = Offset(55f, 30f))
    }

    override fun onRemoved() {
        onEvent("[HUD OVERLAY] onRemoved()")
    }

    override fun dispose() {
        onEvent("[HUD OVERLAY] dispose()")
    }
}

@Composable
fun Tab2ActorTraits() {
    val kubrikoInstance = remember {
        val actorMgr = ActorManager.newInstance(
            shouldUpdateActorsWhileNotRunning = true,
            shouldPutFarAwayActorsToSleep = false
        )
        val viewportMgr = ViewportManager.newInstance()
        val stateMgr = StateManager.newInstance()
        Kubriko.newInstance(actorMgr, viewportMgr, stateMgr)
    }
    val actorManager = remember(kubrikoInstance) { kubrikoInstance.get(ActorManager::class) }

    var entityCounter by remember { mutableIntStateOf(1) }
    var isDynamicChecked by remember { mutableStateOf(true) }
    var isUniqueChecked by remember { mutableStateOf(false) }
    var isOverlayChecked by remember { mutableStateOf(false) }
    val eventLogs = remember { mutableStateListOf<String>() }

    fun addLog(msg: String) {
        if (eventLogs.size > 40) eventLogs.removeAt(0)
        eventLogs.add(msg)
    }

    DisposableEffect(Unit) {
        addLog("Kubriko Engine Initialized with ActorManager")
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
            Text(
                text = "2. TRAIT-BASED ENTITY COMPOSITION",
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
                    // Left: Kubriko Viewport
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
                            text = "WORLD SPACE CANVAS",
                            color = Color(0xFF546E7A).copy(alpha = 0.6f),
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace,
                            modifier = Modifier.padding(10.dp)
                        )
                    }

                    // Right: Trait Builder & Lifecycle Console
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
                        TraitControlsContent(
                            isDynamicChecked = isDynamicChecked,
                            onDynamicChange = { isDynamicChecked = it },
                            isUniqueChecked = isUniqueChecked,
                            onUniqueChange = { isUniqueChecked = it },
                            isOverlayChecked = isOverlayChecked,
                            onOverlayChange = { isOverlayChecked = it },
                            onSpawn = {
                                val id = entityCounter++
                                val px = Random.nextFloat() * 400f + 50f
                                val py = Random.nextFloat() * 250f + 50f
                                val col = Color(Random.nextInt(0xFFFFFF) or (0xFF shl 24))

                                val actor: Actor = when {
                                    isOverlayChecked -> ScreenHudOverlayActor(id) { addLog(it) }
                                    isUniqueChecked -> SingletonBossActor(id, px, py) { addLog(it) }
                                    isDynamicChecked -> DynamicMoverActor(id, px, py, col) { addLog(it) }
                                    else -> StandardActor(id, px, py, col) { addLog(it) }
                                }
                                actorManager.add(actor)
                            },
                            onPurgeAll = {
                                actorManager.removeAll()
                                addLog("ActorManager.removeAll() executed")
                            },
                            eventLogs = eventLogs,
                            isScrollableLog = true
                        )
                    }
                }
            } else {
                // Mobile stacked layout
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
                            text = "WORLD SPACE CANVAS",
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
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        TraitControlsContent(
                            isDynamicChecked = isDynamicChecked,
                            onDynamicChange = { isDynamicChecked = it },
                            isUniqueChecked = isUniqueChecked,
                            onUniqueChange = { isUniqueChecked = it },
                            isOverlayChecked = isOverlayChecked,
                            onOverlayChange = { isOverlayChecked = it },
                            onSpawn = {
                                val id = entityCounter++
                                val px = Random.nextFloat() * 400f + 50f
                                val py = Random.nextFloat() * 250f + 50f
                                val col = Color(Random.nextInt(0xFFFFFF) or (0xFF shl 24))

                                val actor: Actor = when {
                                    isOverlayChecked -> ScreenHudOverlayActor(id) { addLog(it) }
                                    isUniqueChecked -> SingletonBossActor(id, px, py) { addLog(it) }
                                    isDynamicChecked -> DynamicMoverActor(id, px, py, col) { addLog(it) }
                                    else -> StandardActor(id, px, py, col) { addLog(it) }
                                }
                                actorManager.add(actor)
                            },
                            onPurgeAll = {
                                actorManager.removeAll()
                                addLog("ActorManager.removeAll() executed")
                            },
                            eventLogs = eventLogs,
                            isScrollableLog = false
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TraitControlsContent(
    isDynamicChecked: Boolean,
    onDynamicChange: (Boolean) -> Unit,
    isUniqueChecked: Boolean,
    onUniqueChange: (Boolean) -> Unit,
    isOverlayChecked: Boolean,
    onOverlayChange: (Boolean) -> Unit,
    onSpawn: () -> Unit,
    onPurgeAll: () -> Unit,
    eventLogs: List<String>,
    isScrollableLog: Boolean
) {
    Text(
        text = "CONFIGURE & SPAWN ACTOR",
        color = Color(0xFFFFD600),
        fontSize = 13.sp,
        fontWeight = FontWeight.Bold,
        fontFamily = FontFamily.Monospace
    )

    // Trait Checkboxes
    Row(verticalAlignment = Alignment.CenterVertically) {
        Checkbox(
            checked = true,
            onCheckedChange = null,
            enabled = false,
            colors = CheckboxDefaults.colors(checkedColor = Color(0xFF00E5FF))
        )
        Text("Visible (DrawScope.draw)", color = Color.White, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
    }

    Row(verticalAlignment = Alignment.CenterVertically) {
        Checkbox(
            checked = isDynamicChecked,
            onCheckedChange = onDynamicChange,
            colors = CheckboxDefaults.colors(checkedColor = Color(0xFF76FF03))
        )
        Text("Dynamic (update(deltaMs))", color = Color.White, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
    }

    Row(verticalAlignment = Alignment.CenterVertically) {
        Checkbox(
            checked = isUniqueChecked,
            onCheckedChange = onUniqueChange,
            colors = CheckboxDefaults.colors(checkedColor = Color(0xFFFF1744))
        )
        Text("Unique (Single instance only)", color = Color.White, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
    }

    Row(verticalAlignment = Alignment.CenterVertically) {
        Checkbox(
            checked = isOverlayChecked,
            onCheckedChange = onOverlayChange,
            colors = CheckboxDefaults.colors(checkedColor = Color(0xFFFFD600))
        )
        Text("Overlay (Screen viewport space)", color = Color.White, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
    }

    // Action Buttons
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Button(
            onClick = onSpawn,
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00E5FF)),
            modifier = Modifier.weight(1f)
        ) {
            Text("SPAWN", color = Color(0xFF0A0E14), fontWeight = FontWeight.Black, fontFamily = FontFamily.Monospace)
        }

        Button(
            onClick = onPurgeAll,
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF37474F)),
            modifier = Modifier.weight(1f)
        ) {
            Text("PURGE ALL", color = Color.White, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
        }
    }

    // Real-time Event Log Console
    Text(
        text = "LIFECYCLE EVENT CONSOLE:",
        color = Color(0xFF90A4AE),
        fontSize = 10.sp,
        fontFamily = FontFamily.Monospace
    )
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (isScrollableLog) Modifier.height(180.dp) else Modifier.height(140.dp))
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xFF0A0E14))
            .border(1.dp, Color(0xFF263238), RoundedCornerShape(8.dp))
            .padding(8.dp)
    ) {
        LazyColumn(modifier = Modifier.fillMaxSize()) {
            items(eventLogs.reversed()) { log ->
                Text(
                    text = "> $log",
                    color = if (log.contains("UNIQUE")) Color(0xFFFF5252) else if (log.contains("OVERLAY")) Color(0xFFFFD600) else Color(0xFF00E5FF),
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace
                )
            }
        }
    }
}
