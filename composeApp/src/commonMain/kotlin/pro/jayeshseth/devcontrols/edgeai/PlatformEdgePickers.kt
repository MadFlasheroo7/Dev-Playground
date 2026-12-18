package pro.jayeshseth.devcontrols.edgeai

import androidx.compose.runtime.Composable

/**
 * Returns a launcher lambda to pick/import a local `.litertlm` model file,
 * or `null` on platforms where local model import is unsupported.
 */
@Composable
expect fun rememberModelFilePicker(onImported: (Result<String>) -> Unit): (() -> Unit)?

/**
 * Returns a launcher lambda to capture a spoken command via on-device/OS STT,
 * or `null` when voice input is unavailable on the current platform.
 */
@Composable
expect fun rememberVoicePromptLauncher(
    onTranscribed: (String) -> Unit,
    onError: (String) -> Unit,
): (() -> Unit)?
