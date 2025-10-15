# Architecture Documentation

## Overview

This document provides a detailed explanation of the architectural decisions and patterns used in the AI-Powered Personal Assistant Android app.

## Clean Architecture Layers

### 1. Presentation Layer (`presentation/`)

**Responsibility**: Handle UI logic and user interactions

**Key Components**:
- **Screens**: Composable functions for each screen
- **ViewModels**: Manage UI state using MVI pattern
- **State/Intent/Effect**: Unidirectional data flow
- **Theme**: Material 3 design system implementation

**Pattern**: MVI (Model-View-Intent)
```kotlin
State (immutable) → View (Compose)
       ↑                    ↓
   ViewModel  ←  Intent (user action)
```

**Benefits**:
- Predictable state transitions
- Easy to test
- Time-travel debugging possible
- Clear separation of UI and business logic

### 2. Domain Layer (`domain/`)

**Responsibility**: Business logic, independent of framework

**Key Components**:
- **Models**: Pure Kotlin data classes
- **Use Cases**: Single-responsibility business operations
- **Repository Interfaces**: Abstract data access

**Principles**:
- No Android dependencies
- Pure Kotlin/Java
- Testable without instrumentation
- Framework-agnostic

**Example Use Case**:
```kotlin
class SendMessageUseCase(
    private val repo: ConversationRepository,
    private val contextRetriever: RetrieveContextUseCase,
    private val aiClient: GeminiNanoClient,
    private val actionExecutor: ActionExecutor
) {
    operator fun invoke(message: String): Flow<Result<Response>> {
        // 1. Retrieve context via RAG
        // 2. Build prompt
        // 3. Call AI
        // 4. Parse actions
        // 5. Execute actions
        // 6. Return result
    }
}
```

### 3. Data Layer (`data/`)

**Responsibility**: Data access and external interactions

**Key Components**:
- **Repositories**: Implement domain interfaces
- **Data Sources**: Room, ContentProviders, APIs
- **AI Clients**: Gemini Nano, ONNX Runtime
- **Workers**: Background processing

**Patterns Used**:
- Repository Pattern
- Data Source abstraction
- Caching strategies

## Core Systems

### RAG (Retrieval Augmented Generation)

**Flow**:
```
User Query
    ↓
Generate Query Embedding (ONNX)
    ↓
Search Similar Embeddings (Cosine Similarity)
    ↓
Retrieve Top-K Results
    ↓
Build Prompt with Context
    ↓
LLM Generation (Gemini Nano)
    ↓
Response
```

**Components**:
1. **EmbeddingGenerator**: Converts text to vectors
2. **EmbeddingRepository**: Stores and searches vectors
3. **DataSources**: Calendar, Contacts, Notes
4. **RetrieveContextUseCase**: Orchestrates retrieval

**Optimization**:
- Batch embedding generation
- Background indexing
- Incremental updates
- Relevance filtering

### Voice Interface

**Speech-to-Text Flow**:
```
Microphone Input
    ↓
SpeechRecognizer (Android)
    ↓
Real-time Transcription
    ↓
Partial Results (streaming)
    ↓
Final Result
    ↓
Auto-send to AI
```

**Text-to-Speech Flow**:
```
AI Response
    ↓
TextToSpeech Engine
    ↓
Queue Management
    ↓
Utterance Progress
    ↓
Audio Output
```

### Action Execution

**Pipeline**:
```
AI Response Text
    ↓
ActionParser (Regex/NLP)
    ↓
Extract AssistantAction
    ↓
ActionExecutor
    ↓
Platform Integration
    ↓
ActionResult
```

**Supported Actions**:
- SetReminder → AlarmManager
- CreateNote → Room Database
- OpenApp → PackageManager
- AddCalendarEvent → CalendarContract
- SendMessage → Intent
- MakeCall → Intent

### Background Processing

**WorkManager Tasks**:

1. **ProactiveSuggestionWorker**
   - Periodic: Daily morning briefing
   - Constraints: Battery not low, device idle
   - Output: Notification with suggestion

2. **DataIndexWorker**
   - Periodic: Weekly data re-indexing
   - One-time: After permission grant
   - Process: Generate embeddings for all data sources

**Optimization**:
- Batch processing
- Doze mode compatibility
- Battery-aware scheduling

## Dependency Injection

**Hilt Scopes**:
- `@Singleton`: App-wide instances (Database, AI clients)
- `@ViewModelScoped`: ViewModel lifecycle
- `@ActivityRetainedScoped`: Survives config changes

