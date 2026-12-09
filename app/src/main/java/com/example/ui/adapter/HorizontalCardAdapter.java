package com.example.ui.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.R;
import com.example.data.prefs.UserSettings;
import com.example.util.ThemeHelper;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.imageview.ShapeableImageView;

import java.util.ArrayList;
import java.util.List;

public class HorizontalCardAdapter extends RecyclerView.Adapter<HorizontalCardAdapter.CardVH> {

    public static class CardItem {
        public final String title;
        public final String subtitle;
        public final String artUri;
        public final int fallbackResId;
        public final Object payload;

        public CardItem(String title, String subtitle, String artUri, int fallbackResId, Object payload) {
            this.title = title;
            this.subtitle = subtitle;
            this.artUri = artUri;
            this.fallbackResId = fallbackResId;
            this.payload = payload;
        }
    }

    public interface OnCardClickListener {
        void onCardClick(CardItem item, int position);
    }

    private final List<CardItem> items = new ArrayList<>();
    private final OnCardClickListener listener;
    private UserSettings settings = new UserSettings();

    public HorizontalCardAdapter(@NonNull OnCardClickListener listener) {
        this.listener = listener;
    }

    public void submitItems(@NonNull List<CardItem> newItems) {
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
    public CardVH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_carousel_card, parent, false);
        return new CardVH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull CardVH holder, int position) {
        CardItem item = items.get(position);
        ThemeHelper.styleBorderlessRow(holder.card);
        ThemeHelper.applyArtworkShape(holder.art, settings.artworkShape, 6f);
        ThemeHelper.loadArtwork(holder.art, item.artUri, item.fallbackResId);

        holder.title.setText(item.title);
        holder.title.setTextColor(ThemeHelper.resolveTextPrimary(settings));
        holder.subtitle.setText(item.subtitle);
        holder.subtitle.setTextColor(ThemeHelper.resolveTextSecondary(settings));

        holder.card.setOnClickListener(v -> listener.onCardClick(item, position));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class CardVH extends RecyclerView.ViewHolder {
        final MaterialCardView card;
        final ShapeableImageView art;
        final TextView title, subtitle;

        CardVH(@NonNull View itemView) {
            super(itemView);
            card = itemView.findViewById(R.id.carousel_card);
            art = itemView.findViewById(R.id.carousel_art);
            title = itemView.findViewById(R.id.carousel_title);
            subtitle = itemView.findViewById(R.id.carousel_subtitle);
        }
    }
}
