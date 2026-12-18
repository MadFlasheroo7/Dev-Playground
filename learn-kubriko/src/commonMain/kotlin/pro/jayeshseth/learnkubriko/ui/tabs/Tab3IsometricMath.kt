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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

// Reusable 3D point in world space
data class Vec3(val x: Float, val y: Float, val z: Float)

// Projected 2D point with depth key
data class ProjectedPoint(val x: Float, val y: Float, val depth: Float)

// 3D Voxel Cuboid Face definition
data class CuboidFace(
    val p1: ProjectedPoint,
    val p2: ProjectedPoint,
    val p3: ProjectedPoint,
    val p4: ProjectedPoint,
    val color: Color,
    val name: String
) {
    // Screen-space signed area (shoelace theorem) for backface culling
    val isFacingCamera: Boolean
        get() {
            val area = (p1.x * (p2.y - p3.y) + p2.x * (p3.y - p1.y) + p3.x * (p1.y - p2.y)) * 0.5f
            return area < 0f // In screen coordinates with inverted Y, < 0 corresponds to front-facing
        }
    val avgDepth: Float get() = (p1.depth + p2.depth + p3.depth + p4.depth) * 0.25f
}

fun projectIsometric(
    world: Vec3,
    rotRad: Float,
    tilt: Float,
    zoom: Float,
    screenCenter: Offset
): ProjectedPoint {
    val tileW = zoom * 1.4142135f * 2f
    val tileH = zoom * 1.4142135f * tilt
    val depthFactor = (tileH / tileW) * 1.5f

    // 1. Camera Orbit Rotation Matrix
    val camX = world.x * cos(rotRad) - world.y * sin(rotRad)
    val camY = world.x * sin(rotRad) + world.y * cos(rotRad)
    val camZ = world.z

    // 2. Isometric 2D Screen Projection
    val projX = screenCenter.x + (camX - camY) * 0.5f * tileW
    val projY = screenCenter.y + (camX + camY) * 0.5f * tileH - (camZ / depthFactor) * tileH

    // 3. Depth Sorting Key
    val depth = -(camX + camY + 0.75f * tilt * camZ)

    return ProjectedPoint(projX, projY, depth)
}

