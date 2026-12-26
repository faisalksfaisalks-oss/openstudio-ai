# OpenStudio AI (Android APK)

Free, MIT-licensed open-source Android studio uniting the strongest **real** open-weights alternatives to **GPT-6.3 Astra** and **Muse Video 2** (checked December 26, 2026).

> **Transparency Note:** OpenAI **GPT-6.3 Astra** and Meta **Muse Video 2** are closed-source proprietary models with no official open weights. OpenStudio AI never fakes them—it connects you directly to verified open-source/open-weights alternatives.

## What's Inside

1. **Chat Tab (LLM Studio)**
   - **Cloud Free (OpenRouter `:free`):** Live model discovery (`GET https://openrouter.ai/api/v1/models`) featuring `z-ai/glm-5.3:free`, `nvidia/nemotron-3-ultra-550b-a55b:free`, `google/gemma-4-31b-it:free`, `google/gemma-4-26b-a4b-it:free`, `nvidia/nemotron-3.5-super-vl:free`, and more ($0, no credit card). Also presets for Groq, NVIDIA NIM, Hugging Face Router, Google AI Studio, DeepSeek, or any custom OpenAI-compatible URL.
   - **Local Server Mode (Unlimited, No API Key):** Connect to **Ollama**, **llama.cpp `llama-server`**, **LM Studio**, or **Termux on-phone server**.
   - **100% Offline On-Device (`llama.cpp` b9878):** Powered by `dev.ffmpegkit-maintained:llama-android:0.1.1` (MIT, ARM64 NEON, Android 15 16KB page aligned).
   - SSE streaming, collapsible `<think>` reasoning trace, Vision image attachment, Malayalam/English toggle, temperature/top-p/max-tokens/threads/context sliders, system prompt presets, local history.

2. **Video & Audio Tab (Muse Video 2 Open-Weights Alternatives)**
   - **Lightricks LTX-2.5** (`lightricks-ltx-2-5.hf.space/gradio_api/call/run`) — synchronized video + audio, auto length ≤15s, conv/diffusion decoder, Gemma-4 prompt enhancer, T2V & I2V.
   - **Lightricks LTX-2.3** (`lightricks-ltx-2-3.hf.space/gradio_api/call/generate_video`).
   - **LTX-2 Turbo** (`alexnasa-ltx-2-turbo.hf.space/gradio_api/call/generate_video`) — start/end frames + Camera Control LoRA.
   - **Wan 2.2 Fast** (`prithivmlmods-wan2-2-fast.hf.space/gradio_api/call/generate_video`) — Apache 2.0 I2V.
   - **Self-Hosted ComfyUI** (`http://<PC-IP>:8188`) — unlimited free rendering with editable API workflow JSON placeholders (`{{PROMPT}}`, `{{NEGATIVE_PROMPT}}`, `{{SEED}}`).
   - **Custom HF Space / WanGP** probe & browser launcher.
   - Built-in **AI Prompt Enhancer**, in-app `VideoView` MP4 player, **Save to Gallery (`Movies/OpenStudioAI`)**, Share via `FileProvider`, local video history.

3. **Models Hub Tab**
   - Resumable HTTP Range downloader for verified non-gated `.gguf` models:
     - `Qwen 2.5 0.5B Instruct` (Q4_K_M, ~468 MB)
     - `Qwen 3.5 0.8B` (Q4_K_M, ~508 MB)
     - `Llama 3.2 1B Instruct` (Q4_K_M, ~770 MB)
     - `SmolLM2 1.7B Instruct` (Q4_K_M, ~1.0 GB)
     - `Qwen 2.5 1.5B Instruct` (Q4_K_M, ~1.06 GB)
     - `Qwen 3.5 2B` (Q4_K_M, ~1.22 GB)
     - `Gemma 4 E2B IT` (Q4_K_M, ~2.96 GB, Apache 2.0)
   - Import any `.gguf` file from phone storage.
   - Verified catalog of flagship open-weights models (`DeepSeek-V4.1-Flash`, `DeepSeek-V4-Pro`, `Kimi K3.1 Pro`, `Qwen 3.8 27B`, `Gemma 4 31B`, `LTX-2.5`, `Wan 2.2`, `Ovi 1.1`, `HunyuanVideo 1.5`), companion APKs (`timmyy123/LLM-Hub`, `google-ai-edge/gallery`), and copyable Termux / Ollama / WanGP / ComfyUI commands.

4. **Settings & Privacy**
   - Instant `മലയാളം / English` language switcher.
   - All keys, chats, and videos stay strictly on-device. No ads, no telemetry, no backend server.

## Build From Source

Requires JDK 17/21, Gradle 8.8+, and Android SDK (`platforms;android-35`, `build-tools;35.0.0`).

```bash
gradle assembleRelease assembleDebug
```

Outputs:
- `app/build/outputs/apk/release/app-release.apk` (installable arm64-v8a APK signed with debug key)
- `app/build/outputs/apk/debug/app-debug.apk`
