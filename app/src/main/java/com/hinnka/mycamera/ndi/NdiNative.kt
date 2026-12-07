package com.hinnka.mycamera.ndi

/** Declaraciones JNI del puente NDI (ver app/src/main/cpp/ndi_send_jni.cpp). */
internal object NdiNative {
    init {
        System.loadLibrary("my-native-lib")
    }

    external fun nativeStart(sourceName: String, width: Int, height: Int): Long

    external fun nativeSend(handle: Long, rgba: ByteArray, width: Int, height: Int): Boolean

    external fun nativeSendAudio(
        handle: Long,
        pcm: FloatArray,
        samples: Int,
        channels: Int,
        sampleRate: Int
    ): Boolean

    external fun nativeStop(handle: Long)
}