@Composable
fun Tab3IsometricMath() {
    var manualRotDeg by remember { mutableFloatStateOf(45f) }
    var tilt by remember { mutableFloatStateOf(0.55f) }
    var zoom by remember { mutableFloatStateOf(24f) }
    var cubeHeightZ by remember { mutableFloatStateOf(0f) }
    var isAutoRotate by remember { mutableStateOf(false) }
    var isBackfaceCulling by remember { mutableStateOf(true) }
    var isWireframeGrid by remember { mutableStateOf(true) }

    val infiniteTransition = rememberInfiniteTransition(label = "rot_trans")
    val autoRotDeg by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(8000, easing = LinearEasing), RepeatMode.Restart),
        label = "auto_rot"
    )

    val activeRotRad = ((if (isAutoRotate) autoRotDeg else manualRotDeg) * (kotlin.math.PI / 180.0)).toFloat()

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
                text = "3. 2.5D ISOMETRIC PROJECTION & VOXEL DEPTH PIPELINE",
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
                        IsometricCanvas(
                            isWireframeGrid = isWireframeGrid,
                            activeRotRad = activeRotRad,
                            tilt = tilt,
                            zoom = zoom,
                            cubeHeightZ = cubeHeightZ,
                            isBackfaceCulling = isBackfaceCulling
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
                        IsometricSlidersContent(
                            manualRotDeg = manualRotDeg,
                            onRotChange = { manualRotDeg = it; isAutoRotate = false },
                            tilt = tilt,
                            onTiltChange = { tilt = it },
                            zoom = zoom,
                            onZoomChange = { zoom = it },
                            cubeHeightZ = cubeHeightZ,
                            onHeightChange = { cubeHeightZ = it },
                            isAutoRotate = isAutoRotate,
                            onAutoRotateChange = { isAutoRotate = it },
                            isBackfaceCulling = isBackfaceCulling,
                            onCullingChange = { isBackfaceCulling = it }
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
                        IsometricCanvas(
                            isWireframeGrid = isWireframeGrid,
                            activeRotRad = activeRotRad,
                            tilt = tilt,
                            zoom = zoom,
                            cubeHeightZ = cubeHeightZ,
                            isBackfaceCulling = isBackfaceCulling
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
                        IsometricSlidersContent(
                            manualRotDeg = manualRotDeg,
                            onRotChange = { manualRotDeg = it; isAutoRotate = false },
                            tilt = tilt,
                            onTiltChange = { tilt = it },
                            zoom = zoom,
                            onZoomChange = { zoom = it },
                            cubeHeightZ = cubeHeightZ,
                            onHeightChange = { cubeHeightZ = it },
                            isAutoRotate = isAutoRotate,
                            onAutoRotateChange = { isAutoRotate = it },
                            isBackfaceCulling = isBackfaceCulling,
                            onCullingChange = { isBackfaceCulling = it }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun IsometricCanvas(
    isWireframeGrid: Boolean,
    activeRotRad: Float,
    tilt: Float,
    zoom: Float,
    cubeHeightZ: Float,
    isBackfaceCulling: Boolean
) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val center = Offset(size.width * 0.5f, size.height * 0.55f)

        // 1. Draw 3D Isometric Ground Grid (-3..3 on X and Y)
        if (isWireframeGrid) {
            for (i in -4..4) {
                val pStart = projectIsometric(Vec3(i.toFloat(), -4f, 0f), activeRotRad, tilt, zoom, center)
                val pEnd = projectIsometric(Vec3(i.toFloat(), 4f, 0f), activeRotRad, tilt, zoom, center)
                drawLine(Color(0xFF1E2D3D), Offset(pStart.x, pStart.y), Offset(pEnd.x, pEnd.y), strokeWidth = 1f)

                val qStart = projectIsometric(Vec3(-4f, i.toFloat(), 0f), activeRotRad, tilt, zoom, center)
                val qEnd = projectIsometric(Vec3(4f, i.toFloat(), 0f), activeRotRad, tilt, zoom, center)
                drawLine(Color(0xFF1E2D3D), Offset(qStart.x, qStart.y), Offset(qEnd.x, qEnd.y), strokeWidth = 1f)
            }
        }

        // 2. Build 3D Voxel Cuboid (-1..1) at Z = cubeHeightZ
        val z0 = cubeHeightZ
        val z1 = cubeHeightZ + 1.8f
        val v000 = projectIsometric(Vec3(-1f, -1f, z0), activeRotRad, tilt, zoom, center)
        val v100 = projectIsometric(Vec3(1f, -1f, z0), activeRotRad, tilt, zoom, center)
        val v110 = projectIsometric(Vec3(1f, 1f, z0), activeRotRad, tilt, zoom, center)
        val v010 = projectIsometric(Vec3(-1f, 1f, z0), activeRotRad, tilt, zoom, center)

        val v001 = projectIsometric(Vec3(-1f, -1f, z1), activeRotRad, tilt, zoom, center)
        val v101 = projectIsometric(Vec3(1f, -1f, z1), activeRotRad, tilt, zoom, center)
        val v111 = projectIsometric(Vec3(1f, 1f, z1), activeRotRad, tilt, zoom, center)
        val v011 = projectIsometric(Vec3(-1f, 1f, z1), activeRotRad, tilt, zoom, center)

        // 6 Faces of the Voxel Cuboid
        val faces = listOf(
            CuboidFace(v001, v101, v111, v011, Color(0xFF00E5FF), "Top Face"),
            CuboidFace(v100, v101, v111, v110, Color(0xFF00B0FF), "East Face"),
            CuboidFace(v010, v011, v111, v110, Color(0xFF0091EA), "North Face"),
            CuboidFace(v000, v001, v101, v100, Color(0xFF0277BD), "South Face"),
            CuboidFace(v000, v001, v011, v010, Color(0xFF01579B), "West Face"),
            CuboidFace(v000, v100, v110, v010, Color(0xFF0A2233), "Bottom Face")
        )

        // 3. Back-to-Front Painter's Sort by avgDepth
        val sortedFaces = faces.sortedBy { it.avgDepth }

        // 4. Render Faces with Backface Culling
        sortedFaces.forEach { face ->
            if (!isBackfaceCulling || face.isFacingCamera) {
                val path = Path().apply {
                    moveTo(face.p1.x, face.p1.y)
                    lineTo(face.p2.x, face.p2.y)
                    lineTo(face.p3.x, face.p3.y)
                    lineTo(face.p4.x, face.p4.y)
                    close()
                }
                drawPath(path, face.color)
                drawPath(path, Color(0xFF102030), style = Stroke(width = 1.5f))
            }
        }
    }

    Text(
        text = "VOXEL PROJECTION (Rotation: ${(activeRotRad * 180f / kotlin.math.PI).toInt()}° | Tilt: ${(tilt * 100).toInt()}%)",
        color = Color(0xFF546E7A),
        fontSize = 10.sp,
        fontFamily = FontFamily.Monospace,
        modifier = Modifier.padding(10.dp)
    )
}

@Composable
private fun IsometricSlidersContent(
    manualRotDeg: Float,
    onRotChange: (Float) -> Unit,
    tilt: Float,
    onTiltChange: (Float) -> Unit,
    zoom: Float,
    onZoomChange: (Float) -> Unit,
    cubeHeightZ: Float,
    onHeightChange: (Float) -> Unit,
    isAutoRotate: Boolean,
    onAutoRotateChange: (Boolean) -> Unit,
    isBackfaceCulling: Boolean,
    onCullingChange: (Boolean) -> Unit
) {
    Text(
        text = "CAMERA & PROJECTION SLIDERS",
        color = Color(0xFFFFD600),
        fontSize = 13.sp,
        fontWeight = FontWeight.Bold,
        fontFamily = FontFamily.Monospace
    )

    // Rotation Slider
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("CAMERA ROTATION (θ)", color = Color(0xFF90A4AE), fontSize = 10.sp, fontFamily = FontFamily.Monospace)
            Text("${manualRotDeg.toInt()}°", color = Color(0xFF00E5FF), fontSize = 10.sp, fontFamily = FontFamily.Monospace)
        }
        Slider(
            value = manualRotDeg,
            onValueChange = onRotChange,
            valueRange = 0f..360f,
            colors = SliderDefaults.colors(thumbColor = Color(0xFF00E5FF), activeTrackColor = Color(0xFF00E5FF))
        )
    }

    // Tilt Slider
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("CAMERA TILT (T)", color = Color(0xFF90A4AE), fontSize = 10.sp, fontFamily = FontFamily.Monospace)
            Text("${(tilt * 100).toInt()}%", color = Color(0xFF76FF03), fontSize = 10.sp, fontFamily = FontFamily.Monospace)
        }
        Slider(
            value = tilt,
            onValueChange = onTiltChange,
            valueRange = 0.25f..1.0f,
            colors = SliderDefaults.colors(thumbColor = Color(0xFF76FF03), activeTrackColor = Color(0xFF76FF03))
        )
    }

    // Zoom Slider
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("ZOOM FACTOR (Z)", color = Color(0xFF90A4AE), fontSize = 10.sp, fontFamily = FontFamily.Monospace)
            Text("${zoom.toInt()} px/unit", color = Color(0xFFFFD600), fontSize = 10.sp, fontFamily = FontFamily.Monospace)
        }
        Slider(
            value = zoom,
            onValueChange = onZoomChange,
            valueRange = 10f..45f,
            colors = SliderDefaults.colors(thumbColor = Color(0xFFFFD600), activeTrackColor = Color(0xFFFFD600))
        )
    }

    // Elevation Z Slider
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("ELEVATION (Z-OFFSET)", color = Color(0xFF90A4AE), fontSize = 10.sp, fontFamily = FontFamily.Monospace)
            Text("${cubeHeightZ.toInt()} units", color = Color(0xFFFF5252), fontSize = 10.sp, fontFamily = FontFamily.Monospace)
        }
        Slider(
            value = cubeHeightZ,
            onValueChange = onHeightChange,
            valueRange = -2f..4f,
            colors = SliderDefaults.colors(thumbColor = Color(0xFFFF5252), activeTrackColor = Color(0xFFFF5252))
        )
    }

    // Toggles
    Row(verticalAlignment = Alignment.CenterVertically) {
        Checkbox(
            checked = isAutoRotate,
            onCheckedChange = onAutoRotateChange,
            colors = CheckboxDefaults.colors(checkedColor = Color(0xFF00E5FF))
        )
        Text("Auto-Rotate Orbit", color = Color.White, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
    }

    Row(verticalAlignment = Alignment.CenterVertically) {
        Checkbox(
            checked = isBackfaceCulling,
            onCheckedChange = onCullingChange,
            colors = CheckboxDefaults.colors(checkedColor = Color(0xFF76FF03))
        )
        Text("Backface Culling (Signed Area < 0)", color = Color.White, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
    }

    // Mathematical Explanation Box
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xFF0A0E14))
            .border(1.dp, Color(0xFF263238), RoundedCornerShape(8.dp))
            .padding(8.dp)
    ) {
        Text(
            text = "EQUATIONS:\n" +
                    "• camX = x*cos(θ) - y*sin(θ)\n" +
                    "• camY = x*sin(θ) + y*cos(θ)\n" +
                    "• projX = (camX - camY) * 0.5 * tileW\n" +
                    "• projY = (camX + camY) * 0.5 * tileH - z*tileH/depthFactor\n" +
                    "• depth = -(camX + camY + 0.75*tilt*z)",
            color = Color(0xFF00E5FF),
            fontSize = 9.sp,
            fontFamily = FontFamily.Monospace,
            lineHeight = 13.sp
        )
    }
}
