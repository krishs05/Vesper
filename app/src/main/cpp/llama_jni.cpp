/**
 * JNI bindings for llama.cpp
 *
 * This file provides the native implementation for LlamaInference.kt
 * To build this, you need to:
 * 1. Add llama.cpp as a git submodule
 * 2. Enable CMake in build.gradle.kts
 * 3. Build the project
 *
 * See docs/NATIVE_BUILD.md for detailed instructions
 */

#include <jni.h>
#include <android/log.h>
#include <string>
#include <memory>

#define LOG_TAG "llama-jni"
#define LOGI(...) __android_log_print(ANDROID_LOG_INFO, LOG_TAG, __VA_ARGS__)
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, LOG_TAG, __VA_ARGS__)

// Check if llama.cpp is available
#ifdef LLAMA_CPP_AVAILABLE
#include "llama.h"
#include "ggml.h"

// Context holder
struct LlamaContext {
    llama_model* model = nullptr;
    llama_context* ctx = nullptr;
    llama_sampling_context* sampling = nullptr;
    bool should_stop = false;
};

// Store context in a map (in production, use proper memory management)
static std::map<jlong, std::unique_ptr<LlamaContext>> g_contexts;
static jlong g_next_handle = 1;

extern "C" {

JNIEXPORT jboolean JNICALL
Java_com_assistant_data_ai_LlamaInference_loadModel(
    JNIEnv* env,
    jobject thiz,
    jstring model_path,
    jint n_ctx,
    jint n_threads,
    jint n_gpu_layers
) {
    const char* path_cstr = env->GetStringUTFChars(model_path, nullptr);
    std::string path(path_cstr);
    env->ReleaseStringUTFChars(model_path, path_cstr);

    LOGI("Loading model from: %s", path.c_str());

    // Initialize llama backend
    llama_backend_init();

    // Model parameters
    llama_model_params model_params = llama_model_default_params();
    model_params.n_gpu_layers = n_gpu_layers;

    // Load model
    llama_model* model = llama_load_model_from_file(path.c_str(), model_params);
    if (!model) {
        LOGE("Failed to load model");
        return JNI_FALSE;
    }

    // Context parameters
    llama_context_params ctx_params = llama_context_default_params();
    ctx_params.n_ctx = n_ctx;
    ctx_params.n_threads = n_threads;
    ctx_params.n_threads_batch = n_threads;

    // Create context
    llama_context* ctx = llama_new_context_with_model(model, ctx_params);
    if (!ctx) {
        LOGE("Failed to create context");
        llama_free_model(model);
        return JNI_FALSE;
    }

    // Store context
    auto llama_ctx = std::make_unique<LlamaContext>();
    llama_ctx->model = model;
    llama_ctx->ctx = ctx;

    jlong handle = g_next_handle++;
    g_contexts[handle] = std::move(llama_ctx);

    // Store handle in Java object
    jclass cls = env->GetObjectClass(thiz);
    jfieldID field = env->GetFieldID(cls, "nativeHandle", "J");
    env->SetLongField(thiz, field, handle);

    LOGI("Model loaded successfully, handle: %ld", handle);
    return JNI_TRUE;
}

JNIEXPORT jstring JNICALL
Java_com_assistant_data_ai_LlamaInference_generate(
    JNIEnv* env,
    jobject thiz,
    jstring prompt,
    jint n_predict,
    jfloat temperature,
    jint top_k,
    jfloat top_p,
    jfloat repeat_penalty
) {
    // Get context handle
    jclass cls = env->GetObjectClass(thiz);
    jfieldID field = env->GetFieldID(cls, "nativeHandle", "J");
    jlong handle = env->GetLongField(thiz, field);

    auto it = g_contexts.find(handle);
    if (it == g_contexts.end()) {
        LOGE("Invalid context handle");
        return env->NewStringUTF("");
    }

    LlamaContext* llama_ctx = it->second.get();

    const char* prompt_cstr = env->GetStringUTFChars(prompt, nullptr);
    std::string prompt_str(prompt_cstr);
    env->ReleaseStringUTFChars(prompt, prompt_cstr);

    LOGI("Generating completion for prompt: %s", prompt_str.c_str());

    // Tokenize prompt
    std::vector<llama_token> tokens = llama_tokenize(llama_ctx->ctx, prompt_str, true);

    // Evaluate prompt
    llama_batch batch = llama_batch_get_one(tokens.data(), tokens.size());
    if (llama_decode(llama_ctx->ctx, batch) != 0) {
        LOGE("Failed to decode prompt");
        return env->NewStringUTF("");
    }

    // Generate tokens
    std::string result;
    for (int i = 0; i < n_predict; i++) {
        // Sample next token
        llama_token new_token = llama_sampling_sample(llama_ctx->sampling, llama_ctx->ctx, nullptr);

        // Check for EOS
        if (llama_token_is_eog(llama_ctx->model, new_token)) {
            break;
        }

        // Decode token to text
        char buf[128];
        int len = llama_token_to_piece(llama_ctx->model, new_token, buf, sizeof(buf));
        if (len > 0) {
            result.append(buf, len);
        }

        // Prepare for next iteration
        batch = llama_batch_get_one(&new_token, 1);
        if (llama_decode(llama_ctx->ctx, batch) != 0) {
            break;
        }
    }

    LOGI("Generation complete, length: %zu", result.size());
    return env->NewStringUTF(result.c_str());
}

JNIEXPORT void JNICALL
Java_com_assistant_data_ai_LlamaInference_generateStream(
    JNIEnv* env,
    jobject thiz,
    jstring prompt,
    jint n_predict,
    jfloat temperature,
    jint top_k,
    jfloat top_p,
    jfloat repeat_penalty,
    jobject callback
) {
    // Implementation similar to generate() but calls callback for each token
    // This is a simplified version - full implementation would handle streaming properly
    LOGI("Streaming generation not yet implemented");
}

JNIEXPORT void JNICALL
Java_com_assistant_data_ai_LlamaInference_stopGeneration(JNIEnv* env, jobject thiz) {
    jclass cls = env->GetObjectClass(thiz);
    jfieldID field = env->GetFieldID(cls, "nativeHandle", "J");
    jlong handle = env->GetLongField(thiz, field);

    auto it = g_contexts.find(handle);
    if (it != g_contexts.end()) {
        it->second->should_stop = true;
    }
}

JNIEXPORT jint JNICALL
Java_com_assistant_data_ai_LlamaInference_tokenize(
    JNIEnv* env,
    jobject thiz,
    jstring text
) {
    jclass cls = env->GetObjectClass(thiz);
    jfieldID field = env->GetFieldID(cls, "nativeHandle", "J");
    jlong handle = env->GetLongField(thiz, field);

    auto it = g_contexts.find(handle);
    if (it == g_contexts.end()) {
        return 0;
    }

    const char* text_cstr = env->GetStringUTFChars(text, nullptr);
    std::string text_str(text_cstr);
    env->ReleaseStringUTFChars(text, text_cstr);

    std::vector<llama_token> tokens = llama_tokenize(it->second->ctx, text_str, true);
    return static_cast<jint>(tokens.size());
}

JNIEXPORT void JNICALL
Java_com_assistant_data_ai_LlamaInference_release(JNIEnv* env, jobject thiz) {
    jclass cls = env->GetObjectClass(thiz);
    jfieldID field = env->GetFieldID(cls, "nativeHandle", "J");
    jlong handle = env->GetLongField(thiz, field);

    auto it = g_contexts.find(handle);
    if (it != g_contexts.end()) {
        LlamaContext* ctx = it->second.get();
        if (ctx->sampling) {
            llama_sampling_free(ctx->sampling);
        }
        if (ctx->ctx) {
            llama_free(ctx->ctx);
        }
        if (ctx->model) {
            llama_free_model(ctx->model);
        }
        g_contexts.erase(it);

        env->SetLongField(thiz, field, 0);
        LOGI("Released context, handle: %ld", handle);
    }

    llama_backend_free();
}

} // extern "C"

