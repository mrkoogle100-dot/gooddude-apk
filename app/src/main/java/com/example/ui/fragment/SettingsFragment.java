package com.example.ui.fragment;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.example.data.prefs.AppThemeId;
import com.example.data.prefs.ArtworkShape;
import com.example.data.prefs.CardStyle;
import com.example.data.prefs.SettingsRepository;
import com.example.data.prefs.ThemeMode;
import com.example.data.prefs.UserSettings;
import com.example.databinding.FragmentSettingsBinding;
import com.example.ui.AppNavigator;
import com.example.ui.viewmodel.LibraryViewModel;
import com.google.android.material.chip.Chip;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

public class SettingsFragment extends Fragment {

    private FragmentSettingsBinding binding;
    private LibraryViewModel libraryViewModel;
    private SettingsRepository settingsRepo;
    private boolean bindingValues = false;

    private final ActivityResultLauncher<String> exportBackupLauncher =
            registerForActivityResult(new ActivityResultContracts.CreateDocument("application/json"), uri -> {
                if (uri != null) libraryViewModel.exportBackup(uri);
            });

    private final ActivityResultLauncher<String[]> restoreBackupLauncher =
            registerForActivityResult(new ActivityResultContracts.OpenDocument(), uri -> {
                if (uri != null) libraryViewModel.restoreBackup(uri);
            });

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentSettingsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        libraryViewModel = new ViewModelProvider(requireActivity()).get(LibraryViewModel.class);
        settingsRepo = libraryViewModel.settingsRepository;
        AppNavigator nav = requireActivity() instanceof AppNavigator ? (AppNavigator) requireActivity() : null;

        binding.settingsBackBtn.setOnClickListener(v -> { if (nav != null) nav.navigateBack(); });

        populateThemeChips();
        setupListeners(nav);

