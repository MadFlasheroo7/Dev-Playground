package pro.jayeshseth.devcontrols.remotecompose.generator

import pro.jayeshseth.devcontrols.remotecompose.pipeline.RemoteDocumentCodec

/**
 * Generator producing Remote Compose enterprise dashboard analytics documents.
 * High-density operational metrics with coupled host event bindings.
 */
object DashboardAnalyticsDocumentGenerator {

    fun generate(): ByteArray {
        return RemoteDocumentCodec.DocumentBuilder(width = 380, height = 300)
            .startContainer(
                type = RemoteDocumentCodec.CONTAINER_COLUMN,
                paddingDp = 16,
                backgroundColorInt = 0xFF0F172A.toInt()
            )
            .startContainer(
                type = RemoteDocumentCodec.CONTAINER_ROW,
                paddingDp = 0,
                backgroundColorInt = 0
            )
            .addImage(
                name = "ic_analytics_pulse",
                widthDp = 28,
                heightDp = 28,
                tintColorInt = 0xFF10B981.toInt()
            )
            .addText(
                text = "Live Operations Dashboard",
                fontSizeSp = 18f,
                colorInt = 0xFFF8FAFC.toInt(),
                isBold = true
            )
            .endContainer()
            .addText(
                text = "Real-time edge telemetry with sub-millisecond document hydration.",
                fontSizeSp = 12f,
                colorInt = 0xFF94A3B8.toInt(),
                isBold = false
            )
            .startContainer(
                type = RemoteDocumentCodec.CONTAINER_ROW,
                paddingDp = 8,
                backgroundColorInt = 0xFF1E293B.toInt()
            )
            .addText(
                text = "Throughput: 142.8 MB/s (+12.4%)",
                fontSizeSp = 13f,
                colorInt = 0xFF38BDF8.toInt(),
                isBold = true
            )
            .endContainer()
            .startContainer(
                type = RemoteDocumentCodec.CONTAINER_ROW,
                paddingDp = 8,
                backgroundColorInt = 0xFF1E293B.toInt()
            )
            .addText(
                text = "Frame P99: 2.4 ms | Wire Comp: 5.8x",
                fontSizeSp = 13f,
                colorInt = 0xFF10B981.toInt(),
                isBold = true
            )
            .endContainer()
            .addButton(
                label = "Trigger Snapshot Diagnostic",
                actionId = "analytics.inspect.throughput",
                bgColorInt = 0xFF2563EB.toInt()
            )
            .endContainer()
            .build()
    }
}
