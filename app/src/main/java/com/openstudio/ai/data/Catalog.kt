package com.openstudio.ai.data

import com.openstudio.ai.model.CatalogEntry
import com.openstudio.ai.model.GgufModelSpec
import com.openstudio.ai.model.LlmModelOption
import com.openstudio.ai.model.LlmProviderPreset
import com.openstudio.ai.model.SetupScript
import com.openstudio.ai.model.SystemPromptPreset
import com.openstudio.ai.model.VideoAspectPreset

object Catalog {

    // Official GPT-6.3 Astra BYOK endpoints (Dec 2026)
    val astraProviderPresets = listOf(
        LlmProviderPreset(
            id = "openai",
            name = "OpenAI Official",
            baseUrl = "https://api.openai.com/v1",
            defaultModel = "gpt-6.3-astra",
            requiresKey = true,
            isLocal = false,
            badge = "OFFICIAL",
            note = "Official OpenAI API for GPT-6.3 Astra (paid key; bring your own key).",
            keyUrl = "https://platform.openai.com/api-keys"
        ),
        LlmProviderPreset(
            id = "openrouter_astra",
            name = "OpenRouter (Astra)",
            baseUrl = "https://openrouter.ai/api/v1",
            defaultModel = "openai/gpt-6.3-astra",
            requiresKey = true,
            isLocal = false,
            badge = "BYOK",
            note = "Call openai/gpt-6.3-astra through your OpenRouter balance (or switch to Free Cloud tab for \$0 models).",
            keyUrl = "https://openrouter.ai/openai/gpt-6.3-astra"
        )
    )

    val astraModels = listOf(
        LlmModelOption("gpt-6.3-astra", "OpenAI: GPT-6.3 Astra", "1M ctx", listOf("OFFICIAL", "FLAGSHIP"), isFree = false),
        LlmModelOption("openai/gpt-6.3-astra", "OpenRouter: GPT-6.3 Astra", "1.05M ctx", listOf("BYOK", "VISION", "REASONING"), isFree = false),
        LlmModelOption("openai/gpt-6.3-astra:batch", "OpenRouter: GPT-6.3 Astra Batch", "1.05M ctx", listOf("BYOK", "50% COST"), isFree = false),
        LlmModelOption("~openai/gpt-astra-latest", "OpenRouter: GPT Astra Latest", "1.05M ctx", listOf("BYOK", "AUTO"), isFree = false)
    )

    // Free / open-source cloud providers
    val providerPresets = listOf(
        LlmProviderPreset(
            id = "openrouter",
            name = "OpenRouter Free",
            baseUrl = "https://openrouter.ai/api/v1",
            defaultModel = "z-ai/glm-5.3:free",
            requiresKey = true,
            isLocal = false,
            badge = "FREE",
            note = "15+ huge free models (\$0, no card required, ~200 req/day).",
            keyUrl = "https://openrouter.ai/keys"
        ),
        LlmProviderPreset(
            id = "groq",
            name = "Groq Free Tier",
            baseUrl = "https://api.groq.com/openai/v1",
            defaultModel = "llama-3.3-70b-versatile",
            requiresKey = true,
            isLocal = false,
            badge = "FAST",
            note = "Ultra-fast inference free tier for open-weights LLMs.",
            keyUrl = "https://console.groq.com/keys"
        ),
        LlmProviderPreset(
            id = "nvidia",
            name = "NVIDIA NIM",
            baseUrl = "https://integrate.api.nvidia.com/v1",
            defaultModel = "deepseek-ai/deepseek-v3.2",
            requiresKey = true,
            isLocal = false,
            badge = "CREDITS",
            note = "Free developer credits for DeepSeek, Nemotron, Llama & Qwen.",
            keyUrl = "https://build.nvidia.com/"
        ),
        LlmProviderPreset(
            id = "huggingface",
            name = "HF Router",
            baseUrl = "https://router.huggingface.co/v1",
            defaultModel = "Qwen/Qwen3-235B-A22B",
            requiresKey = true,
            isLocal = false,
            badge = "HF",
            note = "Monthly free inference allowance via your Hugging Face token.",
            keyUrl = "https://huggingface.co/settings/tokens"
        ),
        LlmProviderPreset(
            id = "gemini",
            name = "Google AI Studio",
            baseUrl = "https://generativelanguage.googleapis.com/v1beta/openai",
            defaultModel = "gemini-2.5-flash",
            requiresKey = true,
            isLocal = false,
            badge = "FREE",
            note = "OpenAI-compatible endpoint with generous free quota.",
            keyUrl = "https://aistudio.google.com/apikey"
        ),
        LlmProviderPreset(
            id = "deepseek",
            name = "DeepSeek API",
            baseUrl = "https://api.deepseek.com/v1",
            defaultModel = "deepseek-chat",
            requiresKey = true,
            isLocal = false,
            badge = "MIT",
            note = "Official DeepSeek API (open-weights MIT models).",
            keyUrl = "https://platform.deepseek.com/"
        ),
        LlmProviderPreset(
            id = "custom",
            name = "Custom Endpoint",
            baseUrl = "https://openrouter.ai/api/v1",
            defaultModel = "",
            requiresKey = false,
            isLocal = false,
            badge = "OPEN",
            note = "Connect any OpenAI-compatible proxy or self-hosted gateway."
        )
    )

