package com.pitchboard.football.ui;

import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.pitchboard.football.R;
import com.pitchboard.football.data.TeamLogoLoader;
import com.pitchboard.football.data.TeamNameLocalizer;
import com.pitchboard.football.model.StandingRow;

import java.util.ArrayList;
import java.util.List;

public class StandingsAdapter extends RecyclerView.Adapter<StandingsAdapter.ViewHolder> {

    private final List<StandingRow> rows = new ArrayList<>();

    public void setRows(List<StandingRow> data) {
        rows.clear();
        if (data != null) rows.addAll(data);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_standing_row, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        StandingRow row = rows.get(position);
        holder.tvRank.setText(String.valueOf(row.rank));
        holder.tvTeam.setText(TeamNameLocalizer.localize(row.teamShort));
        TeamLogoLoader.load(holder.ivLogo, row.logoUrl);
        holder.tvPlayed.setText(String.valueOf(row.played));
        holder.tvWdl.setText(row.wins + "/" + row.draws + "/" + row.losses);
        holder.tvGd.setText(row.goalDiff);
        holder.tvPoints.setText(String.valueOf(row.points));

        // Subtle Champions League top-4 & relegation bottom-3 rank badges
        int total = rows.size();
        if (row.rank <= 4) {
            holder.tvRank.setBackgroundColor(Color.parseColor("#E5F4EC"));
            holder.tvRank.setTextColor(Color.parseColor("#0A5233"));
        } else if (total >= 18 && row.rank > total - 3) {
            holder.tvRank.setBackgroundColor(Color.parseColor("#FDECEC"));
            holder.tvRank.setTextColor(Color.parseColor("#B71C1C"));
        } else {
            holder.tvRank.setBackgroundColor(Color.TRANSPARENT);
            holder.tvRank.setTextColor(Color.parseColor("#13221A"));
        }

        holder.itemView.setBackgroundColor(position % 2 == 0
                ? Color.WHITE
                : Color.parseColor("#F7FAF8"));
    }

    @Override
    public int getItemCount() {
        return rows.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final TextView tvRank;
        final ImageView ivLogo;
        final TextView tvTeam;
        final TextView tvPlayed;
        final TextView tvWdl;
        final TextView tvGd;
        final TextView tvPoints;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvRank = itemView.findViewById(R.id.tvRank);
            ivLogo = itemView.findViewById(R.id.ivTeamLogo);
            tvTeam = itemView.findViewById(R.id.tvTeamName);
            tvPlayed = itemView.findViewById(R.id.tvPlayed);
            tvWdl = itemView.findViewById(R.id.tvWdl);
            tvGd = itemView.findViewById(R.id.tvGd);
            tvPoints = itemView.findViewById(R.id.tvPoints);
        }
    }
}
