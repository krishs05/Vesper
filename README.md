<div align="center">

<img src="app/src/main/res/drawable/ic_vesper_logo.png" alt="Vesper Logo" width="160"/>

# Vesper

[![Version](https://img.shields.io/badge/version-0.1%20(alpha)-blue)](https://github.com/krishs05/Vesper/releases)
[![Platform](https://img.shields.io/badge/platform-Android%2013%2B-green)](https://developer.android.com/)
[![License](https://img.shields.io/badge/license-MIT-orange)](LICENSE)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.1.0-purple)](https://kotlinlang.org/)

**Hybrid local GGUF and remote Cloud AI assistant for Android**

[Overview](#overview) • [Key Capabilities](#key-capabilities) • [Installation](#installation) • [Architecture](#architecture) • [Contributing](#contributing) • [License](#license)

</div>

---

## Overview

Vesper is an Android personal assistant that combines local GGUF model execution with remote cloud AI providers. Local models process prompts entirely on-device via `llama.cpp` JNI bindings. When cloud models are enabled, API keys are stored on-device using Android `EncryptedSharedPreferences`.

---

## Key Capabilities

### AI Engine & Model Switching
- **Local Inference**: Native `llama.cpp` JNI bindings for local GGUF models (`Qwen 2.5 1.5B`, `Llama 3.2 1B`, `SmolLM2 1.7B`, `TinyLlama 1.1B`).
- **Cloud Providers**: Built-in REST/SSE integrations for **OpenAI**, **Anthropic**, **Google Gemini**, **Moonshot AI (Kimi)**, **OpenRouter**, **AWS Bedrock**, and **Custom OpenAI-Compatible Endpoints** (Ollama, LM Studio, vLLM).
- **On-Device Key Security**: Encrypted API key storage backed by Android KeyStore and AES-256-GCM `EncryptedSharedPreferences`.
- **Model Switcher**: Dynamic switcher in the top bar to swap between active local and cloud models.

### Workspace Modes
- **Chat Mode**: Standard conversational assistant with local RAG context retrieval.
- **Imagine Mode**: AI image generation powered by FLUX.2 Pro, DALL-E 3 (`gpt-image-2`), and Gemini Image.
- **Thinking Mode**: Chain-of-thought reasoning using DeepSeek R1, o3-pro, and o4-mini.
- **Voice Mode**: Real-time speech input and text-to-speech with customizable voices.

### RAG & On-Device Actions
- **Local Context**: Embedding generation via ONNX Runtime to query calendar events, contacts, and notes.
- **Natural Language Actions**: Create notes, schedule reminders, open installed apps, and search contacts.

---

## Installation

### Requirements
- **Android Studio**: 2023.1.1 (Hedgehog) or newer
- **JDK**: 17+
- **Android SDK**: Min SDK 33 (Android 13+)
- **Android NDK**: 27.2.12479018
- **CMake**: 3.22.1

### Build Steps

1. **Clone the repository**
   ```bash
   git clone https://github.com/krishs05/Vesper.git
   cd Vesper
   ```

2. **Initialize submodules**
   ```bash
   git submodule update --init --recursive
   ```

3. **Build APK**
   ```bash
   ./gradlew :app:assembleDebug
   ```
   The compiled APK will be generated at `app/build/outputs/apk/debug/app-debug.apk`.

---

## Architecture

Vesper uses Clean Architecture and MVI (Model-View-Intent) pattern:

```
app/src/main/java/com/assistant/
├── data/
│   ├── ai/              # GGUF, RemoteApiClient, RemoteAiRouter, ImageGenerationClient
│   ├── local/           # Room Database, DataStore, EncryptedKeyStorage
│   ├── repository/      # Repository implementations
│   ├── voice/           # Speech recognition & TTS engine
│   └── action/          # Action parser & executor
├── domain/
│   ├── model/           # Message, RemoteProviderConfig, AssistantMode
│   ├── repository/      # Repository interfaces
│   └── usecase/         # SendMessageUseCase, RetrieveContextUseCase
└── presentation/
    ├── chat/            # ChatScreen & ChatViewModel
    ├── settings/        # Settings & ApiSettingsScreen
    ├── navigation/      # NavGraph & NavRoute
    └── theme/           # Material 3 theme & ProviderBrandIcons SVG definitions
```

---

## Technical Stack

- **Language**: Kotlin 2.1.0, C++17
- **UI Framework**: Jetpack Compose, Material 3
- **Native Runtime**: llama.cpp JNI bindings, ONNX Runtime Android
- **Network & Streaming**: OkHttp SSE streaming
- **Security**: AndroidX Security Crypto (`MasterKey`, `EncryptedSharedPreferences`)
- **Dependency Injection**: Hilt 2.54

---

## License

Distributed under the MIT License. See [LICENSE](LICENSE) for details.

---

## Author

**Krish Sawhney**
- GitHub: [@krishs05](https://github.com/krishs05)
- Portfolio: [krish-sawhney-portfolio.vercel.app](https://krish-sawhney-portfolio.vercel.app)