    val localServerPresets = listOf(
        LlmProviderPreset(
            id = "termux_llama",
            name = "Termux Local",
            baseUrl = "http://127.0.0.1:8080/v1",
            defaultModel = "local",
            requiresKey = false,
            isLocal = true,
            badge = "LOCAL",
            note = "Runs on this Android phone via Termux llama-server."
        ),
        LlmProviderPreset(
            id = "ollama",
            name = "Ollama LAN",
            baseUrl = "http://192.168.1.10:11434/v1",
            defaultModel = "gemma4",
            requiresKey = false,
            isLocal = true,
            badge = "LAN",
            note = "Replace IP with your PC running OLLAMA_HOST=0.0.0.0."
        ),
        LlmProviderPreset(
            id = "lmstudio",
            name = "LM Studio",
            baseUrl = "http://192.168.1.10:1234/v1",
            defaultModel = "local-model",
            requiresKey = false,
            isLocal = true,
            badge = "LAN",
            note = "Enable Local Server inside LM Studio on your PC."
        ),
        LlmProviderPreset(
            id = "llamacpp_lan",
            name = "llama.cpp LAN",
            baseUrl = "http://192.168.1.10:8080/v1",
            defaultModel = "local",
            requiresKey = false,
            isLocal = true,
            badge = "LAN",
            note = "Self-hosted llama-server --host 0.0.0.0 --port 8080."
        )
    )

    val defaultFreeOpenRouterModels = listOf(
        LlmModelOption("z-ai/glm-5.3:free", "Z.ai: GLM 5.3", "1M ctx", listOf("FREE", "TOOLS", "#1 QUALITY")),
        LlmModelOption("nvidia/nemotron-3-ultra-550b-a55b:free", "NVIDIA: Nemotron 3 Ultra 550B", "1M ctx", listOf("FREE", "550B MoE")),
        LlmModelOption("google/gemma-4-31b-it:free", "Google: Gemma 4 31B IT", "262K ctx", listOf("FREE", "APACHE 2.0", "VISION")),
        LlmModelOption("google/gemma-4-26b-a4b-it:free", "Google: Gemma 4 26B A4B", "262K ctx", listOf("FREE", "APACHE 2.0", "VISION")),
        LlmModelOption("nvidia/nemotron-3.5-super-vl:free", "NVIDIA: Nemotron 3.5 Super VL", "1M ctx", listOf("FREE", "VISION")),
        LlmModelOption("nvidia/nemotron-3.5-lightning:free", "NVIDIA: Nemotron 3.5 Lightning", "1M ctx", listOf("FREE", "FAST")),
        LlmModelOption("nvidia/nemotron-3-nano-omni-30b-a3b-reasoning:free", "NVIDIA: Nemotron 3 Nano Omni", "256K ctx", listOf("FREE", "REASONING")),
        LlmModelOption("prime-intellect/intellect-4:free", "Prime Intellect: INTELLECT-4", "1M ctx", listOf("FREE", "TOOLS")),
        LlmModelOption("particle-ai/particle-1:free", "Particle AI: Particle-1", "1M ctx", listOf("FREE", "VISION")),
        LlmModelOption("recursive/flint-v1.1:free", "Recursive: Flint 1.1", "262K ctx", listOf("FREE", "TOOLS")),
        LlmModelOption("liquid/lfm-3-1.7b:free", "LiquidAI: LFM3 1.7B", "262K ctx", listOf("FREE", "FAST")),
        LlmModelOption("openrouter/free", "OpenRouter Auto Free Router", "200K ctx", listOf("FREE", "AUTO"))
    )

