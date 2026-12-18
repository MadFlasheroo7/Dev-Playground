package io.github.shaderengine

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.platform.InspectorInfo
import io.github.shaderengine.core.ShaderController
import io.github.shaderengine.presets.FrostedAcrylicPreset
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlin.test.Test
import kotlin.test.assertTrue

// Prototype Modifier.Node for benchmark comparison
internal data class BenchmarkShaderElement(
    val controller: ShaderController
) : ModifierNodeElement<BenchmarkShaderNode>() {
    override fun create(): BenchmarkShaderNode = BenchmarkShaderNode(controller)
    override fun update(node: BenchmarkShaderNode) { node.update(controller) }
    override fun InspectorInfo.inspectableProperties() { name = "benchmarkShader" }
}

internal class BenchmarkShaderNode(
    var controller: ShaderController
) : Modifier.Node(), DrawModifierNode {
    fun update(controller: ShaderController) {
        this.controller = controller
        invalidateDraw()
    }
    override fun ContentDrawScope.draw() { drawContent() }
}

class ModifierNodeBenchmarkTest {

    private val scope = CoroutineScope(Dispatchers.Unconfined)
    private val controller = ShaderController(FrostedAcrylicPreset.SHADER, scope)

    @Test
    fun benchmarkModifierCreationAndChaining() {
        val iterations = 100_000

        // Warmup
        for (i in 0 until 10_000) {
            Modifier.graphicsLayer { val t = controller.timeSeconds }.drawBehind { }
            Modifier.then(BenchmarkShaderElement(controller))
        }

        // 1. Benchmark Chaining (graphicsLayer + drawBehind)
        System.gc()
        Thread.sleep(100)
        val chainedStartMem = Runtime.getRuntime().totalMemory() - Runtime.getRuntime().freeMemory()
        val chainedStartNanos = System.nanoTime()

        var chainedSink: Any? = null
        for (i in 0 until iterations) {
            chainedSink = Modifier
                .graphicsLayer { val t = controller.timeSeconds }
                .drawBehind { drawRect(brush = controller.platformShader.toBrush()) }
        }
        val chainedDurationMs = (System.nanoTime() - chainedStartNanos) / 1_000_000.0
        val chainedEndMem = Runtime.getRuntime().totalMemory() - Runtime.getRuntime().freeMemory()
        val chainedAllocMb = (chainedEndMem - chainedStartMem).coerceAtLeast(0) / (1024.0 * 1024.0)

        // 2. Benchmark Modifier.Node Element
        System.gc()
        Thread.sleep(100)
        val nodeStartMem = Runtime.getRuntime().totalMemory() - Runtime.getRuntime().freeMemory()
        val nodeStartNanos = System.nanoTime()

        var nodeSink: Any? = null
        for (i in 0 until iterations) {
            nodeSink = Modifier.then(BenchmarkShaderElement(controller))
        }
        val nodeDurationMs = (System.nanoTime() - nodeStartNanos) / 1_000_000.0
        val nodeEndMem = Runtime.getRuntime().totalMemory() - Runtime.getRuntime().freeMemory()
        val nodeAllocMb = (nodeEndMem - nodeStartMem).coerceAtLeast(0) / (1024.0 * 1024.0)

        // 3. Benchmark In-Place Update Speed (Compose update pass)
        val node = BenchmarkShaderNode(controller)
        val updateStartNanos = System.nanoTime()
        for (i in 0 until iterations) {
            node.update(controller)
        }
        val updateDurationMs = (System.nanoTime() - updateStartNanos) / 1_000_000.0

        println("\n==================================================")
        println("MODIFIER.NODE VS CHAINING BENCHMARK ($iterations iterations)")
        println("==================================================")
        println("Chaining Creation Time   : ${"%.2f".format(chainedDurationMs)} ms")
        println("Modifier.Node Time       : ${"%.2f".format(nodeDurationMs)} ms (${"%.1f".format(chainedDurationMs / nodeDurationMs)}x faster)")
        println("In-Place node.update()   : ${"%.2f".format(updateDurationMs)} ms (${"%.1f".format(chainedDurationMs / updateDurationMs)}x faster)")
        println("Chaining Est. Alloc      : ${"%.2f".format(chainedAllocMb)} MB")
        println("Modifier.Node Est. Alloc : ${"%.2f".format(nodeAllocMb)} MB")
        println("==================================================\n")

        assertTrue(nodeDurationMs < chainedDurationMs, "Modifier.Node creation should be faster than chaining")
        assertTrue(updateDurationMs < chainedDurationMs, "In-place node update should be substantially faster than re-chaining")
    }
}
