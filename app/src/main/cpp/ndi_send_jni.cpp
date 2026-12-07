// Puente JNI mínimo para emitir el preview de PhotonCamera como fuente NDI.
// Envía vídeo RGBA y audio PCM float intercalado de la entrada elegida.

#include <jni.h>
#include <android/log.h>

#include <cstdint>
#include <cstring>
#include <mutex>
#include <vector>

#include "Processing.NDI.Lib.h"
#include "Processing.NDI.utilities.h"

#define TAG "NdiSend"
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, TAG, __VA_ARGS__)

namespace {

constexpr int kFrameRateN = 30;
constexpr int kFrameRateD = 1;

bool ensureNdiInitialized() {
    static std::once_flag once;
    static bool ok = false;
    std::call_once(once, [] {
        ok = NDIlib_initialize();
        if (!ok) LOGE("NDIlib_initialize failed");
    });
    return ok;
}

struct Sender {
    NDIlib_send_instance_t instance = nullptr;
    int width = 0;
    int height = 0;
    int buffer_index = 0;
    // El envío asíncrono exige que el búfer siga vivo hasta el siguiente envío.
    std::vector<uint8_t> buffers[2];
};

}  // namespace

extern "C" JNIEXPORT jlong JNICALL
Java_com_hinnka_mycamera_ndi_NdiNative_nativeStart(
        JNIEnv* env, jobject /*thiz*/, jstring source_name, jint width, jint height) {
    if (width <= 0 || height <= 0) return 0;
    if (!ensureNdiInitialized()) return 0;

    const char* name = env->GetStringUTFChars(source_name, nullptr);
    if (name == nullptr) return 0;

    auto* sender = new Sender();
    NDIlib_send_create_t create_desc{};
    create_desc.p_ndi_name = name;
    create_desc.p_groups = nullptr;
    create_desc.clock_video = true;
    create_desc.clock_audio = false;
    sender->instance = NDIlib_send_create(&create_desc);
    env->ReleaseStringUTFChars(source_name, name);

    if (sender->instance == nullptr) {
        LOGE("NDIlib_send_create failed");
        delete sender;
        return 0;
    }

    sender->width = width;
    sender->height = height;
    return reinterpret_cast<jlong>(sender);
}

extern "C" JNIEXPORT jboolean JNICALL
Java_com_hinnka_mycamera_ndi_NdiNative_nativeSend(
        JNIEnv* env, jobject /*thiz*/, jlong handle, jbyteArray rgba, jint width, jint height) {
    auto* sender = reinterpret_cast<Sender*>(handle);
    if (sender == nullptr || sender->instance == nullptr) return JNI_FALSE;
    if (width <= 0 || height <= 0) return JNI_FALSE;
    if (width != sender->width || height != sender->height) return JNI_FALSE;

    const jsize length = env->GetArrayLength(rgba);
    const size_t expected = static_cast<size_t>(width) * static_cast<size_t>(height) * 4u;
    if (length < 0 || static_cast<size_t>(length) < expected) return JNI_FALSE;

    std::vector<uint8_t>& buffer = sender->buffers[sender->buffer_index];
    if (buffer.size() != expected) buffer.resize(expected);
    env->GetByteArrayRegion(rgba, 0, static_cast<jsize>(expected),
                            reinterpret_cast<jbyte*>(buffer.data()));

    NDIlib_video_frame_v2_t frame{};
    frame.xres = width;
    frame.yres = height;
    frame.FourCC = NDIlib_FourCC_video_type_RGBA;
    frame.frame_rate_N = kFrameRateN;
    frame.frame_rate_D = kFrameRateD;
    frame.picture_aspect_ratio = static_cast<float>(width) / static_cast<float>(height);
    frame.frame_format_type = NDIlib_frame_format_type_progressive;
    frame.timecode = NDIlib_send_timecode_synthesize;
    frame.p_data = buffer.data();
    frame.line_stride_in_bytes = width * 4;

    NDIlib_send_send_video_async_v2(sender->instance, &frame);
    sender->buffer_index ^= 1;
    return JNI_TRUE;
}

// El audio llega intercalado en PCM float y se envía con el timecode sintetizado
// por NDI, así el receptor lo alinea con el vídeo que ya marca el reloj.
extern "C" JNIEXPORT jboolean JNICALL
Java_com_hinnka_mycamera_ndi_NdiNative_nativeSendAudio(
        JNIEnv* env, jobject /*thiz*/, jlong handle, jfloatArray pcm,
        jint samples, jint channels, jint sample_rate) {
    auto* sender = reinterpret_cast<Sender*>(handle);
    if (sender == nullptr || sender->instance == nullptr) return JNI_FALSE;
    if (pcm == nullptr || samples <= 0 || channels <= 0 || sample_rate <= 0) return JNI_FALSE;

    const jsize length = env->GetArrayLength(pcm);
    const size_t expected = static_cast<size_t>(samples) * static_cast<size_t>(channels);
    if (length < 0 || static_cast<size_t>(length) < expected) return JNI_FALSE;

    std::vector<float> data(expected);
    env->GetFloatArrayRegion(pcm, 0, static_cast<jsize>(expected), data.data());

    NDIlib_audio_frame_interleaved_32f_t frame{};
    frame.sample_rate = sample_rate;
    frame.no_channels = channels;
    frame.no_samples = samples;
    frame.timecode = NDIlib_send_timecode_synthesize;
    frame.p_data = data.data();

    NDIlib_util_send_send_audio_interleaved_32f(sender->instance, &frame);
    return JNI_TRUE;
}

extern "C" JNIEXPORT void JNICALL
Java_com_hinnka_mycamera_ndi_NdiNative_nativeStop(JNIEnv* /*env*/, jobject /*thiz*/, jlong handle) {
    auto* sender = reinterpret_cast<Sender*>(handle);
    if (sender == nullptr) return;
    if (sender->instance != nullptr) {
        NDIlib_send_send_video_async_v2(sender->instance, nullptr);
        NDIlib_send_destroy(sender->instance);
    }
    delete sender;
}