    val onDeviceGgufModels = listOf(
        GgufModelSpec(
            id = "qwen25_05b",
            name = "Qwen 2.5 0.5B Instruct",
            fileName = "qwen2.5-0.5b-instruct-q4_k_m.gguf",
            url = "https://huggingface.co/Qwen/Qwen2.5-0.5B-Instruct-GGUF/resolve/main/qwen2.5-0.5b-instruct-q4_k_m.gguf",
            sizeBytes = 491400032L,
            minRamGb = 3,
            license = "Apache 2.0",
            desc = "Ultra-fast starter model. Runs offline on budget 3–4 GB RAM phones.",
            tags = listOf("Q4_K_M", "ULTRA FAST", "OFFLINE")
        ),
        GgufModelSpec(
            id = "qwen35_08b",
            name = "Qwen 3.5 0.8B",
            fileName = "Qwen3.5-0.8B-Q4_K_M.gguf",
            url = "https://huggingface.co/unsloth/Qwen3.5-0.8B-GGUF/resolve/main/Qwen3.5-0.8B-Q4_K_M.gguf",
            sizeBytes = 532517120L,
            minRamGb = 4,
            license = "Apache 2.0",
            desc = "Compact 2026 Qwen 3.5 model with strong reasoning and multilingual fluency.",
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
            desc = "Balanced, crisp lightweight chat model from Meta.",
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
            desc = "Hugging Face's clean compact model for writing, summaries & Q&A.",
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
            desc = "Dependable coding and multilingual assistant for 6 GB RAM phones.",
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
            desc = "Strong 2026 edge model with impressive intelligence per MB.",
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
            desc = "Google's flagship Apache 2.0 edge model. Ideal for 8 GB+ RAM devices.",
            tags = listOf("Q4_K_M", "EDGE FLAGSHIP", "8GB+ RAM")
        )
    )

