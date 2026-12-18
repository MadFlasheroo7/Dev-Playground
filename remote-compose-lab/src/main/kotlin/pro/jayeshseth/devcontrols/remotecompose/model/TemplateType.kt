package pro.jayeshseth.devcontrols.remotecompose.model

/**
 * Standard templates available in the Remote Compose experiment lab.
 */
enum class TemplateType(
    val title: String,
    val description: String,
    val category: String
) {
    PROMO_CARD(
        title = "Promo Card",
        description = "Interactive promotion banner featuring client-side counter, image, and instant color tween.",
        category = "Marketing & SDUI"
    ),
    DASHBOARD_ANALYTICS(
        title = "Dashboard Analytics",
        description = "Multi-metric panel with key-performance stats, dynamic badges, and host click bindings.",
        category = "Enterprise SDUI"
    ),
    GLANCE_WIDGET(
        title = "Glance Widget (2x2 / 4x2)",
        description = "Responsive launcher widget document using RemoteFitBox scaling across boundary surfaces.",
        category = "System Surfaces"
    ),
    CANVAS_PHYSICS(
        title = "Interactive Physics & RPN",
        description = "Client-side stack math (RPN), modulo bouncing, and conditional branching without host IPC.",
        category = "Client Computing"
    )
}
