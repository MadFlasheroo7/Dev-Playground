package io.github.shaderengine.modifiers

import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.platform.InspectorInfo
import io.github.shaderengine.core.ShaderController
import io.github.shaderengine.core.UniformBuffer

/**
 * Renders a double-buffered ping-pong procedural shader with temporal frame persistence.
 *
 * Maintains two hardware-accelerated offscreen buffers swapped per frame, feeding the previous
 * rendered frame back into the shader as an input sampler named `uPreviousFrame`. This enables
 * visual effects requiring temporal memory:
 * - Particle wake trails and motion blur
 * - Liquid advection and smoke diffusion
 * - Conway's Game of Life / cellular automata
 * - Decaying optical feedback loops
 *
 * Automatically deallocates offscreen buffers when detached or removed from composition.
 *
 * Example:
 * ```kotlin
 * val controller = rememberShaderController(NeonSmokeTrailPreset.CODE)
 *
 * Box(
 *     modifier = Modifier
 *         .fillMaxSize()
 *         .shaderPointerInput(controller)
 *         .persistentShaderCanvas(controller) {
 *             float("uDecayRate", 0.98f) // Controls how fast trails dissipate
 *         }
 * )
 * ```
 *
 * @param controller The [ShaderController] managing shader execution and uniforms.
 * @param uniforms Optional lambda to inject custom uniforms into the [UniformBuffer] on each frame tick.
 */
fun Modifier.persistentShaderCanvas(
    controller: ShaderController,
    uniforms: (UniformBuffer.(controller: ShaderController) -> Unit)? = null
): Modifier = this.then(PersistentShaderElement(controller, uniforms))

private data class PersistentShaderElement(
    val controller: ShaderController,
    val uniforms: (UniformBuffer.(controller: ShaderController) -> Unit)? = null
) : ModifierNodeElement<PersistentShaderNode>() {
    override fun create(): PersistentShaderNode = PersistentShaderNode(controller, uniforms)
    override fun update(node: PersistentShaderNode) { node.update(controller, uniforms) }
    override fun InspectorInfo.inspectableProperties() {
        name = "persistentShaderCanvas"
        properties["controller"] = controller
    }
}

private class PersistentShaderNode(
    private var controller: ShaderController,
    private var uniforms: (UniformBuffer.(controller: ShaderController) -> Unit)?
) : Modifier.Node(), DrawModifierNode {

    private var frontBuffer: ImageBitmap? = null
    private var backBuffer: ImageBitmap? = null
    private var frontCanvas: Canvas? = null
    private var backCanvas: Canvas? = null
    private val canvasDrawScope = CanvasDrawScope()

    fun update(
        controller: ShaderController,
        uniforms: (UniformBuffer.(controller: ShaderController) -> Unit)?
    ) {
        this.controller = controller
        this.uniforms = uniforms
        invalidateDraw()
    }

    override fun onReset() {
        super.onReset()
        frontBuffer = null
        backBuffer = null
        frontCanvas = null
        backCanvas = null
    }

    override fun onDetach() {
        super.onDetach()
        frontBuffer = null
        backBuffer = null
        frontCanvas = null
        backCanvas = null
    }

    override fun ContentDrawScope.draw() {
        val w = size.width.toInt().coerceAtLeast(1)
        val h = size.height.toInt().coerceAtLeast(1)

        if (frontBuffer == null || frontBuffer?.width != w || frontBuffer?.height != h) {
            frontBuffer = ImageBitmap(w, h)
            backBuffer = ImageBitmap(w, h)
            frontCanvas = Canvas(frontBuffer!!)
            backCanvas = Canvas(backBuffer!!)
        }

        val currentFront = frontBuffer!!
        val currentBack = backBuffer!!
        val canvas = backCanvas!!

        val buffer = controller.uniformBuffer

        // Inject standard geometric and dynamic uniforms
        buffer.vec2("uResolution", size.width, size.height)
        buffer.vec2("resolution", size.width, size.height)

        buffer.float("uTime", controller.timeSeconds)
        buffer.float("time", controller.timeSeconds)

        buffer.vec2("uTouch", controller.smoothPointer)
        buffer.vec2("pointer", controller.smoothPointer)

        buffer.vec2("uVelocity", controller.pointerVelocity)
        buffer.vec2("velocity", controller.pointerVelocity)

        buffer.float("uStrength", controller.pointerStrength)
        buffer.float("pointerStrength", controller.pointerStrength)

        buffer.float("uSpecularBoost", 1.0f)

        // Feed previous frame as uPreviousFrame input shader
        buffer.shader("uPreviousFrame", currentFront)

        // User uniforms
        uniforms?.invoke(buffer, controller)

        // Render current frame into backBuffer with direct source replacement
        val brush = controller.platformShader.toBrush()
        val drawSuccess = runCatching {
            canvasDrawScope.draw(
                density = this,
                layoutDirection = layoutDirection,
                canvas = canvas,
                size = size
            ) {
                drawRect(brush = brush, blendMode = BlendMode.Src)
            }
        }.isSuccess

        if (drawSuccess) {
            // Draw current rendered frame to screen behind content
            drawImage(currentBack)
        } else {
            // Direct hardware fallback if software offscreen canvas is unsupported (e.g. Android RuntimeShader)
            drawRect(brush = brush)
        }

        // Draw child content on top of background
        drawContent()

        // Ping-pong swap buffers and canvases
        frontBuffer = currentBack
        backBuffer = currentFront
        val tempCanvas = frontCanvas
        frontCanvas = backCanvas
        backCanvas = tempCanvas
    }
}