    val flagshipCatalog = listOf(
        // Official Proprietary Flagships (Integrated via BYOK)
        CatalogEntry(
            name = "GPT-6.3 Astra (OpenAI)",
            category = "Flagship API",
            license = "Proprietary · BYOK",
            sizeOrParams = "1M+ ctx · Vision · Reasoning",
            desc = "Integrated directly in Astra Chat via your OpenAI or OpenRouter API key. Closed-source (no open weights exist).",
            url = "https://developers.openai.com/api/docs/models/gpt-6.3-astra",
            highlight = "LIVE IN CHAT",
            isFlagshipOfficial = true
        ),
        CatalogEntry(
            name = "Meta Muse Video 2",
            category = "Video AI",
            license = "Proprietary · BYOK",
            sizeOrParams = "4–30s · 720p · Native Audio",
            desc = "Integrated directly in Muse Video via official Meta Model API (https://api.meta.ai/v1/videos). Closed-source (\$0.08/s official).",
            url = "https://dev.meta.ai/docs/muse-video",
            highlight = "LIVE IN VIDEO",
            isFlagshipOfficial = true
        ),
        // Open-Weight Alternatives
        CatalogEntry(
            name = "DeepSeek-V4.1-Flash",
            category = "Flagship API",
            license = "MIT Open Weights",
            sizeOrParams = "1M ctx · Reasoning & Code",
            desc = "Leading MIT-licensed open-weights reasoning, coding & agent model.",
            url = "https://huggingface.co/deepseek-ai/DeepSeek-V4.1-Flash",
            highlight = "MIT"
        ),
        CatalogEntry(
            name = "Kimi K3.1 Pro",
            category = "Flagship API",
            license = "Open Weights",
            sizeOrParams = "2.8T MoE · 104B active",
            desc = "Top-ranked open-weights frontier alternative to GPT-6.3 Astra.",
            url = "https://huggingface.co/models?search=Kimi",
            highlight = "#1 OPEN"
        ),
        CatalogEntry(
            name = "Qwen 3.8 27B",
            category = "Flagship API",
            license = "Apache 2.0",
            sizeOrParams = "27B Dense",
            desc = "Self-hostable powerhouse for a single 24 GB GPU using Ollama or llama.cpp.",
            url = "https://huggingface.co/Qwen/Qwen3.8-27B",
            highlight = "APACHE 2.0"
        ),
        CatalogEntry(
            name = "Gemma 4 31B & 26B-A4B",
            category = "Flagship API",
            license = "Apache 2.0",
            sizeOrParams = "26B MoE / 31B · Vision",
            desc = "Multimodal open-weights models — usable FREE right now via OpenRouter :free!",
            url = "https://huggingface.co/google/gemma-4-31B-it",
            highlight = "FREE IN APP"
        ),
        CatalogEntry(
            name = "Lightricks LTX-2.5",
            category = "Video AI",
            license = "Open Weights",
            sizeOrParams = "19B · Synced Audio · 4K",
            desc = "Best open-weights alternative to Muse Video 2. Connected FREE in Muse Video via ZeroGPU!",
            url = "https://huggingface.co/Lightricks/LTX-2.5",
            highlight = "FREE LIVE"
        ),
        CatalogEntry(
            name = "Wan 2.2 (Alibaba)",
            category = "Video AI",
            license = "Apache 2.0",
            sizeOrParams = "5B / 14B MoE",
            desc = "Most permissive Apache 2.0 video model. Live in app + ComfyUI + WanGP.",
            url = "https://huggingface.co/Wan-AI/Wan2.2-TI2V-5B",
            highlight = "APACHE 2.0"
        ),
        CatalogEntry(
            name = "Ovi 1.1 (Character AI)",
            category = "Video AI",
            license = "Open Source",
            sizeOrParams = "Wan 2.2 + MMAudio",
            desc = "10-second 960×960 video with synchronized speech and foley sound.",
            url = "https://github.com/character-ai/Ovi",
            highlight = "AUDIO+VIDEO"
        ),
        CatalogEntry(
            name = "HunyuanVideo 1.5",
            category = "Video AI",
            license = "Open Weights",
            sizeOrParams = "14 GB+ VRAM w/ offload",
            desc = "Efficient open-weights video generator tuned for smaller consumer GPUs.",
            url = "https://github.com/Tencent-Hunyuan/HunyuanVideo-1.5",
            highlight = "LOW VRAM"
        ),
        CatalogEntry(
            name = "LLM Hub (timmyy123)",
            category = "Video AI",
            license = "PolyForm NC",
            sizeOrParams = "Android On-Device APK",
            desc = "Companion APK running LTX-Video 2B & SANA-Video 2B locally on Snapdragon/Tensor NPU.",
            url = "https://github.com/timmyy123/LLM-Hub/releases",
            highlight = "ON-DEVICE"
        ),
        CatalogEntry(
            name = "Google AI Edge Gallery",
            category = "Flagship API",
            license = "Apache 2.0",
            sizeOrParams = "Official Google APK",
            desc = "Official open-source Android app for Gemma 4 & LiteRT-LM on-device.",
            url = "https://github.com/google-ai-edge/gallery/releases",
            highlight = "APACHE 2.0"
        )
    )

