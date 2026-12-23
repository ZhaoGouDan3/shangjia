package com.pitchboard.football.model;

import java.util.ArrayList;
import java.util.List;

public class MatchLineupData {

    public static class PlayerEntry {
        public final String athleteId;
        public final String jersey;
        public final String name;
        public final String fullName;
        public final String position;
        public final int formationPlace;
        public final boolean starter;
        public final int goals;
        public final int yellowCards;
        public final int redCards;
        public final boolean subbedIn;
        public final String subInMinute;
        public final boolean subbedOut;
        public final String subOutMinute;

        public PlayerEntry(String jersey, String name, String position, int formationPlace, boolean starter) {
            this("", jersey, name, name, position, formationPlace, starter, 0, 0, 0, false, "", false, "");
        }

        public PlayerEntry(String jersey, String name, String fullName, String position, int formationPlace, boolean starter) {
            this("", jersey, name, fullName, position, formationPlace, starter, 0, 0, 0, false, "", false, "");
        }

        public PlayerEntry(
                String athleteId,
                String jersey,
                String name,
                String fullName,
                String position,
                int formationPlace,
                boolean starter,
                int goals,
                int yellowCards,
                int redCards,
                boolean subbedIn,
                String subInMinute,
                boolean subbedOut,
                String subOutMinute
        ) {
            this.athleteId = athleteId == null ? "" : athleteId;
            this.jersey = jersey == null ? "" : jersey;
            this.name = name == null ? "" : name;
            this.fullName = (fullName == null || fullName.trim().isEmpty()) ? this.name : fullName.trim();
            this.position = position == null ? "" : position;
            this.formationPlace = formationPlace;
            this.starter = starter;
            this.goals = Math.max(0, goals);
            this.yellowCards = Math.max(0, yellowCards);
            this.redCards = Math.max(0, redCards);
            this.subbedIn = subbedIn || (subInMinute != null && !subInMinute.isEmpty());
            this.subInMinute = subInMinute == null ? "" : subInMinute;
            this.subbedOut = subbedOut || (subOutMinute != null && !subOutMinute.isEmpty());
            this.subOutMinute = subOutMinute == null ? "" : subOutMinute;
        }

        public String getShortLastName() {
            return extractShortName(name);
        }

        public static String extractShortName(String rawName) {
            if (rawName == null || rawName.trim().isEmpty()) return "";
            String trimmed = rawName.trim();
            if (trimmed.contains("·")) {
                String[] parts = trimmed.split("·");
                String last = parts[parts.length - 1].trim();
                return last.length() > 6 ? last.substring(0, 6) : last;
            }
            String[] parts = trimmed.split("\\s+");
            String last = parts[parts.length - 1];
            return last.length() > 9 ? last.substring(0, 8) + "." : last;
        }

        public String getPitchLabel() {
            return formatPitchLabel(getShortLastName(), jersey);
        }

        public static String formatPitchLabel(String shortName, String jersey) {
            String s = shortName == null ? "" : shortName.trim();
            String num = jersey == null ? "" : jersey.trim();
            if (s.isEmpty()) return num;
            if (num.isEmpty()) return s;
            return s + "·" + num;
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
