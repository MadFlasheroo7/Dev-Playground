package pro.jayeshseth.devcontrols.edgeai

import kotlinx.serialization.Serializable

/**
 * Gallery-style catalog entry describing a `.litertlm` model artifact.
 */
@Serializable
data class EdgeModelEntry(
    val id: String,
    val displayName: String,
    val fileName: String,
    val description: String,
    val approxSizeMb: Int,
    val contextWindow: Int,
    val defaultDownloadUrl: String?,
    val requiresHfAuth: Boolean = false,
    val isCustomImported: Boolean = false,
)

object ModelCatalog {
    val builtIn: List<EdgeModelEntry> = listOf(
        EdgeModelEntry(
            id = "devcontrols-fg270m-ekv2048",
            displayName = "DevControls Actions (FunctionGemma 270M)",
            fileName = "devcontrols_actions_q8_ekv2048.litertlm",
            description = "Custom fine-tuned 270M model for launch_app, check_for_updates, DevSettings, Kiosk/Cloak, ADB, and Haptics (2K KV cache).",
            approxSizeMb = 289,
            contextWindow = 2048,
            defaultDownloadUrl = null, // Import locally or paste custom HF/GitHub Release URL
            requiresHfAuth = false,
        ),
        EdgeModelEntry(
            id = "mobile-actions-q8-ekv1024",
            displayName = "Mobile Actions Baseline (FunctionGemma 270M)",
            fileName = "mobile_actions_q8_ekv1024.litertlm",
            description = "Google AI Edge Gallery baseline 270M model (Q8, 1K KV cache). Requires Hugging Face Gemma license acceptance & token.",
            approxSizeMb = 289,
            contextWindow = 1024,
            defaultDownloadUrl = "https://huggingface.co/litert-community/functiongemma-mobile-actions_q8_ekv1024.litertlm/resolve/main/mobile_actions_q8_ekv1024.litertlm",
            requiresHfAuth = true,
        ),
    )
}
