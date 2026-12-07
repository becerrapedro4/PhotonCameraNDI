package com.hinnka.mycamera.ndi

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.Process
import androidx.core.content.ContextCompat
import com.hinnka.mycamera.utils.PLog
import com.hinnka.mycamera.video.VIDEO_AUDIO_INPUT_AUTO
import com.hinnka.mycamera.video.toVideoAudioInputId

/**
 * Captura la entrada de audio elegida y la entrega en PCM float intercalado,
 * listo para NdiSender.sendAudio().
 *
 * Se captura a 48 kHz, el sample-rate nativo de NDI, para no remuestrear en el
 * camino de envío. Se intenta estéreo y, si el equipo no lo admite, mono.
 */
object NdiAudioCapture {
    /** Sample-rate fijo de la emisión: NDI trabaja de forma nativa a 48 kHz. */
    const val SAMPLE_RATE = 48_000

    private const val TAG = "NdiAudioCapture"

    /** Tamaño de bloque: 20 ms, el intervalo con el que NDI espera audio. */
    private const val FRAME_DURATION_US = 20_000L

    private var audioRecord: AudioRecord? = null
    private var worker: Thread? = null

    @Volatile
    private var running = false

    private var channelCount = 2

    val isRunning: Boolean get() = running

    /**
     * Empieza a capturar. [inputId] es el id de VideoAudioInputOption o
     * VIDEO_AUDIO_INPUT_AUTO para usar la ruta por defecto del sistema.
     * El callback se invoca en el hilo de captura con el mismo búfer reutilizado:
     * el consumidor debe copiar o enviar los datos antes de volver.
     */
    @Synchronized
    fun start(
        context: Context,
        inputId: String,
        onAudio: (pcm: FloatArray, samples: Int, channels: Int) -> Unit
    ): Boolean {
        if (running) return true
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            PLog.w(TAG, "RECORD_AUDIO no concedido; el audio NDI queda apagado")
            return false
        }

        val audioManager = context.getSystemService(AudioManager::class.java)
        val prepared = createAudioRecord(inputId, audioManager) ?: return false
        val record = prepared.first
        val channels = prepared.second
        channelCount = channels
        audioRecord = record
        running = true
        val thread = Thread({
            Process.setThreadPriority(Process.THREAD_PRIORITY_URGENT_AUDIO)
            val samplesPerFrame = (SAMPLE_RATE * FRAME_DURATION_US / 1_000_000L).toInt()
            val frame = FloatArray(samplesPerFrame * channels)
            try {
                record.startRecording()
                while (running) {
                    val read = record.read(frame, 0, frame.size, AudioRecord.READ_BLOCKING)
                    if (read > 0) {
                        val samples = read / channels
                        if (samples > 0) onAudio(frame, samples, channels)
                    } else if (read < 0) {
                        PLog.w(TAG, "AudioRecord.read falló: $read")
                        break
                    }
                }
            } catch (e: Exception) {
                PLog.e(TAG, "La captura de audio NDI se detuvo", e)
            } finally {
                try {
                    record.stop()
                } catch (_: IllegalStateException) {
                }
                record.release()
            }
        }, "NdiAudioCapture")
        worker = thread
        thread.start()

        PLog.i(TAG, "Captura de audio NDI iniciada: ${SAMPLE_RATE} Hz, canal(es)=$channels")
        return true
    }

    /**
     * Detiene la captura. El hilo de captura es quien libera el AudioRecord,
     * así nunca se libera mientras un read() sigue en curso.
     */
    @Synchronized
    fun stop() {
        if (!running && audioRecord == null) return
        running = false
        val record = audioRecord
        audioRecord = null
        try {
            record?.stop()
        } catch (_: IllegalStateException) {
        }
        val thread = worker
        worker = null
        if (thread != null && thread != Thread.currentThread()) {
            try {
                thread.join(1000)
            } catch (_: InterruptedException) {
                Thread.currentThread().interrupt()
            }
        }
        PLog.i(TAG, "Captura de audio NDI detenida")
    }

    private fun createAudioRecord(
        inputId: String,
        audioManager: AudioManager?
    ): Pair<AudioRecord, Int>? {
        val candidates = listOf(
            AudioFormat.CHANNEL_IN_STEREO to 2,
            AudioFormat.CHANNEL_IN_MONO to 1
        )
        for ((channelMask, channels) in candidates) {
            val minBuffer = try {
                AudioRecord.getMinBufferSize(
                    SAMPLE_RATE,
                    channelMask,
                    AudioFormat.ENCODING_PCM_FLOAT
                )
            } catch (e: Exception) {
                PLog.w(TAG, "getMinBufferSize falló para $channels canal(es): ${e.message}")
                continue
            }
            if (minBuffer <= 0) continue

            val record = try {
                AudioRecord(
                    MediaRecorder.AudioSource.CAMCORDER,
                    SAMPLE_RATE,
                    channelMask,
                    AudioFormat.ENCODING_PCM_FLOAT,
                    minBuffer * 2
                )
            } catch (e: Exception) {
                PLog.w(TAG, "No se pudo crear AudioRecord con $channels canal(es): ${e.message}")
                continue
            }
            if (record.state != AudioRecord.STATE_INITIALIZED) {
                record.release()
                continue
            }
            applyPreferredInput(record, audioManager, inputId)
            return record to channels
        }
        PLog.w(TAG, "Ninguna configuración admite PCM float a ${SAMPLE_RATE} Hz")
        return null
    }

    private fun applyPreferredInput(
        record: AudioRecord,
        audioManager: AudioManager?,
        inputId: String
    ) {
        if (inputId == VIDEO_AUDIO_INPUT_AUTO || audioManager == null) return
        val device = audioManager.getDevices(AudioManager.GET_DEVICES_INPUTS)
            .firstOrNull { it.toVideoAudioInputId() == inputId }
        if (device == null) {
            PLog.w(TAG, "La entrada $inputId ya no está disponible; se usa la ruta por defecto")
            return
        }
        if (!record.setPreferredDevice(device)) {
            PLog.w(TAG, "No se pudo enrutar la captura a ${device.productName}")
        }
    }
}
