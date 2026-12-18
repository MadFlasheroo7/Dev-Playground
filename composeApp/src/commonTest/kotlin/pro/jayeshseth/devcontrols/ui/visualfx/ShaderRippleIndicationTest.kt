package pro.jayeshseth.devcontrols.ui.visualfx

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.LayoutModifierNode
import io.github.shaderengine.core.PlatformRuntimeShader
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class ShaderRippleIndicationTest {

    @Test
    fun testIndicationFactoryContractAndEquality() {
        val indication1 = ShaderRippleIndication(
            color = Color(0xFF38BDF8),
            mode = RippleMode.PHYSICAL_DECAY,
            effectStyle = IndicationEffectStyle.WATER_DROPLET,
            speed = 1.0f,
            ringWidth = 12f
        )
        val indication2 = ShaderRippleIndication(
            color = Color(0xFF38BDF8),
            mode = RippleMode.PHYSICAL_DECAY,
            effectStyle = IndicationEffectStyle.WATER_DROPLET,
            speed = 1.0f,
            ringWidth = 12f
        )
        val indicationDifferentMode = ShaderRippleIndication(
            color = Color(0xFF38BDF8),
            mode = RippleMode.CONTINUOUS_PULSE,
            effectStyle = IndicationEffectStyle.WATER_DROPLET,
            speed = 1.0f,
            ringWidth = 12f
        )
        val indicationDifferentStyle = ShaderRippleIndication(
            color = Color(0xFF38BDF8),
            mode = RippleMode.PHYSICAL_DECAY,
            effectStyle = IndicationEffectStyle.THERMAL_HEAT_HAZE,
            speed = 1.0f,
            ringWidth = 12f
        )
        val indicationDifferentColor = ShaderRippleIndication(
            color = Color(0xFFA855F7),
            mode = RippleMode.PHYSICAL_DECAY,
            effectStyle = IndicationEffectStyle.WATER_DROPLET,
            speed = 1.0f,
            ringWidth = 12f
        )

        // IndicationNodeFactory requires robust equals and hashCode for Compose caching
        assertEquals(indication1, indication2)
        assertEquals(indication1.hashCode(), indication2.hashCode())

        assertNotEquals(indication1, indicationDifferentMode)
        assertNotEquals(indication1, indicationDifferentStyle)
        assertNotEquals(indication1, indicationDifferentColor)
    }

    @Test
    fun testCreateNodeProducesLayoutAndDrawModifierNode() {
        val indication = ShaderRippleIndication(
            color = Color(0xFF10B981),
            mode = RippleMode.CONTINUOUS_PULSE,
            effectStyle = IndicationEffectStyle.HEXAGONAL_PRISM,
            speed = 1.5f,
            ringWidth = 16f
        )
        val interactionSource = MutableInteractionSource()
        val node = indication.create(interactionSource)

        assertTrue(node is LayoutModifierNode, "Expected node to implement LayoutModifierNode for RenderEffect layer wrapping")
        assertTrue(node is DrawModifierNode, "Expected node to implement DrawModifierNode for Canvas fallback")
    }

    @Test
    fun testWaterDropletsShaderCompilesOnDesktopSkia() {
        val shader = PlatformRuntimeShader(RIPPLE_SHADER_SRC)
        shader.setFloatUniform("uResolution", 400f, 200f)
        shader.setFloatUniform("uColor", 0.22f, 0.74f, 0.97f, 1.0f)
        shader.setFloatUniform("uRingWidth", 12f)
        shader.setFloatUniform("uMode", 0.0f)
        shader.setFloatUniform("uEffectStyle", 0.0f)
        shader.setFloatUniform("uTime", 1.5f)
        shader.setFloatUniform("uWave0", 200f, 100f, 50f, 0.8f)
        shader.setFloatUniform("uWave1", 0f, 0f, 0f, 0f)
        shader.setFloatUniform("uWave2", 0f, 0f, 0f, 0f)
        shader.setFloatUniform("uWave3", 0f, 0f, 0f, 0f)
        shader.setFloatUniform("uWave4", 0f, 0f, 0f, 0f)

        val renderEffect = shader.toRenderEffect("content")
        assertNotNull(renderEffect, "Expected Water Droplets shader to compile into a RenderEffect on Skia")
    }

    @Test
    fun testThermalHeatHazeShaderCompilesOnDesktopSkia() {
        val shader = PlatformRuntimeShader(RIPPLE_SHADER_SRC)
        shader.setFloatUniform("uResolution", 800f, 600f)
        shader.setFloatUniform("uColor", 0.96f, 0.62f, 0.04f, 1.0f)
        shader.setFloatUniform("uRingWidth", 16f)
        shader.setFloatUniform("uMode", 0.0f)
        shader.setFloatUniform("uEffectStyle", 1.0f)
        shader.setFloatUniform("uTime", 3.2f)
        shader.setFloatUniform("uWave0", 400f, 300f, 120f, 0.95f)
        shader.setFloatUniform("uWave1", 0f, 0f, 0f, 0f)
        shader.setFloatUniform("uWave2", 0f, 0f, 0f, 0f)
        shader.setFloatUniform("uWave3", 0f, 0f, 0f, 0f)
        shader.setFloatUniform("uWave4", 0f, 0f, 0f, 0f)

        val renderEffect = shader.toRenderEffect("content")
        assertNotNull(renderEffect, "Expected Thermal Heat Haze shader to compile cleanly to RenderEffect on Skia")
    }

    @Test
    fun testHexagonalPrismShaderCompilesOnDesktopSkia() {
        val shader = PlatformRuntimeShader(RIPPLE_SHADER_SRC)
        shader.setFloatUniform("uResolution", 800f, 600f)
        shader.setFloatUniform("uColor", 0.65f, 0.33f, 0.96f, 1.0f)
        shader.setFloatUniform("uRingWidth", 16f)
        shader.setFloatUniform("uMode", 1.0f)
        shader.setFloatUniform("uEffectStyle", 2.0f)
        shader.setFloatUniform("uTime", 3.2f)
        shader.setFloatUniform("uWave0", 400f, 300f, 120f, 0.95f)
        shader.setFloatUniform("uWave1", 0f, 0f, 0f, 0f)
        shader.setFloatUniform("uWave2", 0f, 0f, 0f, 0f)
        shader.setFloatUniform("uWave3", 0f, 0f, 0f, 0f)
        shader.setFloatUniform("uWave4", 0f, 0f, 0f, 0f)

        val renderEffect = shader.toRenderEffect("content")
        assertNotNull(renderEffect, "Expected Hexagonal Prism shader to compile cleanly to RenderEffect on Skia")
    }

    @Test
    fun testAllExpandedRippleStylesCompileOnDesktopSkia() {
        val styleIds = listOf(3.0f, 4.0f, 5.0f, 6.0f, 7.0f, 8.0f)
        for (styleId in styleIds) {
            val shader = PlatformRuntimeShader(RIPPLE_SHADER_SRC)
            shader.setFloatUniform("uResolution", 800f, 600f)
            shader.setFloatUniform("uColor", 0.22f, 0.74f, 0.97f, 1.0f)
            shader.setFloatUniform("uRingWidth", 14f)
            shader.setFloatUniform("uMode", 1.0f)
            shader.setFloatUniform("uEffectStyle", styleId)
            shader.setFloatUniform("uTime", 2.0f)
            shader.setFloatUniform("uWave0", 400f, 300f, 100f, 0.9f)
            shader.setFloatUniform("uWave1", 0f, 0f, 0f, 0f)
            shader.setFloatUniform("uWave2", 0f, 0f, 0f, 0f)
            shader.setFloatUniform("uWave3", 0f, 0f, 0f, 0f)
            shader.setFloatUniform("uWave4", 0f, 0f, 0f, 0f)

            val renderEffect = shader.toRenderEffect("content")
            assertNotNull(renderEffect, "Expected ripple style $styleId to compile into RenderEffect on Skia")
        }
    }

    @Test
    fun testShaderSourceIntegrity() {
        val requiredDeclarations = listOf(
            "uniform shader content",
            "uniform float2 uResolution",
            "uniform float4 uColor",
            "uniform float uRingWidth",
            "uniform float uMode",
            "uniform float uEffectStyle",
            "uniform float uTime",
            "uniform float4 uWave0",
            "uniform float4 uWave1",
            "uniform float4 uWave2",
            "uniform float4 uWave3",
            "uniform float4 uWave4",
            "half4 main(float2 fragCoord)"
        )
        for (decl in requiredDeclarations) {
            assertTrue(
                RIPPLE_SHADER_SRC.contains(decl),
                "Missing required declaration in RIPPLE_SHADER_SRC: '$decl'"
            )
        }
    }
}
