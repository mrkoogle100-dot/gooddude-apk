package com.example.ui.fragment;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.databinding.FragmentQueueBinding;
import com.example.ui.AppNavigator;
import com.example.ui.adapter.QueueAdapter;
import com.example.ui.viewmodel.LibraryViewModel;
import com.example.ui.viewmodel.PlayerViewModel;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

public class QueueFragment extends Fragment {

    private FragmentQueueBinding binding;
    private PlayerViewModel playerViewModel;
    private QueueAdapter adapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentQueueBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        playerViewModel = new ViewModelProvider(requireActivity()).get(PlayerViewModel.class);
        LibraryViewModel libraryViewModel = new ViewModelProvider(requireActivity()).get(LibraryViewModel.class);
        AppNavigator nav = requireActivity() instanceof AppNavigator ? (AppNavigator) requireActivity() : null;

        adapter = new QueueAdapter(new QueueAdapter.Listener() {
            @Override
            public void onQueueItemClick(int position) {
                playerViewModel.skipToQueueIndex(position);
            }

            @Override
            public void onMoveUp(int position) {
                playerViewModel.moveQueueItem(position, position - 1);
            }

            @Override
            public void onMoveDown(int position) {
                playerViewModel.moveQueueItem(position, position + 1);
            }

            @Override
            public void onRemove(int position) {
                playerViewModel.removeQueueIndex(position);
            }
        });

        binding.rvQueue.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvQueue.setAdapter(adapter);

        binding.queueBackBtn.setOnClickListener(v -> { if (nav != null) nav.navigateBack(); });
        binding.queueBtnShuffle.setOnClickListener(v -> {
            playerViewModel.shuffleRemainingQueue();
            if (nav != null) nav.showMessage("Remaining queue shuffled");
        });
        binding.queueBtnClear.setOnClickListener(v -> new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Clear Playing Queue?")
                .setMessage("Playback will stop and the current queue will be cleared.")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Clear", (d, w) -> playerViewModel.clearQueue())
                .show());

        libraryViewModel.getSettings().observe(getViewLifecycleOwner(), settings -> {
            if (settings != null) adapter.setSettings(settings);
        });

        playerViewModel.getPlaybackState().observe(getViewLifecycleOwner(), st -> {
            if (st == null || st.queue.isEmpty()) {
                binding.queueEmptyLabel.setVisibility(View.VISIBLE);
                binding.queueCountLabel.setText("0 tracks");
                adapter.submitQueue(java.util.Collections.emptyList(), -1);
            } else {
                binding.queueEmptyLabel.setVisibility(View.GONE);
                binding.queueCountLabel.setText(st.queue.size() + " tracks in queue");
                adapter.submitQueue(st.queue, st.currentIndex);
            }
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
