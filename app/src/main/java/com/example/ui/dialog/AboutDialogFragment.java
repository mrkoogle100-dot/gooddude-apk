package com.example.ui.dialog;

import android.app.Dialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.DialogFragment;

import com.example.R;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

public class AboutDialogFragment extends DialogFragment {

    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        View view = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_about_annieplayer, null, false);
        return new MaterialAlertDialogBuilder(requireContext())
                .setView(view)
                .setPositiveButton("Close", null)
                .create();
    }
}
