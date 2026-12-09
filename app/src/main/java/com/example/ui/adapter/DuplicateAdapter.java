package com.example.ui.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.R;
import com.example.data.model.DuplicateGroup;
import com.example.data.model.Song;
import com.example.data.prefs.UserSettings;
import com.example.util.Formatters;
import com.example.util.ThemeHelper;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;

import java.util.ArrayList;
import java.util.List;

public class DuplicateAdapter extends RecyclerView.Adapter<DuplicateAdapter.DupVH> {

    public interface Listener {
        void onDeleteCopies(DuplicateGroup group, List<Song> copiesToDelete);
    }

    private final List<DuplicateGroup> groups = new ArrayList<>();
    private final Listener listener;
    private UserSettings settings = new UserSettings();

    public DuplicateAdapter(@NonNull Listener listener) {
        this.listener = listener;
    }

    public void submitGroups(@NonNull List<DuplicateGroup> list) {
        groups.clear();
        groups.addAll(list);
        notifyDataSetChanged();
    }

    public void setSettings(@NonNull UserSettings settings) {
        this.settings = settings;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public DupVH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_duplicate_group, parent, false);
        return new DupVH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull DupVH holder, int position) {
        DuplicateGroup group = groups.get(position);
        ThemeHelper.styleCard(holder.card, settings, holder.card.getContext());

        Song original = group.songs.get(0);
        holder.title.setText(original.title + " · " + original.artist);
        holder.title.setTextColor(ThemeHelper.resolveTextPrimary(settings));
        holder.meta.setText(group.songs.size() + " exact copies · " + Formatters.formatFileSize(group.fileSizeBytes) + " each");
        holder.meta.setTextColor(ThemeHelper.resolveTextSecondary(settings));
        holder.wastedPill.setText("Save " + Formatters.formatFileSize(group.getWastedBytes()));

        holder.itemsContainer.removeAllViews();
        for (int i = 0; i < group.songs.size(); i++) {
            Song s = group.songs.get(i);
            TextView tv = new TextView(holder.itemsContainer.getContext());
            tv.setText((i == 0 ? "[Keep] " : "[Copy] ") + (!s.filePath.isEmpty() ? s.filePath : s.contentUri));
            tv.setTextSize(11f);
            tv.setPadding(0, 4, 0, 4);
            tv.setTextColor(i == 0 ? settings.getActiveSecondaryColor() : ThemeHelper.resolveTextSecondary(settings));
            holder.itemsContainer.addView(tv);
        }

        List<Song> copies = new ArrayList<>();
        for (int i = 1; i < group.songs.size(); i++) copies.add(group.songs.get(i));
        holder.deleteBtn.setOnClickListener(v -> listener.onDeleteCopies(group, copies));
    }

    @Override
    public int getItemCount() {
        return groups.size();
    }

    static class DupVH extends RecyclerView.ViewHolder {
        final MaterialCardView card;
        final TextView title, meta, wastedPill;
        final LinearLayout itemsContainer;
        final MaterialButton deleteBtn;

        DupVH(@NonNull View itemView) {
            super(itemView);
            card = itemView.findViewById(R.id.dup_group_card);
            title = itemView.findViewById(R.id.dup_group_title);
            meta = itemView.findViewById(R.id.dup_group_meta);
            wastedPill = itemView.findViewById(R.id.dup_wasted_pill);
            itemsContainer = itemView.findViewById(R.id.dup_items_container);
            deleteBtn = itemView.findViewById(R.id.btn_dup_delete_copies);
        }
    }
}
