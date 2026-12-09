package com.example.ui.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.R;
import com.example.data.model.GenreItem;
import com.example.util.ThemeHelper;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.imageview.ShapeableImageView;

import java.util.ArrayList;
import java.util.List;

public class BrowseGenreAdapter extends RecyclerView.Adapter<BrowseGenreAdapter.TileVH> {

    private static final int[] SPOTIFY_TILE_COLORS = {
            0xFFE13300,
            0xFF1E3264,
            0xFF8D67AB,
            0xFF148A08,
            0xFFE8115B,
            0xFFB02897,
            0xFF006450,
            0xFFDC148C,
            0xFF477D95,
            0xFFBA5D07,
            0xFF503750,
            0xFF27856A
    };

    public interface OnGenreClickListener {
        void onGenreClick(GenreItem item);
    }

    private final List<GenreItem> items = new ArrayList<>();
    private final OnGenreClickListener listener;

    public BrowseGenreAdapter(@NonNull OnGenreClickListener listener) {
        this.listener = listener;
    }

    public void submitItems(@NonNull List<GenreItem> genres) {
        items.clear();
        items.addAll(genres);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public TileVH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_genre_tile, parent, false);
        return new TileVH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull TileVH holder, int position) {
        GenreItem genre = items.get(position);
        int bgColor = SPOTIFY_TILE_COLORS[Math.abs(position) % SPOTIFY_TILE_COLORS.length];
        holder.card.setCardBackgroundColor(bgColor);
        holder.name.setText(genre.name);
        holder.count.setText(genre.songCount + (genre.songCount == 1 ? " track" : " tracks"));
        ThemeHelper.loadArtwork(holder.art, genre.artUri, R.drawable.img_playlist_mix_art);
        holder.card.setOnClickListener(v -> listener.onGenreClick(genre));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class TileVH extends RecyclerView.ViewHolder {
        final MaterialCardView card;
        final ShapeableImageView art;
        final TextView name, count;

        TileVH(@NonNull View itemView) {
            super(itemView);
            card = itemView.findViewById(R.id.genre_tile_card);
            art = itemView.findViewById(R.id.genre_tile_art);
            name = itemView.findViewById(R.id.genre_tile_name);
            count = itemView.findViewById(R.id.genre_tile_count);
        }
    }
}
