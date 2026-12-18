package pro.jayeshseth.devcontrols.edgeai

import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.request.header
import io.ktor.client.request.prepareGet
import io.ktor.client.statement.bodyAsChannel
import io.ktor.http.HttpHeaders
import io.ktor.http.isSuccess
import io.ktor.utils.io.readAvailable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import java.io.File

actual object PlatformModelStorage {
    private val client by lazy { HttpClient(OkHttp) }

    private fun modelsDir(): File {
        val dir = File(System.getProperty("user.home", "."), ".cache/devcontrols/litertlm_models")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    actual fun modelsDirPath(): String = modelsDir().absolutePath

    actual fun resolveInstalledPath(fileName: String): String? {
        val file = File(modelsDir(), fileName)
        return if (file.exists() && file.length() > 0L) file.absolutePath else null
    }

    actual fun fileSizeMb(path: String): Float? {
        val f = File(path)
        return if (f.exists()) f.length() / (1024f * 1024f) else null
    }

    actual fun deleteFile(path: String): Boolean = runCatching { File(path).delete() }.getOrDefault(false)

    actual fun downloadModel(url: String, fileName: String, bearerToken: String?): Flow<DownloadProgress> = flow {
        val target = File(modelsDir(), fileName)
        val temp = File(modelsDir(), "$fileName.part")
        try {
            client.prepareGet(url) {
                if (!bearerToken.isNullOrBlank()) {
                    header(HttpHeaders.Authorization, "Bearer ${bearerToken.trim()}")
                }
            }.execute { response ->
                if (!response.status.isSuccess()) {
                    emit(DownloadProgress.Failed("HTTP ${response.status.value}: ${response.status.description}"))
                    return@execute
                }
                val total = response.headers[HttpHeaders.ContentLength]?.toLongOrNull()
                val channel = response.bodyAsChannel()
                val buffer = ByteArray(64 * 1024)
                var readTotal = 0L
                temp.outputStream().use { out ->
                    while (true) {
                        val count = channel.readAvailable(buffer, 0, buffer.size)
                        if (count <= 0) break
                        out.write(buffer, 0, count)
                        readTotal += count
                        emit(DownloadProgress.Running(readTotal, total))
                    }
                }
                if (target.exists()) target.delete()
                if (!temp.renameTo(target)) {
                    temp.copyTo(target, overwrite = true)
                    temp.delete()
                }
                emit(DownloadProgress.Completed(target.absolutePath))
            }
        } catch (t: Throwable) {
            temp.delete()
            emit(DownloadProgress.Failed(t.message ?: "Download failed"))
        }
    }.flowOn(Dispatchers.IO)
}
