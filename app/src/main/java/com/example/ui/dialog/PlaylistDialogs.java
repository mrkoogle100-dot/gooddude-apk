package com.example.ui.dialog;

import android.app.AlertDialog;
import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;

import androidx.annotation.NonNull;

import com.example.data.model.PlaylistWithSongs;
import com.example.data.model.Song;
import com.example.ui.viewmodel.LibraryViewModel;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.util.Collections;
import java.util.List;

public final class PlaylistDialogs {
    private PlaylistDialogs() {}

    public static void showCreatePlaylistDialog(@NonNull Context context, @NonNull LibraryViewModel vm, @NonNull List<Song> initialSongs) {
        LinearLayout layout = new LinearLayout(context);
        layout.setOrientation(LinearLayout.VERTICAL);
        int pad = Math.round(20 * context.getResources().getDisplayMetrics().density);
        layout.setPadding(pad, pad / 2, pad, 0);

        TextInputLayout nameLayout = new TextInputLayout(context);
        nameLayout.setHint("Playlist Name");
        TextInputEditText nameEdit = new TextInputEditText(context);
        nameLayout.addView(nameEdit);
        layout.addView(nameLayout);

        TextInputLayout descLayout = new TextInputLayout(context);
        descLayout.setHint("Description (optional)");
        TextInputEditText descEdit = new TextInputEditText(context);
        descLayout.addView(descEdit);
        layout.addView(descLayout);

        new MaterialAlertDialogBuilder(context)
                .setTitle("Create New Playlist")
                .setView(layout)
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Create", (d, w) -> {
                    String name = nameEdit.getText() != null ? nameEdit.getText().toString().trim() : "";
                    String desc = descEdit.getText() != null ? descEdit.getText().toString().trim() : "";
                    if (!name.isEmpty()) {
                        vm.createPlaylist(name, desc, initialSongs);
                    }
                })
                .show();
    }

    public static void showRenamePlaylistDialog(@NonNull Context context, @NonNull LibraryViewModel vm, @NonNull PlaylistWithSongs pw) {
        LinearLayout layout = new LinearLayout(context);
        layout.setOrientation(LinearLayout.VERTICAL);
        int pad = Math.round(20 * context.getResources().getDisplayMetrics().density);
        layout.setPadding(pad, pad / 2, pad, 0);

        TextInputLayout nameLayout = new TextInputLayout(context);
        nameLayout.setHint("Playlist Name");
        TextInputEditText nameEdit = new TextInputEditText(context);
        nameEdit.setText(pw.playlist.name);
        nameLayout.addView(nameEdit);
        layout.addView(nameLayout);

        TextInputLayout descLayout = new TextInputLayout(context);
        descLayout.setHint("Description");
        TextInputEditText descEdit = new TextInputEditText(context);
        descEdit.setText(pw.playlist.description);
        descLayout.addView(descEdit);
        layout.addView(descLayout);

        new MaterialAlertDialogBuilder(context)
                .setTitle("Rename Playlist")
                .setView(layout)
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Save", (d, w) -> {
                    String name = nameEdit.getText() != null ? nameEdit.getText().toString().trim() : "";
                    String desc = descEdit.getText() != null ? descEdit.getText().toString().trim() : "";
                    if (!name.isEmpty()) {
                        vm.renamePlaylist(pw.playlist.id, name, desc);
                    }
                })
                .show();
    }

    public static void showAddToPlaylistPicker(@NonNull Context context, @NonNull LibraryViewModel vm, @NonNull List<Song> songs) {
        List<PlaylistWithSongs> playlists = vm.getPlaylists().getValue();
        if (playlists == null || playlists.isEmpty()) {
            showCreatePlaylistDialog(context, vm, songs);
            return;
        }
        String[] items = new String[playlists.size() + 1];
        items[0] = "+ Create New Playlist";
        for (int i = 0; i < playlists.size(); i++) {
            PlaylistWithSongs pw = playlists.get(i);
            items[i + 1] = pw.playlist.name + " (" + pw.songs.size() + ")";
        }

        new MaterialAlertDialogBuilder(context)
                .setTitle("Add " + (songs.size() == 1 ? "\"" + songs.get(0).title + "\"" : songs.size() + " tracks") + " to Playlist")
                .setItems(items, (dialog, which) -> {
                    if (which == 0) {
                        showCreatePlaylistDialog(context, vm, songs);
                    } else {
                        PlaylistWithSongs chosen = playlists.get(which - 1);
                        vm.addSongsToPlaylist(chosen.playlist.id, songs);
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }
}
