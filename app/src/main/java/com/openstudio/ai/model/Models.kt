package com.openstudio.ai.model

enum class AppLanguage(val code: String, val label: String) {
    ML("ml", "മലയാളം"),
    EN("en", "English")
}

enum class StudioTab {
    CHAT, VIDEO, MODELS, SETTINGS
}

enum class ChatMode {
    CLOUD_FREE,
    LOCAL_SERVER,
    ON_DEVICE
}

enum class VideoBackend(
    val id: String,
    val title: String,
    val subtitleEn: String,
    val subtitleMl: String,
    val spaceUrl: String,
    val endpoint: String,
    val requiresStartImage: Boolean = false,
    val supportsAudio: Boolean = false,
    val isLocal: Boolean = false
) {
    LTX_2_5(
        id = "ltx_2_5",
        title = "LTX-2.5",
        subtitleEn = "Video + Audio · ZeroGPU Free",
        subtitleMl = "വീഡിയോ + ഓഡിയോ · ZeroGPU ഫ്രീ",
        spaceUrl = "https://lightricks-ltx-2-5.hf.space",
        endpoint = "/run",
        supportsAudio = true
    ),
    LTX_2_3(
        id = "ltx_2_3",
        title = "LTX-2.3",
        subtitleEn = "Cinematic T2V / I2V · ZeroGPU",
        subtitleMl = "സിനിമാറ്റിക് T2V / I2V · ZeroGPU",
        spaceUrl = "https://lightricks-ltx-2-3.hf.space",
        endpoint = "/generate_video",
        supportsAudio = true
    ),
    LTX_2_TURBO(
        id = "ltx_2_turbo",
        title = "LTX-2 Turbo",
        subtitleEn = "Fast + Camera LoRA · ZeroGPU",
        subtitleMl = "വേഗത്തിൽ + ക്യാമറ LoRA · ZeroGPU",
        spaceUrl = "https://alexnasa-ltx-2-turbo.hf.space",
        endpoint = "/generate_video",
        supportsAudio = true
    ),
    WAN_2_2_FAST(
        id = "wan_2_2_fast",
        title = "Wan 2.2 Fast",
        subtitleEn = "Apache 2.0 I2V · ZeroGPU",
        subtitleMl = "Apache 2.0 I2V · ZeroGPU",
        spaceUrl = "https://prithivmlmods-wan2-2-fast.hf.space",
        endpoint = "/generate_video",
        requiresStartImage = true
    ),
    COMFY_UI(
        id = "comfy_ui",
        title = "ComfyUI",
        subtitleEn = "Self-Hosted PC / Colab · Unlimited",
        subtitleMl = "സ്വന്തം PC / Colab · അൺലിമിറ്റഡ്",
        spaceUrl = "",
        endpoint = "/prompt",
        isLocal = true,
        supportsAudio = true
    ),
    CUSTOM_SPACE(
        id = "custom_space",
        title = "Custom Space",
        subtitleEn = "Any HF Gradio Space / WanGP",
        subtitleMl = "ഏത് HF Gradio / WanGP സെർവറും",
        spaceUrl = "",
        endpoint = "",
        supportsAudio = true
    )
}

enum class MessageRole(val apiRole: String) {
    USER("user"),
    ASSISTANT("assistant"),
    SYSTEM("system")
}

data class ChatMessage(
    val id: String,
    val role: MessageRole,
    val content: String,
    val thinking: String = "",
    val imageBase64: String? = null,
    val modelTag: String = "",
    val tokensPerSec: Float? = null,
    val timestamp: Long = System.currentTimeMillis()
)

data class ChatSession(
    val id: String,
    val title: String,
    val messages: List<ChatMessage>,
    val updatedAt: Long = System.currentTimeMillis()
)

data class LlmProviderPreset(
    val id: String,
    val name: String,
    val baseUrl: String,
    val defaultModel: String,
    val requiresKey: Boolean,
    val isLocal: Boolean,
    val noteEn: String,
    val noteMl: String,
    val keyUrl: String = ""
)

data class LlmModelOption(
    val id: String,
    val label: String,
    val contextLabel: String,
    val badges: List<String> = emptyList(),
    val isFree: Boolean = true
)

data class GgufModelSpec(
    val id: String,
    val name: String,
    val fileName: String,
    val url: String,
    val sizeBytes: Long,
    val minRamGb: Int,
    val license: String,
    val descEn: String,
    val descMl: String,
    val tags: List<String>
)

data class VideoAspectPreset(
    val label: String,
    val width: Int,
    val height: Int
)

data class VideoGenerationItem(
    val id: String,
    val prompt: String,
    val enhancedPrompt: String,
    val backendTitle: String,
    val localPath: String,
    val seed: Long,
    val width: Int,
    val height: Int,
    val durationSec: Float,
    val createdAt: Long = System.currentTimeMillis()
)

data class CatalogEntry(
    val name: String,
    val category: String,
    val license: String,
    val sizeOrParams: String,
    val descEn: String,
    val descMl: String,
    val url: String,
    val highlight: String = ""
)

data class SetupScript(
    val id: String,
    val title: String,
    val descEn: String,
    val descMl: String,
    val command: String
)

data class SystemPromptPreset(
    val id: String,
    val labelEn: String,
    val labelMl: String,
    val prompt: String
)

data class AppSettings(
    val language: AppLanguage = AppLanguage.ML,
    val chatMode: ChatMode = ChatMode.CLOUD_FREE,
    val cloudProviderId: String = "openrouter",
    val cloudBaseUrl: String = "https://openrouter.ai/api/v1",
    val cloudApiKey: String = "",
    val cloudModelId: String = "z-ai/glm-5.3:free",
    val localServerUrl: String = "http://127.0.0.1:8080/v1",
    val localServerApiKey: String = "",
    val localServerModelId: String = "",
    val hfToken: String = "",
    val comfyUiUrl: String = "http://192.168.1.10:8188",
    val customSpaceUrl: String = "",
    val systemPrompt: String = "You are OpenStudio AI, a helpful, honest, and concise assistant. Reply in the same language the user writes in (Malayalam or English).",
    val temperature: Float = 0.7f,
    val topP: Float = 0.9f,
    val maxTokens: Int = 1024,
    val localThreads: Int = 4,
    val localContextSize: Int = 2048,
    val loadedGgufPath: String = "",
    val comfyWorkflowJson: String = ""
)

data class DownloadState(
    val modelId: String,
    val bytesDownloaded: Long,
    val totalBytes: Long,
    val speedBps: Long,
    val isRunning: Boolean,
    val error: String? = null
)

data class VideoGenProgress(
    val isGenerating: Boolean = false,
    val statusText: String = "",
    val detailText: String = "",
    val isError: Boolean = false
)
