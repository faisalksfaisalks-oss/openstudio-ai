package com.openstudio.ai.data

import com.openstudio.ai.model.CatalogEntry
import com.openstudio.ai.model.GgufModelSpec
import com.openstudio.ai.model.LlmModelOption
import com.openstudio.ai.model.LlmProviderPreset
import com.openstudio.ai.model.SetupScript
import com.openstudio.ai.model.SystemPromptPreset
import com.openstudio.ai.model.VideoAspectPreset

object Catalog {

    val providerPresets = listOf(
        LlmProviderPreset(
            id = "openrouter",
            name = "OpenRouter (:free)",
            baseUrl = "https://openrouter.ai/api/v1",
            defaultModel = "z-ai/glm-5.3:free",
            requiresKey = true,
            isLocal = false,
            noteEn = "15+ huge free models (\$0, no card needed, ~200 req/day).",
            noteMl = "15+ വലിയ ഫ്രീ മോഡലുകൾ (\$0, കാർഡ് ആവശ്യമില്ല, ~200 req/day).",
            keyUrl = "https://openrouter.ai/keys"
        ),
        LlmProviderPreset(
            id = "groq",
            name = "Groq (Free Tier)",
            baseUrl = "https://api.groq.com/openai/v1",
            defaultModel = "llama-3.3-70b-versatile",
            requiresKey = true,
            isLocal = false,
            noteEn = "Ultra-fast inference free tier for open-weights LLMs.",
            noteMl = "ഓപ്പൺ-വെയ്റ്റ് മോഡലുകൾക്ക് വളരെ വേഗമേറിയ ഫ്രീ ടയർ.",
            keyUrl = "https://console.groq.com/keys"
        ),
        LlmProviderPreset(
            id = "nvidia",
            name = "NVIDIA NIM",
            baseUrl = "https://integrate.api.nvidia.com/v1",
            defaultModel = "deepseek-ai/deepseek-v3.2",
            requiresKey = true,
            isLocal = false,
            noteEn = "Free developer credits for DeepSeek, Llama, Nemotron, Qwen.",
            noteMl = "DeepSeek, Llama, Nemotron, Qwen എന്നിവയ്ക്ക് ഫ്രീ ക്രെഡിറ്റ്സ്.",
            keyUrl = "https://build.nvidia.com/"
        ),
        LlmProviderPreset(
            id = "huggingface",
            name = "Hugging Face Router",
            baseUrl = "https://router.huggingface.co/v1",
            defaultModel = "Qwen/Qwen3-235B-A22B",
            requiresKey = true,
            isLocal = false,
            noteEn = "Monthly free inference credit via your HF token.",
            noteMl = "നിങ്ങളുടെ HF ടോക്കൺ വഴി പ്രതിമാസ ഫ്രീ ഇൻഫറൻസ് ക്രെഡിറ്റ്.",
            keyUrl = "https://huggingface.co/settings/tokens"
        ),
        LlmProviderPreset(
            id = "gemini",
            name = "Google AI Studio",
            baseUrl = "https://generativelanguage.googleapis.com/v1beta/openai",
            defaultModel = "gemini-2.5-flash",
            requiresKey = true,
            isLocal = false,
            noteEn = "OpenAI-compatible endpoint with generous free tier.",
            noteMl = "ഫ്രീ ടയറോടു കൂടിയ OpenAI-compatible എൻഡ്പോയിന്റ്.",
            keyUrl = "https://aistudio.google.com/apikey"
        ),
        LlmProviderPreset(
            id = "deepseek",
            name = "DeepSeek API",
            baseUrl = "https://api.deepseek.com/v1",
            defaultModel = "deepseek-chat",
            requiresKey = true,
            isLocal = false,
            noteEn = "Official DeepSeek API (MIT open-weights models).",
            noteMl = "ഔദ്യോഗിക DeepSeek API (MIT ഓപ്പൺ-വെയ്റ്റ്സ്).",
            keyUrl = "https://platform.deepseek.com/"
        ),
        LlmProviderPreset(
            id = "custom",
            name = "Custom OpenAI API",
            baseUrl = "https://openrouter.ai/api/v1",
            defaultModel = "",
            requiresKey = false,
            isLocal = false,
            noteEn = "Point to any OpenAI-compatible server or proxy.",
            noteMl = "ഏത് OpenAI-compatible സെർവറുമായും ബന്ധിപ്പിക്കാം."
        )
    )

