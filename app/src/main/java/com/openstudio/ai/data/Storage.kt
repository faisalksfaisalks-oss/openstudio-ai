package com.openstudio.ai.data

import android.content.Context
import com.openstudio.ai.model.AppLanguage
import com.openstudio.ai.model.AppSettings
import com.openstudio.ai.model.ChatMessage
import com.openstudio.ai.model.ChatMode
import com.openstudio.ai.model.ChatSession
import com.openstudio.ai.model.MessageRole
import com.openstudio.ai.model.VideoGenerationItem
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

class Storage(private val context: Context) {

    private val settingsFile = File(context.filesDir, "app_settings_v2.json")
    private val chatsFile = File(context.filesDir, "chat_sessions.json")
    private val videosFile = File(context.filesDir, "video_history.json")

    fun modelsDir(): File = File(context.getExternalFilesDir(null) ?: context.filesDir, "models").apply {
        if (!exists()) mkdirs()
    }

    fun videosDir(): File = File(context.filesDir, "videos").apply {
        if (!exists()) mkdirs()
    }

    fun loadSettings(): AppSettings {
        if (!settingsFile.exists()) {
            return AppSettings(comfyWorkflowJson = Catalog.defaultComfyWorkflowTemplate)
        }
        return runCatching {
            val j = JSONObject(settingsFile.readText())
            AppSettings(
                language = AppLanguage.entries.firstOrNull { it.code == j.optString("language") } ?: AppLanguage.EN,
                chatMode = ChatMode.entries.firstOrNull { it.name == j.optString("chatMode") } ?: ChatMode.ASTRA_BYOK,
                astraProviderId = j.optString("astraProviderId", "openai"),
                astraBaseUrl = j.optString("astraBaseUrl", "https://api.openai.com/v1"),
                astraApiKey = j.optString("astraApiKey", ""),
                astraModelId = j.optString("astraModelId", "gpt-6.3-astra"),
                metaApiKey = j.optString("metaApiKey", ""),
                cloudProviderId = j.optString("cloudProviderId", "openrouter"),
                cloudBaseUrl = j.optString("cloudBaseUrl", "https://openrouter.ai/api/v1"),
                cloudApiKey = j.optString("cloudApiKey", ""),
                cloudModelId = j.optString("cloudModelId", "z-ai/glm-5.3:free"),
                localServerUrl = j.optString("localServerUrl", "http://127.0.0.1:8080/v1"),
                localServerApiKey = j.optString("localServerApiKey", ""),
                localServerModelId = j.optString("localServerModelId", ""),
                hfToken = j.optString("hfToken", ""),
                comfyUiUrl = j.optString("comfyUiUrl", "http://192.168.1.10:8188"),
                customSpaceUrl = j.optString("customSpaceUrl", ""),
                systemPrompt = j.optString("systemPrompt", Catalog.systemPromptPresets.first().prompt),
                temperature = j.optDouble("temperature", 0.7).toFloat(),
                topP = j.optDouble("topP", 0.9).toFloat(),
                maxTokens = j.optInt("maxTokens", 1024),
                localThreads = j.optInt("localThreads", 4),
                localContextSize = j.optInt("localContextSize", 2048),
                loadedGgufPath = j.optString("loadedGgufPath", ""),
                comfyWorkflowJson = j.optString("comfyWorkflowJson", Catalog.defaultComfyWorkflowTemplate)
                    .ifBlank { Catalog.defaultComfyWorkflowTemplate },
                selectedVideoBackendId = j.optString("selectedVideoBackendId", "muse_video_2")
            )
        }.getOrElse {
            AppSettings(comfyWorkflowJson = Catalog.defaultComfyWorkflowTemplate)
        }
    }

