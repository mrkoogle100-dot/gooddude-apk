package com.example.ui.fragment;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.PopupMenu;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.GridLayoutManager;

import com.example.data.model.Album;
import com.example.data.model.AlbumSortOption;
import com.example.databinding.FragmentAlbumsBinding;
import com.example.ui.AppNavigator;
import com.example.ui.adapter.AlbumAdapter;
import com.example.ui.viewmodel.LibraryViewModel;

import java.util.Collections;
import java.util.List;

public class AlbumsFragment extends Fragment {

    private FragmentAlbumsBinding binding;
    private LibraryViewModel libraryViewModel;
    private AlbumAdapter adapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentAlbumsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        libraryViewModel = new ViewModelProvider(requireActivity()).get(LibraryViewModel.class);
        AppNavigator nav = requireActivity() instanceof AppNavigator ? (AppNavigator) requireActivity() : null;

        adapter = new AlbumAdapter(album -> {
            if (nav != null) nav.openAlbumDetail(album.id, album.title);
        });
        binding.rvAlbums.setLayoutManager(new GridLayoutManager(requireContext(), 2));
        binding.rvAlbums.setAdapter(adapter);

        binding.btnAlbumsSort.setOnClickListener(anchor -> {
            PopupMenu menu = new PopupMenu(requireContext(), anchor);
            AlbumSortOption[] opts = AlbumSortOption.values();
            for (int i = 0; i < opts.length; i++) {
                menu.getMenu().add(0, i, i, opts[i].label);
            }
            menu.setOnMenuItemClickListener(item -> {
                libraryViewModel.setAlbumSortOption(opts[item.getItemId()]);
                return true;
            });
            menu.show();
        });

        libraryViewModel.getDisplayedAlbums().observe(getViewLifecycleOwner(), albums -> {
            List<Album> list = albums != null ? albums : Collections.emptyList();
            adapter.submitList(list);
            binding.albumsCountLabel.setText(list.size() + (list.size() == 1 ? " Album" : " Albums"));
            binding.albumsEmptyLabel.setVisibility(list.isEmpty() ? View.VISIBLE : View.GONE);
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
