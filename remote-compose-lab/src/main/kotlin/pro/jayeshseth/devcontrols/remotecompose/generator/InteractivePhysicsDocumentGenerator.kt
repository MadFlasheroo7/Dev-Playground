package pro.jayeshseth.devcontrols.remotecompose.generator

import pro.jayeshseth.devcontrols.remotecompose.pipeline.RemoteDocumentCodec

/**
 * Generator demonstrating client-side computing in Remote Compose:
 * - Reverse Polish Notation (RPN) Stack expressions evaluated entirely inside the client player
 * - Modulo wrapping and boundary collision calculations
 * - Conditional branching (`RemoteBoolean`)
 * - Local state updates executing zero-IPC animation updates
 */
object InteractivePhysicsDocumentGenerator {

    /**
     * Synthesizes binary bytecode for an RPN physics engine document.
     */
    fun generate(
        initialPosition: Int = 40,
        velocity: Int = 12,
        boundaryWidth: Int = 320
    ): ByteArray {
        return RemoteDocumentCodec.DocumentBuilder(width = 380, height = 280)
            .startContainer(
                type = RemoteDocumentCodec.CONTAINER_COLUMN,
                paddingDp = 16,
                backgroundColorInt = 0xFF0B132B.toInt()
            )
            // State 1: Ball X Coordinate
            .addMutableInt(id = 1, initialValue = initialPosition)
            // State 2: Velocity
            .addMutableInt(id = 2, initialValue = velocity)
            // Header Row
            .startContainer(
                type = RemoteDocumentCodec.CONTAINER_ROW,
                paddingDp = 0,
                backgroundColorInt = 0
            )
            .addImage(
                name = "ic_physics_atom",
                widthDp = 30,
                heightDp = 30,
                tintColorInt = 0xFF38BDF8.toInt()
            )
            .addText(
                text = "Client-Side RPN Physics Engine",
                fontSizeSp = 16f,
                colorInt = 0xFF38BDF8.toInt(),
                isBold = true
            )
            .endContainer()
            .addText(
                text = "Physics simulation runs in C++ bytecode with zero Android MainThread IPC roundtrips.",
                fontSizeSp = 12f,
                colorInt = 0xFF94A3B8.toInt(),
                isBold = false
            )
            // RPN Stack Program: targetStateId = 1, expression: [State1, State2, ADD, boundaryWidth, MOD]
            .addRpnExpression(
                targetStateId = 1,
                rpnTokens = listOf("STATE_1", "STATE_2", "ADD", boundaryWidth.toString(), "MOD", "BRANCH_IF_ZERO")
            )
            // Action to apply external impulse
            .addCombinedAction(
                valueChangeStateId = 2,
                valueDelta = 4,
                hostActionId = "physics.impulse.add"
            )
            .startContainer(
                type = RemoteDocumentCodec.CONTAINER_ROW,
                paddingDp = 8,
                backgroundColorInt = 0
            )
            .addButton(
                label = "Apply Impulse (+4)",
                actionId = "physics.impulse.add",
                bgColorInt = 0xFF0284C7.toInt()
            )
            .addButton(
                label = "Reset Simulation",
                actionId = "physics.reset",
                bgColorInt = 0xFF475569.toInt()
            )
            .endContainer()
            .endContainer()
            .build()
    }
}
