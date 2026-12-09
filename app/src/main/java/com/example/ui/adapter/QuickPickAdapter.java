package com.example.ui.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.RecyclerView;

import com.example.R;
import com.example.data.prefs.UserSettings;
import com.example.util.ThemeHelper;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.imageview.ShapeableImageView;

import java.util.ArrayList;
import java.util.List;

public class QuickPickAdapter extends RecyclerView.Adapter<QuickPickAdapter.PickVH> {

    public static class QuickPickItem {
        public final String title;
        @Nullable public final String artUri;
        public final boolean isLikedSpecial;
        public final Object payload;

        public QuickPickItem(String title, @Nullable String artUri, boolean isLikedSpecial, Object payload) {
            this.title = title;
            this.artUri = artUri;
            this.isLikedSpecial = isLikedSpecial;
            this.payload = payload;
        }
    }

    public interface OnPickClickListener {
        void onPickClick(QuickPickItem item);
    }

    private final List<QuickPickItem> items = new ArrayList<>();
    private final OnPickClickListener listener;
    private UserSettings settings = new UserSettings();

    public QuickPickAdapter(@NonNull OnPickClickListener listener) {
        this.listener = listener;
    }

    public void submitItems(@NonNull List<QuickPickItem> newItems) {
        items.clear();
        items.addAll(newItems);
        notifyDataSetChanged();
    }

    public void setSettings(@NonNull UserSettings settings) {
        this.settings = settings;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public PickVH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_quick_pick, parent, false);
        return new PickVH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull PickVH holder, int position) {
        QuickPickItem item = items.get(position);
        holder.card.setCardBackgroundColor(ThemeHelper.resolveElevatedSurfaceColor(settings));
        holder.card.setStrokeWidth(0);
        holder.card.setCardElevation(0f);

        holder.title.setText(item.title);
        holder.title.setTextColor(ThemeHelper.resolveTextPrimary(settings));

        if (item.isLikedSpecial) {
            holder.artFrame.setBackgroundResource(R.drawable.bg_liked_gradient);
            holder.art.setVisibility(View.GONE);
            holder.likedIcon.setVisibility(View.VISIBLE);
        } else {
            holder.artFrame.setBackground(null);
            holder.art.setVisibility(View.VISIBLE);
            holder.likedIcon.setVisibility(View.GONE);
            ThemeHelper.loadArtwork(holder.art, item.artUri, R.drawable.img_default_album_art);
        }

        holder.card.setOnClickListener(v -> listener.onPickClick(item));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class PickVH extends RecyclerView.ViewHolder {
        final MaterialCardView card;
        final FrameLayout artFrame;
        final ShapeableImageView art;
        final ImageView likedIcon;
        final TextView title;

        PickVH(@NonNull View itemView) {
            super(itemView);
            card = itemView.findViewById(R.id.quick_pick_card);
            artFrame = itemView.findViewById(R.id.quick_pick_art_frame);
            art = itemView.findViewById(R.id.quick_pick_art);
            likedIcon = itemView.findViewById(R.id.quick_pick_liked_icon);
            title = itemView.findViewById(R.id.quick_pick_title);
        }
    }
}
