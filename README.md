# OpenStudio AI v2.0.0 (Android APK)

A redesigned, motion-graphics-powered, **English-UI** Android studio combining:
- **Official BYOK API Integrations:** **OpenAI GPT-6.3 Astra** (`api.openai.com` / OpenRouter `openai/gpt-6.3-astra`) and **Meta Muse Video 2** (`https://api.meta.ai/v1/videos`, `muse-video-2.0`, 4–30s 720p with native audio & 6 aspect ratios)
- **Free & Open-Source Engines:** OpenRouter `:free` models (`z-ai/glm-5.3:free`, `nvidia/nemotron-3-ultra-550b-a55b:free`, `google/gemma-4-31b-it:free`), **Lightricks LTX-2.5** & **Wan 2.2 Fast** (ZeroGPU Gradio SSE), **Self-Hosted ComfyUI / Ollama / llama-server**, and **100% offline on-device `llama.cpp`** (b9878, ARM64 NEON, MIT).

> **Transparency Note:** OpenAI **GPT-6.3 Astra** and Meta **Muse Video 2** are closed-source proprietary models. They work in this app strictly through your own official API keys (BYOK). Free open-weights alternatives (`GLM 5.3`, `Nemotron 550B`, `Gemma 4`, `LTX-2.5`, `Wan 2.2`, `Qwen 3.5`) work without paying for proprietary APIs.

## Visual & Motion Graphics (v2.0.0)
- Custom generated crystalline prism **app icon & launcher mipmaps** (`mdpi`–`xxxhdpi`)
- Custom hero banner & flagship card artwork (**GPT-6.3 Astra** & **Meta Muse Video 2**)
- Animated **Splash Reveal**, live 60fps **Aurora Mesh Canvas**, **Orbital Brand Logo**, **Shimmer CTA Buttons**, **Neural Wave Bars**, **Video Render Orb** (rotating arcs + live timer), smooth **AnimatedContent** tab transitions, and **Floating Glass 5-Tab Dock**.

## Build From Source
```bash
gradle assembleRelease
```
Output: `app/build/outputs/apk/release/app-release.apk`