    val localServerPresets = listOf(
        LlmProviderPreset(
            id = "termux_llama",
            name = "Termux llama-server",
            baseUrl = "http://127.0.0.1:8080/v1",
            defaultModel = "local",
            requiresKey = false,
            isLocal = true,
            noteEn = "Runs on this same Android phone inside Termux.",
            noteMl = "ഇതേ ഫോണിൽ Termux വഴി പ്രവർത്തിക്കുന്നു."
        ),
        LlmProviderPreset(
            id = "ollama",
            name = "Ollama (PC / LAN)",
            baseUrl = "http://192.168.1.10:11434/v1",
            defaultModel = "gemma4",
            requiresKey = false,
            isLocal = true,
            noteEn = "Replace IP with your PC running OLLAMA_HOST=0.0.0.0.",
            noteMl = "OLLAMA_HOST=0.0.0.0 ഉള്ള PC IP ഇവിടെ നൽകുക."
        ),
        LlmProviderPreset(
            id = "lmstudio",
            name = "LM Studio (LAN)",
            baseUrl = "http://192.168.1.10:1234/v1",
            defaultModel = "local-model",
            requiresKey = false,
            isLocal = true,
            noteEn = "Start Local Server inside LM Studio on your PC.",
            noteMl = "PC-യിൽ LM Studio Local Server ഓൺ ചെയ്യുക."
        ),
        LlmProviderPreset(
            id = "llamacpp_lan",
            name = "llama.cpp Server (LAN)",
            baseUrl = "http://192.168.1.10:8080/v1",
            defaultModel = "local",
            requiresKey = false,
            isLocal = true,
            noteEn = "Self-hosted llama-server --host 0.0.0.0 --port 8080.",
            noteMl = "PC/Colab-ൽ llama-server --host 0.0.0.0 --port 8080."
        )
    )

    // Verified live OpenRouter :free model IDs (checked Dec 26, 2026)
    val defaultFreeOpenRouterModels = listOf(
        LlmModelOption("z-ai/glm-5.3:free", "Z.ai: GLM 5.3", "1M ctx", listOf("FREE", "TOOLS", "#1 QUALITY")),
        LlmModelOption("nvidia/nemotron-3-ultra-550b-a55b:free", "NVIDIA: Nemotron 3 Ultra 550B", "1M ctx", listOf("FREE", "550B MoE", "TOOLS")),
        LlmModelOption("google/gemma-4-31b-it:free", "Google: Gemma 4 31B IT", "262K ctx", listOf("FREE", "APACHE 2.0", "VISION")),
        LlmModelOption("google/gemma-4-26b-a4b-it:free", "Google: Gemma 4 26B A4B", "262K ctx", listOf("FREE", "APACHE 2.0", "VISION")),
        LlmModelOption("nvidia/nemotron-3.5-super-vl:free", "NVIDIA: Nemotron 3.5 Super VL", "1M ctx", listOf("FREE", "VISION", "TOOLS")),
        LlmModelOption("nvidia/nemotron-3.5-lightning:free", "NVIDIA: Nemotron 3.5 Lightning", "1M ctx", listOf("FREE", "FAST")),
        LlmModelOption("nvidia/nemotron-3-nano-omni-30b-a3b-reasoning:free", "NVIDIA: Nemotron 3 Nano Omni", "256K ctx", listOf("FREE", "REASONING", "VISION")),
        LlmModelOption("prime-intellect/intellect-4:free", "Prime Intellect: INTELLECT-4", "1M ctx", listOf("FREE", "TOOLS")),
        LlmModelOption("particle-ai/particle-1:free", "Particle AI: Particle-1", "1M ctx", listOf("FREE", "VISION")),
        LlmModelOption("recursive/flint-v1.1:free", "Recursive: Flint 1.1", "262K ctx", listOf("FREE", "TOOLS")),
        LlmModelOption("liquid/lfm-3-1.7b:free", "LiquidAI: LFM3 1.7B", "262K ctx", listOf("FREE", "FAST")),
        LlmModelOption("openrouter/free", "OpenRouter Auto Free Router", "200K ctx", listOf("FREE", "AUTO"))
    )

