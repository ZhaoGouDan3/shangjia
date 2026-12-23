package com.pitchboard.football.model;

public class StandingRow {
    public final int rank;
    public final String teamName;
    public final String teamShort;
    public final int played;
    public final int wins;
    public final int draws;
    public final int losses;
    public final String goalDiff;
    public final int points;

    public StandingRow(int rank, String teamName, String teamShort,
                       int played, int wins, int draws, int losses,
                       String goalDiff, int points) {
        this.rank = rank;
        this.teamName = teamName;
        this.teamShort = teamShort;
        this.played = played;
        this.wins = wins;
        this.draws = draws;
        this.losses = losses;
        this.goalDiff = goalDiff;
        this.points = points;
    }
}
