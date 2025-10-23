# CMakeLists.txt for llama.cpp JNI bindings
cmake_minimum_required(VERSION 3.22.1)

project("llama-jni" CXX)

set(CMAKE_CXX_STANDARD 17)
set(CMAKE_CXX_STANDARD_REQUIRED ON)

# Add llama.cpp as a subdirectory
if(EXISTS "${CMAKE_CURRENT_SOURCE_DIR}/llama.cpp/CMakeLists.txt")
    message(STATUS "llama.cpp found! Building with full GGUF support")

    # ===== THREADING CONFIGURATION =====
    # CRITICAL: Disable OpenMP - it crashes on Android with multiple threads
    # See OPENMP_CRASH_FIX.md for details
    # When OpenMP is disabled, llama.cpp will automatically use pthreads/C++11 threads
    set(GGML_OPENMP OFF CACHE BOOL "Disable OpenMP (crashes on Android)" FORCE)
    message(STATUS "OpenMP: DISABLED (using pthreads instead for Android compatibility)")

    # Optional: Explicitly enable pthread if needed (usually automatic)
    set(CMAKE_THREAD_LIBS_INIT "-lpthread")
    set(CMAKE_HAVE_THREADS_LIBRARY 1)
    set(CMAKE_USE_WIN32_THREADS_INIT 0)
    set(CMAKE_USE_PTHREADS_INIT 1)
    set(THREADS_PREFER_PTHREAD_FLAG ON)

    # ===== GPU ACCELERATION (VULKAN) =====
    # Enable Vulkan backend for GPU-accelerated inference
    # Provides 2-3x speedup on compatible devices (Android 13+, Vulkan 1.1+)
    set(GGML_VULKAN ON CACHE BOOL "Enable Vulkan GPU support" FORCE)
    message(STATUS "Vulkan GPU acceleration: ENABLED")

    add_subdirectory(llama.cpp)
    set(LLAMA_CPP_AVAILABLE TRUE)
    add_definitions(-DLLAMA_CPP_AVAILABLE)
else()
    message(WARNING "llama.cpp not found! Building stub implementation only")
    message(WARNING "To enable GGUF support, run:")
    message(WARNING "  cd app/src/main/cpp")
    message(WARNING "  git submodule add https://github.com/ggml-org/llama.cpp.git")
    message(WARNING "  git submodule update --init --recursive")
    set(LLAMA_CPP_AVAILABLE FALSE)
endif()

# JNI wrapper library
add_library(llama-jni SHARED
    llama_jni.cpp
)

if(LLAMA_CPP_AVAILABLE)
    # Find Vulkan library for GPU acceleration
    find_library(vulkan-lib vulkan REQUIRED)

    target_link_libraries(llama-jni
        android
        log
        llama
        ggml
        ${vulkan-lib}
    )

    target_include_directories(llama-jni PRIVATE
        llama.cpp/include
        llama.cpp/ggml/include
    )
else()
    # Stub implementation when llama.cpp is not available
    target_link_libraries(llama-jni
        android
        log
    )
endif()

# Compiler flags for optimization
target_compile_options(llama-jni PRIVATE
    -O3                    # Maximum optimization
    -ffast-math            # Aggressive floating-point optimizations
    -funroll-loops         # Unroll loops for better performance
    -flto                  # Link-Time Optimization
    -fvisibility=hidden    # Reduce binary size and improve performance
    -fomit-frame-pointer   # Omit frame pointer for better register usage
)

# Link-Time Optimization (LTO) for better performance
set_target_properties(llama-jni PROPERTIES
    INTERPROCEDURAL_OPTIMIZATION TRUE
)

# ARM-specific optimizations for modern ARM cores
if(ANDROID_ABI STREQUAL "arm64-v8a")
    target_compile_options(llama-jni PRIVATE
        -march=armv8.2-a+fp16+dotprod  # Enable FP16 and dot product instructions
        -mtune=cortex-a76              # Tune for modern ARM cores (Cortex-A76/A78)
    )
    message(STATUS "ARM64 optimizations: FP16 + dot product + Cortex-A76 tuning")
endif()
