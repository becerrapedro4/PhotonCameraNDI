package com.hinnka.mycamera.ndi

import android.graphics.Bitmap
import java.nio.ByteBuffer

/**
 * Envía los cuadros del preview a la red como una fuente NDI.
 * La sesión se recrea sola si cambia el tamaño del cuadro (p. ej. al cambiar 360p/540p).
 */
object NdiSender {
    private const val SOURCE_NAME = "PhotonCamera NDI"

    private var handle = 0L
    private var width = 0
    private var height = 0
    private var frameBuffer = ByteArray(0)

    @Synchronized
    fun sendFrame(bitmap: Bitmap): Boolean {
        if (bitmap.isRecycled) return false

        var frame = bitmap
        if (frame.config != Bitmap.Config.ARGB_8888) {
            frame = frame.copy(Bitmap.Config.ARGB_8888, false) ?: return false
        }

        val frameWidth = frame.width
        val frameHeight = frame.height
        if (frameWidth <= 0 || frameHeight <= 0) return false

        if (handle == 0L || frameWidth != width || frameHeight != height) {
            releaseLocked()
            handle = NdiNative.nativeStart(SOURCE_NAME, frameWidth, frameHeight)
            if (handle == 0L) return false
            width = frameWidth
            height = frameHeight
        }

        val size = frameWidth * frameHeight * 4
        if (frameBuffer.size != size) frameBuffer = ByteArray(size)
        frame.copyPixelsToBuffer(ByteBuffer.wrap(frameBuffer))
        return NdiNative.nativeSend(handle, frameBuffer, frameWidth, frameHeight)
    }

    @Synchronized
    fun stop() {
        releaseLocked()
    }

    @Synchronized
    fun isSending(): Boolean = handle != 0L

    private fun releaseLocked() {
        if (handle != 0L) {
            NdiNative.nativeStop(handle)
            handle = 0L
        }
        width = 0
        height = 0
    }
}
