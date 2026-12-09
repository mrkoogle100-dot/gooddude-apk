package com.example.ui.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.R;
import com.example.data.model.Album;
import com.example.data.prefs.UserSettings;
import com.example.util.ThemeHelper;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.imageview.ShapeableImageView;

import java.util.ArrayList;
import java.util.List;

public class AlbumAdapter extends RecyclerView.Adapter<AlbumAdapter.AlbumVH> {

    public interface OnAlbumClickListener {
        void onAlbumClick(Album album);
    }

    private final List<Album> items = new ArrayList<>();
    private final OnAlbumClickListener listener;
    private UserSettings settings = new UserSettings();

    public AlbumAdapter(@NonNull OnAlbumClickListener listener) {
        this.listener = listener;
    }

    public void submitList(@NonNull List<Album> albums) {
        items.clear();
        items.addAll(albums);
        notifyDataSetChanged();
    }

    public void setSettings(@NonNull UserSettings settings) {
        this.settings = settings;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public AlbumVH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_album_grid, parent, false);
        return new AlbumVH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull AlbumVH holder, int position) {
        Album album = items.get(position);
        ThemeHelper.styleBorderlessRow(holder.card);
        ThemeHelper.applyArtworkShape(holder.art, settings.artworkShape, 6f);
        ThemeHelper.loadArtwork(holder.art, album.artUri, R.drawable.img_default_album_art);

        holder.title.setText(album.title);
        holder.title.setTextColor(ThemeHelper.resolveTextPrimary(settings));
        String sub = album.artist + " · " + album.songCount + (album.songCount == 1 ? " track" : " tracks");
        holder.subtitle.setText(sub);
        holder.subtitle.setTextColor(ThemeHelper.resolveTextSecondary(settings));
        holder.card.setOnClickListener(v -> listener.onAlbumClick(album));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class AlbumVH extends RecyclerView.ViewHolder {
        final MaterialCardView card;
        final ShapeableImageView art;
        final TextView title, subtitle;

        AlbumVH(@NonNull View itemView) {
            super(itemView);
            card = itemView.findViewById(R.id.album_card);
            art = itemView.findViewById(R.id.album_art);
            title = itemView.findViewById(R.id.album_title);
            subtitle = itemView.findViewById(R.id.album_subtitle);
        }
    }
}
