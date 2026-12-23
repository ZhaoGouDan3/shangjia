package com.pitchboard.football.ui;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.pitchboard.football.R;
import com.pitchboard.football.model.MatchRecord;

import java.util.ArrayList;
import java.util.List;

public class MatchHistoryAdapter extends RecyclerView.Adapter<MatchHistoryAdapter.ViewHolder> {

    public interface OnMatchActionListener {
        void onMatchClick(MatchRecord record);
        void onDeleteClick(MatchRecord record);
    }

    private final List<MatchRecord> items = new ArrayList<>();
    private final OnMatchActionListener listener;

    public MatchHistoryAdapter(OnMatchActionListener listener) {
        this.listener = listener;
    }

    public void setItems(List<MatchRecord> records) {
        items.clear();
        if (records != null) {
            items.addAll(records);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_match_history, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        MatchRecord record = items.get(position);
        Context ctx = holder.itemView.getContext();
        holder.tvDate.setText(record.getFormattedDate());
        holder.tvMeta.setText(record.durationText + " · "
                + ctx.getString(R.string.history_events_count, record.events.size()));
        holder.tvHome.setText(record.homeTeam);
        holder.tvAway.setText(record.awayTeam);
        holder.tvScore.setText(record.homeScore + " - " + record.awayScore);

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) listener.onMatchClick(record);
        });
        holder.btnDelete.setOnClickListener(v -> {
            if (listener != null) listener.onDeleteClick(record);
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final TextView tvDate;
        final TextView tvMeta;
        final TextView tvHome;
        final TextView tvScore;
        final TextView tvAway;
        final TextView btnDelete;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvDate = itemView.findViewById(R.id.tvHistoryDate);
            tvMeta = itemView.findViewById(R.id.tvHistoryMeta);
            tvHome = itemView.findViewById(R.id.tvHistoryHome);
            tvScore = itemView.findViewById(R.id.tvHistoryScore);
            tvAway = itemView.findViewById(R.id.tvHistoryAway);
            btnDelete = itemView.findViewById(R.id.btnDeleteHistory);
        }
    }
}
