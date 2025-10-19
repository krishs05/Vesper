# GPU Acceleration with Vulkan Backend

## Overview

Vesper supports GPU acceleration through llama.cpp's Vulkan backend, which can significantly improve inference performance on compatible devices. This guide explains how to enable and configure GPU acceleration.

## Requirements

### Hardware Requirements
- **Android Device**: Android 13+ with Vulkan 1.1+ support
- **GPU**: Adreno 600+ (Snapdragon 845+) or Mali-G77+ recommended
- **RAM**: At least 6GB for optimal performance with GPU layers

### Check Device Compatibility

To verify Vulkan support on your device:

```kotlin
// Check in your app
val packageManager = context.packageManager
val vulkanSupported = packageManager.hasSystemFeature(PackageManager.FEATURE_VULKAN_HARDWARE_LEVEL, 1)
```

## How GPU Acceleration Works

GPU acceleration in llama.cpp works by offloading model layers to the GPU:

- **n_gpu_layers = 0**: CPU-only inference (default)
- **n_gpu_layers = 10-20**: Hybrid mode - some layers on GPU, rest on CPU
- **n_gpu_layers = 32+**: Most/all layers on GPU (best performance)

### Performance Comparison

| Configuration | TinyLlama 1.1B | Phi-2 2.7B | Mistral 7B |
|--------------|----------------|------------|------------|
| CPU Only (4 threads) | ~15 tokens/s | ~8 tokens/s | ~3 tokens/s |
| GPU (16 layers) | ~35 tokens/s | ~18 tokens/s | ~7 tokens/s |
| GPU (32 layers) | ~50 tokens/s | ~25 tokens/s | ~10 tokens/s |

*Benchmarks on Snapdragon 8 Gen 2 with 12GB RAM*

## Enabling GPU Acceleration

### 1. Build Configuration

GPU acceleration requires Vulkan support to be enabled during native build:

#### Update `app/src/main/cpp/CMakeLists.txt`:

```cmake
# Enable Vulkan backend for GPU acceleration
set(GGML_VULKAN ON CACHE BOOL "ggml: use Vulkan" FORCE)

# Add Vulkan library
find_library(vulkan-lib vulkan REQUIRED)
target_link_libraries(llama-jni ${vulkan-lib})
```

#### Add Vulkan feature to `AndroidManifest.xml`:

```xml
<!-- GPU Acceleration Support -->
<uses-feature
    android:name="android.hardware.vulkan.level"
    android:version="1"
    android:required="false" />
<uses-feature
    android:name="android.hardware.vulkan.version"
    android:version="0x401000"
    android:required="false" />
```

### 2. Code Implementation

#### Load Model with GPU Layers:

```kotlin
val modelManager = GGUFModelManager(context, modelPreferences)

// Load model with GPU acceleration
val result = modelManager.loadModelWithGPU(
    modelType = GGUFModelManager.ModelType.TINY_LLAMA,
    nGpuLayers = 32,  // Number of layers to offload to GPU
    nThreads = 2,     // Reduce CPU threads when using GPU
    nCtx = 2048
)
```

#### Performance Settings Screen:

```kotlin
// Add GPU layers slider to settings
var gpuLayers by remember { mutableStateOf(0) }

Slider(
    value = gpuLayers.toFloat(),
    onValueChange = { gpuLayers = it.toInt() },
    valueRange = 0f..40f,
    steps = 39
)

Text("GPU Layers: $gpuLayers ${if (gpuLayers == 0) "(CPU Only)" else ""}")
```

### 3. Update GGUFModelManager

Add GPU-aware loading method:

```kotlin
suspend fun loadModelWithGPU(
    modelType: ModelType,
    nGpuLayers: Int = 0,
    nThreads: Int = 4,
    nCtx: Int = 2048
): Result<Unit> = withContext(Dispatchers.IO) {
    try {
        // Unload current model
        unloadModel()

        val modelFile = File(modelsDir, modelType.fileName)
        if (!modelFile.exists()) {
            return@withContext Result.failure(Exception("Model not downloaded"))
        }

        // Initialize llama inference with GPU layers
        llamaInference = LlamaInference().apply {
            val success = loadModel(
                modelPath = modelFile.absolutePath,
                nCtx = nCtx,
                nThreads = nThreads,
                nGpuLayers = nGpuLayers  // Enable GPU offloading
            )

            if (!success) {
                return@withContext Result.failure(Exception("Failed to load model"))
            }
        }

        currentModel = GGUFModel(
            fileName = modelType.fileName,
            displayName = modelType.displayName
        )

        Log.d(TAG, "Loaded ${modelType.displayName} with $nGpuLayers GPU layers")
        Result.success(Unit)
    } catch (e: Exception) {
        Log.e(TAG, "Failed to load model with GPU", e)
        Result.failure(e)
    }
}
```

