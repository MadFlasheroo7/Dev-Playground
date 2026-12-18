package pro.jayeshseth.communitystage

import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState

fun main() = application {
    val windowState = rememberWindowState(
        width = 1600.dp,
        height = 900.dp
    )

    Window(
        onCloseRequest = ::exitApplication,
        title = "Community Stage • BLRKOTLIN & BLRDROID",
        state = windowState
    ) {
        CommunityStageScreen(onBack = ::exitApplication)
    }
}