    // Verified HTTP 200 direct-download open-weight GGUF models for on-device llama.cpp
    val onDeviceGgufModels = listOf(
        GgufModelSpec(
            id = "qwen25_05b",
            name = "Qwen 2.5 0.5B Instruct",
            fileName = "qwen2.5-0.5b-instruct-q4_k_m.gguf",
            url = "https://huggingface.co/Qwen/Qwen2.5-0.5B-Instruct-GGUF/resolve/main/qwen2.5-0.5b-instruct-q4_k_m.gguf",
            sizeBytes = 491400032L,
            minRamGb = 3,
            license = "Apache 2.0",
            descEn = "Ultra-fast starter model. Works smoothly even on budget 3–4 GB RAM phones.",
            descMl = "ഏറ്റവും വേഗമേറിയ ചെറിയ മോഡൽ. 3–4 GB RAM ഫോണുകളിലും നന്നായി ഓടും.",
            tags = listOf("Q4_K_M", "ULTRA FAST", "MULTILINGUAL")
        ),
        GgufModelSpec(
            id = "qwen35_08b",
            name = "Qwen 3.5 0.8B",
            fileName = "Qwen3.5-0.8B-Q4_K_M.gguf",
            url = "https://huggingface.co/unsloth/Qwen3.5-0.8B-GGUF/resolve/main/Qwen3.5-0.8B-Q4_K_M.gguf",
            sizeBytes = 532517120L,
            minRamGb = 4,
            license = "Apache 2.0",
            descEn = "2026 compact Qwen 3.5 generation. Better reasoning than 0.5B at ~508 MB.",
            descMl = "2026 Qwen 3.5 പതിപ്പ്. ~508 MB-ൽ മികച്ച യുക്തിയും മൾട്ടിലിംഗ്വൽ പിന്തുണയും.",
            tags = listOf("Q4_K_M", "2026", "COMPACT")
        ),
        GgufModelSpec(
            id = "llama32_1b",
            name = "Llama 3.2 1B Instruct",
            fileName = "Llama-3.2-1B-Instruct-Q4_K_M.gguf",
            url = "https://huggingface.co/bartowski/Llama-3.2-1B-Instruct-GGUF/resolve/main/Llama-3.2-1B-Instruct-Q4_K_M.gguf",
            sizeBytes = 807694464L,
            minRamGb = 4,
            license = "Llama 3.2",
            descEn = "Balanced lightweight English & general chat model from Meta.",
            descMl = "മെറ്റയുടെ വേഗമേറിയ 1B ചാറ്റ് മോഡൽ.",
            tags = listOf("Q4_K_M", "FAST", "CHAT")
        ),
        GgufModelSpec(
            id = "smollm2_17b",
            name = "SmolLM2 1.7B Instruct",
            fileName = "SmolLM2-1.7B-Instruct-Q4_K_M.gguf",
            url = "https://huggingface.co/bartowski/SmolLM2-1.7B-Instruct-GGUF/resolve/main/SmolLM2-1.7B-Instruct-Q4_K_M.gguf",
            sizeBytes = 1055609824L,
            minRamGb = 4,
            license = "Apache 2.0",
            descEn = "Hugging Face's open compact model for writing, Q&A, and summarization.",
            descMl = "എഴുത്തിനും സംഗ്രഹങ്ങൾക്കും അനുയോജ്യമായ ഓപ്പൺ Apache 2.0 മോഡൽ.",
            tags = listOf("Q4_K_M", "APACHE 2.0")
        ),
        GgufModelSpec(
            id = "qwen25_15b",
            name = "Qwen 2.5 1.5B Instruct",
            fileName = "qwen2.5-1.5b-instruct-q4_k_m.gguf",
            url = "https://huggingface.co/Qwen/Qwen2.5-1.5B-Instruct-GGUF/resolve/main/qwen2.5-1.5b-instruct-q4_k_m.gguf",
            sizeBytes = 1117320736L,
            minRamGb = 6,
            license = "Apache 2.0",
            descEn = "Reliable coding & multilingual assistant for 6 GB RAM phones.",
            descMl = "6 GB RAM ഫോണുകൾക്ക് മികച്ച കോഡിംഗും മൾട്ടിലിംഗ്വൽ ചാറ്റും.",
            tags = listOf("Q4_K_M", "RECOMMENDED", "CODING")
        ),
        GgufModelSpec(
            id = "qwen35_2b",
            name = "Qwen 3.5 2B",
            fileName = "Qwen3.5-2B-Q4_K_M.gguf",
            url = "https://huggingface.co/unsloth/Qwen3.5-2B-GGUF/resolve/main/Qwen3.5-2B-Q4_K_M.gguf",
            sizeBytes = 1280835840L,
            minRamGb = 6,
            license = "Apache 2.0",
            descEn = "Strong 2026 small flagship model with impressive multilingual understanding.",
            descMl = "ശക്തമായ 2026 സ്മാൾ മോഡൽ — മികച്ച മലയാളം/ഇംഗ്ലീഷ് ധാരണ.",
            tags = listOf("Q4_K_M", "2026", "BEST 2B")
        ),
        GgufModelSpec(
            id = "gemma4_e2b",
            name = "Gemma 4 E2B IT",
            fileName = "gemma-4-E2B-it-Q4_K_M.gguf",
            url = "https://huggingface.co/unsloth/gemma-4-E2B-it-GGUF/resolve/main/gemma-4-E2B-it-Q4_K_M.gguf",
            sizeBytes = 3106738272L,
            minRamGb = 8,
            license = "Apache 2.0",
            descEn = "Google's latest Apache 2.0 edge flagship. Requires 8 GB+ RAM phones.",
            descMl = "ഗൂഗിളിന്റെ പുതിയ Apache 2.0 എഡ്ജ് മോഡൽ. 8 GB+ RAM ഫോണുകൾക്ക്.",
            tags = listOf("Q4_K_M", "FLAGSHIP EDGE", "8GB+ RAM")
        )
    )

