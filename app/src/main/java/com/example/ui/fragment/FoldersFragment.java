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

import com.example.R;
import com.example.data.model.FolderItem;
import com.example.data.model.GenreItem;
import com.example.databinding.FragmentFoldersBinding;
import com.example.ui.AppNavigator;
import com.example.ui.adapter.FolderGenreAdapter;
import com.example.ui.viewmodel.LibraryViewModel;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class FoldersFragment extends Fragment {

    private static final String ARG_MODE = "mode";

    public static FoldersFragment newInstance(@NonNull String mode) {
        FoldersFragment f = new FoldersFragment();
        Bundle b = new Bundle();
        b.putString(ARG_MODE, mode);
        f.setArguments(b);
        return f;
    }

    private FragmentFoldersBinding binding;
    private FolderGenreAdapter adapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentFoldersBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        String mode = getArguments() != null ? getArguments().getString(ARG_MODE, "folders") : "folders";
        boolean isGenres = "genres".equals(mode);

        LibraryViewModel libraryViewModel = new ViewModelProvider(requireActivity()).get(LibraryViewModel.class);
        AppNavigator nav = requireActivity() instanceof AppNavigator ? (AppNavigator) requireActivity() : null;

        adapter = new FolderGenreAdapter(item -> {
            if (nav == null) return;
            if (item.payload instanceof FolderItem) {
                FolderItem fi = (FolderItem) item.payload;
                nav.openFolderDetail(fi.path, fi.name);
            } else if (item.payload instanceof GenreItem) {
                GenreItem gi = (GenreItem) item.payload;
                nav.openGenreDetail(gi.name);
            }
        });
        binding.rvFolders.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvFolders.setAdapter(adapter);

        if (isGenres) {
            libraryViewModel.getGenres().observe(getViewLifecycleOwner(), genres -> {
                List<GenreItem> list = genres != null ? genres : Collections.emptyList();
                List<FolderGenreAdapter.RowItem> rows = new ArrayList<>();
                for (GenreItem g : list) {
                    rows.add(new FolderGenreAdapter.RowItem(g.name, "Audio Genre", g.songCount, R.drawable.ic_category, g));
                }
                adapter.submitItems(rows);
                binding.foldersCountLabel.setText(rows.size() + (rows.size() == 1 ? " Genre" : " Genres"));
                binding.foldersEmptyLabel.setText("No genres found.");
                binding.foldersEmptyLabel.setVisibility(rows.isEmpty() ? View.VISIBLE : View.GONE);
            });
        } else {
            libraryViewModel.getFolders().observe(getViewLifecycleOwner(), folders -> {
                List<FolderItem> list = folders != null ? folders : Collections.emptyList();
                List<FolderGenreAdapter.RowItem> rows = new ArrayList<>();
                for (FolderItem f : list) {
                    rows.add(new FolderGenreAdapter.RowItem(f.name, f.path, f.songCount, R.drawable.ic_folder, f));
                }
                adapter.submitItems(rows);
                binding.foldersCountLabel.setText(rows.size() + (rows.size() == 1 ? " Folder" : " Folders"));
                binding.foldersEmptyLabel.setText("No audio folders scanned yet.");
                binding.foldersEmptyLabel.setVisibility(rows.isEmpty() ? View.VISIBLE : View.GONE);
            });
        }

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
