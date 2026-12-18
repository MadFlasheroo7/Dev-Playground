package pro.jayeshseth.devcontrols.edgeai

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

actual object PlatformModelStorage {
    actual fun modelsDirPath(): String = ""
    actual fun resolveInstalledPath(fileName: String): String? = null
    actual fun fileSizeMb(path: String): Float? = null
    actual fun deleteFile(path: String): Boolean = false
    actual fun downloadModel(url: String, fileName: String, bearerToken: String?): Flow<DownloadProgress> =
        flowOf(DownloadProgress.Failed("Model downloads are unsupported in this iOS stub."))
}
