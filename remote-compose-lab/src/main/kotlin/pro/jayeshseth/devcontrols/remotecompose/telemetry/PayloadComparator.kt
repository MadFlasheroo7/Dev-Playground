package pro.jayeshseth.devcontrols.remotecompose.telemetry

import pro.jayeshseth.devcontrols.remotecompose.model.TemplateType

/**
 * Benchmarks and computes payload efficiency comparisons between Remote Compose binary wire format
 * and industry standard SDUI formats (JSON, XML Layouts, Protobuf).
 */
object PayloadComparator {

    data class FormatComparison(
        val template: TemplateType,
        val remoteComposeBytes: Int,
        val jsonBytes: Int,
        val xmlBytes: Int,
        val protobufBytes: Int,
        val compressionVsJson: Float,
        val compressionVsXml: Float,
        val savingsPercentage: Float
    )

    /**
     * Generates equivalent representative JSON for a template to evaluate payload size.
     */
    fun generateEquivalentJson(template: TemplateType): String {
        return when (template) {
            TemplateType.PROMO_CARD -> """
                {
                  "type": "PROMO_CARD",
                  "version": 1,
                  "metadata": {
                    "width": 380,
                    "height": 260,
                    "padding": 16,
                    "backgroundColor": "#1E1E2E",
                    "cornerRadius": 16
                  },
                  "state": [
                    { "id": 1, "type": "int", "name": "localCounter", "initial": 0 },
                    { "id": 2, "type": "float", "name": "colorProgress", "initial": 0.0 }
                  ],
                  "animations": [
                    {
                      "stateId": 2,
                      "durationMs": 350,
                      "curve": "FAST_OUT_SLOW_IN",
                      "colorInterpolation": {
                        "from": "#FF6366F1",
                        "to": "#FFEC4899"
                      }
                    }
                  ],
                  "elements": [
                    {
                      "type": "Row",
                      "alignment": "CenterVertically",
                      "children": [
                        { "type": "Image", "asset": "ic_sale_tag", "width": 40, "height": 40, "tint": "#FFFFD700" },
                        { "type": "Text", "value": "Super Flash Sale 50% Off", "fontSize": 18, "weight": "bold", "color": "#FFFFFFFF" }
                      ]
                    },
                    {
                      "type": "Text",
                      "value": "Limited time offer. Tap Claim to collect instant credit points directly on device without host latency.",
                      "fontSize": 14,
                      "color": "#FFCBD5E1"
                    },
                    {
                      "type": "Button",
                      "label": "Claim Voucher",
                      "backgroundColor": "#FF6366F1",
                      "actions": {
                        "clientAction": { "stateId": 1, "operation": "INCREMENT", "step": 1 },
                        "hostAction": { "eventId": "promo.counter.increment", "payload": { "template": "PROMO_CARD", "version": 1 } }
                      }
                    }
                  ]
                }
            """.trimIndent()

            TemplateType.DASHBOARD_ANALYTICS -> """
                {
                  "type": "DASHBOARD_ANALYTICS",
                  "version": 1,
                  "grid": {
                    "columns": 2,
                    "padding": 16,
                    "backgroundColor": "#0F172A"
                  },
                  "cards": [
                    {
                      "title": "Real-time Throughput",
                      "metric": "142.8 MB/s",
                      "delta": "+12.4%",
                      "trend": "POSITIVE",
                      "actions": { "onTap": "analytics.inspect.throughput" }
                    },
                    {
                      "title": "Active Edge Nodes",
                      "metric": "64 / 64",
                      "delta": "100%",
                      "trend": "STABLE",
                      "actions": { "onTap": "analytics.inspect.nodes" }
                    },
                    {
                      "title": "Frame P99 Latency",
                      "metric": "2.4 ms",
                      "delta": "-0.8ms",
                      "trend": "POSITIVE",
                      "actions": { "onTap": "analytics.inspect.latency" }
                    },
                    {
                      "title": "Payload Compression",
                      "metric": "5.8x",
                      "delta": "+45%",
                      "trend": "POSITIVE",
                      "actions": { "onTap": "analytics.inspect.compression" }
                    }
                  ],
                  "footer": {
                    "text": "Live stream synchronized with device clock via Remote Compose pipeline",
                    "refreshIntervalMs": 500
                  }
                }
            """.trimIndent()

            TemplateType.GLANCE_WIDGET -> """
                {
                  "type": "GLANCE_WIDGET",
                  "version": 1,
                  "surfaces": [
                    {
                      "span": "2x2",
                      "minWidth": 170,
                      "minHeight": 170,
                      "fitBox": { "mode": "FIT_CENTER", "targetRatio": 1.0 },
                      "content": {
                        "icon": "weather_partly_cloudy",
                        "temperature": "24°C",
                        "condition": "Partly Cloudy",
                        "location": "San Francisco",
                        "quickAction": "widget.weather.refresh"
                      }
                    },
                    {
                      "span": "4x2",
                      "minWidth": 340,
                      "minHeight": 170,
                      "fitBox": { "mode": "FILL_WIDTH", "targetRatio": 2.0 },
                      "content": {
                        "icon": "weather_partly_cloudy",
                        "temperature": "24°C",
                        "high": "27°",
                        "low": "18°",
                        "condition": "Partly Cloudy with gentle breeze",
                        "hourlyForecast": [
                          { "time": "12 PM", "temp": "24°", "rain": "0%" },
                          { "time": "1 PM", "temp": "26°", "rain": "10%" },
                          { "time": "2 PM", "temp": "27°", "rain": "5%" },
                          { "time": "3 PM", "temp": "25°", "rain": "0%" }
                        ],
                        "quickAction": "widget.weather.openFull"
                      }
                    }
                  ]
                }
            """.trimIndent()

            TemplateType.CANVAS_PHYSICS -> """
                {
                  "type": "CANVAS_PHYSICS",
                  "version": 1,
                  "rpnStackProgram": {
                    "variables": [
                      { "name": "ballX", "type": "int", "initial": 20 },
                      { "name": "ballY", "type": "int", "initial": 50 },
                      { "name": "velX", "type": "int", "initial": 4 },
                      { "name": "velY", "type": "int", "initial": 3 },
                      { "name": "boundsWidth", "type": "int", "constant": 360 },
                      { "name": "boundsHeight", "type": "int", "constant": 240 }
                    ],
                    "stepExpression": {
                      "xNext": ["ballX", "velX", "ADD", "boundsWidth", "MOD"],
                      "yNext": ["ballY", "velY", "ADD", "boundsHeight", "MOD"],
                      "bounceCondition": ["ballX", "boundsWidth", "GREATER_THAN", "velX", "NEGATE", "velX", "IF_ELSE"]
                    },
                    "interactiveControls": [
                      { "label": "Impulse +5", "action": "physics.impulse", "step": 5 },
                      { "label": "Reset Stack", "action": "physics.reset" }
                    ]
                  }
                }
            """.trimIndent()
        }
    }

