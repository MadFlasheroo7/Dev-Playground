package pro.jayeshseth.devcontrols.remotecompose

import org.junit.Test
import pro.jayeshseth.devcontrols.remotecompose.generator.DashboardAnalyticsDocumentGenerator
import pro.jayeshseth.devcontrols.remotecompose.generator.GlanceWidgetDocumentGenerator
import pro.jayeshseth.devcontrols.remotecompose.generator.InteractivePhysicsDocumentGenerator
import pro.jayeshseth.devcontrols.remotecompose.generator.PromoCardDocumentGenerator
import pro.jayeshseth.devcontrols.remotecompose.model.TemplateType
import pro.jayeshseth.devcontrols.remotecompose.pipeline.RemoteDocumentCodec
import pro.jayeshseth.devcontrols.remotecompose.telemetry.PayloadComparator
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PayloadEfficiencyBenchmarkTest {

    @Test
    fun testPromoCardCompressionEfficiency() {
        val rcBytes = PromoCardDocumentGenerator.generate()
        val comparison = PayloadComparator.compare(TemplateType.PROMO_CARD, rcBytes.size)

        assertTrue(
            comparison.remoteComposeBytes < comparison.jsonBytes,
            "Remote Compose bytecode (${comparison.remoteComposeBytes} B) must be smaller than JSON (${comparison.jsonBytes} B)"
        )

        assertTrue(
            comparison.compressionVsJson >= 2.0f,
            "Remote Compose must achieve at least 2x compression vs JSON (was ${comparison.compressionVsJson}x)"
        )

        assertTrue(
            comparison.savingsPercentage > 50.0f,
            "Payload savings percentage should exceed 50% (was ${comparison.savingsPercentage}%)"
        )
    }

    @Test
    fun testDashboardAnalyticsCompressionEfficiency() {
        val rcBytes = DashboardAnalyticsDocumentGenerator.generate()
        val comparison = PayloadComparator.compare(TemplateType.DASHBOARD_ANALYTICS, rcBytes.size)

        assertTrue(comparison.remoteComposeBytes < comparison.jsonBytes)
        assertTrue(comparison.compressionVsJson >= 2.0f)
        assertTrue(comparison.savingsPercentage > 50.0f)
    }

    @Test
    fun testGlanceWidgetCompressionEfficiency() {
        val rcBytes = GlanceWidgetDocumentGenerator.generate(isExpanded4x2 = true)
        val comparison = PayloadComparator.compare(TemplateType.GLANCE_WIDGET, rcBytes.size)

        assertTrue(comparison.remoteComposeBytes < comparison.jsonBytes)
        assertTrue(comparison.compressionVsJson >= 2.0f)
        assertTrue(comparison.savingsPercentage > 50.0f)
    }

    @Test
    fun testPhysicsRpnCompressionEfficiency() {
        val rcBytes = InteractivePhysicsDocumentGenerator.generate()
        val comparison = PayloadComparator.compare(TemplateType.CANVAS_PHYSICS, rcBytes.size)

        assertTrue(comparison.remoteComposeBytes < comparison.jsonBytes)
        assertTrue(comparison.compressionVsJson >= 2.0f)
        assertTrue(comparison.savingsPercentage > 50.0f)
    }

    @Test
    fun testHexDumpFormatting() {
        val testBytes = byteArrayOf(
            0x52, 0x43, 0x01, 0x00,
            0x00, 0x00, 0x01, 0x40,
            0x00, 0x00, 0x00, 0xF0.toByte(),
            0x00, 0x00, 0x00, 0x05
        )

        val hexDump = RemoteDocumentCodec.formatHexDump(testBytes)
        assertTrue(hexDump.contains("00000000:"), "Hex dump must contain starting offset")
        assertTrue(hexDump.contains("52 43 01 00"), "Hex dump must contain hex octets")
        assertTrue(hexDump.contains("|RC"), "Hex dump must contain ASCII representation")
    }
}
