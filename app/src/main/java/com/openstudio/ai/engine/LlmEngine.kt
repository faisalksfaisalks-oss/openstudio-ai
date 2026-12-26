package com.openstudio.ai.engine

import com.openstudio.ai.model.ChatMessage
import com.openstudio.ai.model.LlmModelOption
import com.openstudio.ai.model.MessageRole
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.concurrent.TimeUnit

data class StreamChunk(
    val textDelta: String = "",
    val thinkingDelta: String = "",
    val done: Boolean = false
)

class LlmEngine {

    private val client = OkHttpClient.Builder()
        .connectTimeout(25, TimeUnit.SECONDS)
        .readTimeout(180, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    private val jsonMedia = "application/json; charset=utf-8".toMediaType()

    private fun normalizeBaseUrl(raw: String): String =
        raw.trim().trimEnd('/').removeSuffix("/chat/completions")

    suspend fun fetchModels(
        baseUrl: String,
        apiKey: String,
        onlyFreeForOpenRouter: Boolean = true
    ): Result<List<LlmModelOption>> = withContext(Dispatchers.IO) {
        runCatching {
            val base = normalizeBaseUrl(baseUrl)
            val reqBuilder = Request.Builder().url("$base/models").get()
            if (apiKey.isNotBlank()) {
                reqBuilder.header("Authorization", "Bearer ${apiKey.trim()}")
            }
            val resp = client.newCall(reqBuilder.build()).execute()
            val body = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                throw IllegalStateException("HTTP ${resp.code}: ${body.take(240)}")
            }
            val root = JSONObject(body)
            val data = root.optJSONArray("data") ?: JSONArray()
            val isOpenRouter = base.contains("openrouter.ai", ignoreCase = true)
            buildList {
                for (i in 0 until data.length()) {
                    val m = data.getJSONObject(i)
                    val id = m.optString("id", "").trim()
                    if (id.isEmpty()) continue
                    val isFree = id.endsWith(":free") || id == "openrouter/free"
                    if (isOpenRouter && onlyFreeForOpenRouter && !isFree) continue
                    val name = m.optString("name", id).ifBlank { id }
                    val ctx = m.optInt("context_length", 0)
                    val ctxLabel = when {
                        ctx >= 1_000_000 -> "${ctx / 1_000_000}M ctx"
                        ctx >= 1000 -> "${ctx / 1000}K ctx"
                        ctx > 0 -> "$ctx ctx"
                        else -> ""
                    }
                    val badges = buildList {
                        if (isFree) add("FREE")
                        val inputMods = m.optJSONObject("architecture")?.optJSONArray("input_modalities")
                        if (inputMods != null) {
                            for (j in 0 until inputMods.length()) {
                                if (inputMods.optString(j) == "image") add("VISION")
                            }
                        }
                    }
                    add(LlmModelOption(id = id, label = name, contextLabel = ctxLabel, badges = badges, isFree = isFree))
                }
            }.sortedByDescending { it.isFree }
        }
    }

    suspend fun testConnection(baseUrl: String, apiKey: String): Result<String> =
        fetchModels(baseUrl, apiKey, onlyFreeForOpenRouter = false).map { list ->
            val freeCount = list.count { it.isFree }
            if (freeCount > 0) "OK · ${list.size} models ($freeCount free)" else "OK · ${list.size} models found"
        }

