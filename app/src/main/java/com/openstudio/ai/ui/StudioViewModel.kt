package com.openstudio.ai.ui

import android.app.ActivityManager
import android.app.Application
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.StatFs
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.openstudio.ai.data.Catalog
import com.openstudio.ai.data.Storage
import com.openstudio.ai.engine.LlmEngine
import com.openstudio.ai.engine.LocalLlamaEngine
import com.openstudio.ai.engine.ModelDownloader
import com.openstudio.ai.engine.VideoEngine
import com.openstudio.ai.engine.VideoGenRequest
import com.openstudio.ai.model.AppLanguage
import com.openstudio.ai.model.AppSettings
import com.openstudio.ai.model.ChatMessage
import com.openstudio.ai.model.ChatMode
import com.openstudio.ai.model.ChatSession
import com.openstudio.ai.model.DownloadState
import com.openstudio.ai.model.GgufModelSpec
import com.openstudio.ai.model.LlmModelOption
import com.openstudio.ai.model.MessageRole
import com.openstudio.ai.model.StudioTab
import com.openstudio.ai.model.VideoBackend
import com.openstudio.ai.model.VideoGenProgress
import com.openstudio.ai.model.VideoGenerationItem
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID

data class StudioUiState(
    val activeTab: StudioTab = StudioTab.HOME,
    val settings: AppSettings = AppSettings(),
    val sessions: List<ChatSession> = emptyList(),
    val activeSessionId: String = "",
    val isGeneratingChat: Boolean = false,
    val cloudModels: List<LlmModelOption> = Catalog.defaultFreeOpenRouterModels,
    val localServerModels: List<LlmModelOption> = emptyList(),
    val isRefreshingModels: Boolean = false,
    val loadedGgufPath: String = "",
    val isLoadingGguf: Boolean = false,
    val downloadedFiles: List<File> = emptyList(),
    val downloads: Map<String, DownloadState> = emptyMap(),
    val videoHistory: List<VideoGenerationItem> = emptyList(),
    val selectedVideoPath: String = "",
    val videoProgress: VideoGenProgress = VideoGenProgress(),
    val isEnhancingPrompt: Boolean = false,
    val toastMessage: String? = null,
    val connectionTestResult: String = "",
    val spaceProbeResult: String = "",
    val llamaSysInfo: String = ""
) {
    val activeSession: ChatSession?
        get() = sessions.firstOrNull { it.id == activeSessionId }
}

class StudioViewModel(app: Application) : AndroidViewModel(app) {

    private val storage = Storage(app)
    private val llmEngine = LlmEngine()
    private val localLlama = LocalLlamaEngine()
    private val videoEngine = VideoEngine(app)
    private val downloader = ModelDownloader(app)

    private val _state = MutableStateFlow(StudioUiState())
    val state: StateFlow<StudioUiState> = _state.asStateFlow()

    private var chatJob: Job? = null
    private var videoJob: Job? = null
    private var timerJob: Job? = null
    private val downloadJobs = mutableMapOf<String, Job>()

    init {
        val loadedSettings = storage.loadSettings()
        val loadedSessions = storage.loadSessions().ifEmpty { listOf(newEmptySession()) }
        val loadedVideos = storage.loadVideos()
        _state.update {
            it.copy(
                settings = loadedSettings,
                sessions = loadedSessions,
                activeSessionId = loadedSessions.first().id,
                videoHistory = loadedVideos,
                selectedVideoPath = loadedVideos.firstOrNull()?.localPath.orEmpty(),
                downloadedFiles = listGgufFiles(),
                llamaSysInfo = localLlama.safeSystemInfo()
            )
        }
    }

    private fun newEmptySession(): ChatSession = ChatSession(
        id = UUID.randomUUID().toString(),
        title = "New Conversation",
        messages = emptyList(),
        updatedAt = System.currentTimeMillis()
    )

    fun setTab(tab: StudioTab) {
        _state.update { it.copy(activeTab = tab) }
    }

    fun launchAstraChat() {
        updateSettings { it.copy(chatMode = ChatMode.ASTRA_BYOK) }
        setTab(StudioTab.CHAT)
    }

    fun launchFreeChat() {
        updateSettings { it.copy(chatMode = ChatMode.CLOUD_FREE) }
        setTab(StudioTab.CHAT)
    }

