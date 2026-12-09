package com.example.ui.fragment;

import android.app.Activity;
import android.app.PendingIntent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.IntentSenderRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.data.model.Song;
import com.example.databinding.FragmentDuplicateDetectorBinding;
import com.example.ui.AppNavigator;
import com.example.ui.adapter.DuplicateAdapter;
import com.example.ui.viewmodel.LibraryViewModel;
import com.example.ui.viewmodel.ToolsViewModel;
import com.example.util.Formatters;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.Collections;
import java.util.List;

public class DuplicateDetectorFragment extends Fragment {

    private FragmentDuplicateDetectorBinding binding;
    private ToolsViewModel toolsViewModel;
    private DuplicateAdapter adapter;
    private List<Song> pendingDelete = Collections.emptyList();

    private final ActivityResultLauncher<IntentSenderRequest> deleteRequestLauncher =
            registerForActivityResult(new ActivityResultContracts.StartIntentSenderForResult(), result -> {
                if (result.getResultCode() == Activity.RESULT_OK && !pendingDelete.isEmpty()) {
                    toolsViewModel.markDeletedFromDb(pendingDelete);
                }
                pendingDelete = Collections.emptyList();
            });

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentDuplicateDetectorBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        toolsViewModel = new ViewModelProvider(requireActivity()).get(ToolsViewModel.class);
        LibraryViewModel libraryViewModel = new ViewModelProvider(requireActivity()).get(LibraryViewModel.class);
        AppNavigator nav = requireActivity() instanceof AppNavigator ? (AppNavigator) requireActivity() : null;

        binding.dupBackBtn.setOnClickListener(v -> { if (nav != null) nav.navigateBack(); });
        binding.btnScanDuplicates.setOnClickListener(v -> toolsViewModel.scanDuplicates());

        adapter = new DuplicateAdapter((group, copiesToDelete) -> new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Remove Duplicate Copies?")
                .setMessage("Keep the original file and delete " + copiesToDelete.size() + " exact duplicate(s)?")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Delete", (d, w) -> {
                    PendingIntent pi = toolsViewModel.createDeleteIntent(copiesToDelete);
                    if (pi != null) {
                        pendingDelete = copiesToDelete;
                        deleteRequestLauncher.launch(new IntentSenderRequest.Builder(pi.getIntentSender()).build());
                    } else {
                        toolsViewModel.deleteLegacyAndRefresh(copiesToDelete);
                    }
                })
                .show());

        binding.rvDuplicates.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvDuplicates.setAdapter(adapter);

        libraryViewModel.getSettings().observe(getViewLifecycleOwner(), settings -> {
            if (settings != null) adapter.setSettings(settings);
        });

        toolsViewModel.getDuplicateState().observe(getViewLifecycleOwner(), st -> {
            if (st == null) return;
            binding.dupProgressBar.setVisibility(st.scanning ? View.VISIBLE : View.GONE);
            binding.btnScanDuplicates.setEnabled(!st.scanning);
            if (st.scanning) {
                binding.dupProgressBar.setIndeterminate(st.totalCount <= 0);
                if (st.totalCount > 0) {
                    binding.dupProgressBar.setMax(st.totalCount);
                    binding.dupProgressBar.setProgress(st.scannedCount);
                }
                binding.dupSummaryLabel.setText("Analyzing audio hashes (" + st.scannedCount + "/" + st.totalCount + ")...");
            } else if (!st.groups.isEmpty()) {
                binding.dupSummaryLabel.setText(st.groups.size() + " duplicate group(s) found · Reclaimable: " + Formatters.formatFileSize(st.totalWastedBytes));
            } else if (st.message != null) {
                binding.dupSummaryLabel.setText(st.message);
            }
            adapter.submitGroups(st.groups);
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