#else // LLAMA_CPP_AVAILABLE not defined

// Stub implementation when llama.cpp is not available
extern "C" {

JNIEXPORT jboolean JNICALL
Java_com_assistant_data_ai_LlamaInference_loadModel(
    JNIEnv* env, jobject thiz, jstring model_path,
    jint n_ctx, jint n_threads, jint n_gpu_layers
) {
    LOGE("llama.cpp not available - build with native libraries to enable GGUF support");
    LOGE("See docs/NATIVE_BUILD.md for instructions");
    return JNI_FALSE;
}

JNIEXPORT jstring JNICALL
Java_com_assistant_data_ai_LlamaInference_generate(
    JNIEnv* env, jobject thiz, jstring prompt,
    jint n_predict, jfloat temperature,
    jint top_k, jfloat top_p, jfloat repeat_penalty
) {
    return env->NewStringUTF("Error: Native library not built");
}

JNIEXPORT void JNICALL
Java_com_assistant_data_ai_LlamaInference_generateStream(
    JNIEnv* env, jobject thiz, jstring prompt,
    jint n_predict, jfloat temperature,
    jint top_k, jfloat top_p, jfloat repeat_penalty,
    jobject callback
) {
    LOGE("Streaming not available without native library");
}

JNIEXPORT void JNICALL
Java_com_assistant_data_ai_LlamaInference_stopGeneration(JNIEnv* env, jobject thiz) {}

JNIEXPORT jint JNICALL
Java_com_assistant_data_ai_LlamaInference_tokenize(JNIEnv* env, jobject thiz, jstring text) {
    return 0;
}

JNIEXPORT void JNICALL
Java_com_assistant_data_ai_LlamaInference_release(JNIEnv* env, jobject thiz) {}

} // extern "C"

#endif // LLAMA_CPP_AVAILABLE
