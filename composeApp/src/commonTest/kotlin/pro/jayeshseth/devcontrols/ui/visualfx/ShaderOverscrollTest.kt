package pro.jayeshseth.devcontrols.ui.visualfx

import androidx.compose.runtime.MonotonicFrameClock
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.unit.Velocity
import io.github.shaderengine.core.PlatformRuntimeShader
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ShaderOverscrollTest {

    @Test
    fun testAllOverscrollStylesCompileOnSkia() {
        assertEquals(12, OverscrollEffectStyle.entries.size)
        for (style in OverscrollEffectStyle.entries) {
            val shader = PlatformRuntimeShader(SHADER_OVERSCROLL_CODE).apply {
                setFloatUniform("resolution", 1080f, 1920f)
                setFloatUniform("overscroll", 0f, -140f)
                setFloatUniform("touchPoint", 540f, 1800f)
                setFloatUniform("time", 1.25f)
                setFloatUniform("intensity", 1.1f)
                setFloatUniform(
                    "accentColor",
                    style.defaultAccent.red,
                    style.defaultAccent.green,
                    style.defaultAccent.blue,
                    style.defaultAccent.alpha
                )
                setFloatUniform("effectStyle", style.shaderIndex)
            }
            assertTrue(shader.toBrush() is ShaderBrush, "Expected ShaderBrush for ${style.name}")
        }
    }

    @Test
    fun testApplyToScrollAccumulatesAndReleasesWithRubberBand() {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val effect = ShaderOverscrollEffect(scope = scope)
            assertFalse(effect.isInProgress)

            // Scroll hits end (performScroll consumes 0) -> overscroll accumulates
            val consumed1 = effect.applyToScroll(
                delta = Offset(0f, -100f),
                source = NestedScrollSource.UserInput,
                performScroll = { Offset.Zero }
            )
            assertEquals(Offset.Zero, consumed1)
            assertTrue(effect.isInProgress)
            assertTrue(effect.currentOverscrollPx > 10f)

            // Reversing scroll direction consumes from overscroll back toward 0
            val consumedBack = effect.applyToScroll(
                delta = Offset(0f, 500f),
                source = NestedScrollSource.UserInput,
                performScroll = { it }
            )
            assertEquals(500f, consumedBack.y)
            assertFalse(effect.isInProgress)
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun testApplyToFlingSnapsOverscrollBackToZero() = runBlocking {
        val testClock = object : MonotonicFrameClock {
            private var frameTime = 0L
            override suspend fun <R> withFrameNanos(onFrame: (Long) -> R): R {
                frameTime += 16_000_000L
                return onFrame(frameTime)
            }
        }
        val unconfinedScope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val effect = ShaderOverscrollEffect(scope = unconfinedScope, springStiffness = 500f)
            effect.applyToScroll(
                delta = Offset(0f, 120f),
                source = NestedScrollSource.UserInput,
                performScroll = { Offset.Zero }
            )
            assertTrue(effect.isInProgress)

            withContext(testClock) {
                effect.applyToFling(Velocity(0f, 1200f)) { Velocity.Zero }
            }
            assertFalse(effect.isInProgress)
            assertEquals(0f, effect.currentOverscrollPx, 0.5f)
        } finally {
            unconfinedScope.cancel()
        }
    }

    @Test
    fun testShaderOverscrollFactoryEqualityAndCreation() {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val f1 = ShaderOverscrollFactory(scope, OverscrollEffectStyle.PAGE_CURL_FOLD, 1.2f, 280f)
            val f2 = ShaderOverscrollFactory(scope, OverscrollEffectStyle.PAGE_CURL_FOLD, 1.2f, 280f)
            val f3 = ShaderOverscrollFactory(scope, OverscrollEffectStyle.CRT_WARP_REBOUND, 1.2f, 280f)
            assertEquals(f1, f2)
            assertEquals(f1.hashCode(), f2.hashCode())
            assertFalse(f1 == f3)
            assertTrue(f1.createOverscrollEffect() is ShaderOverscrollEffect)
        } finally {
            scope.cancel()
        }
    }
}
