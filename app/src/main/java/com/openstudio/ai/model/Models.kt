package com.openstudio.ai.model

enum class AppLanguage(val code: String, val label: String) {
    EN("en", "English"),
    ML("ml", "മലയാളം")
}

enum class StudioTab {
    HOME, CHAT, VIDEO, MODELS, SETTINGS
}

enum class ChatMode(val label: String, val badge: String) {
    ASTRA_BYOK("GPT-6.3 Astra", "BYOK"),
    CLOUD_FREE("Free Cloud", "FREE"),
    LOCAL_SERVER("Local Server", "UNLIMITED"),
    ON_DEVICE("Offline GGUF", "OFFLINE")
}

enum class VideoBackend(
    val id: String,
    val title: String,
    val shortTitle: String,
    val subtitle: String,
    val badge: String,
    val spaceUrl: String,
    val endpoint: String,
    val requiresStartImage: Boolean = false,
    val supportsAudio: Boolean = false,
    val isByok: Boolean = false,
    val isLocal: Boolean = false
) {
    MUSE_VIDEO_2(
        id = "muse_video_2",
        title = "Meta Muse Video 2",
        shortTitle = "Muse Video 2",
        subtitle = "Official Meta Model API · 4–30s · 720p · Native Audio & Dialogue",
        badge = "BYOK",
        spaceUrl = "https://dev.meta.ai/docs/muse-video",
        endpoint = "/v1/videos",
        supportsAudio = true,
        isByok = true
    ),
    LTX_2_5(
        id = "ltx_2_5",
        title = "Lightricks LTX-2.5",
        shortTitle = "LTX-2.5",
        subtitle = "Open-Weights · Synced Audio · ZeroGPU Free Queue",
        badge = "FREE",
        spaceUrl = "https://lightricks-ltx-2-5.hf.space",
        endpoint = "/run",
        supportsAudio = true
    ),
    LTX_2_3(
        id = "ltx_2_3",
        title = "Lightricks LTX-2.3",
        shortTitle = "LTX-2.3",
        subtitle = "Cinematic T2V / I2V · ZeroGPU Free Queue",
        badge = "FREE",
        spaceUrl = "https://lightricks-ltx-2-3.hf.space",
        endpoint = "/generate_video",
        supportsAudio = true
    ),
    LTX_2_TURBO(
        id = "ltx_2_turbo",
        title = "LTX-2 Turbo",
        shortTitle = "LTX-2 Turbo",
        subtitle = "Fast + Camera Control LoRA · Start/End Frames",
        badge = "FREE",
        spaceUrl = "https://alexnasa-ltx-2-turbo.hf.space",
        endpoint = "/generate_video",
        supportsAudio = true
    ),
    WAN_2_2_FAST(
        id = "wan_2_2_fast",
        title = "Wan 2.2 Fast",
        shortTitle = "Wan 2.2",
        subtitle = "Apache 2.0 Image-to-Video · ZeroGPU Free",
        badge = "FREE",
        spaceUrl = "https://prithivmlmods-wan2-2-fast.hf.space",
        endpoint = "/generate_video",
        requiresStartImage = true
    ),
    COMFY_UI(
        id = "comfy_ui",
        title = "Self-Hosted ComfyUI",
        shortTitle = "ComfyUI",
        subtitle = "PC / Colab GPU · Unlimited LTX-2.5 / Wan 2.2 / Ovi",
        badge = "LOCAL",
        spaceUrl = "",
        endpoint = "/prompt",
        isLocal = true,
        supportsAudio = true
    ),
    CUSTOM_SPACE(
        id = "custom_space",
        title = "Custom Gradio Space",
        shortTitle = "Custom",
        subtitle = "Inspect or launch any HF Space / WanGP URL",
        badge = "OPEN",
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
    val badge: String,
    val note: String,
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
    val desc: String,
    val tags: List<String>
)

data class VideoAspectPreset(
    val label: String,
    val ratioCode: String,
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
    val desc: String,
    val url: String,
    val highlight: String = "",
    val isFlagshipOfficial: Boolean = false
)

data class SetupScript(
    val id: String,
    val title: String,
    val desc: String,
    val command: String
)

data class SystemPromptPreset(
    val id: String,
    val label: String,
    val prompt: String
)

data class AppSettings(
    val language: AppLanguage = AppLanguage.EN,
    val chatMode: ChatMode = ChatMode.ASTRA_BYOK,
    // Official BYOK keys for GPT-6.3 Astra & Meta Muse Video 2
    val astraProviderId: String = "openai",
    val astraBaseUrl: String = "https://api.openai.com/v1",
    val astraApiKey: String = "",
    val astraModelId: String = "gpt-6.3-astra",
    val metaApiKey: String = "",
    // Free / Open-Source Cloud Providers
    val cloudProviderId: String = "openrouter",
    val cloudBaseUrl: String = "https://openrouter.ai/api/v1",
    val cloudApiKey: String = "",
    val cloudModelId: String = "z-ai/glm-5.3:free",
    // Self-Hosted Local Server
    val localServerUrl: String = "http://127.0.0.1:8080/v1",
    val localServerApiKey: String = "",
    val localServerModelId: String = "",
    // Hugging Face & Video Servers
    val hfToken: String = "",
    val comfyUiUrl: String = "http://192.168.1.10:8188",
    val customSpaceUrl: String = "",
    // Generation parameters
    val systemPrompt: String = "You are OpenStudio AI, a crisp, expert assistant for coding, design, reasoning, and cinematic video direction. Answer accurately and concisely.",
    val temperature: Float = 0.7f,
    val topP: Float = 0.9f,
    val maxTokens: Int = 1024,
    val localThreads: Int = 4,
    val localContextSize: Int = 2048,
    val loadedGgufPath: String = "",
    val comfyWorkflowJson: String = "",
    val selectedVideoBackendId: String = "muse_video_2"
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
    val elapsedSec: Int = 0,
    val isError: Boolean = false
)
