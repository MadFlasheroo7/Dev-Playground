package pro.jayeshseth.devcontrols.remotecompose.generator

import pro.jayeshseth.devcontrols.remotecompose.pipeline.RemoteDocumentCodec

/**
 * Generator producing Remote Compose documents optimized for Launcher / Glance Widget surfaces.
 * Uses `RemoteFitBox` to adapt fluidly across standard 2x2 and 4x2 launcher grid boundaries.
 */
object GlanceWidgetDocumentGenerator {

    /**
     * Synthesizes binary bytecode for a Glance Launcher Widget document.
     */
    fun generate(
        isExpanded4x2: Boolean = false,
        cityName: String = "San Francisco",
        tempCelsius: Int = 22,
        weatherCondition: String = "Partly Cloudy"
    ): ByteArray {
        val width = if (isExpanded4x2) 340 else 170
        val height = 170
        val scaleMode = if (isExpanded4x2) RemoteDocumentCodec.FIT_FILL else RemoteDocumentCodec.FIT_FIT

        return RemoteDocumentCodec.DocumentBuilder(width = width, height = height)
            .startContainer(
                type = RemoteDocumentCodec.CONTAINER_BOX,
                paddingDp = 12,
                backgroundColorInt = 0xFF18181B.toInt()
            )
            // Add RemoteFitBox definition for launcher container scaling
            .addFitBox(
                scaleMode = scaleMode,
                targetWidth = width,
                targetHeight = height
            )
            .startContainer(
                type = RemoteDocumentCodec.CONTAINER_COLUMN,
                paddingDp = 8,
                backgroundColorInt = 0
            )
            .startContainer(
                type = RemoteDocumentCodec.CONTAINER_ROW,
                paddingDp = 0,
                backgroundColorInt = 0
            )
            .addImage(
                name = "ic_weather_cloud_sun",
                widthDp = 28,
                heightDp = 28,
                tintColorInt = 0xFFFACC15.toInt()
            )
            .addText(
                text = "$tempCelsius°C",
                fontSizeSp = 24f,
                colorInt = 0xFFFFFFFF.toInt(),
                isBold = true
            )
            .endContainer()
            .addText(
                text = weatherCondition,
                fontSizeSp = 12f,
                colorInt = 0xFF94A3B8.toInt(),
                isBold = false
            )
            .addText(
                text = cityName,
                fontSizeSp = 11f,
                colorInt = 0xFF64748B.toInt(),
                isBold = false
            )
            .addButton(
                label = if (isExpanded4x2) "Full Radar" else "Refresh",
                actionId = "widget.weather.refresh",
                bgColorInt = 0xFF3F3F46.toInt()
            )
            .endContainer()
            .endContainer()
            .build()
    }
}
