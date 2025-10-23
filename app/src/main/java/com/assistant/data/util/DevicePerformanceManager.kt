package com.assistant.data.util

import android.app.ActivityManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Device Performance Manager
 *
 * Analyzes device capabilities and provides optimal configuration
 * for AI inference based on hardware specifications.
 */
@Singleton
class DevicePerformanceManager @Inject constructor(
    @ApplicationContext private val context: Context
) {

    /**
     * Device performance tiers based on hardware capabilities
     */
    enum class DeviceTier {
        FLAGSHIP,    // 8GB+ RAM, High-end GPU
        MID_RANGE,   // 6-8GB RAM, Mid-range GPU
        ENTRY_LEVEL  // 4-6GB RAM, Basic GPU
    }

    /**
     * Optimal model configuration based on device tier
     */
    data class ModelConfig(
        val nCtx: Int,           // Context window size
        val nThreads: Int,       // CPU threads to use
        val nGpuLayers: Int,     // GPU layers to offload
        val nBatch: Int,         // Batch size for processing
        val useGpu: Boolean      // Whether to use GPU acceleration
    )

    private val cpuCoreCount: Int by lazy {
        Runtime.getRuntime().availableProcessors()
    }

    private val totalMemoryMB: Long by lazy {
        val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        activityManager.getMemoryInfo(memInfo)
        memInfo.totalMem / (1024 * 1024) // Convert to MB
    }

    private val hasVulkanSupport: Boolean by lazy {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            context.packageManager.hasSystemFeature(
                PackageManager.FEATURE_VULKAN_HARDWARE_LEVEL, 1
            )
        } else {
            false
        }
    }

    /**
     * Detect device performance tier
     */
    fun getDeviceTier(): DeviceTier {
        return when {
            totalMemoryMB >= 8192 -> DeviceTier.FLAGSHIP
            totalMemoryMB >= 6144 -> DeviceTier.MID_RANGE
            else -> DeviceTier.ENTRY_LEVEL
        }
    }

    /**
     * Get optimal thread count based on CPU cores and device tier
     *
     * Strategy:
     * - Leave some cores free for system and UI
     * - Use fewer threads when GPU is enabled
     * - Scale based on device tier
     */
    fun getOptimalThreadCount(useGpu: Boolean = false): Int {
        return when {
            useGpu -> {
                // With GPU, use fewer CPU threads (2-4)
                when (getDeviceTier()) {
                    DeviceTier.FLAGSHIP -> 2
                    DeviceTier.MID_RANGE -> 3
                    DeviceTier.ENTRY_LEVEL -> 4
                }
            }
            else -> {
                // CPU-only: use more threads but leave 2 cores for system
                val availableCores = cpuCoreCount - 2
                when (getDeviceTier()) {
                    DeviceTier.FLAGSHIP -> availableCores.coerceIn(4, 8)
                    DeviceTier.MID_RANGE -> availableCores.coerceIn(3, 6)
                    DeviceTier.ENTRY_LEVEL -> availableCores.coerceIn(2, 4)
                }
            }
        }
    }

    /**
     * Get optimal GPU layer count based on device tier
     *
     * Returns 0 if Vulkan is not supported
     */
    fun getOptimalGpuLayers(): Int {
        if (!hasVulkanSupport) return 0

        return when (getDeviceTier()) {
            DeviceTier.FLAGSHIP -> 32      // Full offload for high-end devices
            DeviceTier.MID_RANGE -> 16     // Hybrid mode for mid-range
            DeviceTier.ENTRY_LEVEL -> 0    // CPU-only for entry-level
        }
    }

    /**
     * Get optimal context size based on available memory
     */
    fun getOptimalContextSize(): Int {
        return when (getDeviceTier()) {
            DeviceTier.FLAGSHIP -> 4096    // Large context for high-end devices
            DeviceTier.MID_RANGE -> 2048   // Standard context
            DeviceTier.ENTRY_LEVEL -> 1024 // Small context to save memory
        }
    }

    /**
     * Get optimal batch size for processing
     */
    fun getOptimalBatchSize(): Int {
        return when (getDeviceTier()) {
            DeviceTier.FLAGSHIP -> 512
            DeviceTier.MID_RANGE -> 256
            DeviceTier.ENTRY_LEVEL -> 128
        }
    }

    /**
     * Get complete optimal model configuration
     */
    fun getOptimalModelConfig(
        forceGpu: Boolean = false,
        forceCpu: Boolean = false
    ): ModelConfig {
        val useGpu = when {
            forceCpu -> false
            forceGpu -> hasVulkanSupport
            else -> hasVulkanSupport && getDeviceTier() != DeviceTier.ENTRY_LEVEL
        }

        return ModelConfig(
            nCtx = getOptimalContextSize(),
            nThreads = getOptimalThreadCount(useGpu),
            nGpuLayers = if (useGpu) getOptimalGpuLayers() else 0,
            nBatch = getOptimalBatchSize(),
            useGpu = useGpu
        )
    }

    /**
     * Get recommended model quantization based on device tier
     */
    fun getRecommendedQuantization(): String {
        return when (getDeviceTier()) {
            DeviceTier.FLAGSHIP -> "Q5_K_M"    // High quality
            DeviceTier.MID_RANGE -> "Q4_K_M"   // Balanced
            DeviceTier.ENTRY_LEVEL -> "Q4_0"   // Efficient
        }
    }

    /**
     * Check if device should use aggressive memory management
     */
    fun shouldUseAggressiveOptimization(): Boolean {
        val runtime = Runtime.getRuntime()
        val usedMemory = runtime.totalMemory() - runtime.freeMemory()
        val maxMemory = runtime.maxMemory()

        return (usedMemory.toFloat() / maxMemory) > 0.75f
    }

    /**
     * Get device info summary for debugging
     */
    fun getDeviceInfoSummary(): String {
        return """
            Device Performance Summary:
            - Tier: ${getDeviceTier()}
            - Total Memory: ${totalMemoryMB}MB
            - CPU Cores: $cpuCoreCount
            - Vulkan Support: $hasVulkanSupport

            Recommended Configuration:
            - Context Size: ${getOptimalContextSize()}
            - CPU Threads: ${getOptimalThreadCount(false)} (CPU-only) / ${getOptimalThreadCount(true)} (with GPU)
            - GPU Layers: ${getOptimalGpuLayers()}
            - Batch Size: ${getOptimalBatchSize()}
            - Quantization: ${getRecommendedQuantization()}
        """.trimIndent()
    }
}
