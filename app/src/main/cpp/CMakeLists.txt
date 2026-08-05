# CMakeLists.txt for llama.cpp JNI bindings
cmake_minimum_required(VERSION 3.22.1)

project("llama-jni" CXX)

set(CMAKE_CXX_STANDARD 17)
set(CMAKE_CXX_STANDARD_REQUIRED ON)

# Add llama.cpp as a subdirectory
if(EXISTS "${CMAKE_CURRENT_SOURCE_DIR}/llama.cpp/CMakeLists.txt")
    message(STATUS "llama.cpp found! Building with full GGUF support")

    # ===== GPU ACCELERATION (Vulkan) =====
    # Vulkan shader compilation requires host C++ compiler toolchain during cross-compilation.
    # Set to OFF for native CPU multi-threaded inference (pthreads + ARM NEON + dotprod + i8mm).
    set(GGML_VULKAN OFF CACHE BOOL "ggml: use Vulkan" FORCE)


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
    target_link_libraries(llama-jni
        android
        log
        llama
        ggml
    )
    if(VULKAN_LIB)
        target_link_libraries(llama-jni ${VULKAN_LIB})
    endif()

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
    -O3
    -ffast-math
    -funroll-loops
)

# ARM-specific optimizations
if(ANDROID_ABI STREQUAL "arm64-v8a")
    target_compile_options(llama-jni PRIVATE
        -march=armv8.2-a+fp16+dotprod+i8mm
    )
endif()

