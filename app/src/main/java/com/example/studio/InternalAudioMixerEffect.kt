package com.example.studio

import com.pedro.encoder.input.audio.CustomAudioEffect
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Custom PCM audio effect that mixes live microphone commentary with captured
 * internal WebView audio (5s/10s/15s sponsor video ads from overlay.html).
 *
 * When [isMicMuted] is true, only microphone samples are silenced so sponsor ad
 * audio continues broadcasting cleanly to YouTube Live.
 */
class InternalAudioMixerEffect : CustomAudioEffect() {

    private val micMuted = AtomicBoolean(false)
    private val internalAudioEnabled = AtomicBoolean(false)

    // Simple thread-safe ring buffer for 16-bit PCM bytes captured from AudioPlaybackCapture
    private val ringBufferSize = 48_000 * 2 * 2 // ~1 second at 48kHz stereo 16-bit
    private val ringBuffer = ByteArray(ringBufferSize)
    private val lock = Any()
    private var readPos = 0
    private var writePos = 0
    private var availableBytes = 0

    fun setMicMuted(muted: Boolean) {
        micMuted.set(muted)
    }

    fun setInternalAudioEnabled(enabled: Boolean) {
        internalAudioEnabled.set(enabled)
        if (!enabled) {
            clearInternalBuffer()
        }
    }

    fun clearInternalBuffer() {
        synchronized(lock) {
            readPos = 0
            writePos = 0
            availableBytes = 0
        }
    }

    fun pushInternalPcm(data: ByteArray, length: Int) {
        if (!internalAudioEnabled.get() || length <= 0) return
        synchronized(lock) {
            for (i in 0 until length) {
                ringBuffer[writePos] = data[i]
                writePos = (writePos + 1) % ringBufferSize
                if (availableBytes < ringBufferSize) {
                    availableBytes++
                } else {
                    // Drop oldest byte on overflow to keep latency low
                    readPos = (readPos + 1) % ringBufferSize
                }
            }
        }
    }

    override fun process(pcmBuffer: ByteArray): ByteArray {
        val muteMic = micMuted.get()
        val mixInternal = internalAudioEnabled.get()

        if (!muteMic && !mixInternal) {
            return pcmBuffer
        }

        val length = pcmBuffer.size - (pcmBuffer.size % 2)
        if (muteMic && !mixInternal) {
            pcmBuffer.fill(0)
            return pcmBuffer
        }

        var hasInternalBytes = false
        val internalChunk = ByteArray(length)
        synchronized(lock) {
            if (availableBytes >= 2) {
                val toRead = minOf(length, availableBytes - (availableBytes % 2))
                for (i in 0 until toRead) {
                    internalChunk[i] = ringBuffer[readPos]
                    readPos = (readPos + 1) % ringBufferSize
                }
                availableBytes -= toRead
                hasInternalBytes = toRead > 0
            }
        }

        if (!hasInternalBytes) {
            if (muteMic) pcmBuffer.fill(0)
            return pcmBuffer
        }

        var i = 0
        while (i + 1 < length) {
            val micSample = if (muteMic) {
                0
            } else {
                ((pcmBuffer[i + 1].toInt() shl 8) or (pcmBuffer[i].toInt() and 0xFF)).toShort().toInt()
            }
            val webSample = ((internalChunk[i + 1].toInt() shl 8) or (internalChunk[i].toInt() and 0xFF))
                .toShort()
                .toInt()
            val mixed = (micSample + webSample).coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            pcmBuffer[i] = (mixed and 0xFF).toByte()
            pcmBuffer[i + 1] = ((mixed ushr 8) and 0xFF).toByte()
            i += 2
        }
        return pcmBuffer
    }
}
