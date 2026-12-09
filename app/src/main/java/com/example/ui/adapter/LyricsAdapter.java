package com.example.ui.adapter;

import android.graphics.Typeface;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.R;
import com.example.data.model.LyricLine;
import com.example.data.prefs.UserSettings;
import com.example.util.Formatters;
import com.example.util.ThemeHelper;

import java.util.ArrayList;
import java.util.List;

public class LyricsAdapter extends RecyclerView.Adapter<LyricsAdapter.LyricVH> {

    public interface OnLineClickListener {
        void onLineClick(LyricLine line, int position);
    }

    private final List<LyricLine> lines = new ArrayList<>();
    private final OnLineClickListener listener;
    private UserSettings settings = new UserSettings();
    private int activeIndex = -1;

    public LyricsAdapter(@NonNull OnLineClickListener listener) {
        this.listener = listener;
    }

    public void submitLines(@NonNull List<LyricLine> newLines) {
        lines.clear();
        lines.addAll(newLines);
        notifyDataSetChanged();
    }

    public void setSettings(@NonNull UserSettings settings) {
        this.settings = settings;
        notifyDataSetChanged();
    }

    public void setActiveIndex(int activeIndex) {
        if (this.activeIndex == activeIndex) return;
        int prev = this.activeIndex;
        this.activeIndex = activeIndex;
        if (prev >= 0 && prev < lines.size()) notifyItemChanged(prev);
        if (activeIndex >= 0 && activeIndex < lines.size()) notifyItemChanged(activeIndex);
    }

    @NonNull
    @Override
    public LyricVH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_lyric_line, parent, false);
        return new LyricVH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull LyricVH holder, int position) {
        LyricLine line = lines.get(position);
        boolean active = position == activeIndex && settings.lyricsHighlightLine;

        if (line.timestampMs != null) {
            holder.timestamp.setVisibility(View.VISIBLE);
            holder.timestamp.setText(Formatters.formatDuration(line.timestampMs));
            holder.timestamp.setTextColor(active ? 0xFFFFFFFF : 0x99FFFFFF);
        } else {
            holder.timestamp.setVisibility(View.GONE);
        }

        holder.text.setText(line.text);
        holder.text.setTextSize(active ? settings.lyricsFontSizeSp + 4 : settings.lyricsFontSizeSp);
        holder.text.setTypeface(null, Typeface.BOLD);
        holder.text.setTextColor(active ? 0xFFFFFFFF : 0x99FFFFFF);
        holder.text.setAlpha(active || activeIndex == -1 ? 1f : 0.72f);

        holder.itemView.setOnClickListener(v -> listener.onLineClick(line, position));
    }

    @Override
    public int getItemCount() {
        return lines.size();
    }

    static class LyricVH extends RecyclerView.ViewHolder {
        final TextView timestamp, text;

        LyricVH(@NonNull View itemView) {
            super(itemView);
            timestamp = itemView.findViewById(R.id.lyric_timestamp);
            text = itemView.findViewById(R.id.lyric_text);
        }
    }
}
