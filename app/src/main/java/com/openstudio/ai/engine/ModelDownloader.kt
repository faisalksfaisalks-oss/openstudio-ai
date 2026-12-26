package com.openstudio.ai.engine

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.openstudio.ai.model.DownloadState
import com.openstudio.ai.model.GgufModelSpec
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

class ModelDownloader(private val context: Context) {

    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    fun download(
        spec: GgufModelSpec,
        modelsDir: File,
        hfToken: String = ""
    ): Flow<DownloadState> = flow {
        if (!modelsDir.exists()) modelsDir.mkdirs()
        val finalFile = File(modelsDir, spec.fileName)
        val partFile = File(modelsDir, "${spec.fileName}.part")

        val existingBytes = if (partFile.exists()) partFile.length() else 0L
        emit(DownloadState(spec.id, existingBytes, spec.sizeBytes, 0L, isRunning = true))

        val reqBuilder = Request.Builder().url(spec.url).get()
        if (existingBytes > 0L) {
            reqBuilder.header("Range", "bytes=$existingBytes-")
        }
        if (hfToken.isNotBlank()) {
            reqBuilder.header("Authorization", "Bearer ${hfToken.trim()}")
        }

        try {
            client.newCall(reqBuilder.build()).execute().use { resp ->
                if (!resp.isSuccessful && resp.code != 206) {
                    emit(DownloadState(spec.id, existingBytes, spec.sizeBytes, 0L, false, "HTTP ${resp.code}"))
                    return@flow
                }
                val isResume = resp.code == 206 && existingBytes > 0L
                val body = resp.body ?: throw IllegalStateException("Empty download body")
                val contentLen = body.contentLength()
                val total = when {
                    isResume && contentLen > 0 -> existingBytes + contentLen
                    contentLen > 0 -> contentLen
                    else -> spec.sizeBytes
                }

                var downloaded = if (isResume) existingBytes else 0L
                var lastEmitTime = System.currentTimeMillis()
                var lastBytes = downloaded
                val buffer = ByteArray(64 * 1024)

                FileOutputStream(partFile, isResume).use { out ->
                    body.byteStream().use { input ->
                        while (true) {
                            val read = input.read(buffer)
                            if (read == -1) break
                            out.write(buffer, 0, read)
                            downloaded += read
                            val now = System.currentTimeMillis()
                            if (now - lastEmitTime >= 350L) {
                                val dt = (now - lastEmitTime).coerceAtLeast(1L)
                                val speed = ((downloaded - lastBytes) * 1000L) / dt
                                lastEmitTime = now
                                lastBytes = downloaded
                                emit(DownloadState(spec.id, downloaded, total, speed, isRunning = true))
                            }
                        }
                    }
                }
                if (finalFile.exists()) finalFile.delete()
                partFile.renameTo(finalFile)
                emit(DownloadState(spec.id, finalFile.length(), finalFile.length(), 0L, isRunning = false))
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            emit(DownloadState(spec.id, partFile.length(), spec.sizeBytes, 0L, false, e.message ?: "Download failed"))
        }
    }.flowOn(Dispatchers.IO)

    suspend fun importLocalGguf(uri: Uri, modelsDir: File): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            if (!modelsDir.exists()) modelsDir.mkdirs()
            val name = queryDisplayName(uri) ?: "imported_${System.currentTimeMillis()}.gguf"
            val safeName = name.replace(Regex("[^a-zA-Z0-9._-]"), "_")
            val dest = File(modelsDir, if (safeName.endsWith(".gguf", true)) safeName else "$safeName.gguf")
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(dest).use { out -> input.copyTo(out) }
            } ?: throw IllegalArgumentException("Could not open selected file.")
            if (dest.length() < 1_000_000L) {
                dest.delete()
                throw IllegalArgumentException("File is too small to be a valid GGUF model.")
            }
            dest
        }
    }

    private fun queryDisplayName(uri: Uri): String? {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) return c.getString(0)
        }
        return null
    }
}
