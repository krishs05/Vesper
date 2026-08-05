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
#include <map>
#include <vector>
#include <algorithm>
#include <unistd.h>

#define LOG_TAG "llama-jni"
#define LOGI(...) __android_log_print(ANDROID_LOG_INFO, LOG_TAG, __VA_ARGS__)
#define LOGW(...) __android_log_print(ANDROID_LOG_WARN, LOG_TAG, __VA_ARGS__)
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, LOG_TAG, __VA_ARGS__)

// Helper to get CPU core count
static int get_cpu_core_count() {
    int cores = (int)sysconf(_SC_NPROCESSORS_ONLN);
    if (cores < 1) cores = 1;
    return cores;
}

// Check if llama.cpp is available
#ifdef LLAMA_CPP_AVAILABLE
#include "llama.h"

// Context holder
struct LlamaContext {
    llama_model* model = nullptr;
    llama_context* ctx = nullptr;
    llama_sampler* sampler = nullptr;
    bool should_stop = false;
};

// Store context in a map (in production, use proper memory management)
static std::map<jlong, std::unique_ptr<LlamaContext>> g_contexts;
static jlong g_next_handle = 1;

extern "C" {

JNIEXPORT jint JNICALL
Java_com_assistant_data_ai_LlamaInference_nativeGetCpuCoreCount(JNIEnv* env, jobject thiz) {
    return get_cpu_core_count();
}

JNIEXPORT jboolean JNICALL
Java_com_assistant_data_ai_LlamaInference_nativeLoadModel(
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

    // Detect available CPU cores
    int available_cores = get_cpu_core_count();
    LOGI("Detected %d CPU cores", available_cores);

    // Limit threads to available cores (important for stability)
    int actual_threads = (n_threads > 0 && n_threads <= available_cores) ? n_threads : 1;
    LOGI("Using %d threads (requested: %d, available: %d)", actual_threads, n_threads, available_cores);

    // Initialize llama backend
    llama_backend_init();

    // Model parameters
    llama_model_params model_params = llama_model_default_params();
    model_params.n_gpu_layers = n_gpu_layers;

    // Load model (new API)
    llama_model* model = llama_model_load_from_file(path.c_str(), model_params);
    if (!model) {
        LOGE("Failed to load model");
        return JNI_FALSE;
    }

    // Context parameters
    llama_context_params ctx_params = llama_context_default_params();
    ctx_params.n_ctx = n_ctx;
    ctx_params.n_threads = actual_threads;
    ctx_params.n_threads_batch = actual_threads;
    ctx_params.n_batch = 512;

    // Create context (new API)
    llama_context* ctx = llama_init_from_model(model, ctx_params);
    if (!ctx) {
        LOGE("Failed to create context");
        llama_model_free(model);
        return JNI_FALSE;
    }

    // Create sampler chain
    llama_sampler_chain_params sampler_params = llama_sampler_chain_default_params();
    llama_sampler* sampler = llama_sampler_chain_init(sampler_params);

    // Add sampling strategies
    llama_sampler_chain_add(sampler, llama_sampler_init_top_k(40));
    llama_sampler_chain_add(sampler, llama_sampler_init_top_p(0.9f, 1));
    llama_sampler_chain_add(sampler, llama_sampler_init_temp(0.7f));
    llama_sampler_chain_add(sampler, llama_sampler_init_dist(LLAMA_DEFAULT_SEED));

    if (!sampler) {
        LOGE("Failed to create sampler");
        llama_free(ctx);
        llama_model_free(model);
        return JNI_FALSE;
    }

    // Store context
    auto llama_ctx = std::make_unique<LlamaContext>();
    llama_ctx->model = model;
    llama_ctx->ctx = ctx;
    llama_ctx->sampler = sampler;

    jlong handle = g_next_handle++;
    g_contexts[handle] = std::move(llama_ctx);

    // Store handle in Java object
    jclass cls = env->GetObjectClass(thiz);
    jfieldID field = env->GetFieldID(cls, "nativeHandle", "J");
    env->SetLongField(thiz, field, handle);

    LOGI("Model loaded successfully, handle: %ld", (long)handle);
    return JNI_TRUE;
}

JNIEXPORT jstring JNICALL
Java_com_assistant_data_ai_LlamaInference_nativeGenerate(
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

    // Get vocab for tokenization
    const llama_vocab* vocab = llama_model_get_vocab(llama_ctx->model);

    // Tokenize prompt
    std::vector<llama_token> tokens;
    tokens.resize(prompt_str.size() + 256);  // Increased buffer size
    int n_tokens = llama_tokenize(vocab, prompt_str.c_str(), prompt_str.size(),
                                   tokens.data(), tokens.size(), true, false);
    if (n_tokens < 0) {
        tokens.resize(-n_tokens);
        n_tokens = llama_tokenize(vocab, prompt_str.c_str(), prompt_str.size(),
                                   tokens.data(), tokens.size(), true, false);
    }
    if (n_tokens <= 0) {
        LOGE("Tokenization failed or empty prompt");
        return env->NewStringUTF("I'm sorry, I couldn't process your request. Please try again.");
    }
    tokens.resize(n_tokens);

    LOGI("Tokenized prompt into %d tokens", n_tokens);

    // Evaluate prompt in smaller batches to avoid OpenMP issues
    const int batch_size = 128;  // Process in smaller chunks
    for (int i = 0; i < n_tokens; i += batch_size) {
        int batch_tokens = std::min(batch_size, n_tokens - i);
        llama_batch batch = llama_batch_get_one(tokens.data() + i, batch_tokens);

        int decode_result = llama_decode(llama_ctx->ctx, batch);
        if (decode_result != 0) {
            LOGE("Failed to decode prompt batch at position %d (result: %d)", i, decode_result);
            return env->NewStringUTF("I encountered an error processing your request. Please try using fewer words or loading the model again.");
        }
    }

    LOGI("Prompt decoded successfully, starting generation");

    // Generate tokens
    std::string result;
    int consecutive_failures = 0;
    const int max_failures = 3;

    for (int i = 0; i < n_predict; i++) {
        // Check stop flag
        if (llama_ctx->should_stop) {
            LOGI("Generation stopped by user");
            break;
        }

        // Sample next token
        llama_token new_token = llama_sampler_sample(llama_ctx->sampler, llama_ctx->ctx, -1);

        // Check for EOS
        if (llama_vocab_is_eog(vocab, new_token)) {
            LOGI("EOS token encountered at position %d", i);
            break;
        }

        // Decode token to text
        char buf[256];
        int len = llama_token_to_piece(vocab, new_token, buf, sizeof(buf), 0, false);
        if (len > 0) {
            result.append(buf, len);
            consecutive_failures = 0;  // Reset failure counter on success
        } else {
            LOGW("Failed to decode token at position %d", i);
            consecutive_failures++;
            if (consecutive_failures >= max_failures) {
                LOGE("Too many consecutive decode failures, stopping generation");
                break;
            }
        }

        // Accept the token
        llama_sampler_accept(llama_ctx->sampler, new_token);

        // Prepare for next iteration
        llama_batch batch = llama_batch_get_one(&new_token, 1);
        int decode_result = llama_decode(llama_ctx->ctx, batch);
        if (decode_result != 0) {
            LOGE("Failed to decode token at position %d (result: %d)", i, decode_result);
            consecutive_failures++;
            if (consecutive_failures >= max_failures) {
                LOGE("Too many consecutive failures, stopping generation");
                break;
            }
            continue;
        }
    }

    LOGI("Generation complete, length: %zu", result.size());
    return env->NewStringUTF(result.c_str());
}

JNIEXPORT void JNICALL
Java_com_assistant_data_ai_LlamaInference_nativeGenerateStream(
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
    // Get context handle
    jclass cls = env->GetObjectClass(thiz);
    jfieldID field = env->GetFieldID(cls, "nativeHandle", "J");
    jlong handle = env->GetLongField(thiz, field);

    auto it = g_contexts.find(handle);
    if (it == g_contexts.end()) {
        LOGE("Invalid context handle for streaming");
        return;
    }

    LlamaContext* llama_ctx = it->second.get();

    const char* prompt_cstr = env->GetStringUTFChars(prompt, nullptr);
    std::string prompt_str(prompt_cstr);
    env->ReleaseStringUTFChars(prompt, prompt_cstr);

    LOGI("Starting streaming generation for prompt: %s", prompt_str.c_str());

    // Get callback method
    jclass callbackClass = env->GetObjectClass(callback);
    jmethodID callbackMethod = env->GetMethodID(callbackClass, "invoke", "(Ljava/lang/Object;)Ljava/lang/Object;");
    if (!callbackMethod) {
        LOGE("Failed to find callback invoke method");
        return;
    }

    // Get vocab for tokenization
    const llama_vocab* vocab = llama_model_get_vocab(llama_ctx->model);

    // Tokenize prompt
    std::vector<llama_token> tokens;
    tokens.resize(prompt_str.size() + 256);
    int n_tokens = llama_tokenize(vocab, prompt_str.c_str(), prompt_str.size(),
                                   tokens.data(), tokens.size(), true, false);
    if (n_tokens < 0) {
        tokens.resize(-n_tokens);
        n_tokens = llama_tokenize(vocab, prompt_str.c_str(), prompt_str.size(),
                                   tokens.data(), tokens.size(), true, false);
    }
    if (n_tokens <= 0) {
        LOGE("Tokenization failed or empty prompt");
        return;
    }
    tokens.resize(n_tokens);

    LOGI("Tokenized prompt into %d tokens", n_tokens);

    // Evaluate prompt in smaller batches
    const int batch_size = 128;
    for (int i = 0; i < n_tokens; i += batch_size) {
        int batch_tokens = std::min(batch_size, n_tokens - i);
        llama_batch batch = llama_batch_get_one(tokens.data() + i, batch_tokens);

        int decode_result = llama_decode(llama_ctx->ctx, batch);
        if (decode_result != 0) {
            LOGE("Failed to decode prompt batch at position %d", i);
            return;
        }
    }

    LOGI("Prompt decoded, starting token generation");

    // Reset stop flag
    llama_ctx->should_stop = false;

    // Generate tokens with streaming callbacks
    int consecutive_failures = 0;
    const int max_failures = 3;

    for (int i = 0; i < n_predict; i++) {
        // Check stop flag
        if (llama_ctx->should_stop) {
            LOGI("Generation stopped by user");
            break;
        }

        // Sample next token
        llama_token new_token = llama_sampler_sample(llama_ctx->sampler, llama_ctx->ctx, -1);

        // Check for EOS
        if (llama_vocab_is_eog(vocab, new_token)) {
            LOGI("EOS token encountered at position %d", i);
            break;
        }

        // Decode token to text
        char buf[256];
        int len = llama_token_to_piece(vocab, new_token, buf, sizeof(buf), 0, false);
        if (len > 0) {
            std::string token_str(buf, len);

            // Call the callback with the token
            jstring tokenJString = env->NewStringUTF(token_str.c_str());
            env->CallObjectMethod(callback, callbackMethod, tokenJString);
            env->DeleteLocalRef(tokenJString);

            // Check for exceptions
            if (env->ExceptionCheck()) {
                LOGE("Exception in callback at position %d", i);
                env->ExceptionClear();
                break;
            }

            consecutive_failures = 0;
        } else {
            LOGW("Failed to decode token at position %d", i);
            consecutive_failures++;
            if (consecutive_failures >= max_failures) {
                LOGE("Too many consecutive decode failures");
                break;
            }
        }

        // Accept the token
        llama_sampler_accept(llama_ctx->sampler, new_token);

        // Prepare for next iteration
        llama_batch batch = llama_batch_get_one(&new_token, 1);
        int decode_result = llama_decode(llama_ctx->ctx, batch);
        if (decode_result != 0) {
            LOGE("Failed to decode token at position %d", i);
            consecutive_failures++;
            if (consecutive_failures >= max_failures) {
                break;
            }
            continue;
        }
    }

    LOGI("Streaming generation complete");
}

JNIEXPORT void JNICALL
Java_com_assistant_data_ai_LlamaInference_nativeStopGeneration(JNIEnv* env, jobject thiz) {
    jclass cls = env->GetObjectClass(thiz);
    jfieldID field = env->GetFieldID(cls, "nativeHandle", "J");
    jlong handle = env->GetLongField(thiz, field);

    auto it = g_contexts.find(handle);
    if (it != g_contexts.end()) {
        it->second->should_stop = true;
    }
}

JNIEXPORT jint JNICALL
Java_com_assistant_data_ai_LlamaInference_nativeTokenize(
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

    const llama_vocab* vocab = llama_model_get_vocab(it->second->model);
    std::vector<llama_token> tokens;
    tokens.resize(text_str.size() + 16);
    int n_tokens = llama_tokenize(vocab, text_str.c_str(), text_str.size(),
                                   tokens.data(), tokens.size(), true, false);
    if (n_tokens < 0) {
        return -n_tokens;
    }
    return static_cast<jint>(n_tokens);
}

JNIEXPORT void JNICALL
Java_com_assistant_data_ai_LlamaInference_nativeRelease(JNIEnv* env, jobject thiz) {
    jclass cls = env->GetObjectClass(thiz);
    jfieldID field = env->GetFieldID(cls, "nativeHandle", "J");
    jlong handle = env->GetLongField(thiz, field);

    auto it = g_contexts.find(handle);
    if (it != g_contexts.end()) {
        LlamaContext* ctx = it->second.get();
        if (ctx->sampler) {
            llama_sampler_free(ctx->sampler);
        }
        if (ctx->ctx) {
            llama_free(ctx->ctx);
        }
        if (ctx->model) {
            llama_model_free(ctx->model);
        }
        g_contexts.erase(it);

        env->SetLongField(thiz, field, 0);
        LOGI("Released context, handle: %ld", (long)handle);
    }

    llama_backend_free();
}

} // extern "C"

