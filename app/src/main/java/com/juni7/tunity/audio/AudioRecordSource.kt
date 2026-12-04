package com.juni7.tunity.audio

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.isActive

open class AudioRecordSource(
    private val sampleRate: Int = DEFAULT_SAMPLE_RATE,
    private val bufferSizeSamples: Int = DEFAULT_BUFFER_SIZE_SAMPLES
) {
    companion object {
        const val DEFAULT_SAMPLE_RATE = 44100
        const val DEFAULT_BUFFER_SIZE_SAMPLES = 4096
    }

    @SuppressLint("MissingPermission")
    open fun audioStream(): Flow<ShortArray> = flow {
        val minBufferSize = AudioRecord.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        )

        val actualBufferSize = (bufferSizeSamples * 2).coerceAtLeast(minBufferSize)
        val audioRecord = AudioRecord(
            MediaRecorder.AudioSource.MIC,
            sampleRate,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
            actualBufferSize
        )

        if (audioRecord.state != AudioRecord.STATE_INITIALIZED) {
            audioRecord.release()
            return@flow
        }

        try {
            audioRecord.startRecording()
            val buffer = ShortArray(bufferSizeSamples)

            while (currentCoroutineContext().isActive && audioRecord.recordingState == AudioRecord.RECORDSTATE_RECORDING) {
                val readCount = audioRecord.read(buffer, 0, buffer.size)
                if (readCount > 0) {
                    emit(buffer.copyOf(readCount))
                }
            }
        } finally {
            try {
                if (audioRecord.recordingState == AudioRecord.RECORDSTATE_RECORDING) {
                    audioRecord.stop()
                }
            } catch (_: Exception) {
            }
            audioRecord.release()
        }
    }
}
