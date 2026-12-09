package com.example.ui.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.R;
import com.example.data.model.PlaylistWithSongs;
import com.example.data.prefs.UserSettings;
import com.example.util.ThemeHelper;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.imageview.ShapeableImageView;

import java.util.ArrayList;
import java.util.List;

public class PlaylistAdapter extends RecyclerView.Adapter<PlaylistAdapter.PlaylistVH> {

    public interface Listener {
        void onPlaylistClick(PlaylistWithSongs playlist);
        void onPlaylistMore(PlaylistWithSongs playlist, View anchor);
    }

    private final List<PlaylistWithSongs> items = new ArrayList<>();
    private final Listener listener;
    private UserSettings settings = new UserSettings();

    public PlaylistAdapter(@NonNull Listener listener) {
        this.listener = listener;
    }

    public void submitList(@NonNull List<PlaylistWithSongs> playlists) {
        items.clear();
        items.addAll(playlists);
        notifyDataSetChanged();
    }

    public void setSettings(@NonNull UserSettings settings) {
        this.settings = settings;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public PlaylistVH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_playlist_row, parent, false);
        return new PlaylistVH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull PlaylistVH holder, int position) {
        PlaylistWithSongs pw = items.get(position);
        ThemeHelper.styleBorderlessRow(holder.card);
        ThemeHelper.applyArtworkShape(holder.art, settings.artworkShape, 4f);
        String art = pw.songs.isEmpty() ? null : pw.songs.get(0).albumArtUri;
        ThemeHelper.loadArtwork(holder.art, art, R.drawable.img_playlist_mix_art);

        holder.name.setText(pw.playlist.name);
        holder.name.setTextColor(ThemeHelper.resolveTextPrimary(settings));
        String desc = pw.playlist.description != null && !pw.playlist.description.trim().isEmpty()
                ? pw.playlist.description + " · "
                : "";
        holder.meta.setText(desc + pw.songs.size() + (pw.songs.size() == 1 ? " track" : " tracks"));
        holder.meta.setTextColor(ThemeHelper.resolveTextSecondary(settings));

        holder.moreBtn.setColorFilter(ThemeHelper.resolveTextSecondary(settings));
        holder.moreBtn.setOnClickListener(v -> listener.onPlaylistMore(pw, v));
        holder.card.setOnClickListener(v -> listener.onPlaylistClick(pw));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class PlaylistVH extends RecyclerView.ViewHolder {
        final MaterialCardView card;
        final ShapeableImageView art;
        final TextView name, meta;
        final ImageButton moreBtn;

        PlaylistVH(@NonNull View itemView) {
            super(itemView);
            card = itemView.findViewById(R.id.playlist_card);
            art = itemView.findViewById(R.id.playlist_art);
            name = itemView.findViewById(R.id.playlist_name);
            meta = itemView.findViewById(R.id.playlist_meta);
            moreBtn = itemView.findViewById(R.id.playlist_more_btn);
        }
    }
}
