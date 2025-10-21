<div align="center">

<img src="app/src/main/res/drawable/ic_vesper_logo.png" alt="Vesper Logo" width="200"/>

# Vesper - AI Personal Assistant

[![Version](https://img.shields.io/badge/version-0.065%20(alpha)-blue)](https://github.com/krishs05/AI-app/releases)
[![Platform](https://img.shields.io/badge/platform-Android%2013%2B-green)](https://developer.android.com/)
[![License](https://img.shields.io/badge/license-MIT-orange)](LICENSE)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.1.0-purple)](https://kotlinlang.org/)

**A privacy-focused, on-device AI assistant powered by GGUF models and llama.cpp**

[Features](#-features) • [Installation](#-installation) • [Documentation](#-documentation) • [Contributing](#-contributing) • [Roadmap](#-roadmap)

</div>

---

## 📖 About

**Vesper** is an intelligent personal assistant for Android that runs entirely on your device. Built with cutting-edge on-device AI technology, Vesper ensures your conversations and data never leave your phone, providing complete privacy while delivering powerful AI capabilities.

### Why Vesper?

- 🔒 **100% Privacy**: All AI processing happens locally on your device
- 🚀 **Powerful GGUF Support**: Run state-of-the-art language models like TinyLlama, Phi-2, and Llama 2
- 🎯 **RAG Integration**: Retrieval-Augmented Generation with access to your calendar, contacts, and notes
- 🗣️ **Voice Interface**: Natural voice conversations with speech-to-text and text-to-speech
- ⚡ **Native Performance**: Built with llama.cpp JNI bindings for optimal speed
- 🎨 **Modern UI**: Beautiful Material 3 design with Jetpack Compose

---

## ✨ Features

### 🤖 AI Capabilities

- **Native GGUF Model Support**: Full llama.cpp integration with JNI bindings
- **Multiple Model Support**: Download and run TinyLlama, Phi-2, Mistral 7B, and more
- **Custom Model Import**: Add any GGUF model from HuggingFace
- **Configurable Performance**: Adjust CPU threads (1-8) and context length (512-4096 tokens)
- **Smart Error Handling**: Graceful degradation with helpful error messages

### 🎙️ Voice & Interaction

- **Voice Input**: Real-time speech-to-text with live transcription
- **Natural Responses**: Text-to-speech with customizable voice
- **Conversational Memory**: Context-aware conversations with message history
- **Streaming Responses**: Token-by-token generation for responsive feel

### 🔍 RAG (Retrieval-Augmented Generation)

- **Semantic Search**: ONNX Runtime-powered embedding generation
- **Multi-Source Context**: Access to calendar events, contacts, and notes
- **Smart Retrieval**: Cosine similarity-based relevance scoring
- **Background Indexing**: Automatic data processing with WorkManager

### 🎯 Action Execution

- ✅ Set reminders with natural language
- 📝 Create and manage notes
- 📱 Open apps by name
- 👥 Search and find contacts
- 📅 Calendar event management
- 💬 Message composition assistance

### 🔧 Model Management

- **Built-in Models**: TinyLlama, Phi-2, Mistral 7B, Llama 2 7B
- **Custom Model Downloads**: Direct import from HuggingFace URLs
- **Performance Settings**: Configure threads and context length
- **GPU Acceleration**: Vulkan backend support for faster inference
- **Model Status Display**: See which model is loaded in real-time
- **Easy Model Switching**: Load and unload models with one tap
- **Download Management**: Pause and resume model downloads

---

## 🚀 Installation

### Prerequisites

- **Android Studio**: Hedgehog (2023.1.1) or later
- **JDK**: 17 or higher
- **Android Device/Emulator**: Android 13+ (SDK 33+)
- **NDK**: 27.2.12479018 (for native builds)
- **CMake**: 3.22.1

### Quick Start

1. **Clone the repository**
   ```bash
   git clone https://github.com/krishs05/AI-app.git
   cd AI-app
   ```

2. **Initialize llama.cpp submodule**
   ```bash
   git submodule update --init --recursive
   ```

3. **Open in Android Studio**
   - Launch Android Studio
   - Select "Open an Existing Project"
   - Navigate to the cloned directory

4. **Sync and Build**
   - Android Studio will automatically sync Gradle
   - Wait for dependencies to download
   - Native libraries will be built automatically

5. **Run the app**
   - Connect an Android device or start an emulator (Android 13+)
   - Click "Run" or press `Shift + F10`

### First Launch Setup

1. **Download a Model**
   - Open Settings → Model Management
   - Choose TinyLlama 1.1B for testing (669MB)
   - Tap "Download" and wait for completion

2. **Load the Model**
   - Tap the Play button next to the downloaded model
   - Wait for "Model loaded successfully" message

3. **Start Chatting**
   - Return to the chat screen
   - You'll see the model name in the header
   - Start typing or use voice input!

---

## 🏗️ Architecture

Vesper follows **Clean Architecture** with clear separation of concerns:

```
📁 app/
├── 📂 data/              # Data layer
│   ├── ai/              # AI clients (GGUF, Gemini, Embeddings)
│   ├── local/           # Room database, DataStore
│   ├── repository/      # Repository implementations
│   ├── voice/           # Speech recognition & TTS
│   ├── action/          # Action parsing & execution
│   ├── datasource/      # Calendar, Contacts, Notes
│   ├── worker/          # Background workers
│   └── permission/      # Permission management
├── 📂 domain/            # Business logic layer
│   ├── model/           # Domain models
│   ├── repository/      # Repository interfaces
│   └── usecase/         # Use cases (interactors)
├── 📂 presentation/      # UI layer
│   ├── chat/            # Chat screen (MVI)
│   ├── settings/        # Settings & model management
│   ├── onboarding/      # Onboarding flow
│   ├── navigation/      # Navigation graph
│   ├── theme/           # Material 3 theming
│   └── components/      # Reusable UI components
└── 📂 cpp/               # Native layer
    ├── llama.cpp/       # llama.cpp submodule
    └── llama_jni.cpp    # JNI bindings
```

### Design Patterns

- **MVI (Model-View-Intent)**: Unidirectional data flow for predictable state
- **Repository Pattern**: Abstract data sources behind clean interfaces
- **Use Case Pattern**: Encapsulate business logic in reusable components
- **Dependency Injection**: Hilt for compile-time DI

---

## 🛠️ Tech Stack

### Core Android
- **Kotlin**: 2.1.0
- **Min SDK**: 33 (Android 13)
- **Target SDK**: 36 (Android 14+)
- **AGP**: 8.13.0

### UI Framework
- **Jetpack Compose**: Modern declarative UI
- **Material 3**: Latest Material Design
- **Compose BOM**: 2024.02.00
- **Navigation Compose**: Type-safe navigation

### Architecture Components
- **Room**: 2.6.1 - Local database
- **ViewModel**: Lifecycle-aware components
- **Hilt**: 2.54 - Dependency injection
- **WorkManager**: 2.9.0 - Background tasks
- **DataStore**: Preferences storage

### AI & ML
- **llama.cpp**: Native GGUF inference engine
- **JNI Bindings**: Custom C++ integration
- **ONNX Runtime**: 1.16.0 - Embedding generation
- **Vector Search**: Cosine similarity for RAG

### Native Build
- **CMake**: 3.22.1
- **NDK**: 27.2.12479018
- **Target Architectures**: ARM64-v8a, x86_64
- **STL**: c++_shared

### Additional Libraries
- **OkHttp**: 4.12.0 - Model downloads
- **Kotlin Coroutines**: 1.7.3 - Async programming
- **Security Crypto**: Encrypted preferences
- **Compose Markdown**: Markdown rendering

---

## 📱 Permissions

### Essential
- `RECORD_AUDIO` - Voice input functionality

### Optional (for full features)
- `READ_CALENDAR`, `WRITE_CALENDAR` - Calendar integration
- `READ_CONTACTS` - Contact access
- `POST_NOTIFICATIONS` - Proactive suggestions
- `SCHEDULE_EXACT_ALARM` - Precise reminders

All permissions are requested at runtime with clear explanations.

---

## 🐛 Known Issues

### Critical
- ⚠️ **Inference Stability**: Some models may crash on first run - reload model if this happens
- ⚠️ **Memory Usage**: Large models (7B+) require 4GB+ RAM
- ⚠️ **Emulator Performance**: x86_64 emulators are slower than ARM64 devices

### Minor
- 🔸 Model download progress may not update smoothly
- 🔸 Voice recognition requires internet for some devices
- 🔸 First inference after loading model is slower (model warm-up)

### Workarounds
- **Crash on inference**: Reload the model and try again
- **Slow performance**: Reduce thread count to 1 in Performance Settings
- **Out of memory**: Use smaller models (TinyLlama, Phi-2)

---

## 🔮 Roadmap

### Version 0.065 (Current - Hotfix)
- [x] **Fixed OpenMP crashes** - Migrated to pthreads for stable multi-threading
- [x] **Improved LLM output quality** - ChatML format with adaptive sampling
- [x] **Enhanced disk space handling** - Pre-download validation with safety margins
- [x] **Better inference parameters** - Reduced temperature and optimized token generation

### Version 0.06 (Released)
- [x] Streaming token generation with live updates
- [x] Model quantization display (Q2, Q3, Q4, Q5, Q8)
- [x] GPU acceleration support (Vulkan backend documentation)
- [x] Improved error messages and recovery
- [x] Model download pause/resume
- [x] Conversation export/import

### Version 0.07
- [ ] Multi-language support (Spanish, French, German)
- [ ] Custom system prompts
- [ ] Fine-tuning support for personalization
- [ ] Advanced RAG with web search
- [ ] Voice wake word detection
- [ ] Widgets for quick access

### Version 0.08
- [ ] Multi-modal support (image understanding)
- [ ] Plugin system for extensibility
- [ ] Cloud sync (optional, encrypted)
- [ ] Advanced analytics and insights
- [ ] Accessibility improvements
- [ ] Tablet and foldable support

### Long-term Vision
- [ ] iOS version with shared Kotlin Multiplatform logic
- [ ] Desktop companion app
- [ ] Developer API for third-party integrations
- [ ] Community model marketplace
- [ ] Offline voice recognition

---

## 🤝 Contributing

Contributions are welcome! Whether you're fixing bugs, adding features, or improving documentation, your help is appreciated.

### How to Contribute

1. **Fork the repository**
2. **Create a feature branch**
   ```bash
   git checkout -b feature/amazing-feature
   ```
3. **Make your changes**
4. **Test thoroughly**
5. **Commit your changes**
   ```bash
   git commit -m "Add amazing feature"
   ```
6. **Push to your fork**
   ```bash
   git push origin feature/amazing-feature
   ```
7. **Open a Pull Request**

### Development Guidelines

- Follow existing code style and architecture
- Write clear commit messages
- Add tests for new features
- Update documentation as needed
- Test on both ARM64 and x86_64 architectures

### Areas for Contribution

- 🐛 Bug fixes and stability improvements
- 📝 Documentation improvements
- 🌐 Translations and localization
- ✨ New features and enhancements
- 🎨 UI/UX improvements
- 🧪 Test coverage expansion

---

## 📚 Documentation

### For Users
- [Getting Started Guide](docs/GETTING_STARTED.md)
- [Model Management](docs/MODELS.md)
- [Voice Commands](docs/VOICE_COMMANDS.md)
- [Troubleshooting](docs/TROUBLESHOOTING.md)

### For Developers
- [Architecture Overview](docs/ARCHITECTURE.md)
- [Native Build Guide](docs/NATIVE_BUILD.md)
- [GGUF Integration](README-GGUF.md)
- [GPU Acceleration Guide](docs/GPU_ACCELERATION.md)
- [Contributing Guide](CONTRIBUTING.md)

---

## 🔒 Privacy & Security

- **100% On-Device**: All AI processing happens locally
- **No Cloud Calls**: Your conversations never leave your device
- **Encrypted Storage**: Sensitive data protected with Android Security Crypto
- **Permission Controls**: Granular permission management
- **Open Source**: Full transparency - audit the code yourself

---

## 📄 License

This project is licensed under the **MIT License** - see the [LICENSE](LICENSE) file for details.

### Why MIT?
- ✅ Free to use, modify, and distribute
- ✅ Commercial use allowed
- ✅ Simple and permissive
- ✅ Compatible with most dependencies
- ✅ Great for learning and portfolio projects

---

## 👤 Author

**Krish Sawhney**

- 🌐 Portfolio: [krish-sawhney-portfolio.vercel.app](https://krish-sawhney-portfolio.vercel.app)
- 💻 GitHub: [@krishs05](https://github.com/krishs05)
- 📧 Contact: [Through Portfolio](https://krish-sawhney-portfolio.vercel.app)

---

## 🙏 Acknowledgments

Special thanks to:

- **[llama.cpp](https://github.com/ggerganov/llama.cpp)** - Georgi Gerganov for the amazing C++ inference engine
- **[Hugging Face](https://huggingface.co/)** - For hosting thousands of GGUF models
- **Google** - For Gemini Nano and Android AICore
- **Microsoft** - For ONNX Runtime
- **Sentence-Transformers** - For embedding models
- **Android Community** - For excellent libraries and tools
- **TheBloke** - For quantized GGUF model conversions

---

## 📊 Project Stats

- **Lines of Code**: ~15,000+
- **Languages**: Kotlin (90%), C++ (8%), Other (2%)
- **Architecture Layers**: 3 (Data, Domain, Presentation)
- **Native Libraries**: llama.cpp, ggml, ONNX Runtime
- **Supported Models**: 100+ from HuggingFace
- **Active Development**: Yes

---

## 🔗 Related Projects

- [llama.cpp](https://github.com/ggerganov/llama.cpp) - C++ inference engine
- [Ollama](https://ollama.ai/) - Desktop AI model runner
- [LocalAI](https://github.com/go-skynet/LocalAI) - Self-hosted AI alternative
- [PrivateGPT](https://github.com/imartinez/privateGPT) - Privacy-focused document QA

---

## 📞 Support

Need help? Have questions?

- 📖 Check the [Documentation](docs/)
- 🐛 [Report a Bug](https://github.com/krishs05/AI-app/issues/new?template=bug_report.md)
- 💡 [Request a Feature](https://github.com/krishs05/AI-app/issues/new?template=feature_request.md)
- 💬 [Start a Discussion](https://github.com/krishs05/AI-app/discussions)

---

## ⭐ Star History

If you find Vesper useful, please consider giving it a star! It helps others discover the project.

[![Star History Chart](https://api.star-history.com/svg?repos=krishs05/AI-app&type=Date)](https://star-history.com/#krishs05/AI-app&Date)

---

<div align="center">

**Built with ❤️ for privacy-conscious AI enthusiasts**

[⬆ Back to Top](#vesper---ai-personal-assistant)

</div>
