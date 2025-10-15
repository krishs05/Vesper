# AI-Powered Personal Assistant - Android

A modern Android application showcasing on-device AI capabilities with voice interaction, RAG (Retrieval Augmented Generation), and natural language action execution. This portfolio project demonstrates advanced Android development techniques and AI integration.

## 🌟 Features

### Core Capabilities
- **Voice-Powered Interface**: Speech-to-text using Android SpeechRecognizer with real-time transcription
- **On-Device AI**: Gemini Nano integration via Android AICore for private, fast inference
- **Text-to-Speech**: Natural voice responses with customizable speech rate
- **Conversational Memory**: Context-aware conversations with message history management

### RAG (Retrieval Augmented Generation)
- **Semantic Search**: ONNX Runtime-powered embedding generation for vector search
- **Multi-Source Context**: Access to calendar events, contacts, and notes
- **Smart Retrieval**: Cosine similarity-based relevance scoring
- **Incremental Indexing**: Background workers for efficient data processing

### Action Execution
- Set reminders with natural language
- Create notes and manage information
- Open apps by name
- Search contacts
- Calendar event management (add, query, modify)
- Message composition assistance

### Background Intelligence
- Proactive morning briefings
- Contextual suggestions based on time and usage patterns
- Automatic data indexing with WorkManager
- Battery-optimized background processing

## 🏗️ Architecture

This project follows **Clean Architecture** principles with clear separation of concerns:

```
app/
├── data/              # Data layer
│   ├── local/        # Room database (entities, DAOs)
│   ├── repository/   # Repository implementations
│   ├── ai/           # AI clients (Gemini Nano, Embeddings)
│   ├── voice/        # Speech recognition & TTS
│   ├── action/       # Action parsing & execution
│   ├── datasource/   # Calendar, Contacts, Notes
│   ├── worker/       # Background workers
│   └── permission/   # Permission management
├── domain/           # Business logic layer
│   ├── model/        # Domain models
│   ├── repository/   # Repository interfaces
│   └── usecase/      # Use cases (interactors)
└── presentation/     # UI layer
    ├── chat/         # Chat screen (MVI)
    ├── settings/     # Settings screen
    ├── onboarding/   # Onboarding flow
    ├── navigation/   # Navigation graph
    ├── theme/        # Material 3 theming
    └── components/   # Reusable UI components
```

### Design Patterns
- **MVI (Model-View-Intent)**: Unidirectional data flow for predictable state management
- **Repository Pattern**: Abstract data sources behind clean interfaces
- **Use Case Pattern**: Encapsulate business logic in reusable components
- **Dependency Injection**: Hilt for compile-time DI with scoped dependencies

## 🔧 Tech Stack

### Core Android
- **Language**: Kotlin 1.9.20
- **Min SDK**: 33 (Android 13)
- **Target SDK**: 34

### UI Framework
- **Jetpack Compose**: Modern declarative UI with Material 3
- **Compose BOM**: 2024.02.00
- **Navigation Compose**: Type-safe navigation

### Architecture Components
- **Room**: 2.6.1 - Local database with Flow support
- **ViewModel & LiveData**: Lifecycle-aware components
- **Hilt**: 2.48 - Dependency injection
- **WorkManager**: 2.9.0 - Background task scheduling

### AI & ML
- **Gemini Nano**: On-device LLM via Android AICore
- **ONNX Runtime**: 1.16.0 - Embedding generation (sentence-transformers)
- **Vector Search**: Custom cosine similarity implementation

### Coroutines & Flow
- **Kotlin Coroutines**: 1.7.3 - Asynchronous programming
- **Flow**: Reactive data streams

### Additional Libraries
- **DataStore**: Preferences storage
- **Security Crypto**: EncryptedSharedPreferences for sensitive data

## 🚀 Getting Started

### Prerequisites
- Android Studio Hedgehog (2023.1.1) or later
- JDK 17
- Android device/emulator with Android 13+ (SDK 33+)

### Setup Instructions

1. **Clone the repository**
   ```bash
   git clone https://github.com/yourusername/ai-assistant-android.git
   cd ai-assistant-android
   ```

2. **Open in Android Studio**
   - Open Android Studio
   - Select "Open an Existing Project"
   - Navigate to the cloned directory

3. **Sync Gradle**
   - Android Studio will automatically start syncing
   - Wait for dependencies to download

4. **Run the app**
   - Connect an Android device or start an emulator (Android 13+)
   - Click "Run" or press Shift + F10

### Gemini Nano Setup

⚠️ **Important**: Gemini Nano via Android AICore requires:
- Android 14+ (SDK 34+) for full support
- Google Play Services 
- Device support (limited availability as of 2024)

**Current Implementation**: The app includes a mock implementation for development/testing. To use the actual Gemini Nano:

1. Add AICore dependency (when officially released):
   ```kotlin
   implementation("com.google.android.aicore:aicore:x.x.x")
   ```

2. Update `GeminiNanoClient.kt` to use real AICore API:
   ```kotlin
   // Replace mock implementation with:
   private val aiCore = AICore.getInstance(context)
   ```

3. Check device compatibility:
   ```kotlin
   val isSupported = AICore.isSupported(context)
   ```

### ONNX Model Setup (Optional)

