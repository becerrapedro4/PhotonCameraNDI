package com.hinnka.mycamera.ndi

import android.graphics.Bitmap
import java.nio.ByteBuffer

/**
 * Envía los cuadros del preview a la red como una fuente NDI.
 * La sesión se recrea sola si cambia el nombre o el tamaño del cuadro.
 */
object NdiSender {
    const val DEFAULT_SOURCE_NAME = "PhotonCamera NDI"

    private val qualityLongEdges = intArrayOf(640, 960, 1280)
    private val qualityLabels = listOf("360p", "540p", "720p")

    val qualityOptions: List<String> get() = qualityLabels

    /** Borde largo del cuadro para cada calidad: 360p, 540p y 720p. */
    fun maxLongEdge(quality: Int): Int =
        qualityLongEdges[quality.coerceIn(0, qualityLongEdges.lastIndex)]

    fun qualityLabel(quality: Int): String =
        qualityLabels[quality.coerceIn(0, qualityLabels.lastIndex)]

    fun cleanSourceName(name: String): String =
        name.trim().take(63).ifBlank { DEFAULT_SOURCE_NAME }

    private var sourceName = DEFAULT_SOURCE_NAME
    private var handle = 0L
    private var width = 0
    private var height = 0
    private var frameBuffer = ByteArray(0)

    /** Cambia el nombre de la fuente; la sesión se rehace en el próximo cuadro. */
    @Synchronized
    fun setSourceName(name: String) {
        val cleaned = cleanSourceName(name)
        if (cleaned == sourceName) return
        sourceName = cleaned
        releaseLocked()
    }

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
            handle = NdiNative.nativeStart(sourceName, frameWidth, frameHeight)
            if (handle == 0L) return false
            width = frameWidth
            height = frameHeight
        }

        val size = frameWidth * frameHeight * 4
        if (frameBuffer.size != size) frameBuffer = ByteArray(size)
        frame.copyPixelsToBuffer(ByteBuffer.wrap(frameBuffer))
        return NdiNative.nativeSend(handle, frameBuffer, frameWidth, frameHeight)
    }

    /**
     * Envía un bloque de audio PCM float intercalado a la fuente en emisión.
     * Sin sesión activa el bloque se descarta: el audio solo viaja con el vídeo.
     */
    @Synchronized
    fun sendAudio(pcm: FloatArray, samples: Int, channels: Int, sampleRate: Int): Boolean {
        val current = handle
        if (current == 0L) return false
        if (samples <= 0 || channels <= 0 || sampleRate <= 0) return false
        if (pcm.size < samples * channels) return false
        return NdiNative.nativeSendAudio(current, pcm, samples, channels, sampleRate)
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
