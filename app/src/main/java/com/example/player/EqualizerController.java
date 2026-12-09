package com.example.player;

import android.media.audiofx.BassBoost;
import android.media.audiofx.Equalizer;
import android.media.audiofx.LoudnessEnhancer;
import android.media.audiofx.Virtualizer;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.data.prefs.SettingsRepository;
import com.example.data.prefs.UserSettings;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class EqualizerController {

    public static class EqualizerBand {
        public final int index;
        public final int centerFreqHz;
        public final int levelMb;

        public EqualizerBand(int index, int centerFreqHz, int levelMb) {
            this.index = index;
            this.centerFreqHz = centerFreqHz;
            this.levelMb = levelMb;
        }
    }

    public static class EqualizerUiState {
        public final boolean isAttached;
        public final boolean enabled;
        public final String currentPreset;
        public final List<EqualizerBand> bands;
        public final int minBandLevelMb;
        public final int maxBandLevelMb;
        public final int bassBoostStrength;
        public final int virtualizerStrength;
        public final int loudnessGainMb;
        public final float audioBalance;
        public final List<String> availablePresets;

        public EqualizerUiState(
                boolean isAttached,
                boolean enabled,
                String currentPreset,
                List<EqualizerBand> bands,
                int minBandLevelMb,
                int maxBandLevelMb,
                int bassBoostStrength,
                int virtualizerStrength,
                int loudnessGainMb,
                float audioBalance,
                List<String> availablePresets
        ) {
            this.isAttached = isAttached;
            this.enabled = enabled;
            this.currentPreset = currentPreset;
            this.bands = bands;
            this.minBandLevelMb = minBandLevelMb;
            this.maxBandLevelMb = maxBandLevelMb;
            this.bassBoostStrength = bassBoostStrength;
            this.virtualizerStrength = virtualizerStrength;
            this.loudnessGainMb = loudnessGainMb;
            this.audioBalance = audioBalance;
            this.availablePresets = availablePresets;
        }
    }

    public static final Map<String, List<Integer>> BUILT_IN_PRESETS;
    static {
        Map<String, List<Integer>> map = new LinkedHashMap<>();
        map.put("Normal", Arrays.asList(0, 0, 0, 0, 0));
        map.put("Rock", Arrays.asList(450, 250, -100, 300, 500));
        map.put("Pop", Arrays.asList(-150, 250, 450, 200, -150));
        map.put("Jazz", Arrays.asList(350, 200, -150, 250, 400));
        map.put("Classical", Arrays.asList(450, 300, -100, 300, 450));
        map.put("Hip Hop", Arrays.asList(550, 400, 50, 200, 350));
        map.put("Electronic", Arrays.asList(500, 350, 100, 350, 550));
        map.put("Bass Boost", Arrays.asList(700, 450, 150, 0, 0));
        map.put("Vocal Boost", Arrays.asList(-250, 100, 550, 400, 100));
        map.put("Acoustic", Arrays.asList(300, 200, 100, 300, 350));
        map.put("Dance", Arrays.asList(450, 300, 0, 300, 450));
        map.put("Soft", Arrays.asList(150, 50, -50, -100, -150));
        map.put("Custom", Arrays.asList(0, 0, 0, 0, 0));
        BUILT_IN_PRESETS = Collections.unmodifiableMap(map);
    }

    private final SettingsRepository settingsRepository;
    private final MutableLiveData<EqualizerUiState> state = new MutableLiveData<>();

    private Equalizer equalizer;
    private BassBoost bassBoost;
    private Virtualizer virtualizer;
    private LoudnessEnhancer loudnessEnhancer;
    private int currentSessionId = 0;

    private ChannelBalanceAudioProcessor balanceProcessor;

    public EqualizerController(@NonNull SettingsRepository settingsRepository) {
        this.settingsRepository = settingsRepository;
        this.state.setValue(buildFallbackState(settingsRepository.getCurrentSettings()));
    }

    public void setBalanceProcessor(ChannelBalanceAudioProcessor processor) {
        this.balanceProcessor = processor;
        if (processor != null) {
            processor.setBalance(settingsRepository.getCurrentSettings().audioBalance);
        }
    }

    @NonNull
    public LiveData<EqualizerUiState> getState() {
        return state;
    }

    public void attachToAudioSession(int audioSessionId) {
        if (audioSessionId == 0 || audioSessionId == currentSessionId) {
            if (equalizer != null) {
                applySavedSettings(settingsRepository.getCurrentSettings());
            }
            return;
        }
        release();
        currentSessionId = audioSessionId;
        try {
            equalizer = new Equalizer(0, audioSessionId);
            bassBoost = new BassBoost(0, audioSessionId);
            virtualizer = new Virtualizer(0, audioSessionId);
            loudnessEnhancer = new LoudnessEnhancer(audioSessionId);
            applySavedSettings(settingsRepository.getCurrentSettings());
        } catch (Throwable ignored) {
            release();
            publishState(settingsRepository.getCurrentSettings());
        }
    }

    public void applySavedSettings(@NonNull UserSettings settings) {
        if (balanceProcessor != null) {
            balanceProcessor.setBalance(settings.audioBalance);
        }
        try {
            if (equalizer != null) {
                equalizer.setEnabled(settings.eqEnabled);
                int numBands = equalizer.getNumberOfBands();
                short[] range = equalizer.getBandLevelRange();
                int minLvl = range[0];
                int maxLvl = range[1];
                List<Integer> targetLevels = !settings.eqBandLevels.isEmpty()
                        ? settings.eqBandLevels
                        : (BUILT_IN_PRESETS.containsKey(settings.eqPreset)
                        ? BUILT_IN_PRESETS.get(settings.eqPreset)
                        : Arrays.asList(0, 0, 0, 0, 0));
                for (int i = 0; i < numBands; i++) {
                    int lvl = (targetLevels != null && i < targetLevels.size()) ? targetLevels.get(i) : 0;
                    int clamped = Math.max(minLvl, Math.min(maxLvl, lvl));
                    equalizer.setBandLevel((short) i, (short) clamped);
                }
            }
            if (bassBoost != null) {
                bassBoost.setEnabled(settings.eqEnabled && settings.bassBoostStrength > 0);
                if (bassBoost.getStrengthSupported()) {
                    bassBoost.setStrength((short) Math.max(0, Math.min(1000, settings.bassBoostStrength)));
                }
            }
            if (virtualizer != null) {
                virtualizer.setEnabled(settings.eqEnabled && settings.virtualizerStrength > 0);
                if (virtualizer.getStrengthSupported()) {
                    virtualizer.setStrength((short) Math.max(0, Math.min(1000, settings.virtualizerStrength)));
                }
            }
            if (loudnessEnhancer != null) {
                int gain = settings.volumeNormalization
                        ? Math.max(settings.loudnessGainMb, 350)
                        : settings.loudnessGainMb;
                loudnessEnhancer.setEnabled((settings.eqEnabled && gain > 0) || settings.volumeNormalization);
                loudnessEnhancer.setTargetGain(Math.max(0, Math.min(1500, gain)));
            }
        } catch (Throwable ignored) {
        }
        publishState(settings);
    }

    public void setEnabled(boolean enabled) {
        settingsRepository.setEqEnabled(enabled);
        UserSettings s = settingsRepository.getCurrentSettings();
        s.eqEnabled = enabled;
        applySavedSettings(s);
    }

    public void selectPreset(@NonNull String presetName) {
        List<Integer> levels = BUILT_IN_PRESETS.get(presetName);
        if (levels == null) levels = Arrays.asList(0, 0, 0, 0, 0);
        settingsRepository.setEqPresetAndBands(presetName, levels);
        UserSettings s = settingsRepository.getCurrentSettings();
        s.eqPreset = presetName;
        s.eqBandLevels = new ArrayList<>(levels);
        applySavedSettings(s);
    }

    public void setBandLevel(int bandIndex, int levelMb) {
        EqualizerUiState current = state.getValue();
        List<Integer> currentLevels = new ArrayList<>();
        if (current != null) {
            for (EqualizerBand b : current.bands) {
                currentLevels.add(b.levelMb);
            }
        }
        while (currentLevels.size() <= bandIndex) {
            currentLevels.add(0);
        }
        currentLevels.set(bandIndex, levelMb);
        settingsRepository.setEqPresetAndBands("Custom", currentLevels);
        UserSettings s = settingsRepository.getCurrentSettings();
        s.eqPreset = "Custom";
        s.eqBandLevels = currentLevels;
        applySavedSettings(s);
    }

    public void setBassBoost(int strength) {
        settingsRepository.setBassBoost(strength);
        UserSettings s = settingsRepository.getCurrentSettings();
        s.bassBoostStrength = strength;
        applySavedSettings(s);
    }

    public void setVirtualizer(int strength) {
        settingsRepository.setVirtualizer(strength);
        UserSettings s = settingsRepository.getCurrentSettings();
        s.virtualizerStrength = strength;
        applySavedSettings(s);
    }

    public void setLoudnessGain(int gainMb) {
        settingsRepository.setLoudnessGain(gainMb);
        UserSettings s = settingsRepository.getCurrentSettings();
        s.loudnessGainMb = gainMb;
        applySavedSettings(s);
    }

    public void setAudioBalance(float balance) {
        float clamped = Math.max(-1f, Math.min(1f, balance));
        settingsRepository.setAudioBalance(clamped);
        if (balanceProcessor != null) {
            balanceProcessor.setBalance(clamped);
        }
        UserSettings s = settingsRepository.getCurrentSettings();
        s.audioBalance = clamped;
        publishState(s);
    }

    private void publishState(@NonNull UserSettings settings) {
        if (equalizer != null) {
            try {
                int numBands = equalizer.getNumberOfBands();
                short[] range = equalizer.getBandLevelRange();
                List<EqualizerBand> bands = new ArrayList<>();
                for (int i = 0; i < numBands; i++) {
                    bands.add(new EqualizerBand(
                            i,
                            equalizer.getCenterFreq((short) i) / 1000,
                            equalizer.getBandLevel((short) i)
                    ));
                }
                state.postValue(new EqualizerUiState(
                        true,
                        settings.eqEnabled,
                        settings.eqPreset,
                        bands,
                        range[0],
                        range[1],
                        settings.bassBoostStrength,
                        settings.virtualizerStrength,
                        settings.loudnessGainMb,
                        settings.audioBalance,
                        new ArrayList<>(BUILT_IN_PRESETS.keySet())
                ));
                return;
            } catch (Throwable ignored) {
            }
        }
        state.postValue(buildFallbackState(settings));
    }

    private EqualizerUiState buildFallbackState(@NonNull UserSettings settings) {
        int[] defaultFreqs = new int[]{60, 230, 910, 3600, 14000};
        List<Integer> levels = !settings.eqBandLevels.isEmpty()
                ? settings.eqBandLevels
                : (BUILT_IN_PRESETS.containsKey(settings.eqPreset)
                ? BUILT_IN_PRESETS.get(settings.eqPreset)
                : Arrays.asList(0, 0, 0, 0, 0));
        List<EqualizerBand> bands = new ArrayList<>();
        for (int i = 0; i < defaultFreqs.length; i++) {
            int lvl = (levels != null && i < levels.size()) ? levels.get(i) : 0;
            bands.add(new EqualizerBand(i, defaultFreqs[i], lvl));
        }
        return new EqualizerUiState(
                false,
                settings.eqEnabled,
                settings.eqPreset,
                bands,
                -1500,
                1500,
                settings.bassBoostStrength,
                settings.virtualizerStrength,
                settings.loudnessGainMb,
                settings.audioBalance,
                new ArrayList<>(BUILT_IN_PRESETS.keySet())
        );
    }

    public void release() {
        try {
            if (equalizer != null) equalizer.release();
        } catch (Throwable ignored) {
        }
        try {
            if (bassBoost != null) bassBoost.release();
        } catch (Throwable ignored) {
        }
        try {
            if (virtualizer != null) virtualizer.release();
        } catch (Throwable ignored) {
        }
        try {
            if (loudnessEnhancer != null) loudnessEnhancer.release();
        } catch (Throwable ignored) {
        }
        equalizer = null;
        bassBoost = null;
        virtualizer = null;
        loudnessEnhancer = null;
        currentSessionId = 0;
    }
}
