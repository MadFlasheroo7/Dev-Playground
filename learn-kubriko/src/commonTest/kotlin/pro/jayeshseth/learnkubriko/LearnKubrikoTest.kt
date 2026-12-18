package pro.jayeshseth.learnkubriko

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import com.pandulapeter.kubriko.Kubriko
import com.pandulapeter.kubriko.actor.Actor
import com.pandulapeter.kubriko.actor.traits.Dynamic
import com.pandulapeter.kubriko.helpers.TickSource
import com.pandulapeter.kubriko.manager.ActorManager
import com.pandulapeter.kubriko.manager.StateManager
import com.pandulapeter.kubriko.manager.ViewportManager
import pro.jayeshseth.learnkubriko.ui.tabs.CuboidFace
import pro.jayeshseth.learnkubriko.ui.tabs.ProjectedPoint
import pro.jayeshseth.learnkubriko.ui.tabs.Vec3
import pro.jayeshseth.learnkubriko.ui.tabs.projectIsometric
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class LearnKubrikoTest {

    @Test
    fun testIsometricProjectionOriginMapsToCenter() {
        val center = Offset(400f, 300f)
        val proj = projectIsometric(
            world = Vec3(0f, 0f, 0f),
            rotRad = 0f,
            tilt = 0.5f,
            zoom = 20f,
            screenCenter = center
        )

        assertEquals(400f, proj.x, 0.001f, "Origin (0,0,0) must project to screen center X")
        assertEquals(300f, proj.y, 0.001f, "Origin (0,0,0) must project to screen center Y")
        assertEquals(0f, proj.depth, 0.001f, "Origin depth must be 0")
    }

    @Test
    fun testIsometricDepthSortingOrder() {
        val center = Offset(400f, 300f)
        val rot = 0.7853982f // 45 degrees
        val tilt = 0.55f
        val zoom = 20f

        // Entity 1: Distant background tile (negative camera coordinates)
        val backgroundPoint = projectIsometric(Vec3(-5f, -5f, 0f), rot, tilt, zoom, center)

        // Entity 2: Foreground player tile (positive camera coordinates)
        val foregroundPoint = projectIsometric(Vec3(5f, 5f, 0f), rot, tilt, zoom, center)

        // In the painter's algorithm: depth = -(camX + camY + 0.75 * tilt * camZ)
        assertTrue(
            backgroundPoint.y < foregroundPoint.y,
            "Background entity must be rendered higher on screen than foreground entity"
        )
    }

    @Test
    fun testBackfaceCullingFormula() {
        // Counter-clockwise quad in screen coordinates (signed area < 0)
        val p1 = ProjectedPoint(100f, 100f, 0f)
        val p2 = ProjectedPoint(100f, 140f, 0f)
        val p3 = ProjectedPoint(150f, 160f, 0f)
        val p4 = ProjectedPoint(150f, 120f, 0f)

        val frontFace = CuboidFace(p1, p2, p3, p4, Color.Cyan, "Front")
        assertTrue(frontFace.isFacingCamera, "Counter-clockwise front face must be classified as facing camera")

        // Clockwise quad (signed area > 0)
        val backFace = CuboidFace(p4, p3, p2, p1, Color.Blue, "Back")
        assertFalse(backFace.isFacingCamera, "Clockwise back face must be culled")
    }

    @Test
    fun testManualTickSourceExecution() {
        val manualTicker = TickSource.manual()
        var accumulatedTimeMs = 0
        val testManager = object : com.pandulapeter.kubriko.manager.Manager() {
            override fun onUpdate(deltaTimeInMilliseconds: Int) {
                accumulatedTimeMs += deltaTimeInMilliseconds
            }
        }

        val kubriko = Kubriko.newInstance(testManager, tickSource = manualTicker)
        manualTicker.start()

        // Advance 3 ticks
        manualTicker.tick(16)
        manualTicker.tick(33)
        manualTicker.tick(50)

        assertEquals(99, accumulatedTimeMs, "Manual tick source must advance exactly 16 + 33 + 50 = 99ms")
        kubriko.dispose()
    }
}