    val flagshipCatalog = listOf(
        // Open-weight LLM alternatives to GPT-6.3 Astra
        CatalogEntry(
            name = "DeepSeek-V4.1-Flash",
            category = "LLM (Astra Alternative)",
            license = "MIT",
            sizeOrParams = "Open Weights · 1M ctx",
            descEn = "Top MIT-licensed reasoning, coding & agent model. Self-host or run via free APIs.",
            descMl = "MIT ലൈസൻസുള്ള മികച്ച റീസണിംഗ്, കോഡിംഗ് മോഡൽ.",
            url = "https://huggingface.co/deepseek-ai/DeepSeek-V4.1-Flash",
            highlight = "MIT"
        ),
        CatalogEntry(
            name = "DeepSeek-V4-Pro",
            category = "LLM (Astra Alternative)",
            license = "MIT",
            sizeOrParams = "1.6T MoE",
            descEn = "Massive frontier open-weights reasoning model (requires cluster or API).",
            descMl = "ഭീമൻ ഓപ്പൺ-വെയ്റ്റ് ഫ്രോണ്ടിയർ റീസണിംഗ് മോഡൽ (സെർവർ/API).",
            url = "https://huggingface.co/deepseek-ai/DeepSeek-V4-Pro",
            highlight = "FRONTIER"
        ),
        CatalogEntry(
            name = "Kimi K3.1 Pro",
            category = "LLM (Astra Alternative)",
            license = "Open Weights",
            sizeOrParams = "2.8T MoE / 104B active",
            descEn = "Highest-scoring open-weights alternative to GPT-6.3 Astra on late-2026 benchmarks.",
            descMl = "2026 അവസാന ബെഞ്ച്മാർക്കുകളിൽ GPT-6.3 Astra-യുടെ മുൻനിര ഓപ്പൺ ബദൽ.",
            url = "https://huggingface.co/models?search=Kimi",
            highlight = "#1 OPEN"
        ),
        CatalogEntry(
            name = "Qwen 3.8 27B",
            category = "LLM (Astra Alternative)",
            license = "Apache 2.0",
            sizeOrParams = "27B Dense",
            descEn = "Clean Apache 2.0 powerhouse you can self-host on a single 24 GB GPU with Ollama.",
            descMl = "24 GB GPU-വിൽ Ollama വഴി സ്വയം ഹോസ്റ്റ് ചെയ്യാവുന്ന Apache 2.0 മോഡൽ.",
            url = "https://huggingface.co/Qwen/Qwen3.8-27B",
            highlight = "APACHE 2.0"
        ),
        CatalogEntry(
            name = "Gemma 4 31B & 26B-A4B",
            category = "LLM (Astra Alternative)",
            license = "Apache 2.0",
            sizeOrParams = "26B MoE / 31B · 256K ctx",
            descEn = "Multimodal vision+tools Apache 2.0 models — FREE right now in this app via OpenRouter!",
            descMl = "വിഷൻ + ടൂൾസ് ഉള്ള Apache 2.0 മോഡലുകൾ — ഈ ആപ്പിൽ തന്നെ OpenRouter വഴി ഫ്രീ!",
            url = "https://huggingface.co/google/gemma-4-31B-it",
            highlight = "FREE IN APP"
        ),
        // Open-weight Video+Audio alternatives to Muse Video 2
        CatalogEntry(
            name = "LTX-2.5 (Lightricks)",
            category = "Video + Audio (Muse Video 2 Alt)",
            license = "Open Weights",
            sizeOrParams = "19B · Synced Audio · 4K",
            descEn = "Best open-weights Muse Video 2 alternative: synced audio, multi-shot & IC-LoRA. Connected live in Video tab!",
            descMl = "Muse Video 2-ന്റെ മികച്ച ഓപ്പൺ ബദൽ: സിങ്ക് ചെയ്ത ഓഡിയോ, മൾട്ടി-ഷോട്ട്. Video ടാബിൽ റെഡി!",
            url = "https://huggingface.co/Lightricks/LTX-2.5",
            highlight = "LIVE IN APP"
        ),
        CatalogEntry(
            name = "Wan 2.2 (Alibaba)",
            category = "Video (Muse Video 2 Alt)",
            license = "Apache 2.0",
            sizeOrParams = "5B / 14B MoE",
            descEn = "Most permissive Apache 2.0 video model. Works in ComfyUI, WanGP & live in Video tab!",
            descMl = "പൂർണ്ണ Apache 2.0 വീഡിയോ മോഡൽ. ComfyUI, WanGP, ഈ ആപ്പിന്റെ Video ടാബിലും ലഭ്യം!",
            url = "https://huggingface.co/Wan-AI/Wan2.2-TI2V-5B",
            highlight = "APACHE 2.0"
        ),
        CatalogEntry(
            name = "Ovi 1.1 (Character AI)",
            category = "Video + Audio (Muse Video 2 Alt)",
            license = "Open Source",
            sizeOrParams = "Wan 2.2 + MMAudio",
            descEn = "10-second 960×960 video with synchronized dialogue/speech and foley audio.",
            descMl = "സംഭാഷണവും ശബ്ദവും സിങ്ക് ചെയ്ത 10 സെക്കൻഡ് 960×960 വീഡിയോ മോഡൽ.",
            url = "https://github.com/character-ai/Ovi",
            highlight = "AUDIO+VIDEO"
        ),
        CatalogEntry(
            name = "HunyuanVideo 1.5",
            category = "Video (Muse Video 2 Alt)",
            license = "Open Weights",
            sizeOrParams = "14 GB+ VRAM w/ offload",
            descEn = "Lightweight open-weights video generator designed for smaller consumer GPUs.",
            descMl = "ചെറിയ GPU-കളിലും ഓടുന്ന ലൈറ്റ്‌വെയ്റ്റ് ഓപ്പൺ വീഡിയോ മോഡൽ.",
            url = "https://github.com/Tencent-Hunyuan/HunyuanVideo-1.5",
            highlight = "LOW VRAM"
        ),
        // Companion Open-Source Android APKs & Tools
        CatalogEntry(
            name = "LLM Hub (timmyy123)",
            category = "Companion Open-Source APK",
            license = "PolyForm NC",
            sizeOrParams = "Android On-Device Suite",
            descEn = "Runs LTX-Video 2B & SANA-Video 2B directly on phone NPU/Vulkan + 26B MoE flash streaming + Whisper + SD 1.5.",
            descMl = "ഫോണിന്റെ NPU/Vulkan-ൽ നേരിട്ട് LTX-Video 2B, SD 1.5, Whisper, 26B MoE ഓടിക്കുന്ന ഓപ്പൺ-സോഴ്സ് APK.",
            url = "https://github.com/timmyy123/LLM-Hub",
            highlight = "ON-DEVICE VIDEO"
        ),
        CatalogEntry(
            name = "Google AI Edge Gallery",
            category = "Companion Open-Source APK",
            license = "Apache 2.0",
            sizeOrParams = "Official Google APK",
            descEn = "Official open-source Android app to run Gemma 4 & LiteRT-LM models fully offline with NPU/GPU.",
            descMl = "ഗൂഗിളിന്റെ ഔദ്യോഗിക Apache 2.0 ഓപ്പൺ-സോഴ്സ് ആപ്പ് (Gemma 4 ഓഫ്‌ലൈൻ).",
            url = "https://github.com/google-ai-edge/gallery",
            highlight = "APACHE 2.0"
        ),
        CatalogEntry(
            name = "WanGP (Free Video Studio)",
            category = "PC / Colab Backend",
            license = "Open Source",
            sizeOrParams = "6 GB+ VRAM GPUs",
            descEn = "Free local Gradio studio for Wan 2.2, LTX-2, HunyuanVideo & Ovi on low-VRAM PCs.",
            descMl = "കുറഞ്ഞ VRAM ഉള്ള PC-യിൽ Wan 2.2, LTX-2, HunyuanVideo ഓടിക്കാനുള്ള ഫ്രീ സ്റ്റുഡിയോ.",
            url = "https://github.com/deepbeepmeep/WanGP",
            highlight = "FREE STUDIO"
        ),
        CatalogEntry(
            name = "ComfyUI (Self-Hosted Backend)",
            category = "PC / Colab Backend",
            license = "GPL-3.0",
            sizeOrParams = "API Port 8188",
            descEn = "Run unlimited free LTX-2.5, Wan 2.2, Ovi & Flux workflows and connect straight to this APK!",
            descMl = "PC/Colab-ൽ LTX-2.5, Wan 2.2, Ovi അൺലിമിറ്റഡ് ആയി ഓടിച്ച് ഈ ആപ്പുമായി കണക്ട് ചെയ്യാം!",
            url = "https://github.com/Comfy-Org/ComfyUI",
            highlight = "CONNECTABLE"
        )
    )

