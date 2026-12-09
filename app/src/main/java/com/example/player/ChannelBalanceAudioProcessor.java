package com.example.player;

import androidx.annotation.NonNull;
import androidx.media3.common.C;
import androidx.media3.common.audio.AudioProcessor;
import androidx.media3.common.audio.BaseAudioProcessor;
import androidx.media3.common.util.UnstableApi;

import java.nio.ByteBuffer;

@UnstableApi
public class ChannelBalanceAudioProcessor extends BaseAudioProcessor {
    private volatile float balance = 0f;

    public float getBalance() {
        return balance;
    }

    public void setBalance(float balance) {
        this.balance = Math.max(-1f, Math.min(1f, balance));
    }

    @NonNull
    @Override
    protected AudioFormat onConfigure(@NonNull AudioFormat inputAudioFormat) throws UnhandledAudioFormatException {
        if (inputAudioFormat.encoding != C.ENCODING_PCM_16BIT || inputAudioFormat.channelCount != 2) {
            return AudioFormat.NOT_SET;
        }
        return inputAudioFormat;
    }

    @Override
    public void queueInput(@NonNull ByteBuffer inputBuffer) {
        int remaining = inputBuffer.remaining();
        if (remaining == 0) return;

        float current = balance;
        if (Math.abs(current) < 0.01f) {
            ByteBuffer out = replaceOutputBuffer(remaining);
            out.put(inputBuffer);
            out.flip();
            return;
        }

        float leftGain = current > 0f ? Math.max(0f, 1f - current) : 1f;
        float rightGain = current < 0f ? Math.max(0f, 1f + current) : 1f;

        ByteBuffer out = replaceOutputBuffer(remaining);
        while (inputBuffer.remaining() >= 4) {
            short left = inputBuffer.getShort();
            short right = inputBuffer.getShort();
            int scaledL = clampShort(Math.round(left * leftGain));
            int scaledR = clampShort(Math.round(right * rightGain));
            out.putShort((short) scaledL);
            out.putShort((short) scaledR);
        }
        while (inputBuffer.hasRemaining()) {
            out.put(inputBuffer.get());
        }
        out.flip();
    }

    private static int clampShort(int value) {
        if (value > Short.MAX_VALUE) return Short.MAX_VALUE;
        if (value < Short.MIN_VALUE) return Short.MIN_VALUE;
        return value;
    }
}