    fun launchVideoBackend(backend: VideoBackend) {
        updateSettings { it.copy(selectedVideoBackendId = backend.id) }
        setTab(StudioTab.VIDEO)
    }

    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        val updated = transform(_state.value.settings)
        storage.saveSettings(updated)
        _state.update { it.copy(settings = updated) }
    }

    fun clearToast() { _state.update { it.copy(toastMessage = null) } }
    fun showToast(msg: String) { _state.update { it.copy(toastMessage = msg) } }

    fun createNewChat() {
        val s = newEmptySession()
        val nextList = listOf(s) + _state.value.sessions
        storage.saveSessions(nextList)
        _state.update { it.copy(sessions = nextList, activeSessionId = s.id) }
    }

    fun selectChat(sessionId: String) { _state.update { it.copy(activeSessionId = sessionId) } }

    fun deleteChat(sessionId: String) {
        val remaining = _state.value.sessions.filterNot { it.id == sessionId }
        val finalList = remaining.ifEmpty { listOf(newEmptySession()) }
        storage.saveSessions(finalList)
        val activeId = if (_state.value.activeSessionId == sessionId) finalList.first().id else _state.value.activeSessionId
        _state.update { it.copy(sessions = finalList, activeSessionId = activeId) }
    }

    fun stopChatGeneration() {
        chatJob?.cancel()
        chatJob = null
        _state.update { it.copy(isGeneratingChat = false) }
    }

    fun encodeChatImage(uri: Uri): String? =
        runCatching { videoEngine.uriToJpegDataUri(uri, maxDim = 1024, quality = 82) }.getOrNull()

    fun sendChatMessage(text: String, imageBase64: String? = null) {
        val prompt = text.trim()
        if (prompt.isEmpty() && imageBase64 == null) return
        if (_state.value.isGeneratingChat) return

        val settings = _state.value.settings
        val sessionId = _state.value.activeSessionId
        val userMsg = ChatMessage(
            id = UUID.randomUUID().toString(),
            role = MessageRole.USER,
            content = prompt.ifEmpty { "Analyze this image." },
            imageBase64 = imageBase64
        )
        val modelTag = when (settings.chatMode) {
            ChatMode.ASTRA_BYOK -> settings.astraModelId.ifBlank { "gpt-6.3-astra" }
            ChatMode.CLOUD_FREE -> settings.cloudModelId.ifBlank { "openrouter/free" }
            ChatMode.LOCAL_SERVER -> settings.localServerModelId.ifBlank { "local-server" }
            ChatMode.ON_DEVICE -> File(_state.value.loadedGgufPath).name.ifBlank { "on-device" }
        }
        val assistantMsgId = UUID.randomUUID().toString()
        val placeholder = ChatMessage(id = assistantMsgId, role = MessageRole.ASSISTANT, content = "", modelTag = modelTag)

        mutateSession(sessionId) { session ->
            val newTitle = if (session.messages.isEmpty()) prompt.take(38).ifBlank { "Image Session" } else session.title
            session.copy(title = newTitle, messages = session.messages + userMsg + placeholder, updatedAt = System.currentTimeMillis())
        }

        val conversationForApi = _state.value.activeSession?.messages?.dropLast(1).orEmpty()
        _state.update { it.copy(isGeneratingChat = true) }

        chatJob = viewModelScope.launch {
            when (settings.chatMode) {
                ChatMode.ON_DEVICE -> {
                    if (!localLlama.isModelLoaded()) {
                        updateAssistantMsg(sessionId, assistantMsgId, "No offline GGUF model loaded. Open the Models tab to download/import and load one.")
                        _state.update { it.copy(isGeneratingChat = false) }
                        return@launch
                    }
                    val formatted = buildLocalPrompt(conversationForApi)
                    localLlama.complete(formatted, settings.systemPrompt, settings.maxTokens.coerceAtMost(1024))
                        .onSuccess { lr ->
                            val (think, clean) = splitThinkTags(lr.text)
                            updateAssistantMsg(sessionId, assistantMsgId, clean.ifBlank { lr.text.trim() }, think, lr.tokensPerSecond)
                        }
                        .onFailure { err -> updateAssistantMsg(sessionId, assistantMsgId, "Local error: ${err.message}") }
                    _state.update { it.copy(isGeneratingChat = false) }
                }

                ChatMode.ASTRA_BYOK, ChatMode.CLOUD_FREE, ChatMode.LOCAL_SERVER -> {
                    val (baseUrl, apiKey, modelId) = when (settings.chatMode) {
                        ChatMode.ASTRA_BYOK -> Triple(
                            settings.astraBaseUrl,
                            settings.astraApiKey.ifBlank {
                                if (settings.astraBaseUrl.contains("openrouter.ai")) settings.cloudApiKey else ""
                            },
                            settings.astraModelId.ifBlank { "gpt-6.3-astra" }
                        )
                        ChatMode.CLOUD_FREE -> Triple(settings.cloudBaseUrl, settings.cloudApiKey, settings.cloudModelId.ifBlank { "openrouter/free" })
                        else -> Triple(settings.localServerUrl, settings.localServerApiKey, settings.localServerModelId.ifBlank { "local" })
                    }

                    if (settings.chatMode == ChatMode.ASTRA_BYOK && apiKey.isBlank()) {
                        updateAssistantMsg(
                            sessionId, assistantMsgId,
                            "GPT-6.3 Astra requires your own OpenAI (or OpenRouter) API key.\n\nGo to Settings → GPT-6.3 Astra API Key and paste your key, or switch to Free Cloud for \$0 open-weights models like GLM 5.3 & Gemma 4."
                        )
                        _state.update { it.copy(isGeneratingChat = false) }
                        return@launch
                    }
                    if (settings.chatMode == ChatMode.CLOUD_FREE && apiKey.isBlank()) {
                        updateAssistantMsg(
                            sessionId, assistantMsgId,
                            "Add a free OpenRouter API key in Settings (\$0, no card needed) to unlock GLM 5.3, Nemotron 550B & Gemma 4 — or switch to Offline GGUF / Local Server."
                        )
                        _state.update { it.copy(isGeneratingChat = false) }
                        return@launch
                    }

                    val textBuf = StringBuilder()
                    val thinkBuf = StringBuilder()
                    try {
                        llmEngine.streamChat(
                            baseUrl = baseUrl,
                            apiKey = apiKey,
                            modelId = modelId,
                            systemPrompt = settings.systemPrompt,
                            messages = conversationForApi,
                            temperature = settings.temperature,
                            topP = settings.topP,
                            maxTokens = settings.maxTokens
                        ).collect { chunk ->
                            if (chunk.thinkingDelta.isNotEmpty()) thinkBuf.append(chunk.thinkingDelta)
                            if (chunk.textDelta.isNotEmpty()) textBuf.append(chunk.textDelta)
                            updateAssistantMsg(sessionId, assistantMsgId, textBuf.toString(), thinkBuf.toString())
                        }
                    } catch (ce: CancellationException) {
                        throw ce
                    } catch (e: Exception) {
                        val prev = textBuf.toString()
                        val msg = "\n\nError: ${e.message ?: "Request failed"}"
                        updateAssistantMsg(sessionId, assistantMsgId, if (prev.isBlank()) msg.trim() else prev + msg, thinkBuf.toString())
                    } finally {
                        _state.update { it.copy(isGeneratingChat = false) }
                    }
                }
            }
        }
    }

    private fun buildLocalPrompt(messages: List<ChatMessage>): String {
        val recent = messages.takeLast(8)
        if (recent.size == 1) return recent.first().content
        return buildString {
            recent.dropLast(1).forEach { m ->
                append("${if (m.role == MessageRole.USER) "User" else "Assistant"}: ${m.content}\n")
            }
            append("User: ${recent.last().content}")
        }
    }

    private fun splitThinkTags(raw: String): Pair<String, String> {
        val start = raw.indexOf("<think>")
        val end = raw.indexOf("</think>")
        return if (start >= 0 && end > start) {
            raw.substring(start + 7, end).trim() to (raw.substring(0, start) + raw.substring(end + 8)).trim()
        } else "" to raw.trim()
    }

    private fun mutateSession(sessionId: String, block: (ChatSession) -> ChatSession) {
        val updated = _state.value.sessions.map { if (it.id == sessionId) block(it) else it }
        storage.saveSessions(updated)
        _state.update { it.copy(sessions = updated) }
    }

    private fun updateAssistantMsg(sessionId: String, msgId: String, content: String, thinking: String = "", tokPerSec: Float? = null) {
        _state.update { cur ->
            val next = cur.sessions.map { s ->
                if (s.id != sessionId) s
                else s.copy(messages = s.messages.map { m ->
                    if (m.id != msgId) m else m.copy(content = content, thinking = thinking, tokensPerSec = tokPerSec ?: m.tokensPerSec)
                })
            }
            storage.saveSessions(next)
            cur.copy(sessions = next)
        }
    }

    fun refreshRemoteModels(isLocal: Boolean) {
        val s = _state.value.settings
        val baseUrl = if (isLocal) s.localServerUrl else s.cloudBaseUrl
        val apiKey = if (isLocal) s.localServerApiKey else s.cloudApiKey
        _state.update { it.copy(isRefreshingModels = true) }
        viewModelScope.launch {
            llmEngine.fetchModels(baseUrl, apiKey, onlyFreeForOpenRouter = !isLocal)
                .onSuccess { list ->
                    _state.update { cur ->
                        if (isLocal) cur.copy(localServerModels = list, isRefreshingModels = false)
                        else cur.copy(cloudModels = list.ifEmpty { Catalog.defaultFreeOpenRouterModels }, isRefreshingModels = false)
                    }
                    showToast("Loaded ${list.size} live models")
                }
                .onFailure { err ->
                    _state.update { it.copy(isRefreshingModels = false) }
                    showToast("Refresh failed: ${err.message}")
                }
        }
    }

    fun testConnection(target: String) {
        val s = _state.value.settings
        val (url, key) = when (target) {
            "astra" -> s.astraBaseUrl to s.astraApiKey
            "local" -> s.localServerUrl to s.localServerApiKey
            else -> s.cloudBaseUrl to s.cloudApiKey
        }
        _state.update { it.copy(connectionTestResult = "Testing $target...") }
        viewModelScope.launch {
            val res = llmEngine.testConnection(url, key)
            _state.update { it.copy(connectionTestResult = res.getOrElse { e -> "Error: ${e.message}" }) }
        }
    }

    // --- GGUF Models ---

    private fun listGgufFiles(): List<File> =
        storage.modelsDir().listFiles()?.filter { it.extension.equals("gguf", true) }?.sortedBy { it.name }.orEmpty()

    fun startGgufDownload(spec: GgufModelSpec) {
        if (downloadJobs[spec.id]?.isActive == true) return
        downloadJobs[spec.id] = viewModelScope.launch {
            downloader.download(spec, storage.modelsDir(), _state.value.settings.hfToken).collect { ds ->
                _state.update { cur ->
                    cur.copy(
                        downloads = cur.downloads + (spec.id to ds),
                        downloadedFiles = if (!ds.isRunning && ds.error == null) listGgufFiles() else cur.downloadedFiles
                    )
                }
                if (!ds.isRunning && ds.error == null) showToast("${spec.name} ready!")
            }
        }
    }

    fun cancelGgufDownload(modelId: String) {
        downloadJobs[modelId]?.cancel()
        downloadJobs.remove(modelId)
        _state.update { cur ->
            val old = cur.downloads[modelId]
            if (old != null) cur.copy(downloads = cur.downloads + (modelId to old.copy(isRunning = false))) else cur
        }
    }

    fun importGgufFromUri(uri: Uri) {
        viewModelScope.launch {
            showToast("Importing GGUF...")
            downloader.importLocalGguf(uri, storage.modelsDir())
                .onSuccess { f ->
                    _state.update { it.copy(downloadedFiles = listGgufFiles()) }
                    showToast("Imported ${f.name}")
                }
                .onFailure { e -> showToast("Import failed: ${e.message}") }
        }
    }

    fun loadGguf(file: File) {
        val s = _state.value.settings
        _state.update { it.copy(isLoadingGguf = true) }
        viewModelScope.launch {
            localLlama.loadModel(file.absolutePath, s.localContextSize, s.localThreads, s.temperature, s.topP)
                .onSuccess { name ->
                    updateSettings { it.copy(loadedGgufPath = file.absolutePath, chatMode = ChatMode.ON_DEVICE) }
                    _state.update { it.copy(loadedGgufPath = file.absolutePath, isLoadingGguf = false) }
                    showToast("Loaded $name")
                }
                .onFailure { e ->
                    _state.update { it.copy(isLoadingGguf = false) }
                    showToast("Load failed: ${e.message}")
                }
        }
    }

    fun unloadGguf() {
        viewModelScope.launch {
            localLlama.release()
            _state.update { it.copy(loadedGgufPath = "") }
            showToast("Unloaded model")
        }
    }

    fun deleteGguf(file: File) {
        viewModelScope.launch {
            if (_state.value.loadedGgufPath == file.absolutePath) {
                localLlama.release()
                _state.update { it.copy(loadedGgufPath = "") }
            }
            file.delete()
            _state.update { it.copy(downloadedFiles = listGgufFiles()) }
            showToast("Deleted ${file.name}")
        }
    }

    // --- Video Studio ---

    fun enhanceVideoPrompt(rawPrompt: String, onEnhanced: (String) -> Unit) {
        val input = rawPrompt.trim()
        if (input.isEmpty()) return
        val s = _state.value.settings
        _state.update { it.copy(isEnhancingPrompt = true) }
        viewModelScope.launch {
            val sysPrompt = "Rewrite the user's video concept into ONE rich cinematic English prompt for Meta Muse Video 2 / LTX-2.5. Specify subject, action, camera movement, lighting, dialogue in quotes (if any), and ambient audio/SFX. Return only the prompt."
            val result = when {
                s.chatMode == ChatMode.ON_DEVICE && localLlama.isModelLoaded() ->
                    localLlama.complete(input, sysPrompt, 260).map { splitThinkTags(it.text).second }
                s.astraApiKey.isNotBlank() ->
                    llmEngine.completeOnce(s.astraBaseUrl, s.astraApiKey, s.astraModelId, sysPrompt, input, 280)
                s.cloudApiKey.isNotBlank() ->
                    llmEngine.completeOnce(s.cloudBaseUrl, s.cloudApiKey, s.cloudModelId.ifBlank { "openrouter/free" }, sysPrompt, input, 280)
                s.chatMode == ChatMode.LOCAL_SERVER ->
                    llmEngine.completeOnce(s.localServerUrl, s.localServerApiKey, s.localServerModelId.ifBlank { "local" }, sysPrompt, input, 280)
                else -> Result.failure(IllegalStateException("Add an API key in Settings or load a GGUF model to use AI Enhance."))
            }
            _state.update { it.copy(isEnhancingPrompt = false) }
            result.onSuccess { text ->
                if (text.isNotBlank()) {
                    onEnhanced(text.trim().removeSurrounding("\""))
                    showToast("Prompt enhanced!")
                }
            }.onFailure { err -> showToast(err.message ?: "Enhance failed") }
        }
    }

    fun generateVideo(
        backend: VideoBackend,
        prompt: String,
        negativePrompt: String,
        startImageUri: Uri?,
        endImageUri: Uri?,
        ratioCode: String,
        width: Int,
        height: Int,
        durationSec: Float,
        steps: Int,
        seed: Long,
        randomizeSeed: Boolean,
        autoLength: Boolean,
        enhanceOnServer: Boolean,
        decoder: String,
        cameraLora: String,
        comfyWorkflowJson: String
    ) {
        if (prompt.isBlank()) {
            showToast("Enter a cinematic prompt first.")
            return
        }
        val s = _state.value.settings
        _state.update {
            it.copy(videoProgress = VideoGenProgress(isGenerating = true, statusText = "Connecting to ${backend.title}...", elapsedSec = 0))
        }
        videoJob?.cancel()
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (true) {
                delay(1000)
                _state.update { cur ->
                    if (!cur.videoProgress.isGenerating) cur
                    else cur.copy(videoProgress = cur.videoProgress.copy(elapsedSec = cur.videoProgress.elapsedSec + 1))
                }
            }
        }
        videoJob = viewModelScope.launch {
            val req = VideoGenRequest(
                backend = backend,
                prompt = prompt.trim(),
                negativePrompt = negativePrompt.trim(),
                startImageUri = startImageUri,
                endImageUri = endImageUri,
                ratioCode = ratioCode,
                width = width,
                height = height,
                durationSec = durationSec,
                steps = steps,
                seed = seed,
                randomizeSeed = randomizeSeed,
                autoLength = autoLength,
                enhancePrompt = enhanceOnServer,
                decoder = decoder,
                cameraLora = cameraLora,
                metaApiKey = s.metaApiKey,
                hfToken = s.hfToken,
                comfyUiUrl = s.comfyUiUrl,
                comfyWorkflowJson = comfyWorkflowJson.ifBlank { Catalog.defaultComfyWorkflowTemplate },
                customSpaceUrl = s.customSpaceUrl
            )
            val res = videoEngine.generateVideo(req, storage.videosDir()) { st, detail ->
                _state.update { cur ->
                    cur.copy(videoProgress = cur.videoProgress.copy(isGenerating = true, statusText = st, detailText = detail, isError = false))
                }
            }
            timerJob?.cancel()
            res.onSuccess { item ->
                val nextList = listOf(item) + _state.value.videoHistory
                storage.saveVideos(nextList)
                _state.update {
                    it.copy(
                        videoHistory = nextList,
                        selectedVideoPath = item.localPath,
                        videoProgress = VideoGenProgress(isGenerating = false, statusText = "Render Complete", detailText = "${item.backendTitle} · ${item.durationSec.toInt()}s")
                    )
                }
            }.onFailure { err ->
                _state.update {
                    it.copy(
                        videoProgress = VideoGenProgress(isGenerating = false, statusText = "Render Failed", detailText = err.message ?: "Unknown error", isError = true)
                    )
                }
            }
        }
    }

    fun cancelVideoGeneration() {
        videoJob?.cancel()
        timerJob?.cancel()
        _state.update { it.copy(videoProgress = VideoGenProgress(isGenerating = false, statusText = "Cancelled")) }
    }

    fun selectVideo(path: String) { _state.update { it.copy(selectedVideoPath = path) } }

    fun deleteVideo(item: VideoGenerationItem) {
        File(item.localPath).delete()
        val next = _state.value.videoHistory.filterNot { it.id == item.id }
        storage.saveVideos(next)
        val sel = if (_state.value.selectedVideoPath == item.localPath) next.firstOrNull()?.localPath.orEmpty() else _state.value.selectedVideoPath
        _state.update { it.copy(videoHistory = next, selectedVideoPath = sel) }
    }

    fun saveVideoToGallery(path: String) {
        viewModelScope.launch {
            videoEngine.saveVideoToGallery(path)
                .onSuccess { loc -> showToast("Saved to $loc") }
                .onFailure { err -> showToast("Save failed: ${err.message}") }
        }
    }

    fun probeCustomSpace(url: String) {
        _state.update { it.copy(spaceProbeResult = "Checking...") }
        viewModelScope.launch {
            val res = videoEngine.probeSpaceEndpoints(url)
            _state.update { it.copy(spaceProbeResult = res.getOrElse { e -> "Error: ${e.message}" }) }
        }
    }

    fun deviceDiagnosticsText(): String {
        val ctx = getApplication<Application>()
        val am = ctx.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val mi = ActivityManager.MemoryInfo()
        am.getMemoryInfo(mi)
        val totalRam = mi.totalMem / (1024.0 * 1024.0 * 1024.0)
        val freeRam = mi.availMem / (1024.0 * 1024.0 * 1024.0)
        val freeDisk = StatFs(storage.modelsDir().absolutePath).availableBytes / (1024.0 * 1024.0 * 1024.0)
        return buildString {
            appendLine("Device: ${Build.MANUFACTURER} ${Build.MODEL} (Android ${Build.VERSION.RELEASE})")
            appendLine("ABIs: ${Build.SUPPORTED_ABIS.joinToString(", ")}")
            appendLine("RAM: ${"%.1f".format(freeRam)} GB free / ${"%.1f".format(totalRam)} GB total")
            appendLine("Storage Free: ${"%.1f".format(freeDisk)} GB")
            appendLine("Engine: llama.cpp b9878 · ${_state.value.llamaSysInfo.take(120)}")
        }.trim()
    }

    override fun onCleared() {
        super.onCleared()
        chatJob?.cancel()
        videoJob?.cancel()
        timerJob?.cancel()
        downloadJobs.values.forEach { it.cancel() }
    }
}
