# CMakeLists.txt for llama.cpp JNI bindings
cmake_minimum_required(VERSION 3.22.1)

project("llama-jni" CXX)

set(CMAKE_CXX_STANDARD 17)
set(CMAKE_CXX_STANDARD_REQUIRED ON)

# Add llama.cpp as a subdirectory
# Note: You need to add llama.cpp as a git submodule first:
# git submodule add https://github.com/ggml-org/llama.cpp.git app/src/main/cpp/llama.cpp
# git submodule update --init --recursive

if(EXISTS "${CMAKE_CURRENT_SOURCE_DIR}/llama.cpp")
    add_subdirectory(llama.cpp)
    set(LLAMA_CPP_AVAILABLE TRUE)
else()
    message(WARNING "llama.cpp not found! Please add it as a submodule.")
    message(WARNING "Run: git submodule add https://github.com/ggml-org/llama.cpp.git app/src/main/cpp/llama.cpp")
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
        -march=armv8.2-a+fp16
    )
endif()