    fun saveSettings(s: AppSettings) {
        val j = JSONObject().apply {
            put("language", s.language.code)
            put("chatMode", s.chatMode.name)
            put("astraProviderId", s.astraProviderId)
            put("astraBaseUrl", s.astraBaseUrl)
            put("astraApiKey", s.astraApiKey)
            put("astraModelId", s.astraModelId)
            put("metaApiKey", s.metaApiKey)
            put("cloudProviderId", s.cloudProviderId)
            put("cloudBaseUrl", s.cloudBaseUrl)
            put("cloudApiKey", s.cloudApiKey)
            put("cloudModelId", s.cloudModelId)
            put("localServerUrl", s.localServerUrl)
            put("localServerApiKey", s.localServerApiKey)
            put("localServerModelId", s.localServerModelId)
            put("hfToken", s.hfToken)
            put("comfyUiUrl", s.comfyUiUrl)
            put("customSpaceUrl", s.customSpaceUrl)
            put("systemPrompt", s.systemPrompt)
            put("temperature", s.temperature.toDouble())
            put("topP", s.topP.toDouble())
            put("maxTokens", s.maxTokens)
            put("localThreads", s.localThreads)
            put("localContextSize", s.localContextSize)
            put("loadedGgufPath", s.loadedGgufPath)
            put("comfyWorkflowJson", s.comfyWorkflowJson)
            put("selectedVideoBackendId", s.selectedVideoBackendId)
        }
        runCatching { settingsFile.writeText(j.toString(2)) }
    }

    fun loadSessions(): List<ChatSession> {
        if (!chatsFile.exists()) return emptyList()
        return runCatching {
            val arr = JSONArray(chatsFile.readText())
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val msgsArr = o.optJSONArray("messages") ?: JSONArray()
                    val msgs = buildList {
                        for (m in 0 until msgsArr.length()) {
                            val mo = msgsArr.getJSONObject(m)
                            add(
                                ChatMessage(
                                    id = mo.getString("id"),
                                    role = MessageRole.entries.firstOrNull { it.name == mo.optString("role") } ?: MessageRole.USER,
                                    content = mo.optString("content", ""),
                                    thinking = mo.optString("thinking", ""),
                                    modelTag = mo.optString("modelTag", ""),
                                    tokensPerSec = if (mo.has("tokensPerSec")) mo.optDouble("tokensPerSec").toFloat() else null,
                                    timestamp = mo.optLong("timestamp", System.currentTimeMillis())
                                )
                            )
                        }
                    }
                    add(
                        ChatSession(
                            id = o.getString("id"),
                            title = o.optString("title", "Chat"),
                            messages = msgs,
                            updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun saveSessions(sessions: List<ChatSession>) {
        val arr = JSONArray()
        sessions.take(50).forEach { s ->
            val o = JSONObject().apply {
                put("id", s.id)
                put("title", s.title)
                put("updatedAt", s.updatedAt)
                val ma = JSONArray()
                s.messages.takeLast(120).forEach { m ->
                    ma.put(JSONObject().apply {
                        put("id", m.id)
                        put("role", m.role.name)
                        put("content", m.content)
                        put("thinking", m.thinking)
                        put("modelTag", m.modelTag)
                        m.tokensPerSec?.let { put("tokensPerSec", it.toDouble()) }
                        put("timestamp", m.timestamp)
                    })
                }
                put("messages", ma)
            }
            arr.put(o)
        }
        runCatching { chatsFile.writeText(arr.toString()) }
    }

    fun loadVideos(): List<VideoGenerationItem> {
        if (!videosFile.exists()) return emptyList()
        return runCatching {
            val arr = JSONArray(videosFile.readText())
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val path = o.optString("localPath", "")
                    if (path.isNotBlank() && File(path).exists()) {
                        add(
                            VideoGenerationItem(
                                id = o.getString("id"),
                                prompt = o.optString("prompt", ""),
                                enhancedPrompt = o.optString("enhancedPrompt", ""),
                                backendTitle = o.optString("backendTitle", ""),
                                localPath = path,
                                seed = o.optLong("seed", 0L),
                                width = o.optInt("width", 1280),
                                height = o.optInt("height", 720),
                                durationSec = o.optDouble("durationSec", 4.0).toFloat(),
                                createdAt = o.optLong("createdAt", System.currentTimeMillis())
                            )
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    fun saveVideos(items: List<VideoGenerationItem>) {
        val arr = JSONArray()
        items.take(40).forEach { v ->
            arr.put(JSONObject().apply {
                put("id", v.id)
                put("prompt", v.prompt)
                put("enhancedPrompt", v.enhancedPrompt)
                put("backendTitle", v.backendTitle)
                put("localPath", v.localPath)
                put("seed", v.seed)
                put("width", v.width)
                put("height", v.height)
                put("durationSec", v.durationSec.toDouble())
                put("createdAt", v.createdAt)
            })
        }
        runCatching { videosFile.writeText(arr.toString()) }
    }
}