    val setupScripts = listOf(
        SetupScript(
            id = "termux_llama",
            title = "Termux On-Phone llama-server",
            descEn = "Run an unlimited OpenAI-compatible server right on your Android phone and connect via http://127.0.0.1:8080/v1.",
            descMl = "നിങ്ങളുടെ ഫോണിൽ തന്നെ Termux വഴി അൺലിമിറ്റഡ് സെർവർ ഓടിക്കാൻ (http://127.0.0.1:8080/v1).",
            command = """pkg update && pkg install -y git cmake clang wget
git clone --depth 1 https://github.com/ggml-org/llama.cpp
cd llama.cpp && cmake -B build && cmake --build build -j4 --target llama-server
wget -O model.gguf "https://huggingface.co/Qwen/Qwen2.5-1.5B-Instruct-GGUF/resolve/main/qwen2.5-1.5b-instruct-q4_k_m.gguf"
./build/bin/llama-server -m model.gguf --host 127.0.0.1 --port 8080 -c 4096"""
        ),
        SetupScript(
            id = "ollama_lan",
            title = "Ollama LAN Server (PC / Mac)",
            descEn = "Serve Gemma 4 / Qwen 3.8 / DeepSeek on your PC over Wi-Fi to OpenStudio AI.",
            descMl = "Wi-Fi വഴി PC-യിൽ നിന്ന് Gemma 4 / Qwen 3.8 / DeepSeek ഈ ആപ്പിലേക്ക് കണക്ട് ചെയ്യാൻ.",
            command = """# Windows PowerShell:
setx OLLAMA_HOST "0.0.0.0"
ollama run gemma4

# Linux / macOS:
OLLAMA_HOST=0.0.0.0 ollama serve
ollama pull qwen3.8:27b"""
        ),
        SetupScript(
            id = "wangp_video",
            title = "WanGP (Free Local Video AI)",
            descEn = "Run Wan 2.2, LTX-2, HunyuanVideo & Ovi locally on your PC GPU for free.",
            descMl = "PC GPU-വിൽ Wan 2.2, LTX-2, Ovi എന്നിവ ഫ്രീ ആയി സ്വയം ഹോസ്റ്റ് ചെയ്യാൻ.",
            command = """git clone https://github.com/deepbeepmeep/WanGP.git
cd WanGP
pip install -r requirements.txt
python wgp.py --share"""
        ),
        SetupScript(
            id = "comfyui_lan",
            title = "ComfyUI LAN API (Unlimited Video)",
            descEn = "Start ComfyUI listening on LAN port 8188 and enter http://<PC-IP>:8188 in Video → ComfyUI.",
            descMl = "ComfyUI LAN-ൽ ഓടിക്കാൻ — Video → ComfyUI-യിൽ http://<PC-IP>:8188 നൽകുക.",
            command = """git clone https://github.com/Comfy-Org/ComfyUI.git
cd ComfyUI
pip install -r requirements.txt
python main.py --listen 0.0.0.0 --port 8188"""
        )
    )