For real semantic search with embeddings:

1. Download `all-MiniLM-L6-v2` ONNX model:
   ```bash
   # Download from Hugging Face
   wget https://huggingface.co/sentence-transformers/all-MiniLM-L6-v2/resolve/main/onnx/model.onnx
   ```

2. Place model in `app/src/main/assets/models/`

3. Update `EmbeddingGenerator.kt` to load the model:
   ```kotlin
   private fun loadModel(): OrtSession {
       val modelBytes = context.assets.open("models/model.onnx").readBytes()
       return ortEnvironment.createSession(modelBytes)
   }
   ```

## 📱 Permissions

The app requires the following permissions:

### Essential
- `RECORD_AUDIO`: Voice input functionality

### Optional (for full features)
- `READ_CALENDAR`, `WRITE_CALENDAR`: Calendar integration
- `READ_CONTACTS`: Contact access for communication
- `POST_NOTIFICATIONS`: Proactive suggestions
- `SCHEDULE_EXACT_ALARM`: Precise reminders

Users can grant permissions during onboarding or later in settings.

## 🎯 Key Use Cases

### 1. Voice Conversation
```kotlin
// User speaks: "Remind me to call John tomorrow at 2 PM"
// System:
// 1. Transcribes speech
// 2. Retrieves context (John's contact info, calendar availability)
// 3. Generates AI response
// 4. Parses action (SetReminder)
// 5. Executes reminder creation
// 6. Speaks confirmation
```

### 2. RAG Context Retrieval
```kotlin
// User: "When is my next meeting?"
// System:
// 1. Generates query embedding
// 2. Searches calendar embeddings
// 3. Finds relevant events by cosine similarity
// 4. Passes context to LLM
// 5. LLM generates natural response
```

### 3. Proactive Suggestions
```kotlin
// Morning briefing (via WorkManager):
// 1. Checks calendar for today's events
// 2. Generates summary with Gemini Nano
// 3. Shows notification with briefing
```

## 🧪 Testing

### Unit Tests
```bash
./gradlew test
```

### Instrumented Tests
```bash
./gradlew connectedAndroidTest
```

### Test Coverage
- Repository layer: Mock Room DAOs
- Use cases: Test business logic with fake repositories
- ViewModels: Test state transformations

## 🔒 Security & Privacy

- **On-Device Processing**: All AI inference happens locally (no cloud calls)
- **Encrypted Storage**: Sensitive data encrypted with Android Security Crypto
- **Permission Controls**: Granular permission management
- **Data Privacy**: User data never leaves the device

## 📊 Performance Considerations

### Battery Optimization
- WorkManager constraints (charging, idle)
- Doze mode handling
- Efficient background processing

### Memory Management
- Room pagination for large datasets
- Lazy loading of embeddings
- Proper coroutine lifecycle management

### AI Inference Optimization
- Model caching and warming
- Batch embedding generation
- Streaming responses to reduce latency

## 🛠️ Development Decisions

### Why Gemini Nano?
- On-device processing for privacy
- Low latency compared to cloud APIs
- Works offline
- Designed for mobile hardware

### Why ONNX Runtime?
- Cross-platform embedding generation
- Optimized for mobile inference
- Standard model format
- Good performance on Android

### Why MVI over MVVM?
- Unidirectional data flow
- Predictable state management
- Better for complex UI states
- Easier to test and debug

### Why Clean Architecture?
- Clear separation of concerns
- Testable business logic
- Easy to swap implementations
- Scalable codebase

## 🚧 Known Limitations

1. **Gemini Nano Availability**: Limited device support as of 2024
2. **Mock Implementations**: Some features use mocks for demo purposes
3. **Action Parsing**: Simple regex-based parsing (could use more sophisticated NLP)
4. **Embedding Model**: Requires ONNX model file for production use

## 🔮 Future Enhancements

- [ ] Multi-language support
- [ ] Custom wake word detection
- [ ] Integration with more data sources (emails, messages)
- [ ] Advanced action chaining
- [ ] User preference learning
- [ ] Export/import conversation history
- [ ] Widgets for quick access

## 📝 License

This project is created as a portfolio demonstration. Feel free to use it as reference for your own projects.

## 👤 Author

**Your Name**
- Portfolio: [yourportfolio.com](https://yourportfolio.com)
- LinkedIn: [linkedin.com/in/yourprofile](https://linkedin.com/in/yourprofile)
- GitHub: [@yourusername](https://github.com/yourusername)

## 🙏 Acknowledgments

- Google for Gemini Nano and Android AICore
- Microsoft for ONNX Runtime
- Sentence-Transformers team for embedding models
- Android community for excellent libraries and tools

## 📚 Resources

- [Android AICore Documentation](https://developer.android.com/)
- [Jetpack Compose Guidelines](https://developer.android.com/jetpack/compose)
- [Clean Architecture by Uncle Bob](https://blog.cleancoder.com/uncle-bob/2012/08/13/the-clean-architecture.html)
- [ONNX Runtime Android](https://onnxruntime.ai/docs/tutorials/mobile/android.html)
- [Sentence Transformers](https://www.sbert.net/)

---

**Note**: This is a portfolio/demonstration project. For production use, additional error handling, testing, accessibility features, and optimizations would be required.

