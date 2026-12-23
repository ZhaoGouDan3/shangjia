package com.pitchboard.football.model;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class MatchRecord {

    public final long id;
    public final String homeTeam;
    public final String awayTeam;
    public final int homeScore;
    public final int awayScore;
    public final String durationText;
    public final long timestampMs;
    public final List<MatchEvent> events;

    public MatchRecord(
            long id,
            String homeTeam,
            String awayTeam,
            int homeScore,
            int awayScore,
            String durationText,
            long timestampMs,
            List<MatchEvent> events
    ) {
        this.id = id;
        this.homeTeam = homeTeam;
        this.awayTeam = awayTeam;
        this.homeScore = Math.max(0, homeScore);
        this.awayScore = Math.max(0, awayScore);
        this.durationText = durationText == null ? "00:00" : durationText;
        this.timestampMs = timestampMs;
        this.events = events == null ? new ArrayList<>() : new ArrayList<>(events);
    }

    public int getTotalGoals() {
        return homeScore + awayScore;
    }

    public String getFormattedDate() {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault());
        return sdf.format(new Date(timestampMs));
    }

    public String formatShareSummary() {
        StringBuilder sb = new StringBuilder();
        sb.append("PitchBoard Match Report\n");
        sb.append(homeTeam).append(" ").append(homeScore)
                .append(" - ").append(awayScore).append(" ").append(awayTeam).append("\n");
        sb.append("Time: ").append(durationText).append(" | ").append(getFormattedDate()).append("\n");
        if (!events.isEmpty()) {
            sb.append("\nTimeline:\n");
            for (MatchEvent e : events) {
                sb.append(e.minute).append("' ")
                        .append(e.getIcon()).append(" ")
                        .append(e.teamName);
                if (!e.playerNote.isEmpty()) {
                    sb.append(" (").append(e.playerNote).append(")");
                }
                sb.append("\n");
            }
        }
        return sb.toString().trim();
    }
}
