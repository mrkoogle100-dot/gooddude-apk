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

import com.example.data.model.Artist;
import com.example.databinding.FragmentArtistsBinding;
import com.example.ui.AppNavigator;
import com.example.ui.adapter.ArtistAdapter;
import com.example.ui.viewmodel.LibraryViewModel;

import java.util.Collections;
import java.util.List;

public class ArtistsFragment extends Fragment {

    private FragmentArtistsBinding binding;
    private ArtistAdapter adapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentArtistsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        LibraryViewModel libraryViewModel = new ViewModelProvider(requireActivity()).get(LibraryViewModel.class);
        AppNavigator nav = requireActivity() instanceof AppNavigator ? (AppNavigator) requireActivity() : null;

        adapter = new ArtistAdapter(artist -> {
            if (nav != null) nav.openArtistDetail(artist.name);
        });
        binding.rvArtists.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvArtists.setAdapter(adapter);

        libraryViewModel.getArtists().observe(getViewLifecycleOwner(), artists -> {
            List<Artist> list = artists != null ? artists : Collections.emptyList();
            adapter.submitList(list);
            binding.artistsCountLabel.setText(list.size() + (list.size() == 1 ? " Artist" : " Artists"));
            binding.artistsEmptyLabel.setVisibility(list.isEmpty() ? View.VISIBLE : View.GONE);
        });

        libraryViewModel.getSettings().observe(getViewLifecycleOwner(), settings -> {
            if (settings != null) adapter.setSettings(settings);
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
