package com.example.ui.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.R;
import com.example.data.model.Song;
import com.example.data.prefs.UserSettings;
import com.example.util.ThemeHelper;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.imageview.ShapeableImageView;

import java.util.ArrayList;
import java.util.List;

public class QueueAdapter extends RecyclerView.Adapter<QueueAdapter.QueueVH> {

    public interface Listener {
        void onQueueItemClick(int position);
        void onMoveUp(int position);
        void onMoveDown(int position);
        void onRemove(int position);
    }

    private final List<Song> items = new ArrayList<>();
    private final Listener listener;
    private UserSettings settings = new UserSettings();
    private int currentIndex = -1;

    public QueueAdapter(@NonNull Listener listener) {
        this.listener = listener;
    }

    public void submitQueue(@NonNull List<Song> queue, int currentIndex) {
        items.clear();
        items.addAll(queue);
        this.currentIndex = currentIndex;
        notifyDataSetChanged();
    }

    public void setSettings(@NonNull UserSettings settings) {
        this.settings = settings;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public QueueVH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_queue_row, parent, false);
        return new QueueVH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull QueueVH holder, int position) {
        Song song = items.get(position);
        boolean active = position == currentIndex;
        if (active) {
            holder.card.setCardBackgroundColor(ThemeHelper.resolveElevatedSurfaceColor(settings));
        } else {
            ThemeHelper.styleBorderlessRow(holder.card);
        }
        ThemeHelper.loadArtwork(holder.art, song.albumArtUri, R.drawable.img_default_album_art);

        holder.title.setText((position + 1) + ". " + song.title);
        holder.title.setTextColor(active ? settings.getActiveAccentColor() : ThemeHelper.resolveTextPrimary(settings));
        holder.artist.setText(song.artist);
        holder.artist.setTextColor(ThemeHelper.resolveTextSecondary(settings));

        holder.moveUp.setVisibility(position > 0 ? View.VISIBLE : View.INVISIBLE);
        holder.moveDown.setVisibility(position < items.size() - 1 ? View.VISIBLE : View.INVISIBLE);

        holder.card.setOnClickListener(v -> listener.onQueueItemClick(position));
        holder.moveUp.setOnClickListener(v -> listener.onMoveUp(position));
        holder.moveDown.setOnClickListener(v -> listener.onMoveDown(position));
        holder.remove.setOnClickListener(v -> listener.onRemove(position));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class QueueVH extends RecyclerView.ViewHolder {
        final MaterialCardView card;
        final ShapeableImageView art;
        final TextView title, artist;
        final ImageButton moveUp, moveDown, remove;

        QueueVH(@NonNull View itemView) {
            super(itemView);
            card = itemView.findViewById(R.id.queue_card);
            art = itemView.findViewById(R.id.queue_art);
            title = itemView.findViewById(R.id.queue_title);
            artist = itemView.findViewById(R.id.queue_artist);
            moveUp = itemView.findViewById(R.id.queue_move_up);
            moveDown = itemView.findViewById(R.id.queue_move_down);
            remove = itemView.findViewById(R.id.queue_remove);
        }
    }
}