    val systemPromptPresets = listOf(
        SystemPromptPreset(
            id = "assistant",
            labelEn = "Assistant",
            labelMl = "സഹായി",
            prompt = "You are OpenStudio AI, a helpful, honest, and concise assistant. Reply in the same language the user writes in (Malayalam or English)."
        ),
        SystemPromptPreset(
            id = "malayalam",
            labelEn = "Malayalam Pro",
            labelMl = "മലയാളം പ്രോ",
            prompt = "You are an expert assistant fluent in natural, clear Malayalam (മലയാളം). Explain technical topics simply in Malayalam while keeping code, URLs, and identifiers in English."
        ),
        SystemPromptPreset(
            id = "coder",
            labelEn = "Coding Agent",
            labelMl = "കോഡിംഗ്",
            prompt = "You are a senior software engineer. Write clean, complete, bug-free, production-ready code with brief explanations of key decisions."
        ),
        SystemPromptPreset(
            id = "director",
            labelEn = "Video Director",
            labelMl = "വീഡിയോ ഡയറക്ടർ",
            prompt = "You are a cinematic AI film director specializing in LTX-2.5, Wan 2.2, and Ovi video+audio prompts. Output one rich English prompt describing subject, motion, camera movement, lighting, style, and synchronized audio/dialogue."
        ),
        SystemPromptPreset(
            id = "concise",
            labelEn = "Concise",
            labelMl = "ചുരുക്കം",
            prompt = "Give direct, accurate, concise answers with zero fluff."
        )
    )

