package com.example.ui.dialog;

import android.app.Dialog;
import android.app.TimePickerDialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.DialogFragment;
import androidx.lifecycle.ViewModelProvider;

import com.example.databinding.DialogSleepTimerBinding;
import com.example.ui.AppNavigator;
import com.example.ui.viewmodel.PlayerViewModel;
import com.example.util.Formatters;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.Calendar;

public class SleepTimerDialogFragment extends DialogFragment {

    private DialogSleepTimerBinding binding;
    private PlayerViewModel playerViewModel;

    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        binding = DialogSleepTimerBinding.inflate(LayoutInflater.from(requireContext()));
        playerViewModel = new ViewModelProvider(requireActivity()).get(PlayerViewModel.class);

        playerViewModel.getPlaybackState().observe(this, st -> {
            if (st != null && st.sleepTimerRemainingMs != null && st.sleepTimerRemainingMs > 0L) {
                binding.sleepStatusText.setText("Fading & pausing in " + Formatters.formatDuration(st.sleepTimerRemainingMs));
            } else {
                binding.sleepStatusText.setText("Timer inactive");
            }
        });

        binding.sleep10.setOnClickListener(v -> applyMinutes(10));
        binding.sleep20.setOnClickListener(v -> applyMinutes(20));
        binding.sleep30.setOnClickListener(v -> applyMinutes(30));
        binding.sleep45.setOnClickListener(v -> applyMinutes(45));
        binding.sleep60.setOnClickListener(v -> applyMinutes(60));

        binding.sleepCustomSlider.addOnChangeListener((slider, value, fromUser) -> {
            int mins = Math.round(value);
            binding.sleepCustomLabel.setText("Custom Minutes: " + mins + " min");
        });

        binding.sleepBtnStartCustom.setOnClickListener(v -> applyMinutes(Math.round(binding.sleepCustomSlider.getValue())));

        binding.sleepBtnClock.setOnClickListener(v -> {
            Calendar cal = Calendar.getInstance();
            new TimePickerDialog(requireContext(), (picker, h, m) -> {
                playerViewModel.startSleepTimerAtClock(h, m);
                if (getActivity() instanceof AppNavigator) {
                    ((AppNavigator) getActivity()).showMessage(String.format(java.util.Locale.getDefault(), "Sleep timer set for %02d:%02d", h, m));
                }
                dismiss();
            }, cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE), false).show();
        });

        binding.sleepBtnCancel.setOnClickListener(v -> {
            playerViewModel.startSleepTimerMinutes(0);
            if (getActivity() instanceof AppNavigator) {
                ((AppNavigator) getActivity()).showMessage("Sleep timer cancelled");
            }
            dismiss();
        });

        return new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Sleep Timer")
                .setView(binding.getRoot())
                .setNegativeButton("Close", null)
                .create();
    }

    private void applyMinutes(int mins) {
        playerViewModel.startSleepTimerMinutes(mins);
        if (getActivity() instanceof AppNavigator) {
            ((AppNavigator) getActivity()).showMessage("Sleep timer set for " + mins + " min");
        }
        dismiss();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
