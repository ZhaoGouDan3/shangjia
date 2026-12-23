package com.pitchboard.football.model;

import java.util.ArrayList;
import java.util.List;

public class LeagueRound {
    public final int roundNumber;
    public final List<String> dateKeys; // YYYYMMDD format
    public final String dateRangeLabel; // e.g. "10/23 - 10/26"
    public final boolean isCatchUp;

    public LeagueRound(int roundNumber, List<String> dateKeys, String dateRangeLabel, boolean isCatchUp) {
        this.roundNumber = roundNumber;
        this.dateKeys = new ArrayList<>(dateKeys);
        this.dateRangeLabel = dateRangeLabel;
        this.isCatchUp = isCatchUp;
    }

    public String getCacheKey() {
        return (isCatchUp ? "C_" : "R_") + roundNumber + "_" + (dateKeys.isEmpty() ? "" : dateKeys.get(0));
    }
}
