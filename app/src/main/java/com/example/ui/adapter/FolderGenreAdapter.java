package com.example.ui.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.R;
import com.example.data.prefs.UserSettings;
import com.example.util.ThemeHelper;
import com.google.android.material.card.MaterialCardView;

import java.util.ArrayList;
import java.util.List;

public class FolderGenreAdapter extends RecyclerView.Adapter<FolderGenreAdapter.ItemVH> {

    public static class RowItem {
        public final String title;
        public final String subtitle;
        public final int count;
        public final int iconRes;
        public final Object payload;

        public RowItem(String title, String subtitle, int count, int iconRes, Object payload) {
            this.title = title;
            this.subtitle = subtitle;
            this.count = count;
            this.iconRes = iconRes;
            this.payload = payload;
        }
    }

    public interface OnClickListener {
        void onItemClick(RowItem item);
    }

    private final List<RowItem> items = new ArrayList<>();
    private final OnClickListener listener;
    private UserSettings settings = new UserSettings();

    public FolderGenreAdapter(@NonNull OnClickListener listener) {
        this.listener = listener;
    }

    public void submitItems(@NonNull List<RowItem> newItems) {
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
    public ItemVH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_folder_row, parent, false);
        return new ItemVH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull ItemVH holder, int position) {
        RowItem item = items.get(position);
        ThemeHelper.styleBorderlessRow(holder.card);
        holder.icon.setImageResource(item.iconRes);
        holder.icon.setColorFilter(settings.getActiveAccentColor());
        holder.name.setText(item.title);
        holder.name.setTextColor(ThemeHelper.resolveTextPrimary(settings));
        holder.sub.setText(item.subtitle);
        holder.sub.setTextColor(ThemeHelper.resolveTextSecondary(settings));
        holder.countPill.setText(item.count + (item.count == 1 ? " track" : " tracks"));
        holder.countPill.setTextColor(settings.getActiveAccentColor());
        holder.card.setOnClickListener(v -> listener.onItemClick(item));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ItemVH extends RecyclerView.ViewHolder {
        final MaterialCardView card;
        final ImageView icon;
        final TextView name, sub, countPill;

        ItemVH(@NonNull View itemView) {
            super(itemView);
            card = itemView.findViewById(R.id.folder_card);
            icon = itemView.findViewById(R.id.folder_icon);
            name = itemView.findViewById(R.id.folder_name);
            sub = itemView.findViewById(R.id.folder_sub);
            countPill = itemView.findViewById(R.id.folder_count_pill);
        }
    }
}
