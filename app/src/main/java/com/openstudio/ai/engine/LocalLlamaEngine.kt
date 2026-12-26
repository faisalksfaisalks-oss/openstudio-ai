package com.openstudio.ai.engine

import android.os.Build
import dev.ffmpegkit.llama.Llama
import dev.ffmpegkit.llama.LlamaConfig
import dev.ffmpegkit.llama.LlamaModel
import dev.ffmpegkit.llama.LlamaResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File

class LocalLlamaEngine {

    private val mutex = Mutex()
    private var loadedModel: LlamaModel? = null
    private var loadedPath: String = ""

    fun isArm64Supported(): Boolean =
        Build.SUPPORTED_ABIS.any { it.equals("arm64-v8a", ignoreCase = true) }

    fun currentLoadedPath(): String = loadedPath

    fun isModelLoaded(): Boolean = loadedModel?.isLoaded == true

    fun safeSystemInfo(): String {
        if (!isArm64Supported()) return "Unsupported ABI (${Build.SUPPORTED_ABIS.joinToString()}); arm64-v8a required."
        return runCatching { Llama.getSystemInfo() }
            .getOrElse { "llama.cpp info unavailable: ${it.message}" }
    }

    suspend fun loadModel(
        path: String,
        contextSize: Int = 2048,
        threads: Int = 4,
        temperature: Float = 0.7f,
        topP: Float = 0.9f
    ): Result<String> = withContext(Dispatchers.IO) {
        mutex.withLock {
            runCatching {
                if (!isArm64Supported()) {
                    throw UnsupportedOperationException("On-device llama.cpp requires an arm64-v8a Android phone.")
                }
                val file = File(path)
                if (!file.exists() || file.length() < 1_000_000L) {
                    throw IllegalArgumentException("GGUF file not found or incomplete: ${file.name}")
                }
                // Release previous model first to free RAM safely
                loadedModel?.let { prev ->
                    runCatching { Llama.releaseModel(prev) }
                }
                loadedModel = null
                loadedPath = ""

                val safeThreads = threads.coerceIn(1, Runtime.getRuntime().availableProcessors().coerceAtLeast(1))
                val safeCtx = contextSize.coerceIn(512, 8192)
                val config = LlamaConfig(
                    safeCtx,
                    safeThreads,
                    0, // CPU/NEON layers (free AAR build)
                    temperature.coerceIn(0f, 2f),
                    topP.coerceIn(0.1f, 1f),
                    40,
                    -1
                )
                val model = Llama.loadModel(file.absolutePath, config)
                loadedModel = model
                loadedPath = file.absolutePath
                file.name
            }
        }
    }

    suspend fun complete(
        prompt: String,
        systemPrompt: String,
        maxTokens: Int = 512
    ): Result<LlamaResult> = withContext(Dispatchers.IO) {
        mutex.withLock {
            runCatching {
                val model = loadedModel ?: throw IllegalStateException("No GGUF model loaded.")
                if (!model.isLoaded) throw IllegalStateException("GGUF model was released.")
                Llama.complete(
                    model,
                    prompt,
                    systemPrompt,
                    maxTokens.coerceIn(64, 2048)
                )
            }
        }
    }

    suspend fun release() = withContext(Dispatchers.IO) {
        mutex.withLock {
            loadedModel?.let { model ->
                runCatching { Llama.releaseModel(model) }
            }
            loadedModel = null
            loadedPath = ""
        }
    }
}