    fun streamChat(
        baseUrl: String,
        apiKey: String,
        modelId: String,
        systemPrompt: String,
        messages: List<ChatMessage>,
        temperature: Float,
        topP: Float,
        maxTokens: Int
    ): Flow<StreamChunk> = flow {
        val base = normalizeBaseUrl(baseUrl)
        val url = "$base/chat/completions"

        val msgArray = JSONArray()
        if (systemPrompt.isNotBlank()) {
            msgArray.put(JSONObject().apply {
                put("role", "system")
                put("content", systemPrompt.trim())
            })
        }
        messages.takeLast(24).forEach { msg ->
            if (msg.role == MessageRole.SYSTEM) return@forEach
            val obj = JSONObject().apply {
                put("role", msg.role.apiRole)
                if (!msg.imageBase64.isNullOrBlank() && msg.role == MessageRole.USER) {
                    val parts = JSONArray().apply {
                        put(JSONObject().apply {
                            put("type", "text")
                            put("text", msg.content)
                        })
                        put(JSONObject().apply {
                            put("type", "image_url")
                            put("image_url", JSONObject().apply {
                                put("url", msg.imageBase64)
                            })
                        })
                    }
                    put("content", parts)
                } else {
                    put("content", msg.content)
                }
            }
            msgArray.put(obj)
        }

        val payload = JSONObject().apply {
            put("model", modelId.trim().ifBlank { "openrouter/free" })
            put("messages", msgArray)
            put("temperature", temperature.toDouble())
            put("top_p", topP.toDouble())
            put("max_tokens", maxTokens)
            put("stream", true)
        }

        val reqBuilder = Request.Builder()
            .url(url)
            .header("Content-Type", "application/json")
            .header("Accept", "text/event-stream")
            .post(payload.toString().toRequestBody(jsonMedia))

        if (apiKey.isNotBlank()) {
            reqBuilder.header("Authorization", "Bearer ${apiKey.trim()}")
        }
        if (base.contains("openrouter.ai", ignoreCase = true)) {
            reqBuilder.header("HTTP-Referer", "https://github.com/openstudio-ai/android")
            reqBuilder.header("X-Title", "OpenStudio AI")
        }

        client.newCall(reqBuilder.build()).execute().use { resp ->
            if (!resp.isSuccessful) {
                val errBody = resp.body?.string().orEmpty()
                val msg = runCatching {
                    JSONObject(errBody).optJSONObject("error")?.optString("message")
                }.getOrNull().orEmpty().ifBlank { errBody.take(300) }
                throw IllegalStateException("HTTP ${resp.code}: $msg")
            }

            val bodyStream = resp.body?.byteStream()
                ?: throw IllegalStateException("Empty response stream")
            val reader = BufferedReader(InputStreamReader(bodyStream, Charsets.UTF_8))

            // Fallback in case a local server ignores stream=true and returns plain JSON
            val contentType = resp.header("Content-Type").orEmpty()
            if (!contentType.contains("event-stream", ignoreCase = true) &&
                contentType.contains("json", ignoreCase = true)
            ) {
                val raw = reader.readText()
                val j = JSONObject(raw)
                val choice = j.optJSONArray("choices")?.optJSONObject(0)?.optJSONObject("message")
                val text = choice?.optString("content", "").orEmpty()
                val reasoning = choice?.optString("reasoning_content", "")
                    .orEmpty()
                    .ifBlank { choice?.optString("reasoning", "").orEmpty() }
                emit(StreamChunk(textDelta = text, thinkingDelta = reasoning, done = true))
                return@use
            }

            var inThinkTag = false
            val tagBuffer = StringBuilder()

            while (true) {
                val line = reader.readLine() ?: break
                val trimmed = line.trim()
                if (trimmed.isEmpty() || trimmed.startsWith(":")) continue
                if (!trimmed.startsWith("data:")) continue
                val dataStr = trimmed.removePrefix("data:").trim()
                if (dataStr == "[DONE]") break

                val json = runCatching { JSONObject(dataStr) }.getOrNull() ?: continue
                val err = json.optJSONObject("error")
                if (err != null) {
                    throw IllegalStateException(err.optString("message", dataStr))
                }
                val choice = json.optJSONArray("choices")?.optJSONObject(0) ?: continue
                val delta = choice.optJSONObject("delta") ?: choice.optJSONObject("message") ?: continue

                val reasoningDelta = delta.optString("reasoning_content", "")
                    .ifBlank { delta.optString("reasoning", "") }
                if (reasoningDelta.isNotEmpty() && reasoningDelta != "null") {
                    emit(StreamChunk(thinkingDelta = reasoningDelta))
                }

                val rawContent = if (delta.isNull("content")) "" else delta.optString("content", "")
                if (rawContent.isEmpty()) continue

                tagBuffer.append(rawContent)
                var buf = tagBuffer.toString()
                tagBuffer.clear()

                while (buf.isNotEmpty()) {
                    if (!inThinkTag) {
                        val openIdx = buf.indexOf("<think>")
                        if (openIdx >= 0) {
                            if (openIdx > 0) emit(StreamChunk(textDelta = buf.substring(0, openIdx)))
                            inThinkTag = true
                            buf = buf.substring(openIdx + 7)
                        } else if (buf.length < 7 && "<think>".startsWith(buf)) {
                            tagBuffer.append(buf)
                            break
                        } else {
                            emit(StreamChunk(textDelta = buf))
                            break
                        }
                    } else {
                        val closeIdx = buf.indexOf("</think>")
                        if (closeIdx >= 0) {
                            if (closeIdx > 0) emit(StreamChunk(thinkingDelta = buf.substring(0, closeIdx)))
                            inThinkTag = false
                            buf = buf.substring(closeIdx + 8)
                        } else if (buf.length < 8 && "</think>".startsWith(buf)) {
                            tagBuffer.append(buf)
                            break
                        } else {
                            emit(StreamChunk(thinkingDelta = buf))
                            break
                        }
                    }
                }
            }
            if (tagBuffer.isNotEmpty()) {
                if (inThinkTag) emit(StreamChunk(thinkingDelta = tagBuffer.toString()))
                else emit(StreamChunk(textDelta = tagBuffer.toString()))
            }
            emit(StreamChunk(done = true))
        }
    }.flowOn(Dispatchers.IO)

    suspend fun completeOnce(
        baseUrl: String,
        apiKey: String,
        modelId: String,
        systemPrompt: String,
        userPrompt: String,
        maxTokens: Int = 400
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val sb = StringBuilder()
            streamChat(
                baseUrl = baseUrl,
                apiKey = apiKey,
                modelId = modelId,
                systemPrompt = systemPrompt,
                messages = listOf(ChatMessage(id = "tmp", role = MessageRole.USER, content = userPrompt)),
                temperature = 0.7f,
                topP = 0.9f,
                maxTokens = maxTokens
            ).collect { chunk -> sb.append(chunk.textDelta) }
            sb.toString().trim()
        }
    }
}