**Module Structure**:
```kotlin
AppModule: Context, Dispatchers
DatabaseModule: Room, DAOs
AIModule: GeminiNano, Embeddings
RepositoryModule: Bindings
WorkManagerModule: WorkManager instance
```

## State Management

### MVI Pattern

**State**: Single source of truth
```kotlin
data class ChatState(
    val messages: List<Message>,
    val isLoading: Boolean,
    val error: String?,
    val inputText: String
)
```

**Intent**: User actions
```kotlin
sealed class ChatIntent {
    data class SendMessage(val text: String)
    object StartVoiceInput
    object LoadMessages
}
```

**Effect**: One-time events
```kotlin
sealed class ChatEffect {
    data class ShowToast(val message: String)
    object ScrollToBottom
}
```

**ViewModel**:
```kotlin
class ChatViewModel : ViewModel() {
    private val _state = MutableStateFlow(ChatState())
    val state: StateFlow<ChatState> = _state.asStateFlow()
    
    private val _effects = Channel<ChatEffect>()
    val effects = _effects.receiveAsFlow()
    
    fun handleIntent(intent: ChatIntent) {
        // Process intent, update state, emit effects
    }
}
```

## Data Flow

### Complete Message Send Flow

```
User Input
    ↓
ChatIntent.SendMessage
    ↓
ChatViewModel.handleIntent()
    ↓
SendMessageUseCase
    ├── Save user message (Room)
    ├── RetrieveContextUseCase
    │   ├── Generate query embedding
    │   ├── Search embeddings (cosine similarity)
    │   └── Return top-K results
    ├── BuildPromptUseCase
    │   └── Combine: system prompt + context + history + user msg
    ├── GeminiNanoClient.generateStream()
    │   └── Streaming response chunks
    ├── ActionParser.parseActions()
    │   └── Extract actions from response
    ├── ActionExecutor.execute()
    │   └── Execute each action
    └── Save assistant message (Room)
        ↓
Update ChatState with new messages
    ↓
ChatEffect.ScrollToBottom
    ↓
UI Update (Compose recomposition)
```

## Testing Strategy

### Unit Tests
- **Domain Layer**: Pure logic, no Android deps
  - Use cases with fake repositories
  - Model transformations
  - Business rules

### Integration Tests
- **Repository Layer**: Room with in-memory database
- **Use Cases**: Real repositories, mock external services

### UI Tests
- **Compose Tests**: Screenshot testing, interaction testing
- **ViewModel Tests**: State transitions, effect emission

### Instrumented Tests
- **E2E Flows**: Complete user journeys
- **Permission Handling**: Runtime permission flows
- **Voice Interface**: Microphone and TTS

## Performance Optimizations

### Memory
- Room pagination for large datasets
- Lazy loading of embeddings
- Proper coroutine scoping
- Bitmap recycling

### Battery
- WorkManager constraints
- Doze mode whitelisting
- Background work batching
- Sensor usage optimization

### Network (if used)
- Response caching
- Request deduplication
- Exponential backoff
- Connection pooling

### AI Inference
- Model warming on app start
- Response streaming
- Context window management
- Token usage optimization

## Security Considerations

### Data Protection
- EncryptedSharedPreferences for sensitive data
- Room database encryption (optional)
- No plaintext credential storage

### Permission Handling
- Runtime permission requests
- Rationale explanations
- Graceful degradation
- Permission revocation handling

### Privacy
- On-device AI processing (no cloud)
- No telemetry by default
- User data never leaves device
- Clear data deletion

## Scalability

### Adding New Features
1. Create domain model
2. Add use case
3. Update repository if needed
4. Wire in ViewModel
5. Update UI

### Adding New Data Sources
1. Create DataSource class
2. Implement indexing logic
3. Add to RetrieveContextUseCase
4. Create embedding mapping

### Adding New Actions
1. Add to AssistantAction sealed class
2. Update ActionParser patterns
3. Implement executor method
4. Handle result in UI

## Code Quality

### Standards
- Kotlin coding conventions
- KDoc for public APIs
- Meaningful variable names
- Small, focused functions

### Static Analysis
- Android Lint
- Detekt
- ktlint

### CI/CD
- Automated builds
- Unit test execution
- Code coverage reports
- Static analysis integration

## Future Architecture Improvements

1. **Modularization**: Split into feature modules
2. **Kotlin Multiplatform**: Share business logic
3. **Jetpack Compose Desktop**: Desktop client
4. **GraphQL**: If backend needed
5. **GRPC**: Efficient communication
6. **Ktor**: Custom networking
7. **Realm**: Alternative database
8. **MLKit**: Alternative to ONNX