    val setupScripts = listOf(
        SetupScript(
            id = "termux_llama",
            title = "Termux On-Phone llama-server",
            desc = "Run an unlimited OpenAI-compatible server directly on Android at http://127.0.0.1:8080/v1.",
            command = """pkg update && pkg install -y git cmake clang wget
git clone --depth 1 https://github.com/ggml-org/llama.cpp
cd llama.cpp && cmake -B build && cmake --build build -j4 --target llama-server
wget -O model.gguf "https://huggingface.co/Qwen/Qwen2.5-1.5B-Instruct-GGUF/resolve/main/qwen2.5-1.5b-instruct-q4_k_m.gguf"
./build/bin/llama-server -m model.gguf --host 127.0.0.1 --port 8080 -c 4096"""
        ),
        SetupScript(
            id = "ollama_lan",
            title = "Ollama LAN Server (PC / Mac)",
            desc = "Serve Gemma 4 / Qwen 3.8 / DeepSeek over Wi-Fi straight to this app.",
            command = """# Linux / macOS:
OLLAMA_HOST=0.0.0.0 ollama serve
ollama pull qwen3.8:27b

# Windows PowerShell:
setx OLLAMA_HOST "0.0.0.0"
ollama run gemma4"""
        ),
        SetupScript(
            id = "wangp_video",
            title = "WanGP (Free Local Video Studio)",
            desc = "Run Wan 2.2, LTX-2, HunyuanVideo & Ovi locally on a 6 GB+ GPU.",
            command = """git clone https://github.com/deepbeepmeep/WanGP.git
cd WanGP
pip install -r requirements.txt
python wgp.py --share"""
        ),
        SetupScript(
            id = "comfyui_lan",
            title = "ComfyUI LAN API (Unlimited Video)",
            desc = "Host unlimited LTX-2.5 / Wan 2.2 / Ovi workflows on port 8188.",
            command = """git clone https://github.com/Comfy-Org/ComfyUI.git
cd ComfyUI
pip install -r requirements.txt
python main.py --listen 0.0.0.0 --port 8188"""
        )
    )

    val systemPromptPresets = listOf(
        SystemPromptPreset(
            id = "assistant",
            label = "Astra Studio",
            prompt = "You are OpenStudio AI, a crisp, expert assistant for coding, design, reasoning, and cinematic video direction. Answer accurately and concisely."
        ),
        SystemPromptPreset(
            id = "coder",
            label = "Coding Pro",
            prompt = "You are a principal software engineer. Deliver clean, complete, production-ready code with sharp rationale."
        ),
        SystemPromptPreset(
            id = "director",
            label = "Film Director",
            prompt = "You are a cinematic AI film director specializing in Meta Muse Video 2, LTX-2.5, and Wan 2.2 prompts. Return one vivid prompt describing subject, action, camera move, lighting, dialogue in quotes, and sound effects."
        ),
        SystemPromptPreset(
            id = "concise",
            label = "Concise",
            prompt = "Be direct, sharp, and factual. Zero filler."
        ),
        SystemPromptPreset(
            id = "malayalam",
            label = "Malayalam",
            prompt = "Respond naturally in clear Malayalam while keeping code, URLs, and identifiers in English."
        )
    )

    val aspectPresets = listOf(
        VideoAspectPreset("16:9", "16:9", 1280, 720),
        VideoAspectPreset("9:16", "9:16", 720, 1280),
        VideoAspectPreset("21:9", "21:9", 1680, 720),
        VideoAspectPreset("4:3", "4:3", 960, 720),
        VideoAspectPreset("3:4", "3:4", 720, 960),
        VideoAspectPreset("1:1", "1:1", 720, 720)
    )

    val ltx2TurboCameraLoras = listOf(
        "No LoRA", "Static", "Detailer", "Zoom In", "Zoom Out", "Slide Left", "Slide Right", "Slide Down", "Slide Up"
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
