package pro.jayeshseth.devcontrols.edgeai

import androidx.compose.runtime.Composable
import javax.swing.JFileChooser
import javax.swing.filechooser.FileNameExtensionFilter

@Composable
actual fun rememberModelFilePicker(onImported: (Result<String>) -> Unit): (() -> Unit)? {
    return {
        val chooser = JFileChooser().apply {
            dialogTitle = "Select .litertlm model"
            fileFilter = FileNameExtensionFilter("LiteRT-LM models (*.litertlm)", "litertlm")
        }
        if (chooser.showOpenDialog(null) == JFileChooser.APPROVE_OPTION) {
            val file = chooser.selectedFile
            ModelRegistryStore.registerImportedModel(file.name, file.absolutePath)
            onImported(Result.success(file.absolutePath))
        }
    }
}

@Composable
actual fun rememberVoicePromptLauncher(
    onTranscribed: (String) -> Unit,
    onError: (String) -> Unit,
): (() -> Unit)? = null
