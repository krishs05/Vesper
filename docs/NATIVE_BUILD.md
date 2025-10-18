# Building Native GGUF Support with llama.cpp

This document explains how to build the native llama.cpp libraries for full GGUF model support in the Android app.

## Prerequisites

1. **Android Studio** with NDK installed
2. **Git** for managing submodules
3. **CMake** (installed via Android Studio SDK Manager)

## Quick Start

### Step 1: Add llama.cpp as a Submodule

From your project root directory:

```bash
cd app/src/main/cpp
git submodule add https://github.com/ggml-org/llama.cpp.git
git submodule update --init --recursive
```

### Step 2: Enable Native Build

The build configuration is already set up in `app/build.gradle.kts`. The native library will be built automatically when you build the Android app.

### Step 3: Install NDK

1. Open Android Studio
2. Go to **Tools** → **SDK Manager**
3. Switch to **SDK Tools** tab
4. Check **NDK (Side by side)** (version 27.2.12479018 or later)
5. Check **CMake** (version 3.22.1 or later)
6. Click **Apply** to install

### Step 4: Build the Project

```bash
./gradlew :app:assembleDebug
```

Or use Android Studio's **Build** → **Make Project**

## Architecture Support

The native library is built for:
- **arm64-v8a**: Real Android devices (ARM64)
- **x86_64**: Android emulators

## Troubleshooting

### Build Fails: "llama.cpp not found"

Make sure you added the submodule:
```bash
cd app/src/main/cpp
ls llama.cpp/
```

If the directory is empty, run:
```bash
git submodule update --init --recursive
```

### UnsatisfiedLinkError at Runtime

This means the native library wasn't built or wasn't included in the APK.

1. Check build output for CMake errors
2. Verify ABIs in `build/intermediates/merged_native_libs/`
3. Rebuild: `./gradlew clean :app:assembleDebug`

### CMake Version Error

Update CMake in SDK Manager to version 3.22.1 or later.

### NDK Not Found

Install NDK 27.2+ via Android Studio SDK Manager.

## Stub Implementation

If llama.cpp is not available, the code will build a stub implementation that returns error messages. This allows the app to compile without native libraries, but GGUF functionality won't work.

## Performance Optimization

### Enable GPU Acceleration (Optional)

For devices with supported GPUs, you can enable GPU layers:

In `GGUFModelManager.kt`:
```kotlin
val loaded = llamaInference!!.loadModel(
    modelPath = modelFile.absolutePath,
    nCtx = DEFAULT_CONTEXT_LENGTH,
    nThreads = 4,
    nGpuLayers = 32  // Change from 0 to 32 (or higher)
)
```

### ARM NEON Optimizations

ARM NEON optimizations are automatically enabled for ARM64 builds in `CMakeLists.txt`:
```cmake
if(ANDROID_ABI STREQUAL "arm64-v8a")
    target_compile_options(llama-jni PRIVATE
        -march=armv8.2-a+fp16
    )
endif()
```

## File Structure

```
app/src/main/
├── cpp/
│   ├── CMakeLists.txt          # CMake build configuration
│   ├── llama_jni.cpp           # JNI wrapper implementation
│   └── llama.cpp/              # llama.cpp submodule (git submodule)
│       ├── include/
│       ├── ggml/
│       └── ...
├── java/com/assistant/data/ai/
│   ├── LlamaInference.kt       # Kotlin interface to JNI
│   └── GGUFModelManager.kt     # High-level GGUF management
```

## Building for Release

For release builds with optimizations:

```bash
./gradlew :app:assembleRelease
```

The native library will be optimized with `-O3` flags defined in CMakeLists.txt.

## Testing

After building:

1. Run the app on an ARM64 device or emulator
2. Download a GGUF model (e.g., TinyLlama 1.1B)
3. Try loading the model in the app
4. Check Logcat for native library messages:
   - "Native llama-jni library loaded successfully" = Success
   - "Failed to load llama-jni library" = Build issue

## Reference Implementation

This implementation is based on:
- [SmolChat-Android](https://github.com/shubham0204/SmolChat-Android) - Full reference
- [llama.cpp Android docs](https://github.com/ggml-org/llama.cpp/blob/master/docs/android.md)

## Further Customization

### Custom Sampling Parameters

Modify `LlamaInference.kt` to expose additional parameters like:
- `mirostat`
- `tfs_z`
- Custom stopping criteria

### Quantization Support

llama.cpp automatically handles quantized GGUF models (Q4_K_M, Q5_K_S, etc.). No additional configuration needed.

## Support

For issues:
1. Check this documentation
2. Review llama.cpp [Android documentation](https://github.com/ggml-org/llama.cpp/blob/master/docs/android.md)
3. Check [SmolChat-Android issues](https://github.com/shubham0204/SmolChat-Android/issues)
