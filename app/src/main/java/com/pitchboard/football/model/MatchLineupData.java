package com.pitchboard.football.model;

import java.util.ArrayList;
import java.util.List;

public class MatchLineupData {

    public static class PlayerEntry {
        public final String jersey;
        public final String name;
        public final String fullName;
        public final String position;
        public final int formationPlace;
        public final boolean starter;

        public PlayerEntry(String jersey, String name, String position, int formationPlace, boolean starter) {
            this(jersey, name, name, position, formationPlace, starter);
        }

        public PlayerEntry(String jersey, String name, String fullName, String position, int formationPlace, boolean starter) {
            this.jersey = jersey == null ? "" : jersey;
            this.name = name == null ? "" : name;
            this.fullName = (fullName == null || fullName.trim().isEmpty()) ? this.name : fullName.trim();
            this.position = position == null ? "" : position;
            this.formationPlace = formationPlace;
            this.starter = starter;
        }

        public String getShortLastName() {
            if (name.isEmpty()) return "";
            String[] parts = name.trim().split("\\s+");
            String last = parts[parts.length - 1];
            return last.length() > 9 ? last.substring(0, 8) + "." : last;
        }

        /**
         * Formats the label displayed underneath the player's avatar on the pitch:
         * "PlayerName·Jersey" (e.g., "Simón·1", "Laporte·14").
         */
        public String getPitchLabel() {
            String shortName = getShortLastName();
            String num = jersey.trim();
            if (shortName.isEmpty()) return num;
            if (num.isEmpty()) return shortName;
            return shortName + "·" + num;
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
