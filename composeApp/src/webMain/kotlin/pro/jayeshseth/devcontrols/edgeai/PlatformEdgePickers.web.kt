package pro.jayeshseth.devcontrols.edgeai

import androidx.compose.runtime.Composable

@Composable
actual fun rememberModelFilePicker(onImported: (Result<String>) -> Unit): (() -> Unit)? = null

@Composable
actual fun rememberVoicePromptLauncher(
    onTranscribed: (String) -> Unit,
    onError: (String) -> Unit,
): (() -> Unit)? = null
