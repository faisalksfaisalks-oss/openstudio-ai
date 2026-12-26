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
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID

data class StudioUiState(
    val activeTab: StudioTab = StudioTab.CHAT,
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
    private val downloadJobs = mutableMapOf<String, Job>()

    init {
        val loadedSettings = storage.loadSettings()
        val loadedSessions = storage.loadSessions().ifEmpty {
            listOf(newEmptySession())
        }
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
        title = "New Chat",
        messages = emptyList(),
        updatedAt = System.currentTimeMillis()
    )

    fun setTab(tab: StudioTab) {
        _state.update { it.copy(activeTab = tab) }
    }

    fun toggleLanguage() {
        val next = if (_state.value.settings.language == AppLanguage.ML) AppLanguage.EN else AppLanguage.ML
        updateSettings { it.copy(language = next) }
    }

    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        val updated = transform(_state.value.settings)
        storage.saveSettings(updated)
        _state.update { it.copy(settings = updated) }
    }

    fun clearToast() {
        _state.update { it.copy(toastMessage = null) }
    }

    fun showToast(msg: String) {
        _state.update { it.copy(toastMessage = msg) }
    }

    fun createNewChat() {
        val s = newEmptySession()
        val nextList = listOf(s) + _state.value.sessions
        storage.saveSessions(nextList)
        _state.update { it.copy(sessions = nextList, activeSessionId = s.id) }
    }

    fun selectChat(sessionId: String) {
        _state.update { it.copy(activeSessionId = sessionId) }
    }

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
        runCatching { videoEngine.uriToJpegDataUri(uri, maxDim = 1024, quality = 80) }.getOrNull()

    fun sendChatMessage(text: String, imageBase64: String? = null) {
        val prompt = text.trim()
        if (prompt.isEmpty() && imageBase64 == null) return
        if (_state.value.isGeneratingChat) return

        val settings = _state.value.settings
        val sessionId = _state.value.activeSessionId
        val userMsg = ChatMessage(
            id = UUID.randomUUID().toString(),
            role = MessageRole.USER,
            content = prompt.ifEmpty { "Describe this image." },
            imageBase64 = imageBase64
        )
        val modelTag = when (settings.chatMode) {
            ChatMode.CLOUD_FREE -> settings.cloudModelId.ifBlank { "openrouter/free" }
            ChatMode.LOCAL_SERVER -> settings.localServerModelId.ifBlank { "local-server" }
            ChatMode.ON_DEVICE -> File(_state.value.loadedGgufPath).name.ifBlank { "on-device" }
        }
        val assistantMsgId = UUID.randomUUID().toString()
        val placeholder = ChatMessage(
            id = assistantMsgId,
            role = MessageRole.ASSISTANT,
            content = "",
            modelTag = modelTag
        )

        mutateSession(sessionId) { session ->
            val newTitle = if (session.messages.isEmpty()) prompt.take(36).ifBlank { "Image Chat" } else session.title
            session.copy(
                title = newTitle,
                messages = session.messages + userMsg + placeholder,
                updatedAt = System.currentTimeMillis()
            )
        }

        val conversationForApi = _state.value.activeSession?.messages?.dropLast(1).orEmpty()
        _state.update { it.copy(isGeneratingChat = true) }

        chatJob = viewModelScope.launch {
            when (settings.chatMode) {
                ChatMode.ON_DEVICE -> {
                    if (!localLlama.isModelLoaded()) {
                        updateAssistantMsg(
                            sessionId, assistantMsgId,
                            content = if (settings.language == AppLanguage.ML)
                                "⚠️ ഓഫ്‌ലൈൻ GGUF മോഡൽ ലോഡ് ചെയ്തിട്ടില്ല. 'മോഡലുകൾ' ടാബിൽ നിന്ന് ഒരു മോഡൽ ഡൗൺലോഡ് ചെയ്ത് ലോഡ് ചെയ്യുക."
                            else
                                "⚠️ No on-device GGUF model is loaded. Go to the Models tab to download/import and load one."
                        )
                        _state.update { it.copy(isGeneratingChat = false) }
                        return@launch
                    }
                    val formattedPrompt = buildLocalPrompt(conversationForApi)
                    val res = localLlama.complete(
                        prompt = formattedPrompt,
                        systemPrompt = settings.systemPrompt,
                        maxTokens = settings.maxTokens.coerceAtMost(1024)
                    )
                    res.onSuccess { lr ->
                        val (thinking, clean) = splitThinkTags(lr.text)
                        updateAssistantMsg(
                            sessionId, assistantMsgId,
                            content = clean.ifBlank { lr.text.trim() },
                            thinking = thinking,
                            tokPerSec = lr.tokensPerSecond
                        )
                    }.onFailure { err ->
                        updateAssistantMsg(sessionId, assistantMsgId, content = "❌ Local inference error: ${err.message}")
                    }
                    _state.update { it.copy(isGeneratingChat = false) }
                }

                ChatMode.CLOUD_FREE, ChatMode.LOCAL_SERVER -> {
                    val baseUrl = if (settings.chatMode == ChatMode.CLOUD_FREE) settings.cloudBaseUrl else settings.localServerUrl
                    val apiKey = if (settings.chatMode == ChatMode.CLOUD_FREE) settings.cloudApiKey else settings.localServerApiKey
                    val modelId = if (settings.chatMode == ChatMode.CLOUD_FREE) {
                        settings.cloudModelId.ifBlank { "openrouter/free" }
                    } else {
                        settings.localServerModelId.ifBlank { "local" }
                    }

                    if (settings.chatMode == ChatMode.CLOUD_FREE && apiKey.isBlank()) {
                        updateAssistantMsg(
                            sessionId, assistantMsgId,
                            content = if (settings.language == AppLanguage.ML)
                                "🔑 API കീ നൽകിയിട്ടില്ല. 'സെറ്റിംഗ്സ്' ടാബിൽ പോയി സൗജന്യ OpenRouter API കീ (കാർഡ് വേണ്ട, \$0) ചേർക്കുക — അല്ലെങ്കിൽ 'ഓഫ്‌ലൈൻ GGUF' / 'ലോക്കൽ സെർവർ' തിരഞ്ഞെടുക്കുക."
                            else
                                "🔑 No API key set. Add a free OpenRouter API key in Settings (\$0, no credit card) — or switch to Offline GGUF / Local Server."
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
                            updateAssistantMsg(
                                sessionId, assistantMsgId,
                                content = textBuf.toString(),
                                thinking = thinkBuf.toString()
                            )
                        }
                    } catch (e: kotlinx.coroutines.CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        val existing = textBuf.toString()
                        val errNote = "\n\n❌ ${e.message ?: "Request failed"}"
                        updateAssistantMsg(
                            sessionId, assistantMsgId,
                            content = if (existing.isBlank()) errNote.trim() else existing + errNote,
                            thinking = thinkBuf.toString()
                        )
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
                val tag = if (m.role == MessageRole.USER) "User" else "Assistant"
                append("$tag: ${m.content}\n")
            }
            append("User: ${recent.last().content}")
        }
    }

    private fun splitThinkTags(raw: String): Pair<String, String> {
        val start = raw.indexOf("<think>")
        val end = raw.indexOf("</think>")
        return if (start >= 0 && end > start) {
            val think = raw.substring(start + 7, end).trim()
            val rest = (raw.substring(0, start) + raw.substring(end + 8)).trim()
            think to rest
        } else {
            "" to raw.trim()
        }
    }

    private fun mutateSession(sessionId: String, block: (ChatSession) -> ChatSession) {
        val updated = _state.value.sessions.map { if (it.id == sessionId) block(it) else it }
        storage.saveSessions(updated)
        _state.update { it.copy(sessions = updated) }
    }

    private fun updateAssistantMsg(
        sessionId: String,
        msgId: String,
        content: String,
        thinking: String = "",
        tokPerSec: Float? = null
    ) {
        _state.update { cur ->
            val nextSessions = cur.sessions.map { s ->
                if (s.id != sessionId) s
                else s.copy(
                    messages = s.messages.map { m ->
                        if (m.id != msgId) m
                        else m.copy(content = content, thinking = thinking, tokensPerSec = tokPerSec ?: m.tokensPerSec)
                    }
                )
            }
            storage.saveSessions(nextSessions)
            cur.copy(sessions = nextSessions)
        }
    }

    fun refreshRemoteModels(isLocal: Boolean) {
        val settings = _state.value.settings
        val baseUrl = if (isLocal) settings.localServerUrl else settings.cloudBaseUrl
        val apiKey = if (isLocal) settings.localServerApiKey else settings.cloudApiKey
        _state.update { it.copy(isRefreshingModels = true) }
        viewModelScope.launch {
            llmEngine.fetchModels(baseUrl, apiKey, onlyFreeForOpenRouter = !isLocal)
                .onSuccess { list ->
                    _state.update { cur ->
                        if (isLocal) cur.copy(localServerModels = list, isRefreshingModels = false)
                        else cur.copy(cloudModels = list.ifEmpty { Catalog.defaultFreeOpenRouterModels }, isRefreshingModels = false)
                    }
                    showToast("${list.size} models loaded")
                }
                .onFailure { err ->
                    _state.update { it.copy(isRefreshingModels = false) }
                    showToast("Refresh failed: ${err.message}")
                }
        }
    }

    fun testConnection(isLocal: Boolean) {
        val s = _state.value.settings
        val url = if (isLocal) s.localServerUrl else s.cloudBaseUrl
        val key = if (isLocal) s.localServerApiKey else s.cloudApiKey
        _state.update { it.copy(connectionTestResult = "Testing...") }
        viewModelScope.launch {
            val res = llmEngine.testConnection(url, key)
            _state.update {
                it.copy(
                    connectionTestResult = res.getOrElse { e -> "Error: ${e.message}" }
                )
            }
        }
    }

    // --- On-Device GGUF Model Management ---

    private fun listGgufFiles(): List<File> =
        storage.modelsDir().listFiles()?.filter { it.extension.equals("gguf", true) }
            ?.sortedBy { it.name }
            .orEmpty()

    fun refreshGgufFiles() {
        _state.update { it.copy(downloadedFiles = listGgufFiles()) }
    }

    fun startGgufDownload(spec: GgufModelSpec) {
        if (downloadJobs[spec.id]?.isActive == true) return
        val job = viewModelScope.launch {
            downloader.download(spec, storage.modelsDir(), _state.value.settings.hfToken)
                .collect { ds ->
                    _state.update { cur ->
                        cur.copy(
                            downloads = cur.downloads + (spec.id to ds),
                            downloadedFiles = if (!ds.isRunning && ds.error == null) listGgufFiles() else cur.downloadedFiles
                        )
                    }
                    if (!ds.isRunning && ds.error == null) {
                        showToast("${spec.name} downloaded!")
                    }
                }
        }
        downloadJobs[spec.id] = job
    }

    fun cancelGgufDownload(modelId: String) {
        downloadJobs[modelId]?.cancel()
        downloadJobs.remove(modelId)
        _state.update { cur ->
            val old = cur.downloads[modelId]
            val next = if (old != null) cur.downloads + (modelId to old.copy(isRunning = false)) else cur.downloads
            cur.copy(downloads = next)
        }
    }

    fun importGgufFromUri(uri: Uri) {
        viewModelScope.launch {
            showToast("Importing GGUF...")
            downloader.importLocalGguf(uri, storage.modelsDir())
                .onSuccess { file ->
                    refreshGgufFiles()
                    showToast("Imported ${file.name}")
                }
                .onFailure { err ->
                    showToast("Import failed: ${err.message}")
                }
        }
    }

    fun loadGguf(file: File) {
        val s = _state.value.settings
        _state.update { it.copy(isLoadingGguf = true) }
        viewModelScope.launch {
            localLlama.loadModel(
                path = file.absolutePath,
                contextSize = s.localContextSize,
                threads = s.localThreads,
                temperature = s.temperature,
                topP = s.topP
            ).onSuccess { name ->
                updateSettings { it.copy(loadedGgufPath = file.absolutePath, chatMode = ChatMode.ON_DEVICE) }
                _state.update { it.copy(loadedGgufPath = file.absolutePath, isLoadingGguf = false) }
                showToast("Loaded $name")
            }.onFailure { err ->
                _state.update { it.copy(isLoadingGguf = false) }
                showToast("Load failed: ${err.message}")
            }
        }
    }

    fun unloadGguf() {
        viewModelScope.launch {
            localLlama.release()
            _state.update { it.copy(loadedGgufPath = "") }
            showToast("Model unloaded")
        }
    }

    fun deleteGguf(file: File) {
        viewModelScope.launch {
            if (_state.value.loadedGgufPath == file.absolutePath) {
                localLlama.release()
                _state.update { it.copy(loadedGgufPath = "") }
            }
            file.delete()
            refreshGgufFiles()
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
            val sysPrompt = "Rewrite the user's video idea (which may be in Malayalam or English) into ONE concise, vivid English prompt for an AI video+audio generator (LTX-2.5 / Wan 2.2). Include subject, motion, camera movement, lighting, cinematic style, and synchronized ambient sound/audio. Output only the prompt text."
            val result = when {
                s.chatMode == ChatMode.ON_DEVICE && localLlama.isModelLoaded() ->
                    localLlama.complete(input, sysPrompt, 260).map { splitThinkTags(it.text).second }
                s.chatMode == ChatMode.LOCAL_SERVER ->
                    llmEngine.completeOnce(s.localServerUrl, s.localServerApiKey, s.localServerModelId.ifBlank { "local" }, sysPrompt, input, 280)
                s.cloudApiKey.isNotBlank() ->
                    llmEngine.completeOnce(s.cloudBaseUrl, s.cloudApiKey, s.cloudModelId.ifBlank { "openrouter/free" }, sysPrompt, input, 280)
                else -> Result.failure(IllegalStateException("Add a free API key in Settings or load an offline GGUF model to use AI Enhance."))
            }
            _state.update { it.copy(isEnhancingPrompt = false) }
            result.onSuccess { text ->
                if (text.isNotBlank()) {
                    onEnhanced(text.trim().removeSurrounding("\""))
                    showToast("Prompt enhanced!")
                }
            }.onFailure { err ->
                showToast(err.message ?: "Enhance failed")
            }
        }
    }

    fun generateVideo(
        backend: VideoBackend,
        prompt: String,
        negativePrompt: String,
        startImageUri: Uri?,
        endImageUri: Uri?,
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
            showToast("Enter a video prompt first.")
            return
        }
        val s = _state.value.settings
        _state.update {
            it.copy(videoProgress = VideoGenProgress(isGenerating = true, statusText = "Connecting to ${backend.title}..."))
        }
        videoJob?.cancel()
        videoJob = viewModelScope.launch {
            val req = VideoGenRequest(
                backend = backend,
                prompt = prompt.trim(),
                negativePrompt = negativePrompt.trim(),
                startImageUri = startImageUri,
                endImageUri = endImageUri,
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
                hfToken = s.hfToken,
                comfyUiUrl = s.comfyUiUrl,
                comfyWorkflowJson = comfyWorkflowJson.ifBlank { Catalog.defaultComfyWorkflowTemplate },
                customSpaceUrl = s.customSpaceUrl
            )
            videoEngine.generateVideo(req, storage.videosDir()) { st, detail ->
                _state.update { cur ->
                    cur.copy(videoProgress = VideoGenProgress(isGenerating = true, statusText = st, detailText = detail))
                }
            }.onSuccess { item ->
                val nextList = listOf(item) + _state.value.videoHistory
                storage.saveVideos(nextList)
                _state.update {
                    it.copy(
                        videoHistory = nextList,
                        selectedVideoPath = item.localPath,
                        videoProgress = VideoGenProgress(isGenerating = false, statusText = "Done!", detailText = "${item.backendTitle} · seed ${item.seed}")
                    )
                }
            }.onFailure { err ->
                _state.update {
                    it.copy(
                        videoProgress = VideoGenProgress(
                            isGenerating = false,
                            statusText = "Generation failed",
                            detailText = err.message ?: "Unknown error",
                            isError = true
                        )
                    )
                }
            }
        }
    }

    fun cancelVideoGeneration() {
        videoJob?.cancel()
        _state.update { it.copy(videoProgress = VideoGenProgress(isGenerating = false, statusText = "Cancelled")) }
    }

    fun selectVideo(path: String) {
        _state.update { it.copy(selectedVideoPath = path) }
    }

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
        val totalRamGb = mi.totalMem / (1024.0 * 1024.0 * 1024.0)
        val availRamGb = mi.availMem / (1024.0 * 1024.0 * 1024.0)
        val stat = StatFs(storage.modelsDir().absolutePath)
        val freeStorageGb = stat.availableBytes / (1024.0 * 1024.0 * 1024.0)
        return buildString {
            appendLine("Device: ${Build.MANUFACTURER} ${Build.MODEL} (Android ${Build.VERSION.RELEASE})")
            appendLine("ABIs: ${Build.SUPPORTED_ABIS.joinToString(", ")}")
            appendLine("RAM: ${"%.1f".format(availRamGb)} GB free / ${"%.1f".format(totalRamGb)} GB total")
            appendLine("Storage Free: ${"%.1f".format(freeStorageGb)} GB")
            appendLine("llama.cpp: ${_state.value.llamaSysInfo.take(180)}")
        }.trim()
    }

    override fun onCleared() {
        super.onCleared()
        chatJob?.cancel()
        videoJob?.cancel()
        downloadJobs.values.forEach { it.cancel() }
    }
}