    val aspectPresets = listOf(
        VideoAspectPreset("9:16 Reels", 512, 896),
        VideoAspectPreset("16:9 Cinema", 896, 512),
        VideoAspectPreset("1:1 Square", 768, 768),
        VideoAspectPreset("9:16 HD", 832, 1472),
        VideoAspectPreset("16:9 HD", 1472, 832)
    )

    val ltx2TurboCameraLoras = listOf(
        "No LoRA",
        "Static",
        "Detailer",
        "Zoom In",
        "Zoom Out",
        "Slide Left",
        "Slide Right",
        "Slide Down",
        "Slide Up"
    )

    val defaultComfyWorkflowTemplate = """{
  "3": {
    "class_type": "KSampler",
    "inputs": {
      "seed": {{SEED}},
      "steps": 20,
      "cfg": 3.5,
      "sampler_name": "euler",
      "scheduler": "simple",
      "denoise": 1,
      "model": ["1", 0],
      "positive": ["6", 0],
      "negative": ["7", 0],
      "latent_image": ["5", 0]
    }
  },
  "6": {
    "class_type": "CLIPTextEncode",
    "inputs": {
      "text": "{{PROMPT}}",
      "clip": ["2", 0]
    }
  },
  "7": {
    "class_type": "CLIPTextEncode",
    "inputs": {
      "text": "{{NEGATIVE_PROMPT}}",
      "clip": ["2", 0]
    }
  }
}"""
}
