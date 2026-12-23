package com.pitchboard.football.model;

import java.util.ArrayList;
import java.util.List;

public class LeagueRound {
    public final int roundNumber;
    public final List<String> dateKeys; // YYYYMMDD format
    public final String dateRangeLabel; // e.g. "12/19 - 12/21"

    public LeagueRound(int roundNumber, List<String> dateKeys, String dateRangeLabel) {
        this.roundNumber = roundNumber;
        this.dateKeys = new ArrayList<>(dateKeys);
        this.dateRangeLabel = dateRangeLabel;
    }
}