    /**
     * Estimates XML layout equivalent byte size for comparison.
     */
    fun estimateXmlBytes(template: TemplateType): Int {
        val jsonLen = generateEquivalentJson(template).toByteArray(Charsets.UTF_8).size
        // XML is typically 1.25x to 1.5x more verbose due to closing tags and namespaces
        return (jsonLen * 1.35f).toInt()
    }

    /**
     * Estimates Protobuf byte size for comparison.
     */
    fun estimateProtobufBytes(rcBytes: Int): Int {
        // Remote Compose bytecode is already varint/tag encoded, roughly equivalent to protobuf + 10%
        return (rcBytes * 1.15f).toInt()
    }

    /**
     * Generates complete side-by-side format comparison metrics.
     */
    fun compare(template: TemplateType, remoteComposeBytes: Int): FormatComparison {
        val jsonBytes = generateEquivalentJson(template).toByteArray(Charsets.UTF_8).size
        val xmlBytes = estimateXmlBytes(template)
        val protoBytes = estimateProtobufBytes(remoteComposeBytes)

        val safeRc = maxOf(1, remoteComposeBytes)
        val compressionVsJson = jsonBytes.toFloat() / safeRc
        val compressionVsXml = xmlBytes.toFloat() / safeRc
        val savings = ((jsonBytes - remoteComposeBytes).toFloat() / jsonBytes * 100f).coerceIn(0f, 99.9f)

        return FormatComparison(
            template = template,
            remoteComposeBytes = remoteComposeBytes,
            jsonBytes = jsonBytes,
            xmlBytes = xmlBytes,
            protobufBytes = protoBytes,
            compressionVsJson = compressionVsJson,
            compressionVsXml = compressionVsXml,
            savingsPercentage = savings
        )
    }
}
