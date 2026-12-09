package com.example.ui.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.R;
import com.example.data.model.Artist;
import com.example.data.prefs.UserSettings;
import com.example.util.ThemeHelper;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.imageview.ShapeableImageView;

import java.util.ArrayList;
import java.util.List;

public class ArtistAdapter extends RecyclerView.Adapter<ArtistAdapter.ArtistVH> {

    public interface OnArtistClickListener {
        void onArtistClick(Artist artist);
    }

    private final List<Artist> items = new ArrayList<>();
    private final OnArtistClickListener listener;
    private UserSettings settings = new UserSettings();

    public ArtistAdapter(@NonNull OnArtistClickListener listener) {
        this.listener = listener;
    }

    public void submitList(@NonNull List<Artist> artists) {
        items.clear();
        items.addAll(artists);
        notifyDataSetChanged();
    }

    public void setSettings(@NonNull UserSettings settings) {
        this.settings = settings;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ArtistVH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_artist_row, parent, false);
        return new ArtistVH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull ArtistVH holder, int position) {
        Artist artist = items.get(position);
        ThemeHelper.styleBorderlessRow(holder.card);
        ThemeHelper.loadArtwork(holder.art, artist.artUri, R.drawable.img_default_album_art);
        holder.name.setText(artist.name);
        holder.name.setTextColor(ThemeHelper.resolveTextPrimary(settings));
        holder.meta.setText("Artist · " + artist.songCount + (artist.songCount == 1 ? " track" : " tracks"));
        holder.meta.setTextColor(ThemeHelper.resolveTextSecondary(settings));
        holder.card.setOnClickListener(v -> listener.onArtistClick(artist));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ArtistVH extends RecyclerView.ViewHolder {
        final MaterialCardView card;
        final ShapeableImageView art;
        final TextView name, meta;

        ArtistVH(@NonNull View itemView) {
            super(itemView);
            card = itemView.findViewById(R.id.artist_card);
            art = itemView.findViewById(R.id.artist_art);
            name = itemView.findViewById(R.id.artist_name);
            meta = itemView.findViewById(R.id.artist_meta);
        }
    }
}
