package com.example.ui.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.R;
import com.example.data.model.Song;
import com.example.data.prefs.UserSettings;
import com.example.util.Formatters;
import com.example.util.ThemeHelper;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.imageview.ShapeableImageView;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class SongAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    public interface Listener {
        void onSongClick(Song song, int position, List<Song> currentList);
        void onSongLongClick(Song song);
        void onFavoriteToggle(Song song);
        void onMoreOptions(Song song);
        void onSelectionChanged(int selectedCount);
    }

    private static final int TYPE_LIST = 0;
    private static final int TYPE_GRID = 1;

    private final Listener listener;
    private final List<Song> items = new ArrayList<>();
    private final Set<Long> selectedIds = new HashSet<>();
    private UserSettings settings = new UserSettings();
    private long activeSongId = -1L;
    private boolean gridMode = false;
    private boolean selectionMode = false;

    public SongAdapter(@NonNull Listener listener) {
        this.listener = listener;
    }

    public void submitList(@NonNull List<Song> songs) {
        items.clear();
        items.addAll(songs);
        notifyDataSetChanged();
    }

    public void setSettings(@NonNull UserSettings settings) {
        this.settings = settings;
        notifyDataSetChanged();
    }

    public void setActiveSongId(long id) {
        if (this.activeSongId == id) return;
        this.activeSongId = id;
        notifyDataSetChanged();
    }

    public void setGridMode(boolean gridMode) {
        if (this.gridMode == gridMode) return;
        this.gridMode = gridMode;
        notifyDataSetChanged();
    }

    public void setSelectionMode(boolean enabled) {
        this.selectionMode = enabled;
        if (!enabled) selectedIds.clear();
        listener.onSelectionChanged(selectedIds.size());
        notifyDataSetChanged();
    }

    public boolean isSelectionMode() {
        return selectionMode;
    }

    public void toggleSelection(long songId) {
        if (selectedIds.contains(songId)) selectedIds.remove(songId);
        else selectedIds.add(songId);
        listener.onSelectionChanged(selectedIds.size());
        notifyDataSetChanged();
    }

    @NonNull
    public List<Song> getSelectedSongs() {
        List<Song> out = new ArrayList<>();
        for (Song s : items) {
            if (selectedIds.contains(s.id)) out.add(s);
        }
        return out;
    }

    @Override
    public int getItemViewType(int position) {
        return gridMode ? TYPE_GRID : TYPE_LIST;
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inf = LayoutInflater.from(parent.getContext());
        if (viewType == TYPE_GRID) {
            return new GridVH(inf.inflate(R.layout.item_song_grid, parent, false));
        }
        return new ListVH(inf.inflate(R.layout.item_song_row, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        Song song = items.get(position);
        boolean isCurrent = song.id == activeSongId;
        int accent = settings.getActiveAccentColor();

        if (holder instanceof GridVH) {
            GridVH vh = (GridVH) holder;
            ThemeHelper.styleBorderlessRow(vh.card);
            ThemeHelper.applyArtworkShape(vh.art, settings.artworkShape, 6f);
            ThemeHelper.loadArtwork(vh.art, song.albumArtUri, R.drawable.img_default_album_art);
            vh.title.setText(song.title);
            vh.title.setTextColor(isCurrent ? accent : ThemeHelper.resolveTextPrimary(settings));
            vh.artist.setText(song.artist);
            vh.artist.setTextColor(ThemeHelper.resolveTextSecondary(settings));
            vh.card.setOnClickListener(v -> listener.onSongClick(song, position, items));
            vh.more.setOnClickListener(v -> listener.onMoreOptions(song));
            return;
        }

        ListVH vh = (ListVH) holder;
        ThemeHelper.styleBorderlessRow(vh.card);
        ThemeHelper.applyArtworkShape(vh.art, settings.artworkShape, 4f);
        ThemeHelper.loadArtwork(vh.art, song.albumArtUri, R.drawable.img_default_album_art);

        vh.title.setText(song.title);
        vh.title.setTextColor(isCurrent ? accent : ThemeHelper.resolveTextPrimary(settings));
        vh.subtitle.setText(song.artist + " · " + song.album);
        vh.subtitle.setTextColor(ThemeHelper.resolveTextSecondary(settings));
        vh.formatBadge.setText(song.getFormatLabel());
        vh.formatBadge.setTextColor(accent);
        vh.duration.setText(Formatters.formatDuration(song.durationMs));
        vh.duration.setTextColor(ThemeHelper.resolveTextSecondary(settings));
        vh.playingBadge.setVisibility(isCurrent ? View.VISIBLE : View.GONE);

        vh.favBtn.setImageResource(song.isFavorite ? R.drawable.ic_favorite : R.drawable.ic_favorite_border);
        vh.favBtn.setColorFilter(song.isFavorite ? accent : ThemeHelper.resolveTextSecondary(settings));
        vh.favBtn.setOnClickListener(v -> listener.onFavoriteToggle(song));
        vh.moreBtn.setColorFilter(ThemeHelper.resolveTextSecondary(settings));
        vh.moreBtn.setOnClickListener(v -> listener.onMoreOptions(song));

        if (selectionMode) {
            vh.checkbox.setVisibility(View.VISIBLE);
            vh.checkbox.setChecked(selectedIds.contains(song.id));
            vh.checkbox.setOnClickListener(v -> toggleSelection(song.id));
        } else {
            vh.checkbox.setVisibility(View.GONE);
        }

        vh.card.setOnClickListener(v -> {
            if (selectionMode) toggleSelection(song.id);
            else listener.onSongClick(song, position, items);
        });
        vh.card.setOnLongClickListener(v -> {
            if (!selectionMode) {
                setSelectionMode(true);
                toggleSelection(song.id);
                listener.onSongLongClick(song);
            }
            return true;
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ListVH extends RecyclerView.ViewHolder {
        final MaterialCardView card;
        final CheckBox checkbox;
        final ShapeableImageView art;
        final ImageView playingBadge;
        final TextView title, subtitle, formatBadge, duration;
        final ImageButton favBtn, moreBtn;

        ListVH(@NonNull View itemView) {
            super(itemView);
            card = itemView.findViewById(R.id.item_song_card);
            checkbox = itemView.findViewById(R.id.song_checkbox);
            art = itemView.findViewById(R.id.song_artwork);
            playingBadge = itemView.findViewById(R.id.song_playing_badge);
            title = itemView.findViewById(R.id.song_title);
            subtitle = itemView.findViewById(R.id.song_subtitle);
            formatBadge = itemView.findViewById(R.id.song_format_badge);
            duration = itemView.findViewById(R.id.song_duration);
            favBtn = itemView.findViewById(R.id.song_fav_btn);
            moreBtn = itemView.findViewById(R.id.song_more_btn);
        }
    }

    static class GridVH extends RecyclerView.ViewHolder {
        final MaterialCardView card;
        final ShapeableImageView art;
        final ImageButton more;
        final TextView title, artist;

        GridVH(@NonNull View itemView) {
            super(itemView);
            card = itemView.findViewById(R.id.item_song_grid_card);
            art = itemView.findViewById(R.id.song_grid_artwork);
            more = itemView.findViewById(R.id.song_grid_more);
            title = itemView.findViewById(R.id.song_grid_title);
            artist = itemView.findViewById(R.id.song_grid_artist);
        }
    }
}