        libraryViewModel.getSettings().observe(getViewLifecycleOwner(), this::bindSettings);
    }

    private void populateThemeChips() {
        for (AppThemeId id : AppThemeId.values()) {
            Chip c = new Chip(requireContext());
            c.setText(id.displayName);
            c.setTag(id);
            c.setCheckable(true);
            c.setOnClickListener(v -> settingsRepo.setTheme(id));
            binding.settingsThemeChips.addView(c);
        }

        for (ThemeMode mode : ThemeMode.values()) {
            Chip c = new Chip(requireContext());
            c.setText(mode.label);
            c.setTag(mode);
            c.setCheckable(true);
            c.setOnClickListener(v -> settingsRepo.setThemeMode(mode));
            binding.settingsModeChips.addView(c);
        }

        for (CardStyle cs : CardStyle.values()) {
            Chip c = new Chip(requireContext());
            c.setText(cs.label);
            c.setTag(cs);
            c.setCheckable(true);
            c.setOnClickListener(v -> settingsRepo.setCardStyle(cs));
            binding.settingsCardStyleChips.addView(c);
        }

        for (ArtworkShape as : ArtworkShape.values()) {
            Chip c = new Chip(requireContext());
            c.setText(as.label);
            c.setTag(as);
            c.setCheckable(true);
            c.setOnClickListener(v -> settingsRepo.setArtworkShape(as));
            binding.settingsArtworkShapeChips.addView(c);
        }
    }

    private void setupListeners(@Nullable AppNavigator nav) {
        binding.swVinylSpin.setOnCheckedChangeListener((b, v) -> { if (!bindingValues) settingsRepo.setVinylSpinningMode(v); });
        binding.swDynamicArt.setOnCheckedChangeListener((b, v) -> { if (!bindingValues) settingsRepo.setDynamicArtworkColors(v); });
        binding.swAnimatedUi.setOnCheckedChangeListener((b, v) -> { if (!bindingValues) settingsRepo.setAnimatedUi(v); });

        binding.sliderCrossfade.addOnChangeListener((s, val, fromUser) -> {
            if (fromUser) settingsRepo.setCrossfadeSeconds(Math.round(val));
        });
        binding.swGapless.setOnCheckedChangeListener((b, v) -> { if (!bindingValues) settingsRepo.setGapless(v); });
        binding.swSkipSilence.setOnCheckedChangeListener((b, v) -> { if (!bindingValues) settingsRepo.setSkipSilence(v); });
        binding.swVolumeNorm.setOnCheckedChangeListener((b, v) -> { if (!bindingValues) settingsRepo.setVolumeNormalization(v); });
        binding.swAudioFocus.setOnCheckedChangeListener((b, v) -> { if (!bindingValues) settingsRepo.setAudioFocus(v); });
        binding.swPauseDisconnect.setOnCheckedChangeListener((b, v) -> { if (!bindingValues) settingsRepo.setPauseOnDisconnect(v); });
        binding.swResumeConnect.setOnCheckedChangeListener((b, v) -> { if (!bindingValues) settingsRepo.setResumeOnConnect(v); });
        binding.swResumeLast.setOnCheckedChangeListener((b, v) -> { if (!bindingValues) settingsRepo.setResumeLastPlayback(v); });
        binding.swRememberPos.setOnCheckedChangeListener((b, v) -> { if (!bindingValues) settingsRepo.setRememberPosition(v); });

        binding.swAutoScan.setOnCheckedChangeListener((b, v) -> { if (!bindingValues) settingsRepo.setAutoScan(v); });
        binding.sliderIgnoreShort.addOnChangeListener((s, val, fromUser) -> {
            if (fromUser) settingsRepo.setIgnoreShortAudioSec(Math.round(val));
        });
        binding.swLyricsAutoScroll.setOnCheckedChangeListener((b, v) -> { if (!bindingValues) settingsRepo.setLyricsAutoScroll(v); });
        binding.swKeepAwake.setOnCheckedChangeListener((b, v) -> { if (!bindingValues) settingsRepo.setKeepScreenAwake(v); });
        binding.swHaptic.setOnCheckedChangeListener((b, v) -> { if (!bindingValues) settingsRepo.setHapticFeedback(v); });

        binding.btnSettingsRescan.setOnClickListener(v -> libraryViewModel.scanLibrary());
        binding.btnExportBackup.setOnClickListener(v -> exportBackupLauncher.launch("annieplayer_backup.json"));
        binding.btnRestoreBackup.setOnClickListener(v -> restoreBackupLauncher.launch(new String[]{"application/json", "*/*"}));
        binding.btnOpenDuplicates.setOnClickListener(v -> { if (nav != null) nav.openDuplicates(); });
        binding.btnAboutAnnie.setOnClickListener(v -> { if (nav != null) nav.openAboutDialog(); });

        binding.btnResetSettings.setOnClickListener(v -> new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Reset All Settings?")
                .setMessage("Restore AnniePlayer preferences, theme, and equalizer defaults. Your music library and playlists remain untouched.")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Reset", (d, w) -> {
                    settingsRepo.resetAllSettings();
                    if (nav != null) nav.showMessage("Settings reset to defaults");
                })
                .show());
    }

    private void bindSettings(@Nullable UserSettings s) {
        if (s == null) return;
        bindingValues = true;
        try {
            selectChipByTag(binding.settingsThemeChips, s.themeId);
            selectChipByTag(binding.settingsModeChips, s.themeMode);
            selectChipByTag(binding.settingsCardStyleChips, s.cardStyle);
            selectChipByTag(binding.settingsArtworkShapeChips, s.artworkShape);

            binding.swVinylSpin.setChecked(s.vinylSpinningMode);
            binding.swDynamicArt.setChecked(s.dynamicArtworkColors);
            binding.swAnimatedUi.setChecked(s.animatedUi);

            binding.sliderCrossfade.setValue(s.crossfadeSeconds);
            binding.lblCrossfade.setText(s.crossfadeSeconds <= 0 ? "Crossfade: Off" : ("Crossfade: " + s.crossfadeSeconds + "s"));
            binding.swGapless.setChecked(s.gaplessPlayback);
            binding.swSkipSilence.setChecked(s.skipSilence);
            binding.swVolumeNorm.setChecked(s.volumeNormalization);
            binding.swAudioFocus.setChecked(s.audioFocusEnabled);
            binding.swPauseDisconnect.setChecked(s.pauseOnHeadphoneDisconnect);
            binding.swResumeConnect.setChecked(s.resumeOnHeadphoneConnect);
            binding.swResumeLast.setChecked(s.resumeLastPlayback);
            binding.swRememberPos.setChecked(s.rememberPosition);

            binding.swAutoScan.setChecked(s.autoScanOnLaunch);
            binding.sliderIgnoreShort.setValue(s.ignoreShortAudioSec);
            binding.lblIgnoreShort.setText("Ignore Tracks Shorter Than: " + s.ignoreShortAudioSec + "s");
            binding.swLyricsAutoScroll.setChecked(s.lyricsAutoScroll);
            binding.swKeepAwake.setChecked(s.keepScreenAwake);
            binding.swHaptic.setChecked(s.hapticFeedback);
        } finally {
            bindingValues = false;
        }
    }

    private static void selectChipByTag(com.google.android.material.chip.ChipGroup group, Object tag) {
        for (int i = 0; i < group.getChildCount(); i++) {
            View child = group.getChildAt(i);
            if (child instanceof Chip) {
                Chip c = (Chip) child;
                c.setChecked(tag.equals(c.getTag()));
            }
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
