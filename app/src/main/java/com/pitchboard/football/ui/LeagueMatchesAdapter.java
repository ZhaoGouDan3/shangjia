package com.pitchboard.football.ui;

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
import com.pitchboard.football.model.LeagueMatch;

import java.util.ArrayList;
import java.util.List;

public class LeagueMatchesAdapter extends RecyclerView.Adapter<LeagueMatchesAdapter.ViewHolder> {

    public interface OnMatchClickListener {
        void onMatchClick(LeagueMatch match);
    }

    private final List<LeagueMatch> matches = new ArrayList<>();
    private final OnMatchClickListener listener;

    public LeagueMatchesAdapter(OnMatchClickListener listener) {
        this.listener = listener;
    }

    public void setMatches(List<LeagueMatch> data) {
        matches.clear();
        if (data != null) matches.addAll(data);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_league_match, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        LeagueMatch m = matches.get(position);
        holder.tvDate.setText(m.dateDisplay);
        holder.tvStatus.setText(m.statusDetail.isEmpty() ? m.statusState : m.statusDetail);
        holder.tvHome.setText(TeamNameLocalizer.localize(m.homeTeam));
        holder.tvAway.setText(TeamNameLocalizer.localize(m.awayTeam));
        TeamLogoLoader.load(holder.ivHomeLogo, m.homeLogoUrl);
        TeamLogoLoader.load(holder.ivAwayLogo, m.awayLogoUrl);
        holder.tvScore.setText(m.homeScore + " - " + m.awayScore);

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) listener.onMatchClick(m);
        });
    }

    @Override
    public int getItemCount() {
        return matches.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final TextView tvDate;
        final TextView tvStatus;
        final TextView tvHome;
        final ImageView ivHomeLogo;
        final TextView tvScore;
        final ImageView ivAwayLogo;
        final TextView tvAway;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvDate = itemView.findViewById(R.id.tvMatchDate);
            tvStatus = itemView.findViewById(R.id.tvMatchStatus);
            tvHome = itemView.findViewById(R.id.tvMatchHome);
            ivHomeLogo = itemView.findViewById(R.id.ivMatchHomeLogo);
            tvScore = itemView.findViewById(R.id.tvMatchScore);
            ivAwayLogo = itemView.findViewById(R.id.ivMatchAwayLogo);
            tvAway = itemView.findViewById(R.id.tvMatchAway);
        }
    }
}
