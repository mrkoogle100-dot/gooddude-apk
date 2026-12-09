package com.example.ui.fragment;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.example.R;
import com.example.data.model.VisualizerStyle;
import com.example.data.prefs.UserSettings;
import com.example.databinding.FragmentEqualizerBinding;
import com.example.player.EqualizerController;
import com.example.ui.AppNavigator;
import com.example.ui.viewmodel.LibraryViewModel;
import com.example.ui.viewmodel.PlayerViewModel;
import com.google.android.material.chip.Chip;
import com.google.android.material.slider.Slider;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class EqualizerFragment extends Fragment {

    private FragmentEqualizerBinding binding;
    private PlayerViewModel playerViewModel;
    private LibraryViewModel libraryViewModel;

    private final List<Slider> bandSliders = new ArrayList<>();
    private final List<TextView> bandDbLabels = new ArrayList<>();
    private boolean updatingFromState = false;
    private int builtBandCount = -1;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentEqualizerBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        playerViewModel = new ViewModelProvider(requireActivity()).get(PlayerViewModel.class);
        libraryViewModel = new ViewModelProvider(requireActivity()).get(LibraryViewModel.class);
        AppNavigator nav = requireActivity() instanceof AppNavigator ? (AppNavigator) requireActivity() : null;

        binding.eqBackBtn.setOnClickListener(v -> { if (nav != null) nav.navigateBack(); });

        EqualizerController eq = playerViewModel.equalizerController;

        for (String preset : EqualizerController.BUILT_IN_PRESETS.keySet()) {
            Chip chip = new Chip(requireContext());
            chip.setText(preset);
            chip.setCheckable(true);
            chip.setOnClickListener(v -> eq.selectPreset(preset));
            binding.eqPresetChips.addView(chip);
        }

        for (VisualizerStyle vs : VisualizerStyle.values()) {
            Chip chip = new Chip(requireContext());
            chip.setText(vs.label);
            chip.setTag(vs.name());
            chip.setCheckable(true);
            chip.setOnClickListener(v -> libraryViewModel.settingsRepository.setVisualizerStyle(vs.name()));
            binding.eqVisualizerChips.addView(chip);
        }

        binding.eqMasterSwitch.setOnCheckedChangeListener((btn, checked) -> {
            if (!updatingFromState) eq.setEnabled(checked);
        });
        binding.eqBassSlider.addOnChangeListener((slider, value, fromUser) -> {
            if (fromUser) eq.setBassBoost(Math.round(value));
        });
        binding.eqVirtSlider.addOnChangeListener((slider, value, fromUser) -> {
            if (fromUser) eq.setVirtualizer(Math.round(value));
        });
        binding.eqLoudSlider.addOnChangeListener((slider, value, fromUser) -> {
            if (fromUser) eq.setLoudnessGain(Math.round(value));
        });
        binding.eqBalanceSlider.addOnChangeListener((slider, value, fromUser) -> {
            if (fromUser) eq.setAudioBalance(value);
        });
        binding.eqVisualizerSwitch.setOnCheckedChangeListener((btn, checked) -> {
            if (!updatingFromState) libraryViewModel.settingsRepository.setVisualizerEnabled(checked);
        });

        playerViewModel.getEqualizerState().observe(getViewLifecycleOwner(), this::bindEqState);
        libraryViewModel.getSettings().observe(getViewLifecycleOwner(), this::bindVisualizerSettings);
    }

    private void bindEqState(@Nullable EqualizerController.EqualizerUiState st) {
        if (st == null) return;
        updatingFromState = true;
        try {
            binding.eqMasterSwitch.setChecked(st.enabled);
            binding.eqStatusSubtitle.setText(st.isAttached
                    ? ("Hardware DSP active · Preset: " + st.currentPreset)
                    : ("Start playback to attach live DSP · Preset: " + st.currentPreset));

            for (int i = 0; i < binding.eqPresetChips.getChildCount(); i++) {
                View child = binding.eqPresetChips.getChildAt(i);
                if (child instanceof Chip) {
                    Chip c = (Chip) child;
                    c.setChecked(st.currentPreset.contentEquals(c.getText()));
                }
            }

            if (builtBandCount != st.bands.size()) {
                builtBandCount = st.bands.size();
                binding.eqBandsContainer.removeAllViews();
                bandSliders.clear();
                bandDbLabels.clear();
                LayoutInflater inf = LayoutInflater.from(requireContext());
                for (EqualizerController.EqualizerBand band : st.bands) {
                    View row = inf.inflate(R.layout.item_eq_band, binding.eqBandsContainer, false);
                    TextView freq = row.findViewById(R.id.eq_band_freq);
                    Slider slider = row.findViewById(R.id.eq_band_slider);
                    TextView db = row.findViewById(R.id.eq_band_db);

                    freq.setText(band.centerFreqHz >= 1000
                            ? String.format(Locale.US, "%.1fk", band.centerFreqHz / 1000f)
                            : (band.centerFreqHz + " Hz"));
                    slider.setValueFrom(st.minBandLevelMb);
                    slider.setValueTo(st.maxBandLevelMb);
                    int idx = band.index;
                    slider.addOnChangeListener((s, val, fromUser) -> {
                        if (fromUser) playerViewModel.equalizerController.setBandLevel(idx, Math.round(val));
                    });
                    binding.eqBandsContainer.addView(row);
                    bandSliders.add(slider);
                    bandDbLabels.add(db);
                }
            }

            for (int i = 0; i < st.bands.size() && i < bandSliders.size(); i++) {
                EqualizerController.EqualizerBand b = st.bands.get(i);
                float clamped = Math.max(st.minBandLevelMb, Math.min(st.maxBandLevelMb, b.levelMb));
                bandSliders.get(i).setValue(clamped);
                bandSliders.get(i).setEnabled(st.enabled);
                bandDbLabels.get(i).setText(String.format(Locale.US, "%+.1f dB", b.levelMb / 100f));
            }

            binding.eqBassSlider.setValue(st.bassBoostStrength);
            binding.eqBassLabel.setText("Bass Boost: " + (st.bassBoostStrength / 10) + "%");
            binding.eqVirtSlider.setValue(st.virtualizerStrength);
            binding.eqVirtLabel.setText("3D Virtualizer: " + (st.virtualizerStrength / 10) + "%");
            binding.eqLoudSlider.setValue(st.loudnessGainMb);
            binding.eqLoudLabel.setText(String.format(Locale.US, "Loudness Enhancer: +%.1f dB", st.loudnessGainMb / 100f));
            binding.eqBalanceSlider.setValue(st.audioBalance);
            if (Math.abs(st.audioBalance) < 0.05f) {
                binding.eqBalanceLabel.setText("L / R Balance: Center");
            } else if (st.audioBalance < 0f) {
                binding.eqBalanceLabel.setText("L / R Balance: Left " + Math.round(-st.audioBalance * 100) + "%");
            } else {
                binding.eqBalanceLabel.setText("L / R Balance: Right " + Math.round(st.audioBalance * 100) + "%");
            }
        } finally {
            updatingFromState = false;
        }
    }

    private void bindVisualizerSettings(@Nullable UserSettings s) {
        if (s == null) return;
        updatingFromState = true;
        try {
            binding.eqVisualizerSwitch.setChecked(s.visualizerEnabled);
            for (int i = 0; i < binding.eqVisualizerChips.getChildCount(); i++) {
                View child = binding.eqVisualizerChips.getChildAt(i);
                if (child instanceof Chip) {
                    Chip c = (Chip) child;
                    c.setChecked(s.visualizerStyle.equals(c.getTag()));
                }
            }
        } finally {
            updatingFromState = false;
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
