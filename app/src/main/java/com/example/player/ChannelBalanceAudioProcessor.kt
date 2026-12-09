package com.example.player

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import java.nio.ByteBuffer
import kotlin.math.roundToInt

/**
 * Real-time stereo Left/Right channel balance audio processor for ExoPlayer.
 * balance in [-1f, +1f]:
 *  -1f = full left (right muted)
 *   0f = centered (unity gain)
 *  +1f = full right (left muted)
 */
@UnstableApi
class ChannelBalanceAudioProcessor : BaseAudioProcessor() {

    @Volatile
    var balance: Float = 0f

    override fun onConfigure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
        return if (inputAudioFormat.channelCount == 2 && inputAudioFormat.encoding == C.ENCODING_PCM_16BIT) {
            inputAudioFormat
        } else {
            AudioProcessor.AudioFormat.NOT_SET
        }
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val currentBalance = balance.coerceIn(-1f, 1f)
        val remaining = inputBuffer.remaining()
        if (remaining == 0) return

        val outputBuffer = replaceOutputBuffer(remaining)
        if (currentBalance == 0f) {
            outputBuffer.put(inputBuffer)
            outputBuffer.flip()
            return
        }

        val leftGain = if (currentBalance > 0f) 1f - currentBalance else 1f
        val rightGain = if (currentBalance < 0f) 1f + currentBalance else 1f

        while (inputBuffer.remaining() >= 4) {
            val leftSample = inputBuffer.short
            val rightSample = inputBuffer.short
            val scaledLeft = (leftSample * leftGain).roundToInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            val scaledRight = (rightSample * rightGain).roundToInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            outputBuffer.putShort(scaledLeft)
            outputBuffer.putShort(scaledRight)
        }
        while (inputBuffer.hasRemaining()) {
            outputBuffer.put(inputBuffer.get())
        }
        outputBuffer.flip()
    }
}
