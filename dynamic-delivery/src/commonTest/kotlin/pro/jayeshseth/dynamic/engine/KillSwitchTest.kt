package pro.jayeshseth.dynamic.engine

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlin.test.*

/**
 * ================================================================================================
 * KillSwitchTest: Tests for Financial Fraud Revocation & Lifecycle Container Teardown.
 * ================================================================================================
 */
@OptIn(ExperimentalCoroutinesApi::class)
class KillSwitchTest {

    @Test
    fun testRevokeAndPurge_cleansReferencesAndCancelsCoroutines() = runTest {
        var onRevokeCalled = false
        var onCleanupCalled = false
        var shreddedPath: String? = null

        val samplePlugin = SampleCounterPlugin()
        val mockClassLoader = Any()

        val testScope = TestScope()

        val container = DynamicFeatureContainer(
            featureId = "sample_counter",
            version = 101,
            installDirPath = "/data/user/0/app/cache/plugins/sample_counter",
            classLoader = mockClassLoader,
            pluginInstance = samplePlugin,
            parentScope = testScope,
            onCleanupResources = {
                onCleanupCalled = true
            },
            onShredFiles = { path ->
                shreddedPath = path
            }
        )

        // Verify initial state
        assertNotNull(container.pluginRef)
        assertNotNull(container.classLoaderRef)
        assertFalse(container.featureJob.isCancelled)

        // Execute Kill-Switch
        val canary = container.revokeAndPurge(reason = "FRAUD_TEST")

        // Assert 1: Strong references are immediately severed
        assertNull(container.pluginRef)
        assertNull(container.classLoaderRef)

        // Assert 2: All child coroutines are terminated
        assertTrue(container.featureJob.isCancelled)

        // Assert 3: Native resource unmount hook executed
        assertTrue(onCleanupCalled)

        // Assert 4: Disk shredding hook received correct install path
        assertEquals("/data/user/0/app/cache/plugins/sample_counter", shreddedPath)

        // Assert 5: Canary is returned for watchdog monitoring
        assertNotNull(canary)
    }
}
