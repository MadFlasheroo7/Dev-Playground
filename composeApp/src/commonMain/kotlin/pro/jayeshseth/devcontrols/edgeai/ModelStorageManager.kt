package pro.jayeshseth.devcontrols.edgeai

import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import pro.jayeshseth.devcontrols.platform.PersistentStorage

sealed interface DownloadProgress {
    data class Running(val bytesRead: Long, val totalBytes: Long?) : DownloadProgress
    data class Completed(val localPath: String) : DownloadProgress
    data class Failed(val message: String) : DownloadProgress
}

/**
 * Platform-specific file operations for `.litertlm` models stored in app-private directories.
 */
expect object PlatformModelStorage {
    fun modelsDirPath(): String
    fun resolveInstalledPath(fileName: String): String?
    fun fileSizeMb(path: String): Float?
    fun deleteFile(path: String): Boolean
    fun downloadModel(url: String, fileName: String, bearerToken: String?): Flow<DownloadProgress>
}

object ModelRegistryStore {
    private const val KEY_CUSTOM_MODELS = "edgeai_custom_models_json"
    private const val KEY_SELECTED_MODEL_PATH = "edgeai_selected_model_path"
    private const val KEY_HF_TOKEN = "edgeai_hf_token"

    private val json = Json { ignoreUnknownKeys = true }

    fun loadAllModels(): List<EdgeModelEntry> {
        val raw = PersistentStorage.getString(KEY_CUSTOM_MODELS, "")
        val custom = if (raw.isBlank()) {
            emptyList()
        } else {
            runCatching { json.decodeFromString<List<EdgeModelEntry>>(raw) }.getOrDefault(emptyList())
        }
        return ModelCatalog.builtIn + custom
    }

    fun registerImportedModel(displayName: String, localPath: String): EdgeModelEntry {
        val fileName = localPath.substringAfterLast('/').substringAfterLast('\\')
        val sizeMb = PlatformModelStorage.fileSizeMb(localPath)?.toInt() ?: 0
        val entry = EdgeModelEntry(
            id = "custom-${fileName.hashCode()}",
            displayName = displayName.ifBlank { fileName },
            fileName = fileName,
            description = "Imported local .litertlm ($localPath)",
            approxSizeMb = sizeMb,
            contextWindow = 2048,
            defaultDownloadUrl = null,
            isCustomImported = true,
        )
        val existing = loadAllModels().filter { it.isCustomImported && it.fileName != fileName }
        PersistentStorage.saveString(KEY_CUSTOM_MODELS, json.encodeToString(existing + entry))
        saveSelectedModelPath(localPath)
        return entry
    }

    fun removeCustomModel(fileName: String) {
        val existing = loadAllModels().filter { it.isCustomImported && it.fileName != fileName }
        PersistentStorage.saveString(KEY_CUSTOM_MODELS, json.encodeToString(existing))
    }

    fun getSelectedModelPath(): String? =
        PersistentStorage.getString(KEY_SELECTED_MODEL_PATH, "").ifBlank { null }

    fun saveSelectedModelPath(path: String) {
        PersistentStorage.saveString(KEY_SELECTED_MODEL_PATH, path)
    }

    fun getHfToken(): String = PersistentStorage.getString(KEY_HF_TOKEN, "")

    fun saveHfToken(token: String) {
        PersistentStorage.saveString(KEY_HF_TOKEN, token.trim())
    }
}