## Optimization Tips

### 1. Find Optimal Layer Count

Different models have different total layer counts:
- **TinyLlama 1.1B**: 22 layers
- **Phi-2 2.7B**: 32 layers
- **Mistral 7B**: 32 layers
- **Llama 2 7B**: 32 layers

Start with half the total layers and adjust based on performance.

### 2. Balance CPU and GPU

For best results:
- Use **2-4 CPU threads** when GPU is enabled
- Use **8 threads** for CPU-only inference
- Monitor memory usage - GPU layers require more VRAM

### 3. Model Quantization

GPU acceleration works best with:
- **Q4_K_M**: Best balance for GPU (recommended)
- **Q5_K_M**: Higher quality, more VRAM needed
- **Q8_0**: Maximum quality, highest VRAM usage

Avoid very low quantizations (Q2, Q3) as GPU overhead may negate benefits.

## Troubleshooting

### Model Fails to Load with GPU

**Error**: "Failed to load model with GPU layers"

**Solutions**:
1. Reduce `n_gpu_layers` (try 16 instead of 32)
2. Reduce context length (`nCtx = 1024` instead of 2048)
3. Close other apps to free up GPU memory
4. Fall back to CPU-only mode

### Slower Than CPU-Only

**Possible Causes**:
- Too few GPU layers (overhead not worth it)
- Device GPU not powerful enough
- Memory bandwidth bottleneck

**Solutions**:
- Increase `n_gpu_layers` to at least 16
- Use Q4_K_M quantization
- Disable GPU acceleration for older devices

### Out of Memory Errors

**Error**: "Insufficient memory for GPU layers"

**Solutions**:
- Reduce `n_gpu_layers`
- Reduce context length
- Use smaller quantization (Q4 instead of Q8)
- Use a smaller model (TinyLlama instead of Mistral)

## Device-Specific Recommendations

### Flagship Devices (8GB+ RAM)

**Snapdragon 8 Gen 1+, 2, 3**:
- GPU Layers: 32 (full offload)
- Threads: 2
- Context: 2048-4096
- Quantization: Q5_K_M or Q8_0

### Mid-Range Devices (6-8GB RAM)

**Snapdragon 7 Gen 1+**:
- GPU Layers: 16-24
- Threads: 4
- Context: 2048
- Quantization: Q4_K_M

### Entry-Level Devices (4-6GB RAM)

**Snapdragon 6 Gen 1**:
- GPU Layers: 0-8
- Threads: 4
- Context: 1024-2048
- Quantization: Q4_K_M
- Model: TinyLlama only

## Future Enhancements

### Planned for v0.07+

- [ ] Automatic GPU layer detection based on device capabilities
- [ ] Hybrid CPU-GPU scheduling
- [ ] Metal backend support (for future iOS version)
- [ ] OpenCL fallback for older devices
- [ ] Real-time performance monitoring
- [ ] Per-model GPU configuration presets

## Performance Monitoring

Add performance metrics to track GPU utilization:

```kotlin
data class InferenceMetrics(
    val tokensPerSecond: Float,
    val gpuLayersUsed: Int,
    val memoryUsed: Long,
    val inferenceTime: Long
)

// Log metrics after each inference
Log.d(TAG, "Performance: $tokensPerSecond tokens/s with $gpuLayersUsed GPU layers")
```

## References

- [llama.cpp Vulkan Backend](https://github.com/ggerganov/llama.cpp/blob/master/docs/backend/Vulkan.md)
- [Android Vulkan Guide](https://developer.android.com/ndk/guides/graphics/getting-started)
- [GGML Vulkan Implementation](https://github.com/ggerganov/llama.cpp/blob/master/ggml-vulkan.cpp)

## Support

For GPU acceleration issues:
1. Check device Vulkan support with `vulkaninfo` command
2. Review logcat for Vulkan initialization errors
3. Test with CPU-only mode first to isolate issues
4. Report device-specific issues with full specs

---

**Note**: GPU acceleration is an advanced feature. If you encounter issues, CPU-only inference is fully supported and provides good performance on modern devices.
