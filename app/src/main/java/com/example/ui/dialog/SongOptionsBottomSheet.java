package com.example.ui.dialog;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;

import com.example.R;
import com.example.data.model.Song;
import com.example.databinding.DialogEditMetadataBinding;
import com.example.databinding.SheetSongOptionsBinding;
import com.example.ui.AppNavigator;
import com.example.ui.viewmodel.LibraryViewModel;
import com.example.ui.viewmodel.PlayerViewModel;
import com.example.util.Formatters;
import com.example.util.ThemeHelper;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.Collections;
import java.util.List;

public class SongOptionsBottomSheet extends BottomSheetDialogFragment {

    private static final String ARG_SONG_ID = "song_id";

    public static SongOptionsBottomSheet newInstance(long songId) {
        SongOptionsBottomSheet sheet = new SongOptionsBottomSheet();
        Bundle args = new Bundle();
        args.putLong(ARG_SONG_ID, songId);
        sheet.setArguments(args);
        return sheet;
    }

    private SheetSongOptionsBinding binding;
    private LibraryViewModel libraryViewModel;
    private PlayerViewModel playerViewModel;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = SheetSongOptionsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        libraryViewModel = new ViewModelProvider(requireActivity()).get(LibraryViewModel.class);
        playerViewModel = new ViewModelProvider(requireActivity()).get(PlayerViewModel.class);

        long targetId = getArguments() != null ? getArguments().getLong(ARG_SONG_ID, -1L) : -1L;
        Song song = findSong(targetId);
        if (song == null) {
            dismiss();
            return;
        }

        ThemeHelper.loadArtwork(binding.sheetSongArt, song.albumArtUri, R.drawable.img_default_album_art);
        binding.sheetSongTitle.setText(song.title);
        binding.sheetSongArtist.setText(song.artist + " · " + song.album);

        AppNavigator nav = requireActivity() instanceof AppNavigator ? (AppNavigator) requireActivity() : null;

        binding.optPlayNext.setOnClickListener(v -> {
            playerViewModel.addNextInQueue(song);
            if (nav != null) nav.showMessage("Playing next: " + song.title);
            dismiss();
        });

        binding.optAddQueue.setOnClickListener(v -> {
            playerViewModel.addToQueue(song);
            if (nav != null) nav.showMessage("Added to queue: " + song.title);
            dismiss();
        });

        binding.optAddPlaylist.setOnClickListener(v -> {
            dismiss();
            PlaylistDialogs.showAddToPlaylistPicker(requireContext(), libraryViewModel, Collections.singletonList(song));
        });

        binding.optGoAlbum.setOnClickListener(v -> {
            dismiss();
            if (nav != null) nav.openAlbumDetail(song.albumId, song.album);
        });

        binding.optGoArtist.setOnClickListener(v -> {
            dismiss();
            if (nav != null) nav.openArtistDetail(song.artist);
        });

        binding.optEditTags.setOnClickListener(v -> {
            dismiss();
            showEditMetadataDialog(song);
        });

        binding.optShare.setOnClickListener(v -> {
            dismiss();
            Formatters.shareAudioSong(requireContext(), song);
        });

        binding.optRingtone.setOnClickListener(v -> {
            Formatters.RingtoneResult res = Formatters.setSongAsRingtone(requireContext(), song);
            if (nav != null) {
                if (res.status == Formatters.RingtoneResult.STATUS_SUCCESS) {
                    nav.showMessage("Ringtone set to \"" + song.title + "\"");
                } else if (res.status == Formatters.RingtoneResult.STATUS_NEEDS_PERMISSION) {
                    nav.showMessage("Allow Modify System Settings, then tap Set as Ringtone again");
                } else {
                    nav.showMessage(res.message != null ? res.message : "Failed to set ringtone");
                }
            }
            dismiss();
        });

        binding.optInfo.setOnClickListener(v -> {
            dismiss();
            showFileInfoDialog(song);
        });

        binding.optDelete.setOnClickListener(v -> {
            dismiss();
            if (nav != null) nav.requestSongDelete(song);
        });
    }

    @Nullable
    private Song findSong(long id) {
        List<Song> all = libraryViewModel.getAllSongs().getValue();
        if (all != null) {
            for (Song s : all) {
                if (s.id == id) return s;
            }
        }
        if (playerViewModel.getPlaybackState().getValue() != null) {
            Song cur = playerViewModel.getPlaybackState().getValue().currentSong;
            if (cur != null && cur.id == id) return cur;
        }
        return null;
    }

    private void showEditMetadataDialog(@NonNull Song song) {
        DialogEditMetadataBinding editBinding = DialogEditMetadataBinding.inflate(LayoutInflater.from(requireContext()));
        editBinding.editMetaTitle.setText(song.title);
        editBinding.editMetaArtist.setText(song.artist);
        editBinding.editMetaAlbum.setText(song.album);
        editBinding.editMetaGenre.setText(song.genre);

        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Edit Track Details")
                .setView(editBinding.getRoot())
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Save", (d, w) -> {
                    String title = editBinding.editMetaTitle.getText() != null ? editBinding.editMetaTitle.getText().toString().trim() : song.title;
                    String artist = editBinding.editMetaArtist.getText() != null ? editBinding.editMetaArtist.getText().toString().trim() : song.artist;
                    String album = editBinding.editMetaAlbum.getText() != null ? editBinding.editMetaAlbum.getText().toString().trim() : song.album;
                    String genre = editBinding.editMetaGenre.getText() != null ? editBinding.editMetaGenre.getText().toString().trim() : song.genre;
                    libraryViewModel.updateSongMetadata(song,
                            title.isEmpty() ? song.title : title,
                            artist.isEmpty() ? song.artist : artist,
                            album.isEmpty() ? song.album : album,
                            genre.isEmpty() ? song.genre : genre);
                })
                .show();
    }

    private void showFileInfoDialog(@NonNull Song song) {
        Formatters.AudioTechnicalInfo tech = Formatters.readAudioTechnicalInfo(requireContext(), song);
        StringBuilder sb = new StringBuilder();
        sb.append("Title: ").append(song.title).append("\n");
        sb.append("Artist: ").append(song.artist).append("\n");
        sb.append("Album: ").append(song.album).append("\n");
        sb.append("Genre: ").append(song.genre).append("\n");
        sb.append("Format: ").append(tech.codec);
        if (tech.bitrateKbps != null) sb.append(" · ").append(tech.bitrateKbps).append(" kbps");
        if (tech.sampleRateHz != null) sb.append(" · ").append(tech.sampleRateHz).append(" Hz");
        sb.append("\nDuration: ").append(Formatters.formatDuration(song.durationMs));
        sb.append("\nSize: ").append(Formatters.formatFileSize(song.sizeBytes));
        sb.append("\nPlay Count: ").append(song.playCount);
        sb.append("\nPath: ").append(!song.filePath.isEmpty() ? song.filePath : song.contentUri);

        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Audio File Details")
                .setMessage(sb.toString())
                .setPositiveButton("Close", null)
                .show();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
