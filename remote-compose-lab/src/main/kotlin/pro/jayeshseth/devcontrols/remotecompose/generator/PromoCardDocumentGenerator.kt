package pro.jayeshseth.devcontrols.remotecompose.generator

import pro.jayeshseth.devcontrols.remotecompose.pipeline.RemoteDocumentCodec

/**
 * Generator for dynamic Promo Card SDUI documents.
 *
 * Implements the Remote Compose contract:
 * - Client-side state via `rememberMutableRemoteInt(0)`
 * - Instant client-driven color tween using `animateRemoteFloat`
 * - Asset rendering with `RemoteBasicImage` / `rememberRemoteImageBitmap`
 * - Coupled local state & host telemetry using:
 *   `combinedAction(valueChange(count, count + 1.ri), hostAction("promo.counter.increment".rs, count + 1.ri))`
 */
object PromoCardDocumentGenerator {

    /**
     * Synthesizes binary bytecode for a Promo Card document.
     */
    fun generate(
        title: String = "Super Flash Sale 50% Off",
        discountTag: String = "PROMO50",
        initialCounter: Int = 0,
        accentColorInt: Int = 0xFF6366F1.toInt()
    ): ByteArray {
        return RemoteDocumentCodec.DocumentBuilder(width = 380, height = 240)
            .startContainer(
                type = RemoteDocumentCodec.CONTAINER_COLUMN,
                paddingDp = 16,
                backgroundColorInt = 0xFF1E1E2E.toInt()
            )
            // State 1: Local client counter (e.g. rememberMutableRemoteInt(0))
            .addMutableInt(id = 1, initialValue = initialCounter)
            // Animate progress / color tween on state change without recomposition on host
            .addAnimateFloat(
                stateId = 1,
                durationMs = 350,
                colorFromInt = accentColorInt,
                colorToInt = 0xFFEC4899.toInt()
            )
            // Header Row: Icon + Title
            .startContainer(
                type = RemoteDocumentCodec.CONTAINER_ROW,
                paddingDp = 0,
                backgroundColorInt = 0
            )
            .addImage(
                name = "ic_sparkles",
                widthDp = 32,
                heightDp = 32,
                tintColorInt = 0xFFFFD700.toInt()
            )
            .addText(
                text = title,
                fontSizeSp = 18f,
                colorInt = 0xFFFFFFFF.toInt(),
                isBold = true
            )
            .endContainer()
            // Subtitle description
            .addText(
                text = "Special voucher code [$discountTag]. Tap below to increment your local reward score in real time.",
                fontSizeSp = 13f,
                colorInt = 0xFF94A3B8.toInt(),
                isBold = false
            )
            // Combined Action: Increment client State 1, and notify host with event
            .addCombinedAction(
                valueChangeStateId = 1,
                valueDelta = 1,
                hostActionId = "promo.counter.increment"
            )
            .addButton(
                label = "Claim +1 Point",
                actionId = "promo.counter.increment",
                bgColorInt = accentColorInt
            )
            .endContainer()
            .build()
    }
}