#else // LLAMA_CPP_AVAILABLE not defined

// Stub implementation when llama.cpp is not available
extern "C" {

JNIEXPORT jint JNICALL
Java_com_assistant_data_ai_LlamaInference_nativeGetCpuCoreCount(JNIEnv* env, jobject thiz) {
    return get_cpu_core_count();
}

JNIEXPORT jboolean JNICALL
Java_com_assistant_data_ai_LlamaInference_nativeLoadModel(
    JNIEnv* env, jobject thiz, jstring model_path,
    jint n_ctx, jint n_threads, jint n_gpu_layers
) {
    LOGE("llama.cpp not available - build with native libraries to enable GGUF support");
    LOGE("See docs/NATIVE_BUILD.md for instructions");
    return JNI_FALSE;
}

JNIEXPORT jstring JNICALL
Java_com_assistant_data_ai_LlamaInference_nativeGenerate(
    JNIEnv* env, jobject thiz, jstring prompt,
    jint n_predict, jfloat temperature,
    jint top_k, jfloat top_p, jfloat repeat_penalty
) {
    return env->NewStringUTF("Error: Native library not built");
}

JNIEXPORT void JNICALL
Java_com_assistant_data_ai_LlamaInference_nativeGenerateStream(
    JNIEnv* env, jobject thiz, jstring prompt,
    jint n_predict, jfloat temperature,
    jint top_k, jfloat top_p, jfloat repeat_penalty,
    jobject callback
) {
    LOGE("Streaming not available without native library");
}

JNIEXPORT void JNICALL
Java_com_assistant_data_ai_LlamaInference_nativeStopGeneration(JNIEnv* env, jobject thiz) {}

JNIEXPORT jint JNICALL
Java_com_assistant_data_ai_LlamaInference_nativeTokenize(JNIEnv* env, jobject thiz, jstring text) {
    return 0;
}

JNIEXPORT void JNICALL
Java_com_assistant_data_ai_LlamaInference_nativeRelease(JNIEnv* env, jobject thiz) {}

} // extern "C"

#endif // LLAMA_CPP_AVAILABLE
