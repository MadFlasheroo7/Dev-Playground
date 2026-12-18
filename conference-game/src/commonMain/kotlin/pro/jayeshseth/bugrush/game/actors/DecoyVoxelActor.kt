package pro.jayeshseth.bugrush.game.actors

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import com.pandulapeter.kubriko.Kubriko
import com.pandulapeter.kubriko.actor.Actor
import com.pandulapeter.kubriko.actor.body.BoxBody
import com.pandulapeter.kubriko.actor.traits.Dynamic
import com.pandulapeter.kubriko.actor.traits.Visible
import com.pandulapeter.kubriko.helpers.extensions.sceneUnit
import com.pandulapeter.kubriko.types.SceneOffset
import com.pandulapeter.kubriko.types.SceneSize
import pro.jayeshseth.bugrush.game.renderer.VoxelCuboid
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Holographic Decoy matrix entity deployed by Arch-Dev ultimate.
 * Generates high-priority taunt aggro pulling swarms away from player,
 * and continuously fires piercing lasers at nearby bugs.
 */
class DecoyVoxelActor(
    var posX: Float,
    var posY: Float,
    var remainingLifeMs: Int = 10000
) : Actor, Visible, Dynamic {

    override val isAlwaysActive: Boolean get() = true
    override val isAlwaysVisible: Boolean get() = true

    var isExpired: Boolean = false
    private var fireCooldownMs: Int = 280
    private var shimmerTime: Float = 0f
    val tauntRadius: Float = 600f

    override val body = BoxBody(
        initialPosition = SceneOffset(posX.sceneUnit, posY.sceneUnit),
        initialSize = SceneSize(36f.sceneUnit, 36f.sceneUnit),
        initialPivot = SceneOffset(18f.sceneUnit, 18f.sceneUnit)
    )

    override val layerIndex: Int = 1
    override var drawingOrder: Float = -(posX + posY)

    override fun onAdded(kubriko: Kubriko) {}

    fun updateAndCombat(deltaTimeMs: Int, nearbyBugs: List<BugHazardActor>): List<ProjectileVoxelActor> {
        remainingLifeMs -= deltaTimeMs
        shimmerTime += deltaTimeMs * 0.005f
        if (remainingLifeMs <= 0) {
            isExpired = true
            return emptyList()
        }

        fireCooldownMs -= deltaTimeMs
        if (fireCooldownMs <= 0 && nearbyBugs.isNotEmpty()) {
            val closestBug = nearbyBugs.minByOrNull { bug ->
                val dx = bug.posX - posX
                val dy = bug.posY - posY
                dx * dx + dy * dy
            }
            if (closestBug != null) {
                val dx = closestBug.posX - posX
                val dy = closestBug.posY - posY
                val dist = sqrt(dx * dx + dy * dy)
                if (dist <= 480f && dist > 0.001f) {
                    fireCooldownMs = 300
                    val dirX = dx / dist
                    val dirY = dy / dist
                    return listOf(
                        ProjectileVoxelActor(
                            posX = posX + dirX * 18f,
                            posY = posY + dirY * 18f,
                            dirX = dirX,
                            dirY = dirY,
                            isPlayerProjectile = true,
                            damage = 2,
                            isSuperCharge = true
                        )
                    )
                }
            }
        }
        return emptyList()
    }

    override fun update(deltaTimeInMilliseconds: Int) {}

    fun emitVoxelCuboids(): List<VoxelCuboid> {
        val alphaPulse = ((sin(shimmerTime * 4f) * 0.25f + 0.75f)).coerceIn(0.4f, 1f)
        val hologramCyan = Color(0xFF00E5FF).copy(alpha = alphaPulse)
        val hologramMagenta = Color(0xFFD500F9).copy(alpha = alphaPulse)

        return listOf(
            VoxelCuboid(posX, posY, 0f, 28f, 28f, 2f, Color(0x3300E5FF)),
            VoxelCuboid(posX, posY, 8f, 20f, 20f, 14f, hologramCyan),
            VoxelCuboid(posX, posY, 22f, 14f, 14f, 10f, hologramMagenta),
            VoxelCuboid(posX, posY, 32f, 8f, 8f, 8f, Color(0xFFFFFFFF).copy(alpha = alphaPulse))
        )
    }

    override fun DrawScope.draw() {}
}
