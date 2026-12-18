package pro.jayeshseth.devcontrols.remotecompose

import org.junit.Test
import pro.jayeshseth.devcontrols.remotecompose.generator.DashboardAnalyticsDocumentGenerator
import pro.jayeshseth.devcontrols.remotecompose.generator.GlanceWidgetDocumentGenerator
import pro.jayeshseth.devcontrols.remotecompose.generator.InteractivePhysicsDocumentGenerator
import pro.jayeshseth.devcontrols.remotecompose.generator.PromoCardDocumentGenerator
import pro.jayeshseth.devcontrols.remotecompose.model.TemplateType
import pro.jayeshseth.devcontrols.remotecompose.pipeline.RemoteDocumentCodec
import pro.jayeshseth.devcontrols.remotecompose.pipeline.RemoteDocumentStore
import pro.jayeshseth.devcontrols.remotecompose.telemetry.RemoteTelemetryEngine
import java.io.File
import kotlin.test.*

class SerializationRoundTripTest {

    @Test
    fun testPromoCardBytecodeSerialization() {
        val bytes = PromoCardDocumentGenerator.generate(
            title = "Special Discount",
            discountTag = "SAVE50",
            initialCounter = 5
        )

        assertTrue(bytes.isNotEmpty(), "Bytecode payload should not be empty")
        assertEquals(RemoteDocumentCodec.MAGIC_BYTE_1, bytes[0], "First magic byte must be 'R'")
        assertEquals(RemoteDocumentCodec.MAGIC_BYTE_2, bytes[1], "Second magic byte must be 'C'")

        val disassembled = RemoteDocumentCodec.disassemble(bytes)
        assertEquals("RC", disassembled.header.magic)
        assertEquals(1, disassembled.header.apiLevel)
        assertTrue(disassembled.header.width > 0)
        assertTrue(disassembled.header.height > 0)
        assertTrue(disassembled.operations.isNotEmpty(), "Document should contain operations")

        val hasCounterState = disassembled.operations.any { it.opcode == RemoteDocumentCodec.OP_MUTABLE_INT }
        val hasCombinedAction = disassembled.operations.any { it.opcode == RemoteDocumentCodec.OP_COMBINED_ACTION }
        val hasAnimateFloat = disassembled.operations.any { it.opcode == RemoteDocumentCodec.OP_ANIMATE_FLOAT }

        assertTrue(hasCounterState, "Must declare mutable integer state for counter")
        assertTrue(hasCombinedAction, "Must declare combined action for local state + host dispatch")
        assertTrue(hasAnimateFloat, "Must declare animate float for color tween")
    }

    @Test
    fun testPhysicsRpnDocumentOperations() {
        val bytes = InteractivePhysicsDocumentGenerator.generate(
            initialPosition = 10,
            velocity = 5,
            boundaryWidth = 400
        )

        val disassembled = RemoteDocumentCodec.disassemble(bytes)
        val rpnOp = disassembled.operations.find { it.opcode == RemoteDocumentCodec.OP_RPN_EXPRESSION }
        assertNotNull(rpnOp, "Physics document must include an OP_RPN_EXPRESSION operation")
        assertTrue(rpnOp.details.contains("MOD"), "RPN stack program must contain modulo operator")
    }

    @Test
    fun testGlanceWidgetResponsiveScaling() {
        val compactBytes = GlanceWidgetDocumentGenerator.generate(isExpanded4x2 = false)
        val expandedBytes = GlanceWidgetDocumentGenerator.generate(isExpanded4x2 = true)

        val compactDoc = RemoteDocumentCodec.disassemble(compactBytes)
        val expandedDoc = RemoteDocumentCodec.disassemble(expandedBytes)

        assertEquals(170, compactDoc.header.width)
        assertEquals(340, expandedDoc.header.width)

        val compactFitBox = compactDoc.operations.find { it.opcode == RemoteDocumentCodec.OP_FITBOX }
        val expandedFitBox = expandedDoc.operations.find { it.opcode == RemoteDocumentCodec.OP_FITBOX }

        assertNotNull(compactFitBox)
        assertNotNull(expandedFitBox)
        assertTrue(compactFitBox.details.contains("Fit"))
        assertTrue(expandedFitBox.details.contains("Fill"))
    }

    @Test
    fun testDocumentStoreMemoryAndDiskCaching() {
        val tempDir = File.createTempFile("rc_store_test", "").apply {
            delete()
            mkdir()
        }

        try {
            val store = RemoteDocumentStore(tempDir)
            val testPayload = byteArrayOf(0x52, 0x43, 0x01, 0x00, 0x00, 0x00, 0x01, 0x00, 0x00, 0x00, 0x01, 0x00, 0x00, 0x00, 0x00, 0x00)

            store.store("promo_v1", testPayload)
            assertTrue(store.contains("promo_v1"))

            val retrieved = store.get("promo_v1")
            assertNotNull(retrieved)
            assertTrue(testPayload.contentEquals(retrieved))

            val stream = store.getInputStream("promo_v1")
            assertNotNull(stream)
            assertEquals(16, stream.available())

            // Test disk persistence
            val store2 = RemoteDocumentStore(tempDir)
            val fromDisk = store2.get("promo_v1")
            assertNotNull(fromDisk)
            assertTrue(testPayload.contentEquals(fromDisk))

            store.clear()
            assertFalse(store.contains("promo_v1"))
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun testCorruptPayloadValidation() {
        // Test truncated payload
        val truncated = byteArrayOf(0x52, 0x43, 0x01)
        assertFailsWith<IllegalArgumentException> {
            RemoteDocumentCodec.disassemble(truncated)
        }

        // Test invalid magic header
        val invalidMagic = ByteArray(20) { 0xFF.toByte() }
        assertFailsWith<IllegalArgumentException> {
            RemoteDocumentCodec.disassemble(invalidMagic)
        }
    }

    @Test
    fun testTelemetryInflationMeasurement() {
        val bytes = DashboardAnalyticsDocumentGenerator.generate()
        val inflateUs = RemoteTelemetryEngine.measureInflate(bytes)
        assertTrue(inflateUs >= 0L, "Inflate time should be non-negative")

        val emptyInflateUs = RemoteTelemetryEngine.measureInflate(ByteArray(0))
        assertEquals(0L, emptyInflateUs, "Empty buffer should yield 0 inflate time")
    }
}
