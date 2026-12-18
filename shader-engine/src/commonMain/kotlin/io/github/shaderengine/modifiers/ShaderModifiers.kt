package io.github.shaderengine.modifiers

import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.RenderEffect
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.input.pointer.SuspendingPointerInputModifierNode
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.node.DelegatingNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.LayoutModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.node.invalidateMeasurement
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.unit.Constraints
import io.github.shaderengine.core.ShaderController
import io.github.shaderengine.core.UniformBuffer

/**
 * Applies a hardware-accelerated runtime shader as an interactive post-processing visual filter
 * (lens, blur, glass refraction, liquid displacement, or chromatic aberration) over any live
 * Composable hierarchy.
 *
 * The underlying Composable UI remains fully interactive (clickable, scrollable, and focusable)
 * while filtered in real time on the GPU.
 *
 * Automatically binds standard uniforms on every frame tick:
 * - `content`: Input texture sampler representing the rendered child Composable hierarchy.
 * - `uResolution` / `resolution` (`vec2`): Bounding size of the Composable in physical pixels.
 * - `uTime` / `time` (`float`): Elapsed animation time in seconds.
 * - `uTouch` / `pointer` (`vec2`): Interaction coordinates in physical pixels.
 * - `uVelocity` / `velocity` (`vec2`): Pointer drag velocity vector in pixels per second.
 * - `uStrength` / `pointerStrength` (`float`): Interaction pressure / touch strength.
 * - `uSpecularBoost` (`float`): Standard highlight boost (1.0).
 *
 * State reads occur entirely in the graphics layer evaluation phase, ensuring zero
 * recomposition overhead during high-frequency animations.
 *
 * Example:
 * ```kotlin
 * val controller = rememberShaderController(FrostedGlassPreset.CODE)
 *
 * Card(
 *     modifier = Modifier
 *         .fillMaxWidth()
 *         .shaderPointerInput(controller)
 *         .shaderRenderEffect(controller) {
 *             float("uRefractionIndex", 1.33f)
 *         }
 * ) {
 *     Column(modifier = Modifier.padding(16.dp)) {
 *         Text("Interactive Glass Card")
 *         Button(onClick = { /* clicks still function */ }) { Text("Click Me") }
 *     }
 * }
 * ```
 *
 * @param controller The [ShaderController] orchestrating time, uniforms, and shader compilation.
 * @param contentUniformName The uniform sampler name expected by the shader code (defaults to `"content"`).
 * @param innerEffect Optional upstream [RenderEffect] to chain before applying this shader effect.
 * @param uniforms Optional lambda to bind custom uniforms to the [UniformBuffer] prior to rendering.
 */
fun Modifier.shaderRenderEffect(
    controller: ShaderController,
    contentUniformName: String = "content",
    innerEffect: RenderEffect? = null,
    uniforms: (UniformBuffer.(controller: ShaderController) -> Unit)? = null
): Modifier = this.then(
    ShaderRenderEffectElement(
        controller = controller,
        contentUniformName = contentUniformName,
        innerEffect = innerEffect,
        uniforms = uniforms
    )
)

private data class ShaderRenderEffectElement(
    val controller: ShaderController,
    val contentUniformName: String = "content",
    val innerEffect: RenderEffect? = null,
    val uniforms: (UniformBuffer.(controller: ShaderController) -> Unit)? = null
) : ModifierNodeElement<ShaderRenderEffectNode>() {
    override fun create(): ShaderRenderEffectNode = ShaderRenderEffectNode(
        controller = controller,
        contentUniformName = contentUniformName,
        innerEffect = innerEffect,
        uniforms = uniforms
    )

    override fun update(node: ShaderRenderEffectNode) {
        node.update(
            controller = controller,
            contentUniformName = contentUniformName,
            innerEffect = innerEffect,
            uniforms = uniforms
        )
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "shaderRenderEffect"
        properties["controller"] = controller
        properties["contentUniformName"] = contentUniformName
        properties["innerEffect"] = innerEffect
    }
}

private class ShaderRenderEffectNode(
    private var controller: ShaderController,
    private var contentUniformName: String,
    private var innerEffect: RenderEffect?,
    private var uniforms: (UniformBuffer.(controller: ShaderController) -> Unit)?
) : Modifier.Node(), LayoutModifierNode {

    fun update(
        controller: ShaderController,
        contentUniformName: String,
        innerEffect: RenderEffect?,
        uniforms: (UniformBuffer.(controller: ShaderController) -> Unit)?
    ) {
        this.controller = controller
        this.contentUniformName = contentUniformName
        this.innerEffect = innerEffect
        this.uniforms = uniforms
        invalidateMeasurement()
    }

    override fun MeasureScope.measure(
        measurable: Measurable,
        constraints: Constraints
    ): MeasureResult {
        val placeable = measurable.measure(constraints)
        return layout(placeable.width, placeable.height) {
            placeable.placeWithLayer(0, 0) {
                val buffer = controller.uniformBuffer

                // Inject standard geometric and dynamic uniforms (both canonical u* and standard names)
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

                // User-defined uniforms
                uniforms?.invoke(buffer, controller)

                // Construct and assign render effect
                val effect = controller.platformShader.toRenderEffect(
                    contentUniformName = contentUniformName,
                    innerEffect = innerEffect
                )
                renderEffect = effect
            }
        }
    }
}

/**
 * Renders a standalone procedural GPU shader as a dynamic background behind or inside a Composable.
 *
 * Automatically binds standard geometric and dynamic uniforms on every frame tick:
 * - `uResolution` / `resolution` (`vec2`): Canvas dimensions in physical pixels.
 * - `uTime` / `time` (`float`): Elapsed execution time in seconds.
 * - `uTouch` / `pointer` (`vec2`): Current pointer touch coordinates in pixels.
 * - `uVelocity` / `velocity` (`vec2`): Instantaneous pointer velocity in pixels per second.
 * - `uStrength` / `pointerStrength` (`float`): Touch interaction strength (0.0 to 1.0).
 * - `uSpecularBoost` (`float`): Standard highlight multiplier (1.0).
 *
 * State reads are strictly isolated to the draw phase, guaranteeing zero Composable
 * recomposition during continuous frame rendering at 60/120 FPS.
 *
 * Example:
 * ```kotlin
 * val controller = rememberShaderController(CosmicNebulaPreset.CODE)
 *
 * Box(
 *     modifier = Modifier
 *         .fillMaxSize()
 *         .shaderPointerInput(controller)
 *         .generativeShaderCanvas(controller) {
 *             // Optional: supply custom uniforms per frame
 *             float("uWarpSpeed", 1.5f)
 *             vec3("uStarColor", 0.4f, 0.7f, 1.0f)
 *         }
 * ) {
 *     Text("Content rendered above shader background", color = Color.White)
 * }
 * ```
 *
 * @param controller The [ShaderController] managing runtime shader compilation, animation clock, and input state.
 * @param uniforms Optional lambda to bind custom uniforms to the [UniformBuffer] before each draw call.
 */
fun Modifier.generativeShaderCanvas(
    controller: ShaderController,
    uniforms: (UniformBuffer.(controller: ShaderController) -> Unit)? = null
): Modifier = this.then(GenerativeShaderElement(controller, uniforms))

private data class GenerativeShaderElement(
    val controller: ShaderController,
    val uniforms: (UniformBuffer.(controller: ShaderController) -> Unit)? = null
) : ModifierNodeElement<GenerativeShaderNode>() {
    override fun create(): GenerativeShaderNode = GenerativeShaderNode(controller, uniforms)
    override fun update(node: GenerativeShaderNode) { node.update(controller, uniforms) }
    override fun InspectorInfo.inspectableProperties() {
        name = "generativeShaderCanvas"
        properties["controller"] = controller
    }
}

private class GenerativeShaderNode(
    private var controller: ShaderController,
    private var uniforms: (UniformBuffer.(controller: ShaderController) -> Unit)?
) : Modifier.Node(), DrawModifierNode {

    fun update(
        controller: ShaderController,
        uniforms: (UniformBuffer.(controller: ShaderController) -> Unit)?
    ) {
        this.controller = controller
        this.uniforms = uniforms
        invalidateDraw()
    }

    override fun ContentDrawScope.draw() {
        val buffer = controller.uniformBuffer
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

        uniforms?.invoke(buffer, controller)

        val brush = controller.platformShader.toBrush()
        drawRect(brush = brush)
        drawContent()
    }
}

/**
 * Tracks interactive touch gestures, drag coordinates, and instantaneous velocity to drive
 * the physics of a [ShaderController].
 *
 * Automatically updates smoothed touch coordinates (`smoothPointer`), raw coordinates
 * (`rawPointer`), velocity vectors (`pointerVelocity`), and touch pressure damping (`pointerStrength`).
 *
 * Features built-in gesture cancellation safety: when a parent scrollable container or gesture
 * detector intercepts touch focus, pointer state and velocity tracking are safely released to prevent
 * frozen shader touch artifacts.
 *
 * Example:
 * ```kotlin
 * val controller = rememberShaderController(WaterRipplePreset.CODE)
 *
 * Box(
 *     modifier = Modifier
 *         .fillMaxSize()
 *         .shaderPointerInput(controller)
 *         .generativeShaderCanvas(controller)
 * )
 * ```
 *
 * @param controller The [ShaderController] receiving touch coordinates, velocity vectors, and pressure updates.
 */
fun Modifier.shaderPointerInput(controller: ShaderController): Modifier =
    this.then(ShaderPointerInputElement(controller))

private data class ShaderPointerInputElement(
    val controller: ShaderController
) : ModifierNodeElement<ShaderPointerInputNode>() {
    override fun create(): ShaderPointerInputNode = ShaderPointerInputNode(controller)
    override fun update(node: ShaderPointerInputNode) {
        node.update(controller)
    }
    override fun InspectorInfo.inspectableProperties() {
        name = "shaderPointerInput"
        properties["controller"] = controller
    }
}

private class ShaderPointerInputNode(
    var controller: ShaderController
) : DelegatingNode() {

    private val pointerInputNode = delegate(
        SuspendingPointerInputModifierNode {
            val velocityTracker = VelocityTracker()
            try {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull() ?: continue
                        val bounds = Offset(size.width.toFloat(), size.height.toFloat())

                        if (change.pressed) {
                            velocityTracker.addPosition(change.uptimeMillis, change.position)
                            val v = velocityTracker.calculateVelocity()
                            controller.updatePointer(
                                position = change.position,
                                velocity = Offset(v.x, v.y),
                                isPressed = true,
                                bounds = bounds
                            )
                        } else if (change.previousPressed && !change.pressed) {
                            controller.onPointerUp()
                            velocityTracker.resetTracking()
                        }
                    }
                }
            } finally {
                controller.onPointerUp()
                velocityTracker.resetTracking()
            }
        }
    )

    fun update(controller: ShaderController) {
        if (this.controller != controller) {
            this.controller = controller
            pointerInputNode.resetPointerInputHandler()
        }
    }

    override fun onDetach() {
        super.onDetach()
        controller.onPointerUp()
    }
}
