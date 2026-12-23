package com.pitchboard.football.model;

import java.util.ArrayList;
import java.util.List;

public class MatchLineupData {

    public static class PlayerEntry {
        public final String jersey;
        public final String name;
        public final String position;
        public final int formationPlace;
        public final boolean starter;

        public PlayerEntry(String jersey, String name, String position, int formationPlace, boolean starter) {
            this.jersey = jersey == null ? "" : jersey;
            this.name = name == null ? "" : name;
            this.position = position == null ? "" : position;
            this.formationPlace = formationPlace;
            this.starter = starter;
        }

        public String getShortLastName() {
            if (name.isEmpty()) return "";
            String[] parts = name.trim().split("\\s+");
            String last = parts[parts.length - 1];
            return last.length() > 11 ? last.substring(0, 10) + "." : last;
        }
    }

    public static class TeamLineup {
        public final String teamName;
        public final String logoUrl;
        public final boolean isHome;
        public final String formation;
        public final List<PlayerEntry> starters;
        public final List<PlayerEntry> substitutes;

        public TeamLineup(String teamName, String logoUrl, boolean isHome, String formation,
                          List<PlayerEntry> starters, List<PlayerEntry> substitutes) {
            this.teamName = teamName == null ? "" : teamName;
            this.logoUrl = logoUrl == null ? "" : logoUrl;
            this.isHome = isHome;
            this.formation = formation == null ? "" : formation;
            this.starters = starters == null ? new ArrayList<>() : starters;
            this.substitutes = substitutes == null ? new ArrayList<>() : substitutes;
        }
    }

    public final TeamLineup home;
    public final TeamLineup away;

    public MatchLineupData(TeamLineup home, TeamLineup away) {
        this.home = home;
        this.away = away;
    }

    public boolean hasLineups() {
        return (home != null && !home.starters.isEmpty())
                || (away != null && !away.starters.isEmpty());
    }
}
