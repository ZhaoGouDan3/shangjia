package com.pitchboard.football.model;

public class LeagueMatch {
    public final String eventId;
    public final String leagueCode;
    public final String homeTeam;
    public final String awayTeam;
    public final String homeLogoUrl;
    public final String awayLogoUrl;
    public final String homeScore;
    public final String awayScore;
    public final String statusState;   // "pre", "in", "post"
    public final String statusDetail;  // "FT", "Scheduled", "67'"
    public final String dateDisplay;   // "12/21 20:00"

    public LeagueMatch(String eventId, String leagueCode,
                       String homeTeam, String awayTeam,
                       String homeLogoUrl, String awayLogoUrl,
                       String homeScore, String awayScore,
                       String statusState, String statusDetail,
                       String dateDisplay) {
        this.eventId = eventId;
        this.leagueCode = leagueCode;
        this.homeTeam = homeTeam;
        this.awayTeam = awayTeam;
        this.homeLogoUrl = homeLogoUrl == null ? "" : homeLogoUrl;
        this.awayLogoUrl = awayLogoUrl == null ? "" : awayLogoUrl;
        this.homeScore = homeScore;
        this.awayScore = awayScore;
        this.statusState = statusState;
        this.statusDetail = statusDetail;
        this.dateDisplay = dateDisplay;
    }

    public boolean isFinishedOrLive() {
        return "post".equalsIgnoreCase(statusState) || "in".equalsIgnoreCase(statusState);
    }
}
